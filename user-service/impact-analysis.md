# user-service 影响分析报告 (Task 8)

## 1. 变更文件清单

| 文件 | 类型 | 变更说明 |
|------|------|----------|
| `entity/User.java` | Entity | **修改**: 新增 `bio`, `postCount`, `followerCount`, `followingCount` 四个字段 |
| `controller/UserController.java` | Controller | **修改**: 新增 3 个端点 (`/profile GET`, `/profile PUT`, `/stats PUT`) |
| `service/UserService.java` | Service | **修改**: 新增 `updateProfile()`, `updateUserStats()` 方法 |
| `dto/UserProfileResponse.java` | DTO | **新增**: 用户资料页响应 (不含密码等敏感字段) |
| `dto/UserStatsUpdateRequest.java` | DTO | **新增**: 统计更新请求 (field, delta) |

### 已有端点（未修改）

| 端点 | 方法 | 说明 |
|------|------|------|
| `/api/users/register` | POST | 用户注册 |
| `/api/users/login` | POST | 用户登录 |
| `/api/users/{id}` | GET | 获取用户（返回 User 实体，现在包含新字段） |
| `/api/users/{id}` | PUT | 更新用户 |
| `/api/users/{id}/password` | PUT | 修改密码 |
| `/api/users/{id}/orders` | GET | 查询订单 |
| `/api/users/{id}/payments` | GET | 查询支付 |
| `/api/users/{id}/packages` | GET | 查询已购套餐 |

## 2. 模块依赖关系图

```
┌──────────────────────────────────────────────────────────┐
│                     user-service                          │
│                                                          │
│  UserController ──► UserService                          │
│     │                  │                                 │
│     │ 已有端点          ├──► OrderFeignClient ──► order-service    │
│     │ register          ├──► PaymentFeignClient ──► payment-service│
│     │ login             └──► PackageFeignClient ──► package-service│
│     │ getUserById                                             │
│     │ updateUser                                              │
│     │ changePassword                                          │
│     │                                                         │
│     │ 新增端点 (Task 8)                                       │
│     │ getProfile          ──► UserService.getUserById         │
│     │ updateProfile       ──► UserService.updateProfile       │
│     │ updateStats         ──► UserService.updateUserStats     │
│     │                                                         │
│     └── 消费者: social-service (PUT /api/users/{id}/stats)    │
│                 order-service (GET /api/users/{id}/payments?) │
└──────────────────────────────────────────────────────────┘
```

## 3. 跨服务调用链

### 3.1 新增端点被谁调用

| 消费者 | 端点 | 触发场景 |
|--------|------|----------|
| **social-service** | `PUT /api/users/{id}/stats` | follow 时 +1 followingCount/followerCount; unfollow 时 -1 |
| **前端/网关** | `GET /api/users/{id}/profile` | 查看用户资料页 |
| **前端/网关** | `PUT /api/users/{id}/profile` | 编辑个人资料 (bio, avatar) |

### 3.2 user-service 调用的外部服务

| FeignClient | 目标服务 | 端点 | 用途 |
|-------------|----------|------|------|
| OrderFeignClient | order-service (8081) | `GET /api/orders/user/{userId}` | 查询用户订单 |
| PaymentFeignClient | payment-service (8084) | `GET /api/payments/user/{userId}` | 查询用户支付记录 |
| PackageFeignClient | package-service (8082) | `GET /api/packages/{id}` | 查询套餐详情 |

### 3.3 调用链详情

```
social-service follow
  → user-service PUT /api/users/{id}/stats {field:"followingCount", delta:+1}
    → UserService.updateUserStats() → switch → user.setFollowingCount(...)
    
social-service unfollow  
  → user-service PUT /api/users/{id}/stats {field:"followerCount", delta:-1}
    → UserService.updateUserStats() → switch → user.setFollowerCount(...)
```

## 4. 风险点

### 风险等级: **LOW** (纯增量变更，已有端点行为不变)

| # | 风险项 | 严重度 | 说明 |
|---|--------|--------|------|
| 1 | **User 实体新增字段对已有 GET /{id} 的影响** | LOW | `GET /api/users/{id}` 直接返回 `User` 实体（含 `password` 字段），新增的 `bio/postCount/followerCount/followingCount` 会自动暴露。由于是 JSON 序列化，旧客户端不会因新增字段而报错（向后兼容）。但 **password 字段泄漏是安全问题**，建议用 DTO 替代直接返回实体。 |
| 2 | **PUT /{id} 更新用户时的字段安全性** | MEDIUM | `updateUser()` 仅在 `avatar` 非空时更新，**不更新统计字段** (postCount/followerCount/followingCount)。但如果客户端在请求体中携带了这些字段（如设置 postCount=9999），会被 User 实体接收但不会被覆盖写入，这是安全的。 |
| 3 | **updateUserStats 字段白名单不完整** | LOW | switch 只处理 `postCount/followerCount/followingCount` 三种字段，传入其他字段返回 `{success: false}` 但不抛异常。social-service 当前只发这三种，但如果后续需要其他统计需同步修改。 |
| 4 | **统计字段无负数保护** | LOW | `user.setPostCount(user.getPostCount() + delta)` 允许 delta 为负数，可能产生负数计数（如在 social-service 调用 unfollow 前关注数就是 0）。 |
| 5 | **updateProfile 只支持 bio 和 avatar** | LOW | 无法通过此接口修改 nickname。已有 `PUT /{id}` 接口可修改 nickname 但语义不同（完整用户更新 vs 资料更新）。 |
| 6 | **初始化 mock 数据的统计字段为 0** | LOW | User 1/2/3 初始化时 postCount/followerCount/followingCount 都是 0，与 Post 和 Follow 的 mock 数据不一致（Post 有 5 条，Follow 有 3 条关联不同用户）。建议对齐 mock 数据。 |

## 5. 兼容性评估

| 维度 | 评估 | 说明 |
|------|------|------|
| 已有端点兼容 | ✅ 完全兼容 | 新增字段/端点不改变已有行为 |
| `GET /{id}` 字段变化 | ⚠️ 新增字段 | 返回 JSON 增加 bio/postCount/followerCount/followingCount，对 JSON 解析的客户端透明（向后兼容） |
| `PUT /{id}` 安全性 | ✅ 安全 | 统计字段不会被 updateUser 意外写入 |
| `GET /{id}/profile` | ✅ 新端点 | 使用 DTO 返回，排除了 password，比 `GET /{id}` 更安全 |
| social-service 依赖 | ✅ 满足 | `/api/users/{id}/stats` 端点已实现，支持 social-service 所需的三种字段 |
| 性能影响 | ✅ 无 | 统计更新为内存操作 O(1)，无外部调用 |
| 部署兼容 | ✅ 独立部署 | 新增端点不影响已有流程 |

### 安全改进建议

1. **`GET /api/users/{id}` 应使用 DTO 替代直接返回 User 实体**，避免泄漏 password 字段。推荐已有接口也改用 `UserProfileResponse` DTO。
2. `updateUserStats` 增加负数保护：`Math.max(0, currentValue + delta)`。
3. Mock 数据中 user 1/2/3 的统计字段应与 Post/Follow 数据对齐。
