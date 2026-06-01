# Phase 1: 社区核心 — 详细设计方案

> **目标：** 在现有微服务架构上新增3个社区服务 + 改造user-service，构建类似小红书的社区内容+社交互动+电商雏形后端。

---

## 一、架构全景图

```
                    ┌──────────────────┐
                    │   API Client     │
                    └────────┬─────────┘
                             │
    ┌───────────────┬────────┼────────┬───────────────┐
    │               │        │        │               │
┌───▼────┐   ┌─────▼──┐ ┌──▼───┐ ┌──▼────┐   ┌─────▼──────┐
│ post   │   │interact│ │social│ │ user  │   │   商城五服务  │
│-service│   │-service│ │-svc  │ │-svc   │   │  (已有,不改)  │
│ 8086   │   │ 8087   │ │ 8088 │ │ 8085  │   │ 8081-8084   │
└───┬────┘   └───┬────┘ └──┬───┘ └──┬────┘   └─────────────┘
    │            │         │        │
    │  Feign     │ Feign   │ Feign  │
    └────────────┼─────────┼────────┘
                 │         │
             计数同步    统计同步
```

### 服务间调用关系

| 调用方 | 被调用方 | 用途 |
|--------|---------|------|
| interaction-service | post-service | 点赞/评论/收藏后更新帖子计数 |
| social-service | user-service | 关注/取关后更新用户粉丝/关注计数 |

---

## 二、端口分配

| 服务 | 端口 | 说明 |
|------|------|------|
| order-service | 8081 | 已有 |
| package-service | 8082 | 已有 |
| mall-service | 8083 | 已有 |
| payment-service | 8084 | 已有 |
| user-service | 8085 | 已有，本次改造 |
| **post-service** | **8086** | **新增** |
| **interaction-service** | **8087** | **新增** |
| **social-service** | **8088** | **新增** |

---

## 三、post-service（内容服务）详细设计

### 3.1 目录结构

```
post-service/
├── src/main/java/com/example/post/
│   ├── PostServiceApplication.java
│   ├── controller/
│   │   └── PostController.java
│   ├── service/
│   │   └── PostService.java
│   ├── entity/
│   │   └── Post.java
│   └── dto/
│       ├── PostCreateRequest.java
│       └── PostListResponse.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 3.2 实体：Post

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 帖子ID | 主键，自增 |
| userId | Long | 作者ID | 非空 |
| title | String | 标题 | 非空，最大100字符 |
| content | String | 正文内容 | 非空，最大5000字符 |
| images | String | 图片URL列表 | JSON数组字符串，可为空 |
| tags | String | 标签 | 逗号分隔，可为空 |
| category | String | 分类 | 非空（fashion/beauty/food/travel/digital/lifestyle/other） |
| status | Integer | 状态 | 0=草稿 1=已发布 2=已删除，默认1 |
| likeCount | Integer | 点赞数 | 默认0 |
| commentCount | Integer | 评论数 | 默认0 |
| collectCount | Integer | 收藏数 | 默认0 |
| viewCount | Integer | 浏览数 | 默认0 |
| createTime | LocalDateTime | 创建时间 | 非空 |
| updateTime | LocalDateTime | 更新时间 | 非空 |

### 3.3 API 接口

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/posts | POST | JSON body: PostCreateRequest | Post | 发布笔记 |
| /api/posts/{id} | GET | id (path) | Post | 笔记详情（浏览数+1） |
| /api/posts | GET | userId, category, keyword, page, size (query) | PageResult<Post> | 笔记列表（支持筛选+分页） |
| /api/posts/{id} | PUT | id (path) + JSON body | Post | 编辑笔记 |
| /api/posts/{id} | DELETE | id (path) | Map | 删除笔记（软删除） |
| /api/posts/{id}/stats | PUT | id (path) + JSON body: {field, delta} | Post | 更新计数（内部Feign调用） |

### 3.4 Mock 数据

| id | title | userId | category | tags | likeCount |
|----|-------|--------|----------|------|-----------|
| 1 | 今日份穿搭分享 | 1 | fashion | 穿搭,OOTD | 128 |
| 2 | 这个粉底液绝了 | 2 | beauty | 美妆,粉底 | 89 |
| 3 | 三亚旅行攻略 | 1 | travel | 旅行,三亚 | 256 |
| 4 | MacBook Pro 深度体验 | 3 | digital | 数码,Apple | 67 |
| 5 | 周末brunch推荐 | 2 | food | 美食,brunch | 45 |

---

## 四、interaction-service（互动服务）详细设计

### 4.1 目录结构

```
interaction-service/
├── src/main/java/com/example/interaction/
│   ├── InteractionServiceApplication.java
│   ├── controller/
│   │   ├── LikeController.java
│   │   ├── CommentController.java
│   │   └── FavoriteController.java
│   ├── service/
│   │   ├── LikeService.java
│   │   ├── CommentService.java
│   │   └── FavoriteService.java
│   ├── entity/
│   │   ├── Like.java
│   │   ├── Comment.java
│   │   └── Favorite.java
│   ├── feign/
│   │   └── PostFeignClient.java
│   └── dto/
│       ├── LikeRequest.java
│       ├── CommentRequest.java
│       └── CommentListResponse.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 4.2 实体

#### Like（点赞）

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 主键 | 自增 |
| userId | Long | 用户ID | 非空 |
| targetType | String | 目标类型 | POST / COMMENT |
| targetId | Long | 目标ID | 非空 |
| createTime | LocalDateTime | 创建时间 | 非空 |

**唯一约束：** (userId, targetType, targetId) 联合唯一，防重点赞。

#### Comment（评论）

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 主键 | 自增 |
| postId | Long | 帖子ID | 非空 |
| userId | Long | 用户ID | 非空 |
| parentId | Long | 父评论ID | 可为空（一级评论为null，回复二级评论时有值） |
| replyToUserId | Long | 回复目标用户ID | 可为空 |
| content | String | 评论内容 | 非空，最大500字符 |
| likeCount | Integer | 点赞数 | 默认0 |
| status | Integer | 状态 | 0=正常 1=已删除，默认0 |
| createTime | LocalDateTime | 创建时间 | 非空 |

#### Favorite（收藏）

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 主键 | 自增 |
| userId | Long | 用户ID | 非空 |
| postId | Long | 帖子ID | 非空 |
| createTime | LocalDateTime | 创建时间 | 非空 |

**唯一约束：** (userId, postId) 联合唯一，防重收藏。

### 4.3 API 接口

#### 点赞

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/likes | POST | JSON: {userId, targetType, targetId} | Like | 点赞（幂等：已存在返回已有记录） |
| /api/likes | DELETE | userId, targetType, targetId (query) | Map | 取消点赞 |
| /api/likes/count | GET | targetType, targetId (query) | Map | 获取点赞数 |
| /api/likes/check | GET | userId, targetType, targetId (query) | Map | 检查是否点赞 |
| /api/likes/user/{userId} | GET | userId (path), page, size (query) | PageResult | 用户点赞列表 |

#### 评论

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/comments | POST | JSON: {postId, userId, parentId?, replyToUserId?, content} | Comment | 发表评论/回复 |
| /api/comments/post/{postId} | GET | postId (path), page, size (query) | PageResult<Comment> | 帖子评论列表（一级评论+嵌套回复） |
| /api/comments/{id} | DELETE | id (path) | Map | 删除评论（软删除） |
| /api/comments/{id}/like-count | PUT | id (path), JSON: {delta} | Map | 更新评论点赞数（内部Feign） |

#### 收藏

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/favorites | POST | JSON: {userId, postId} | Favorite | 收藏（幂等） |
| /api/favorites | DELETE | userId, postId (query) | Map | 取消收藏 |
| /api/favorites/user/{userId} | GET | userId (path), page, size (query) | PageResult | 用户收藏列表 |
| /api/favorites/check | GET | userId, postId (query) | Map | 检查是否收藏 |

### 4.4 Feign Client：PostFeignClient

| 方法 | 参数 | 返回 | 用途 |
|------|------|------|------|
| updatePostStats | id: Long, field: String, delta: Integer | Map | 同步更新帖子点赞/评论/收藏计数 |

### 4.5 Mock 数据

**Like:**
| id | userId | targetType | targetId |
|----|--------|-----------|----------|
| 1 | 1 | POST | 2 |
| 2 | 2 | POST | 1 |
| 3 | 3 | POST | 1 |

**Comment:**
| id | postId | userId | parentId | content |
|----|--------|--------|----------|---------|
| 1 | 1 | 2 | null | 好美！求链接 |
| 2 | 1 | 1 | 1 | 某宝搜"轻熟风"就有 |
| 3 | 2 | 3 | null | 干皮能用吗 |

**Favorite:**
| id | userId | postId |
|----|--------|--------|
| 1 | 1 | 2 |
| 2 | 2 | 3 |

---

## 五、social-service（关系服务）详细设计

### 5.1 目录结构

```
social-service/
├── src/main/java/com/example/social/
│   ├── SocialServiceApplication.java
│   ├── controller/
│   │   └── FollowController.java
│   ├── service/
│   │   └── FollowService.java
│   ├── entity/
│   │   └── Follow.java
│   ├── feign/
│   │   └── UserFeignClient.java
│   └── dto/
│       ├── FollowRequest.java
│       └── UserStatsUpdateRequest.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 5.2 实体：Follow

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 主键 | 自增 |
| followerId | Long | 关注者ID | 非空 |
| followingId | Long | 被关注者ID | 非空 |
| createTime | LocalDateTime | 创建时间 | 非空 |

**唯一约束：** (followerId, followingId) 联合唯一，防重关注。

### 5.3 API 接口

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/follows | POST | JSON: {followerId, followingId} | Follow | 关注（幂等） |
| /api/follows | DELETE | followerId, followingId (query) | Map | 取关 |
| /api/follows/followers/{userId} | GET | userId (path), page, size (query) | PageResult | 粉丝列表 |
| /api/follows/following/{userId} | GET | userId (path), page, size (query) | PageResult | 关注列表 |
| /api/follows/check | GET | followerId, followingId (query) | Map | 检查关注状态 |
| /api/follows/stats/{userId} | GET | userId (path) | Map | 关注数+粉丝数 |

### 5.4 Feign Client：UserFeignClient

| 方法 | 参数 | 返回 | 用途 |
|------|------|------|------|
| updateUserStats | userId: Long, field: String, delta: Integer | Map | 同步更新用户followerCount/followingCount |

### 5.5 Mock 数据

| id | followerId | followingId |
|----|-----------|-------------|
| 1 | 1 | 2 |
| 2 | 1 | 3 |
| 3 | 2 | 1 |

---

## 六、user-service 改造方案

### 6.1 User 实体新增字段

> **注意：** `avatar` 字段已存在于 `User.java:26`，无需新增。

| 新增字段 | 类型 | 默认值 | 说明 |
|---------|------|--------|------|
| bio | String | "" | 个人简介 |
| postCount | Integer | 0 | 发帖数 |
| followerCount | Integer | 0 | 粉丝数 |
| followingCount | Integer | 0 | 关注数 |

### 6.2 新增 API

> **注意：** 现有 `PUT /api/users/{id}` 已被占用（全量更新），新增资料编辑接口使用独立端点。

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/users/{id}/profile | GET | id (path) | UserProfileResponse | 用户主页（基础信息+统计） |
| /api/users/{id}/profile | PUT | id (path) + JSON: {bio, avatar} | User | 编辑个人资料（仅 bio + avatar） |
| /api/users/{id}/stats | PUT | id (path) + JSON: {field, delta} | Map | 更新统计计数（内部Feign调用） |

### 6.3 新增 DTO

- `UserProfileResponse`：聚合 id, username, bio, avatar, postCount, followerCount, followingCount, createTime
- `UserStatsUpdateRequest`：{field: "postCount"|"followerCount"|"followingCount", delta: +1|-1}

---

## 七、技术规范统一

### 7.1 通用响应格式

所有服务统一返回：

```json
{
    "code": 200,
    "message": "success",
    "data": { ... }
}
```

### 7.2 分页响应

```json
{
    "code": 200,
    "message": "success",
    "data": {
        "records": [...],
        "total": 100,
        "page": 1,
        "size": 10
    }
}
```

### 7.3 技术栈

| 组件 | 版本/说明 |
|------|---------|
| Java | 1.8（与现有保持一致） |
| Spring Boot | 2.7.18（与现有保持一致） |
| Spring Cloud OpenFeign | 2021.0.8 |
| Lombok | ✅ |
| 存储 | ConcurrentHashMap（Mock，与现有保持一致） |
| 构建 | Maven 3.8+ |

### 7.4 通用 DTO 类

各服务统一创建以下共享结构：

```java
// 分页结果
public class PageResult<T> {
    private List<T> records;
    private long total;
    private int page;
    private int size;
}

// 统一响应
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;
}
```

### 7.5 全局异常处理

每个服务添加 `@RestControllerAdvice`，统一处理：
- 参数校验异常
- 资源不存在（404）
- 业务逻辑异常（400）
- 系统内部错误（500）

---

## 八、开发任务分解（bite-sized）

### Task 1: 创建父POM的 module 声明
- 修改 `pom.xml`，添加 post-service、interaction-service、social-service 三个 module

### Task 2: 创建 post-service 骨架
- pom.xml + application.yml + PostServiceApplication.java + Post.java 实体

### Task 3: post-service 核心业务
- PostService.java（CRUD + 分页 + 分类筛选 + 关键字搜索 + 计数更新）
- PostController.java（全部6个接口）
- DTO: PostCreateRequest, PostListResponse
- Mock数据初始化

### Task 4: 创建 interaction-service 骨架
- pom.xml + application.yml + InteractionServiceApplication.java
- Like.java, Comment.java, Favorite.java 实体
- PostFeignClient.java

### Task 5: interaction-service 核心业务
- LikeService + LikeController（点赞/取消/计数/检查/列表）
- CommentService + CommentController（发表/列表/删除/计数更新）
- FavoriteService + FavoriteController（收藏/取消/列表/检查）
- DTO: LikeRequest, CommentRequest, CommentListResponse
- Mock数据初始化

### Task 6: 创建 social-service 骨架
- pom.xml + application.yml + SocialServiceApplication.java
- Follow.java 实体
- UserFeignClient.java

### Task 7: social-service 核心业务
- FollowService + FollowController（关注/取关/粉丝列表/关注列表/检查/统计）
- DTO: FollowRequest, UserStatsUpdateRequest
- Mock数据初始化

### Task 8: 改造 user-service
- User实体新增 bio, avatar, postCount, followerCount, followingCount
- 新增 GET /api/users/{id}/profile
- 新增 PUT /api/users/{id}（编辑资料）
- 新增 PUT /api/users/{id}/stats（Feign内部调用）
- DTO: UserProfileResponse, UserStatsUpdateRequest

### Task 9: 统一改造 + 集成验证
- 各服务添加全局异常处理 @RestControllerAdvice
- 统一响应格式 ApiResponse<T>
- 统一分页 PageResult<T>
- 全量编译验证：`mvn clean compile -pl user-service,post-service,interaction-service,social-service`
- 验证Feign调用链路

---

## 九、启动顺序

1. user-service (8085)
2. post-service (8086)
3. interaction-service (8087)
4. social-service (8088)

---

## 十、后续 Phase 2 预留

完成后可继续扩展：
- feed-service：首页推荐流（按热度加权排序）
- search-service：全文搜索
- notification-service：点赞/评论/关注通知
- file-service：图片/视频上传
