# interaction-service 影响分析报告

## 1. 变更文件清单

| 文件 | 类型 | 说明 |
|------|------|------|
| `entity/Comment.java` | Entity | 评论实体 (id, postId, userId, parentId, replyToUserId, content, likeCount, status, createTime) |
| `entity/Favorite.java` | Entity | 收藏实体 (id, userId, postId, createTime) |
| `entity/Like.java` | Entity | 点赞实体 (id, userId, targetType, targetId, createTime) |
| `service/CommentService.java` | Service | 评论CRUD + 分页查询 + likeCount更新 |
| `service/FavoriteService.java` | Service | 收藏/取消收藏 + 查询 + Feign更新统计 |
| `service/LikeService.java` | Service | 点赞/取消点赞 + 查询 + Feign更新统计 |
| `controller/CommentController.java` | Controller | `/api/comments` (POST, GET, DELETE, PUT) |
| `controller/FavoriteController.java` | Controller | `/api/favorites` (POST, DELETE, GET, GET/check) |
| `controller/LikeController.java` | Controller | `/api/likes` (POST, DELETE, GET/count, GET/check, GET/user) |
| `dto/CommentListResponse.java` | DTO | 通用分页响应 (records, total, page, size) |
| `dto/CommentRequest.java` | DTO | 评论创建请求 |
| `dto/LikeRequest.java` | DTO | 点赞请求 |
| `feign/PostFeignClient.java` | FeignClient | 调用 post-service |

## 2. 模块依赖关系图

```
┌─────────────────────────────────────────────────────────────┐
│                    interaction-service                       │
│                                                             │
│  CommentController ──► CommentService ──► PostFeignClient   │
│  FavoriteController ─► FavoriteService ──► PostFeignClient  │
│  LikeController ──► LikeService ──► PostFeignClient         │
│                                                             │
│  所有 Controller 返回使用 Comment 实体 (Favorite/Like 也复用)│
└──────────────────────────┬──────────────────────────────────┘
                           │ HTTP PUT
                           ▼
              ┌────────────────────────┐
              │      post-service      │
              │  /api/posts/{id}/stats │
              │  (已存在, updateStats) │
              └────────────────────────┘
```

## 3. 跨服务调用链

| 调用方 | 被调方 | 端点 | 影响 |
|--------|--------|------|------|
| CommentService | post-service | `PUT /api/posts/{id}/stats` (commentCount +1/-1) | 每次创建评论时同步更新帖子统计 |
| FavoriteService | post-service | `PUT /api/posts/{id}/stats` (collectCount +1/-1) | 每次收藏/取消时同步更新帖子统计 |
| LikeService | post-service | `PUT /api/posts/{id}/stats` (likeCount +1/-1) | 每次点赞/取消时同步更新帖子统计 |

### 调用链详情

```
POST /api/comments → CommentService.createComment()
  → PostFeignClient.updatePostStats(postId, {field:"commentCount", delta:+1})
  
POST /api/favorites → FavoriteService.addFavorite()
  → PostFeignClient.updatePostStats(postId, {field:"collectCount", delta:+1})
  
DELETE /api/favorites → FavoriteService.removeFavorite()
  → PostFeignClient.updatePostStats(postId, {field:"collectCount", delta:-1})
  
POST /api/likes → LikeService.like()
  → PostFeignClient.updatePostStats(targetId, {field:"likeCount", delta:+1})
  
DELETE /api/likes → LikeService.unlike()
  → PostFeignClient.updatePostStats(targetId, {field:"likeCount", delta:-1})
```

## 4. 风险点

### 风险等级: **LOW** (影响深度1-2层，仅服务内部)

| # | 风险项 | 严重度 | 说明 |
|---|--------|--------|------|
| 1 | **PostFeignClient 异常被静默吞掉** | MEDIUM | 三个 Service 中 Feign 调用失败时仅 `catch(Exception e) {}` 忽略，不记录日志。统计数据会不同步，但不会阻断主流程。 |
| 2 | **Favorite/Like 接口混用 Comment 实体** | LOW | `FavoriteController.getUserFavorites` 和 `LikeController.getUserLikes` 返回 `CommentListResponse`（含 `Comment` 列表），字段语义不匹配（Favorite 没有 content，Like 的 targetType 被填入 content 字段）。前端解析时需注意。 |
| 3 | **Like 的 POST 与 DELETE 接口不对称** | LOW | `like()` 接收 `LikeRequest` (JSON body)，`unlike()` 接收 Query Parameters。API 风格不一致。 |
| 4 | **post-service 的 updateStats 支持字段变更** | LOW | post-service 当前仅支持 `likeCount/commentCount/collectCount` 三种字段。如果新增统计类型需同步两边。 |
| 5 | **无外部消费者** | LOW | interaction-service 不对外暴露 FeignClient，控制器的直接消费者均为前端/API网关。 |

## 5. 兼容性评估

| 维度 | 评估 | 说明 |
|------|------|------|
| 向后兼容 | ✅ 兼容 | 全新服务，无旧版本兼容问题 |
| 上游依赖兼容 | ✅ 兼容 | post-service 的 `/api/posts/{id}/stats` 已验证存在且支持所需字段 |
| API 版本化 | 无需 | 全新端点 |
| 数据迁移 | 无需 | 使用内存 ConcurrentHashMap |
| 部署顺序 | **先部署 post-service** | interaction-service 启动时不做 Feign 连接校验，但运行时依赖 post-service 可用 |

### 建议改进

1. Feign 调用失败时增加 `log.warn()` 记录，方便排查统计不一致问题。
2. Favorite 和 Like 的列表接口建议返回各自实体，而非复用 Comment 实体。
3. Like 的 unlike 接口改为 DELETE + JSON body 与 like 保持一致。
