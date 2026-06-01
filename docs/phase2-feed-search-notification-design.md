# Phase 2: Feed + 搜索 + 通知 — 详细设计方案

> **前置条件：** Phase 1 社区核心（post / interaction / social / user）已完成
> **目标：** 构建内容分发层，让用户能发现内容、搜索内容、接收互动通知

---

## 一、架构全景图（Phase 2 增量）

```
                    ┌──────────────────────────────────┐
                    │        Phase 2 新增服务            │
                    │                                  │
                    │  feed-service (8089)              │
                    │  ├── 首页推荐流(热度排序)          │
                    │  ├── 分类Feed                      │
                    │  └── Feign→post+interaction       │
                    │                                  │
                    │  search-service (8090)            │
                    │  ├── 帖子全文搜索                   │
                    │  ├── 用户搜索                      │
                    │  └── 内存倒排索引                  │
                    │                                  │
                    │  notification-service (8091)      │
                    │  ├── 点赞/评论/关注通知             │
                    │  ├── 通知列表+未读数                │
                    │  └── 事件驱动(同步)                 │
                    └──────────────────────────────────┘
```

### 服务端口

| 服务 | 端口 | 说明 |
|------|------|------|
| feed-service | **8089** | 新增 |
| search-service | **8090** | 新增 |
| notification-service | **8091** | 新增 |

### 跨服务 Feign 调用

```
feed-service       ──Feign──► post-service        (获取帖子数据)
feed-service       ──Feign──► interaction-service (获取互动计数)
search-service     ──Feign──► post-service        (搜索帖子+获取详情)
search-service     ──Feign──► user-service        (搜索用户)
notification-svc   ──Feign──► post-service        (获取帖子标题)
notification-svc   ──Feign──► user-service        (获取用户名)

interaction-service ──Feign──► notification-svc   (触发通知)
social-service      ──Feign──► notification-svc   (触发通知)
```

---

## 二、feed-service（推荐流服务）详细设计

### 2.1 目录结构

```
feed-service/
├── src/main/java/com/example/feed/
│   ├── FeedServiceApplication.java
│   ├── controller/
│   │   └── FeedController.java
│   ├── service/
│   │   └── FeedService.java
│   ├── feign/
│   │   ├── PostFeignClient.java
│   │   └── InteractionFeignClient.java
│   └── dto/
│       ├── FeedItem.java
│       └── FeedResponse.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 2.2 实体：FeedItem（聚合 DTO）

| 字段 | 类型 | 来源 | 说明 |
|------|------|------|------|
| postId | Long | post-service | 帖子ID |
| userId | Long | post-service | 作者ID |
| title | String | post-service | 标题 |
| content | String | post-service | 正文(截取前100字) |
| images | String | post-service | 图片 |
| tags | String | post-service | 标签 |
| category | String | post-service | 分类 |
| likeCount | Integer | post-service | 点赞数 |
| commentCount | Integer | post-service | 评论数 |
| collectCount | Integer | post-service | 收藏数 |
| viewCount | Integer | post-service | 浏览数 |
| createTime | String | post-service | 创建时间 |
| hotScore | Double | **本地计算** | 热度分 |

### 2.3 热度算法

```
hotScore = likeCount * 3 + commentCount * 5 + collectCount * 8 + viewCount * 0.5

时间衰减: / (1 + hoursSinceCreate * 0.02)
```

### 2.4 Feign 客户端

#### PostFeignClient
```java
@FeignClient(name = "post-service", url = "http://localhost:8086")
public interface PostFeignClient {
    @GetMapping("/api/posts")
    Map<String, Object> listPosts(
        @RequestParam(required = false) Long userId,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "10") int size);
}
```

#### InteractionFeignClient
```java
@FeignClient(name = "interaction-service", url = "http://localhost:8087")
public interface InteractionFeignClient {
    @GetMapping("/api/likes/check")
    Map<String, Object> checkLiked(
        @RequestParam Long userId,
        @RequestParam String targetType,
        @RequestParam Long targetId);

    @GetMapping("/api/favorites/check")
    Map<String, Object> checkFavorited(
        @RequestParam Long userId,
        @RequestParam Long postId);
}
```

### 2.5 API 接口

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/feed | GET | page, size, category(可选) | FeedResponse | 首页推荐流(按热度降序) |
| /api/feed/user/{userId} | GET | userId(path), page, size | FeedResponse | 个性化Feed(带点赞/收藏状态) |
| /api/feed/category/{category} | GET | category(path), page, size | FeedResponse | 分类Feed |

### 2.6 FeedResponse 格式

```json
{
    "records": [
        {
            "postId": 3,
            "userId": 1,
            "title": "三亚旅行攻略",
            "content": "刚从三亚回来...",
            "images": null,
            "tags": "旅行,三亚",
            "category": "travel",
            "likeCount": 256,
            "commentCount": 45,
            "collectCount": 89,
            "viewCount": 1234,
            "createTime": "2026-05-29T10:00:00",
            "hotScore": 1817.0,
            "liked": false,
            "favorited": false
        }
    ],
    "total": 5,
    "page": 1,
    "size": 10
}
```

---

## 三、search-service（搜索服务）详细设计

### 3.1 目录结构

```
search-service/
├── src/main/java/com/example/search/
│   ├── SearchServiceApplication.java
│   ├── controller/
│   │   └── SearchController.java
│   ├── service/
│   │   └── SearchService.java
│   ├── feign/
│   │   ├── PostFeignClient.java
│   │   └── UserFeignClient.java
│   └── dto/
│       ├── SearchRequest.java
│       └── SearchResult.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 3.2 搜索实现：内存倒排索引

不做 ES（Phase 2 保持简单），用内存倒排索引：

```java
// 倒排索引结构
Map<String, Set<Long>> keywordIndex;  // 关键词 → 帖子ID集合
```

- 启动时：通过 Feign 拉取所有帖子，构建倒排索引
- 支持中文关键词拆分（简单版：按逗号/空格拆词 + 子串匹配）
- 搜索结果按热度 score 排序

### 3.3 Feign 客户端

#### PostFeignClient（同 feed-service 模式）
```java
@FeignClient(name = "post-service", url = "http://localhost:8086")
// listPosts 方法同上
```

#### UserFeignClient
```java
@FeignClient(name = "user-service", url = "http://localhost:8085")
public interface UserFeignClient {
    @GetMapping("/api/users/{id}/profile")
    Map<String, Object> getProfile(@PathVariable Long id);
}
```

### 3.4 API 接口

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/search/posts | GET | keyword, page, size, category(可选) | SearchResult | 帖子搜索 |
| /api/search/users | GET | keyword, page, size | SearchResult | 用户搜索(按nickname/username) |
| /api/search/suggest | GET | keyword | List<String> | 搜索建议(热词) |

### 3.5 SearchResult 格式

```json
{
    "keyword": "穿搭",
    "posts": [
        {
            "postId": 1,
            "title": "今日份穿搭分享",
            "userId": 1,
            "category": "fashion",
            "likeCount": 128,
            "createTime": "...",
            "highlight": "今日份<em>穿搭</em>分享"
        }
    ],
    "totalPosts": 1,
    "users": [],
    "totalUsers": 0,
    "page": 1,
    "size": 10
}
```

---

## 四、notification-service（通知服务）详细设计

### 4.1 目录结构

```
notification-service/
├── src/main/java/com/example/notification/
│   ├── NotificationServiceApplication.java
│   ├── controller/
│   │   └── NotificationController.java
│   ├── service/
│   │   └── NotificationService.java
│   ├── entity/
│   │   └── Notification.java
│   ├── feign/
│   │   ├── PostFeignClient.java
│   │   └── UserFeignClient.java
│   └── dto/
│       ├── NotificationTrigger.java
│       └── NotificationListResponse.java
├── src/main/resources/
│   └── application.yml
└── pom.xml
```

### 4.2 实体：Notification

| 字段 | 类型 | 含义 | 约束 |
|------|------|------|------|
| id | Long | 主键 | 自增 |
| userId | Long | 接收者（被通知人） | 非空 |
| fromUserId | Long | 触发者 | 非空 |
| type | String | 类型 | LIKE / COMMENT / FOLLOW / REPLY |
| targetId | Long | 关联目标ID | 帖子ID或评论ID |
| targetTitle | String | 关联目标摘要 | "点赞了你的帖子「xx」" |
| isRead | Boolean | 已读 | 默认 false |
| createTime | LocalDateTime | 创建时间 | 非空 |

### 4.3 触发机制

**修改 interaction-service 和 social-service**，在点赞/评论/关注成功后，调用 notification-service 创建通知：

| 触发操作 | 调用方 | 通知类型 | 通知接收者 |
|---------|--------|---------|----------|
| 点赞 | interaction-service | LIKE | 帖子作者 |
| 发表评论 | interaction-service | COMMENT | 帖子作者 |
| 回复评论 | interaction-service | REPLY | 被回复用户 |
| 关注 | social-service | FOLLOW | 被关注者 |

### 4.4 Feign 客户端（notification-service 调用其他服务）

```java
@FeignClient(name = "post-service", url = "http://localhost:8086")
public interface PostFeignClient {
    @GetMapping("/api/posts/{id}")
    Map<String, Object> getPostById(@PathVariable Long id);
}

@FeignClient(name = "user-service", url = "http://localhost:8085")
public interface UserFeignClient {
    @GetMapping("/api/users/{id}/profile")
    Map<String, Object> getProfile(@PathVariable Long id);
}
```

### 4.5 API 接口

| API | 方法 | 参数 | 返回 | 说明 |
|-----|------|------|------|------|
| /api/notifications | POST | JSON: {userId, fromUserId, type, targetId} | Notification | 触发通知(内部Feign) |
| /api/notifications/user/{userId} | GET | userId, page, size | NotificationListResponse | 用户通知列表 |
| /api/notifications/unread/{userId} | GET | userId | Map | 未读数 |
| /api/notifications/{id}/read | PUT | id | Map | 标记已读 |
| /api/notifications/user/{userId}/read-all | PUT | userId | Map | 全部已读 |

### 4.6 改造现有服务（轻量）

**interaction-service** — LikeService.like() 成功时追加：
```java
try {
    notificationFeignClient.trigger(new NotificationTrigger(
        targetPostAuthorId, userId, "LIKE", targetId));
} catch (Exception e) { logger.warn(...); }
```

**interaction-service** — CommentService.createComment() 成功后追加通知触发（判断是回复还是新评论）

**social-service** — FollowService.follow() 成功后追加：
```java
try {
    notificationFeignClient.trigger(new NotificationTrigger(
        followingId, followerId, "FOLLOW", null));
} catch (Exception e) { logger.warn(...); }
```

> 注意：以上改造涉及新增 NotificationFeignClient 到 interaction-service 和 social-service 的 pom.xml。

### 4.7 Mock 数据

| id | userId | fromUserId | type | targetId | isRead |
|----|--------|-----------|------|----------|--------|
| 1 | 1 | 2 | LIKE | 1 | false |
| 2 | 1 | 3 | COMMENT | 1 | false |
| 3 | 2 | 1 | FOLLOW | null | true |

---

## 五、改造现有服务清单

| 服务 | 改造内容 | 新增文件 |
|------|---------|---------|
| interaction-service | NotificationFeignClient + pom.xml 加依赖 | 1 文件 |
| interaction-service | LikeService/CommentService 加通知触发 | 改 2 行 |
| social-service | NotificationFeignClient + pom.xml 加依赖 | 1 文件 |
| social-service | FollowService 加通知触发 | 改 2 行 |

---

## 六、开发任务分解（bite-sized）

### Task 10: 创建 feed-service 骨架
- pom.xml + application.yml + Application
- PostFeignClient + InteractionFeignClient
- FeedItem.java, FeedResponse.java

### Task 11: feed-service 核心业务
- FeedService（热度计算 + Feign 数据聚合）
- FeedController（3 端点）

### Task 12: 创建 search-service 骨架
- pom.xml + application.yml + Application
- PostFeignClient + UserFeignClient
- SearchRequest.java, SearchResult.java

### Task 13: search-service 核心业务
- SearchService（倒排索引 + 搜索匹配算法）
- SearchController（3 端点）

### Task 14: 创建 notification-service 骨架
- pom.xml + application.yml + Application
- Notification.java 实体
- PostFeignClient + UserFeignClient

### Task 15: notification-service 核心业务
- NotificationService
- NotificationController（5 端点）
- Mock 数据

### Task 16: 改造 interaction-service（通知触发）
- 新增 NotificationFeignClient
- LikeService/CommentService 追加通知调用

### Task 17: 改造 social-service（通知触发）
- 新增 NotificationFeignClient
- FollowService 追加通知调用

### Task 18a: 统一格式 + 异常处理
- ApiResponse + PageResult + GlobalException（3 新服务）

### Task 18b: 全量编译 + curl 验证
- mvn compile 全部 7 服务

---

## 七、技术规范（与 Phase 1 一致）

| 组件 | 版本/说明 |
|------|---------|
| Java | 1.8 |
| Spring Boot | 2.7.18 |
| Spring Cloud OpenFeign | 2021.0.8 |
| 存储 | ConcurrentHashMap Mock |
| 构建 | Maven 3.8+ |
| Lombok | ✅ |
