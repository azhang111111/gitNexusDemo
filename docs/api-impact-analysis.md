# Phase 1 — API 端点精确影响范围报告

> 生成时间: 2026-05-29 ｜ 总计: 28 个新增端点 ｜ 跨服务 Feign 调用链路: 10 条
> 分析范围: post-service (6), interaction-service (13), social-service (6), user-service 新增 (3)

---

## 1. API 端点影响矩阵

### 1.1 post-service — PostController (6 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 1 | post-service | POST /api/posts | POST | createPost | postMap.put (新Post入库) | - | - | 副作用 — 只写本地 |
| 2 | post-service | GET /api/posts/{id} | GET | getPostById | ⚠️ viewCount++ (每次查询自增) | - | - | 副作用 — 读时自增 |
| 3 | post-service | GET /api/posts | GET | listPosts | 无 | - | - | 只读 |
| 4 | post-service | PUT /api/posts/{id} | PUT | updatePost | postMap 内字段原地更新 (title/content/images/tags/category + updateTime) | - | - | 副作用 — 只写本地 |
| 5 | post-service | DELETE /api/posts/{id} | DELETE | deletePost | status=2 (软删除) | - | - | 副作用 — 只写本地 |
| 6 | post-service | PUT /api/posts/{id}/stats | PUT | updateStats | likeCount/commentCount/collectCount ±delta (Math.max(0,...) 防负值) | - | - | 副作用 — 被 Feign 调用 |

### 1.2 interaction-service — LikeController (5 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 7 | interaction-service | POST /api/likes | POST | like | likeMap.putIfAbsent (幂等key: userId:targetType:targetId) | post-service | PUT /api/posts/{targetId}/stats {field:"likeCount", delta:1} | 副作用 — 跨服务 |
| 8 | interaction-service | DELETE /api/likes | DELETE | unlike | likeMap.remove | post-service | PUT /api/posts/{targetId}/stats {field:"likeCount", delta:-1} | 副作用 — 跨服务 |
| 9 | interaction-service | GET /api/likes/count | GET | getLikeCount | 无 | - | - | 只读 |
| 10 | interaction-service | GET /api/likes/check | GET | checkLiked | 无 | - | - | 只读 |
| 11 | interaction-service | GET /api/likes/user/{userId} | GET | getUserLikes | 无 | - | - | 只读 |

### 1.3 interaction-service — CommentController (4 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 12 | interaction-service | POST /api/comments | POST | createComment | commentMap.put | post-service | PUT /api/posts/{postId}/stats {field:"commentCount", delta:1} | 副作用 — 跨服务 |
| 13 | interaction-service | GET /api/comments/post/{postId} | GET | getCommentsByPostId | 无 | - | - | 只读 |
| 14 | interaction-service | DELETE /api/comments/{id} | DELETE | deleteComment | comment.status=1 (软删除) | post-service | PUT /api/posts/{postId}/stats {field:"commentCount", delta:-1} | 副作用 — 跨服务 |
| 15 | interaction-service | PUT /api/comments/{id}/like-count | PUT | updateCommentLikeCount | comment.likeCount ±delta | - | - | 副作用 — 只写本地 |

### 1.4 interaction-service — FavoriteController (4 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 16 | interaction-service | POST /api/favorites | POST | addFavorite | favMap.putIfAbsent (幂等key: userId:postId) | post-service | PUT /api/posts/{postId}/stats {field:"collectCount", delta:1} | 副作用 — 跨服务 |
| 17 | interaction-service | DELETE /api/favorites | DELETE | removeFavorite | favMap.remove | post-service | PUT /api/posts/{postId}/stats {field:"collectCount", delta:-1} | 副作用 — 跨服务 |
| 18 | interaction-service | GET /api/favorites/user/{userId} | GET | getUserFavorites | 无 | - | - | 只读 |
| 19 | interaction-service | GET /api/favorites/check | GET | checkFavorited | 无 | - | - | 只读 |

### 1.5 social-service — FollowController (6 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 20 | social-service | POST /api/follows | POST | follow | followMap.putIfAbsent + idMap.put | user-service | PUT /api/users/{followerId}/stats {field:"followingCount", delta:1}<br/>PUT /api/users/{followingId}/stats {field:"followerCount", delta:1} | 副作用 — 跨服务(双写) |
| 21 | social-service | DELETE /api/follows | DELETE | unfollow | followMap.remove + idMap.remove | user-service | PUT /api/users/{followerId}/stats {field:"followingCount", delta:-1}<br/>PUT /api/users/{followingId}/stats {field:"followerCount", delta:-1} | 副作用 — 跨服务(双写) |
| 22 | social-service | GET /api/follows/followers/{userId} | GET | getFollowers | 无 | - | - | 只读 |
| 23 | social-service | GET /api/follows/following/{userId} | GET | getFollowing | 无 | - | - | 只读 |
| 24 | social-service | GET /api/follows/check | GET | checkFollow | 无 | - | - | 只读 |
| 25 | social-service | GET /api/follows/stats/{userId} | GET | getFollowStats | 无 | - | - | 只读 |

### 1.6 user-service — UserController (仅 Phase 1 新增 3 端点)

| 序号 | 服务 | API 端点 | HTTP | 调用的 Service 方法 | 本地副作用 | Feign 目标 | 影响的远端 API | 影响类型 |
|------|------|---------|------|-------------------|-----------|-----------|--------------|---------|
| 26 | user-service | GET /api/users/{id}/profile | GET | getUserById (纯Map.get) | 无 | - | - | 只读 |
| 27 | user-service | PUT /api/users/{id}/profile | PUT | updateProfile | bio/avatar 原地更新 + updateTime | - | - | 副作用 — 只写本地 |
| 28 | user-service | PUT /api/users/{id}/stats | PUT | updateUserStats | postCount/followerCount/followingCount ±delta | - | - | 副作用 — 被 Feign 调用 |

---

## 2. Feign 调用链路表

### 2.1 写链路 (有副作用)

| # | 调用方 API | → | 被调用方 API | 请求参数 | 触发条件 | 失败影响 |
|---|-----------|-----|------------|---------|---------|---------|
| 1 | POST /api/likes | → | PUT /api/posts/{id}/stats | `{field:"likeCount", delta:1}` | putIfAbsent 成功(新点赞) | catch warn日志, 本地已写, 远端计数落后 |
| 2 | DELETE /api/likes | → | PUT /api/posts/{id}/stats | `{field:"likeCount", delta:-1}` | 每次取消点赞 | catch warn日志, 本地已删, 远端计数未减 |
| 3 | POST /api/comments | → | PUT /api/posts/{id}/stats | `{field:"commentCount", delta:1}` | 每次创建评论 | catch warn日志, 本地已写, 远端计数落后 |
| 4 | DELETE /api/comments/{id} | → | PUT /api/posts/{id}/stats | `{field:"commentCount", delta:-1}` | 软删除成功后 | catch warn日志, 本地已标记删除, 远端计数未减 |
| 5 | POST /api/favorites | → | PUT /api/posts/{id}/stats | `{field:"collectCount", delta:1}` | putIfAbsent 成功(新收藏) | catch warn日志, 本地已写, 远端计数落后 |
| 6 | DELETE /api/favorites | → | PUT /api/posts/{id}/stats | `{field:"collectCount", delta:-1}` | 每次取消收藏 | catch warn日志, 本地已删, 远端计数未减 |
| 7 | POST /api/follows | → | PUT /api/users/{followerId}/stats | `{field:"followingCount", delta:1}` | 关注成功后 | catch warn日志, 局部双写可能一半失败 |
| 8 | POST /api/follows | → | PUT /api/users/{followingId}/stats | `{field:"followerCount", delta:1}` | 同上(同一操作第2次Feign) | catch warn日志 |
| 9 | DELETE /api/follows | → | PUT /api/users/{followerId}/stats | `{field:"followingCount", delta:-1}` | 取消关注后 | catch warn日志, 局部双写可能一半失败 |
| 10 | DELETE /api/follows | → | PUT /api/users/{followingId}/stats | `{field:"followerCount", delta:-1}` | 同上(同一操作第2次Feign) | catch warn日志 |

### 2.2 读链路 (user-service Feign 聚合 — Phase 0 已有端点, Feign Client 为本阶段新增)

| # | 调用方 API | → | 被调用方 API | 请求参数 | 触发条件 | 失败影响 |
|---|-----------|-----|------------|---------|---------|---------|
| 11 | GET /api/users/{id}/orders | → | GET /api/orders/user/{userId} (order-service) | `userId` | 查询用户订单 | try-catch返回 null |
| 12 | GET /api/users/{id}/payments | → | GET /api/payments/user/{userId} (payment-service) | `userId` | 查询用户支付 | try-catch返回 null |
| 13 | GET /api/users/{id}/packages | → | GET /api/orders/user/{userId} → GET /api/packages/{id} | `userId`→`packageId` (级联 N+1) | 查询已购套餐 | try-catch返回空列表 |

---

## 3. 副作用端点清单

### 3.1 跨服务影响端点 (产生远端数据变更)

| 端点 | 服务 | 影响的远端服务 | 具体远端影响 | 风险 |
|------|------|-------------|------------|------|
| POST /api/likes | interaction-service | post-service | 帖子 likeCount +1 | 🟡 无事务,失败仅warn |
| DELETE /api/likes | interaction-service | post-service | 帖子 likeCount -1 | 🟡 无事务,失败仅warn |
| POST /api/comments | interaction-service | post-service | 帖子 commentCount +1 | 🟡 无事务,失败仅warn |
| DELETE /api/comments/{id} | interaction-service | post-service | 帖子 commentCount -1 | 🟡 无事务,失败仅warn |
| POST /api/favorites | interaction-service | post-service | 帖子 collectCount +1 | 🟡 无事务,失败仅warn |
| DELETE /api/favorites | interaction-service | post-service | 帖子 collectCount -1 | 🟡 无事务,失败仅warn |
| POST /api/follows | social-service | user-service | followerId.followingCount +1; followingId.followerCount +1 (双写) | 🔴 双写无原子性,可能部分失败 |
| DELETE /api/follows | social-service | user-service | followerId.followingCount -1; followingId.followerCount -1 (双写) | 🔴 双写无原子性,可能部分失败 |

### 3.2 纯本地副作用端点 (无跨服务影响)

| 端点 | 服务 | 本地副作用 | 备注 |
|------|------|----------|------|
| POST /api/posts | post-service | postMap.put | 新建帖子 |
| GET /api/posts/{id} | post-service | viewCount++ | ⚠️ GET请求含副作用,非幂等 |
| PUT /api/posts/{id} | post-service | 字段原地更新 | title/content/images/tags/category + updateTime |
| DELETE /api/posts/{id} | post-service | status=2 | 软删除 |
| PUT /api/posts/{id}/stats | post-service | ±likeCount/commentCount/collectCount | 被 Feign 调用的目标端点 |
| PUT /api/comments/{id}/like-count | interaction-service | ±comment.likeCount | 暂无外部Feign调用方 |
| PUT /api/users/{id}/profile | user-service | bio/avatar + updateTime | 更新用户资料 |
| PUT /api/users/{id}/stats | user-service | ±postCount/followerCount/followingCount | 被 social-service Feign 调用的目标端点 |

---

## 4. 外部可安全调用的只读端点清单

以下端点不修改本地数据，不触发 Feign 调用，可安全缓存和重复调用：

| 序号 | 服务 | 端点 | HTTP | 说明 |
|------|------|------|------|------|
| 1 | post-service | GET /api/posts | GET | 帖子列表,支持 userId/category/keyword 筛选分页 |
| 2 | interaction-service | GET /api/likes/count | GET | 查询指定目标的点赞总数 |
| 3 | interaction-service | GET /api/likes/check | GET | 检查某用户是否已点赞 |
| 4 | interaction-service | GET /api/likes/user/{userId} | GET | 用户点赞列表(分页) |
| 5 | interaction-service | GET /api/comments/post/{postId} | GET | 帖子评论列表(含回复嵌套,分页) |
| 6 | interaction-service | GET /api/favorites/user/{userId} | GET | 用户收藏列表(分页) |
| 7 | interaction-service | GET /api/favorites/check | GET | 检查是否已收藏 |
| 8 | social-service | GET /api/follows/followers/{userId} | GET | 粉丝列表(分页) |
| 9 | social-service | GET /api/follows/following/{userId} | GET | 关注列表(分页) |
| 10 | social-service | GET /api/follows/check | GET | 检查关注关系 |
| 11 | social-service | GET /api/follows/stats/{userId} | GET | 关注统计(followerCount + followingCount) |
| 12 | user-service | GET /api/users/{id}/profile | GET | 用户主页(仅含公开字段) |

> **排除说明**: `GET /api/posts/{id}` 不在只读清单——每次调用 `getPostById` 都会执行 `post.setViewCount(post.getViewCount() + 1)`，属于读时副作用。

---

## 5. 服务依赖拓扑

```
                  POST /api/favorites ───┐
                  POST /api/likes ───────┤
                  DELETE /api/likes ─────┤
                  POST /api/comments ────┤  Feign: PostFeignClient
                  DELETE /api/comments ──┤  (5条写链路)
                  POST /api/favorites ───┤
                  DELETE /api/favorites ─┘
                         │                       │
                         ▼                       ▼
                   post-service             post-service
              PUT /api/posts/{id}/stats   被调用 5 次/秒

                  POST /api/follows ──────┐
                  DELETE /api/follows ────┤  Feign: UserFeignClient
                         │               │  (4条写链路 = 2操作 × 2目标)
                         ▼               │
                   user-service           │
              PUT /api/users/{id}/stats ◄─┘
              (followerCount / followingCount)
```

---

## 6. 关键风险

### 6.1 数据一致性风险

| 风险点 | 涉及端点 | 说明 |
|--------|---------|------|
| 点赞/评论/收藏计数不一致 | #7,8,12,14,16,17 | 本地 ConcurrentHashMap 写入成功 + Feign 调用失败 → 计数偏移。仅打印 warn 日志,无补偿机制 |
| 关注/取关双写部分失败 | #20,21 | 一次操作包含 2 次独立 Feign 调用,若第1次成功第2次失败 → followerCount 与 followingCount 不对等 |
| GET /api/posts/{id} 非幂等 | #2 | 每次请求都会自增 viewCount,不属于安全的 GET 语义 |

### 6.2 架构风险

| 风险点 | 说明 |
|--------|------|
| 硬编码 localhost URL | `PostFeignClient` url = `http://localhost:8086`, `UserFeignClient` url = `http://localhost:8085`。非本地部署全部失败 |
| 同步阻塞 Feign | 被调用方宕机时阻塞主请求线程 (默认 connectTimeout+readTimeout 各 5s) |
| 无认证授权 | 所有端点直接接收 userId,可伪装任意用户操作 |

### 6.3 user-service N+1 聚合查询

`GET /api/users/{id}/packages` 先调 order-service 获取订单列表,再循环对每个已支付订单调用 package-service。用户购买 N 个套餐 = 1+N 次 HTTP 调用。

---

## 7. 统计汇总

| 指标 | 数值 |
|------|------|
| 新增端点总数 | 28 |
| 只读端点 (安全) | 12 |
| 跨服务副作用端点 | 8 |
| 纯本地副作用端点 | 8 |
| Feign 写链路 | 10 条 |
| Feign 读链路 (user-service) | 3 条 |
| 存在数据不一致风险的写操作 | 8 (所有跨服务写) |
| 伪只读 GET (含副作用) | 1 (GET /api/posts/{id}) |
| 无出站依赖的服务 | 1 (post-service — 纯接收方) |
