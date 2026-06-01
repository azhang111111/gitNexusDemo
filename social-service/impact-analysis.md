# social-service 影响分析报告

## 1. 变更文件清单

| 文件 | 类型 | 说明 |
|------|------|------|
| `entity/Follow.java` | Entity | 关注关系实体 (id, followerId, followingId, createTime) |
| `service/FollowService.java` | Service | 关注/取关 + 粉丝列表 + 关注列表 + 统计 + 检查 |
| `controller/FollowController.java` | Controller | `/api/follows` (6个端点: follow, unfollow, followers, following, check, stats) |
| `dto/FollowRequest.java` | DTO | 关注请求 (followerId, followingId) |
| `dto/UserStatsUpdateRequest.java` | DTO | 用户统计更新 (field, delta) — 未被代码引用（冗余） |
| `feign/UserFeignClient.java` | FeignClient | 调用 user-service |

## 2. 模块依赖关系图

```
┌──────────────────────────────────────────────────────┐
│                  social-service                       │
│                                                      │
│  FollowController ──► FollowService                  │
│                          │                           │
│                          ├──► UserFeignClient        │
│                          │                           │
│                          └── 内部内存存储             │
└───────────────────────┬──────────────────────────────┘
                        │ HTTP PUT (双向)
                        ▼
           ┌────────────────────────────┐
           │        user-service        │
           │   /api/users/{id}/stats    │
           │   (Task 8 新增端点)        │
           │                            │
           │  支持: postCount,          │
           │  followerCount,            │
           │  followingCount            │
           └────────────────────────────┘
```

## 3. 跨服务调用链

| 调用方 | 被调方 | 端点 | 触发时机 |
|--------|--------|------|----------|
| FollowService.follow() | user-service | `PUT /api/users/{id}/stats` (followingCount +1) | 关注时，更新关注者的关注数 |
| FollowService.follow() | user-service | `PUT /api/users/{id}/stats` (followerCount +1) | 关注时，更新被关注者的粉丝数 |
| FollowService.unfollow() | user-service | `PUT /api/users/{id}/stats` (followingCount -1) | 取关时，更新关注者的关注数 |
| FollowService.unfollow() | user-service | `PUT /api/users/{id}/stats` (followerCount -1) | 取关时，更新被关注者的粉丝数 |

### 调用链详情

```
POST /api/follows → FollowService.follow()
  ├── UserFeignClient.updateUserStats(followerId, {field:"followingCount", delta:+1})
  └── UserFeignClient.updateUserStats(followingId, {field:"followerCount", delta:+1})

DELETE /api/follows → FollowService.unfollow()
  ├── UserFeignClient.updateUserStats(followerId, {field:"followingCount", delta:-1})
  └── UserFeignClient.updateUserStats(followingId, {field:"followerCount", delta:-1})
```

## 4. 风险点

### 风险等级: **MEDIUM** (依赖 user-service 新端点，存在时序依赖)

| # | 风险项 | 严重度 | 说明 |
|---|--------|--------|------|
| 1 | **user-service 的 /stats 端点依赖 Task 8** | **HIGH** | social-service 启动后每次 follow/unfollow 都会调用 `PUT /api/users/{id}/stats`。如果 user-service Task 8 未先部署，则该端点不存在，调用会失败。Feign 调用失败被 `catch(Exception ignored) {}` 静默忽略，功能不阻断但统计数据不同步。 |
| 2 | **Feign 异常静默吞掉** | MEDIUM | follow() 和 unfollow() 中两个 Feign 调用失败均无日志记录，排查困难。 |
| 3 | **follow() 存在部分成功风险** | MEDIUM | `follow()` 先更新 `followerId` 的 followingCount，再更新 `followingId` 的 followerCount。若第一次成功、第二次失败，两侧数据不一致且无回滚机制。 |
| 4 | **follow/unfollow 自引用未防护** | LOW | 用户关注自己的情况未做校验（followerId == followingId），可能导致统计翻倍。 |
| 5 | **UserStatsUpdateRequest DTO 未被使用** | LOW | `UserStatsUpdateRequest.java` 定义了 `field` 和 `delta` 字段，但代码中直接使用 `Map<String, Object>` 构建请求体，该 DTO 为冗余代码。 |
| 6 | **无外部消费者** | LOW | social-service 不对外暴露 FeignClient，仅对前端提供 REST API。 |

## 5. 兼容性评估

| 维度 | 评估 | 说明 |
|------|------|------|
| 向后兼容 | ✅ 兼容 | 全新服务，无旧版本兼容问题 |
| 上游依赖兼容 | ⚠️ 依赖 Task 8 | user-service 的 `/api/users/{id}/stats` 需同时或先于 social-service 部署 |
| 端点契约 | ✅ 匹配 | UserFeignClient 声明的接口与 UserController.updateStats() 的 `{field, delta}` 格式一致 |
| API 版本化 | 无需 | 全新端点 |
| 数据迁移 | 无需 | 使用内存 ConcurrentHashMap |
| 部署顺序 | **先部署 user-service (Task 8)** | Feign 异常被吞掉不阻断主流程，但统计准确需要 user-service 先上线 |

### 部署时序

```
正确顺序: user-service (Task 8) → social-service (Task 6-7)
错误影响: 顺序反过来 → 每次 follow/unfollow 时 Feign 调用 404，统计不同步但不报错
```

### 建议改进

1. Feign 调用失败时增加 `log.warn("同步用户统计失败: userId={}, field={}, delta={}", ...)`。
2. `follow()` 中增加自引用校验 `if (followerId.equals(followingId)) throw ...`。
3. 考虑将 UserStatsUpdateRequest DTO 用于实际调用或删除冗余文件。
4. 可添加定时任务校准 `getFollowStats()` 和 user-service 的统计数据。
