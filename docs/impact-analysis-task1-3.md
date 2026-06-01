# GitNexus 影响分析报告：Phase 1 Task 1-3

> 分析日期：2026-05-29
> 工具：GitNexus MCP `detect_changes` (scope=staged + unstaged)
> 风险等级：**HIGH** ⚠️

---

## 1. 变更文件清单

### 1.1 Task 1 — 父 POM 模块注册

| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `pom.xml` | 修改 | 新增 5 个 module：`mall-service`, `payment-service`, `user-service`, `post-service`；`interaction-service` 和 `social-service` 注释待启用 |

### 1.2 Task 2 — post-service 骨架搭建

| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `post-service/pom.xml` | 新增 | Maven 模块描述文件 |
| `post-service/src/main/resources/application.yml` | 新增 | 端口 8083，服务名 `post-service` |
| `post-service/src/main/java/com/example/post/PostServiceApplication.java` | 新增 | Spring Boot 启动类 |
| `post-service/src/main/java/com/example/post/entity/Post.java` | 新增 | 帖子实体（14 个字段，Lombok） |

### 1.3 Task 3 — post-service 核心业务

| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `post-service/src/main/java/com/example/post/service/PostService.java` | 新增 | 帖子 CRUD + 统计更新 + 多条件分页查询，基于 `ConcurrentHashMap` 内存存储 |
| `post-service/src/main/java/com/example/post/controller/PostController.java` | 新增 | 6 个 REST 端点 (`/api/posts`)：创建、详情、列表、更新、删除、统计 |
| `post-service/src/main/java/com/example/post/dto/PostCreateRequest.java` | 新增 | 创建/更新请求 DTO |
| `post-service/src/main/java/com/example/post/dto/PostListResponse.java` | 新增 | 分页列表响应 DTO |

### 1.4 现有服务核心变更（同步检出）

| 模块 | 文件 | 变更类型 | 说明 |
|------|------|----------|------|
| mall-service | `MallService.java` | 新增/修改 | 购物下单编排 + Payment 代理方法 |
| mall-service | `CartService.java` | 新增 | 购物车 CRUD（内存存储） |
| mall-service | `MallController.java` | 新增 | 结算、下单、支付、退款端点 |
| mall-service | `CartController.java` | 新增 | 购物车 REST 端点 |
| mall-service | `CartItem.java` | 新增 | 购物车项实体 |
| mall-service | `OrderFeignClient.java` | 新增 | 调用 order-service 的 Feign 接口 |
| mall-service | `PackageFeignClient.java` | 新增 | 调用 package-service 的 Feign 接口 |
| mall-service | `MallServiceApplication.java` | 新增 | Spring Boot 启动类 |
| order-service | `OrderService.java` | 修改 | 新增 `checkPurchaseEligibility`（7 步资格校验） |
| order-service | `EligibilityConfig.java` | 新增 | 白名单 / 黑名单 / 购买上限配置 |
| order-service | `EligibilityRequest.java` | 新增 | 资格校验请求 DTO |
| order-service | `EligibilityResponse.java` | 新增 | 资格校验响应 DTO（含 `allow` / `deny` 工厂方法） |
| order-service | `PackageDTO.java` | 新增 | 套餐信息传输对象 |
| order-service | `PackageClient.java` | 修改 | 新增 `getPackageAvailability` 方法 |
| order-service | `OrderController.java` | 修改 | 新增 `checkEligibility` 端点 |
| package-service | `PackageService.java` | 修改 | 新增 `getAvailablePackages`、`getPackageById`，mock 数据扩展 |
| package-service | `PackageController.java` | 修改 | 新增多个 API 端点 |
| package-service | `ServicePackage.java` | 修改 | 新增 `offeringId`、`name` 字段 |

**汇总**：31 个文件变更，137 个知识图谱符号被触及，14 条执行流受影响。

---

## 2. 模块依赖关系变更

### 2.1 变更前

```
pom.xml (root)
 ├── order-service
 │     └── → package-service (Feign)
 └── package-service
```

### 2.2 变更后

```
pom.xml (root)
 ├── order-service
 │     └── → package-service (Feign: PackageClient)
 ├── package-service
 ├── mall-service                         ← 新增
 │     ├── → order-service (Feign: OrderFeignClient)
 │     ├── → package-service (Feign: PackageFeignClient)
 │     └── → payment-service (Feign: PaymentFeignClient) — 模块未实现 ⚠️
 ├── post-service                         ← 新增（无依赖其他模块）
 ├── payment-service                      ← 注册但目录未跟踪 ⚠️
 ├── user-service                         ← 注册但目录未跟踪 ⚠️
 └── interaction-service / social-service ← 注释待启用
```

### 2.3 跨服务调用关系（知识图谱）

```
mall-service: MallController
  ├── submitOrderFromCart ──→ order-service: OrderController.createOrder   [cross_community]
  ├── submitSingleOrder ──→ order-service: OrderController.createOrder
  ├── payOrder ──→ order-service: OrderController.updateOrderStatus
  ├── getCartTotal ──→ CartService.getCartByUserId
  └── createPayment ──→ payment-service (NOT YET AVAILABLE) ⚠️

order-service: OrderController
  ├── createOrder ──→ package-service: PackageController.getPackageById
  └── checkEligibility ──→ PackageController.getPackageAvailability
                          ──→ PackageController.getPackageById  [cross_community]
```

---

## 3. 影响范围评估

### 3.1 风险评级：HIGH ⚠️

**GitNexus 评级**：`detect_changes(scope=all)` 返回风险等级 **HIGH**。

### 3.2 受影响的执行流（14 条）

#### mall-service 内部流程（7 条）

| # | 执行流 | 影响步骤 | 类型 |
|---|--------|----------|------|
| 1 | SubmitOrderFromCart → GetCartByUserId | 4/4 步骤全变更 | intra_community |
| 2 | SubmitOrderFromCart → RemoveFromCart | 3/3 步骤全变更 | intra_community |
| 3 | GetCartTotal → GetCartByUserId | 3/3 步骤全变更 | intra_community |
| 4 | AddToCart → GetPackageById | 3/3 步骤全变更 | intra_community |
| 5 | AddToCart → CartItem | 3/3 步骤全变更 | intra_community |
| 6 | ClearCart → GetCartByUserId | 3/3 步骤全变更 | intra_community |
| 7 | PayOrder → UpdateOrderStatus | 3/3 步骤全变更 | intra_community |

#### order-service 内部流程（4 条）

| # | 执行流 | 影响步骤 | 类型 |
|---|--------|----------|------|
| 8 | CheckEligibility → EligibilityResponse | 4/4 步骤全变更 | intra_community |
| 9 | CreateOrder → GetPackageById | 2/3 步骤变更 | intra_community |
| 10 | CreateOrder → Order | 2/3 步骤变更 | intra_community |
| 11 | CheckEligibility → GetPackageAvailability | 3/3 步骤全变更 | intra_community |

#### 跨服务流程（3 条）⚠️ 重点关注

| # | 执行流 | 涉及服务 | 类型 |
|---|--------|----------|------|
| 12 | SubmitOrderFromCart → CreateOrder | mall → order | **cross_community** |
| 13 | SubmitSingleOrder → CreateOrder | mall → order | intra_community |
| 14 | CheckEligibility → GetPackageById | order → package | **cross_community** |

### 3.3 按模块影响汇总

| 模块 | 变更符号数 | 新增文件 | 影响执行流 | 风险 |
|------|-----------|----------|-----------|------|
| **mall-service** | ~45 | 9 | 7 条内部 + 2 条跨服务 | 🔴 HIGH |
| **order-service** | ~35 | 4 | 4 条内部 + 2 条跨服务 | 🟡 MEDIUM |
| **package-service** | ~15 | 0 | 2 条被依赖 | 🟡 MEDIUM |
| **post-service** | 0（未索引） | 8 | 0（独立模块） | 🟢 LOW |

---

## 4. 风险点

### 🔴 严重风险

#### R1 — PaymentFeignClient 依赖缺失
- **位置**：`mall-service/src/main/java/com/example/mall/service/MallService.java:26`
- **问题**：`MallService` 注入了 `PaymentFeignClient`，并暴露了 `createPayment`、`processPayment`、`cancelPayment`、`createRefund` 四个方法
- **影响**：`payment-service` 模块已在 POM 注册，但源码目录未跟踪（`?? payment-service/`），服务不存在。mall-service 启动时 `PaymentFeignClient` 注入将失败，导致 **mall-service 无法启动**
- **建议**：要么实现 payment-service 基础骨架，要么使用 `@Autowired(required = false)` 或将 Feign 接口设置为可选

#### R2 — 父 POM 模块不一致
- **位置**：`pom.xml:23-28`
- **问题**：POM 注册了 `mall-service`, `payment-service`, `user-service`, `post-service` 四个模块，但 `user-service` 源码目录也未跟踪
- **影响**：根项目编译时会因找不到 `user-service` 子模块而失败
- **建议**：将未实现的模块注释掉，与 `interaction-service`/`social-service` 保持一致

### 🟡 中等风险

#### R3 — OrderService 嵌套 Feign 调用性能隐患
- **位置**：`order-service/.../OrderService.java:142-151`
- **问题**：`checkPurchaseEligibility` 第 6 步"检查有效订阅"中，在 for 循环内对每个已支付订单调用 `packageClient.getPackageById()`，可能产生 N+1 远程调用
- **影响**：当用户购买较多套餐时，资格校验延迟显著增加
- **建议**：提前批量拉取相关套餐信息，或由 package-service 提供批量查询接口

#### R4 — post-service 内存存储无持久化
- **位置**：`post-service/.../PostService.java:21`
- **问题**：`ConcurrentHashMap` 作为唯一存储，服务重启后所有数据丢失，mock 数据会重新初始化
- **影响**：现阶段作为 demo 可接受，生产环境不可用
- **建议**：后续接入数据库或缓存层

#### R5 — mall-service 注入 payment-service 未使用 OpenFeign 注解
- **位置**：`mall-service/.../feign/PaymentFeignClient.java`
- **问题**：文件在 `??` 未跟踪状态，说明接口定义可能不完整
- **影响**：即使 payment-service 实现后，Feign 客户端配置可能不匹配

### 🟢 低风险 / 观察项

#### R6 — post-service 作为独立模块无跨服务依赖
- post-service 当前不与任何现有服务交互，6 个 REST 端点全部自包含。变更风险最低，不会破坏现有流程。

#### R7 — interaction-service / social-service 注释预留
- 两个模块在 POM 中以注释形式预留，注释说明了计划的模块结构。暂无实际影响，但需注意后续启用时的依赖定义。

#### R8 — mock 数据 ID 生成器起始值不一致
- `PostService`: `idGenerator = new AtomicLong(1)` + `idGenerator.set(6)` → mock 数据占用了 1-5
- `OrderService`: `idGenerator = new AtomicLong(4)` → mock 数据占用了 1-3
- `CartService`: `idGenerator = new AtomicLong(1)` → 无预填充，起始为 1
- **少量 ID 冲突风险**低（各自独立 Map），但为多个服务统一 ID 策略会更清晰

---

## 5. 总体评估

| 维度 | 评级 | 说明 |
|------|------|------|
| 代码变更量 | 🔴 大 | 31 文件，1717+ 行新增 |
| 执行流影响 | 🔴 14 条 | 全部 14 条已知执行流均受影响 |
| 跨服务影响 | 🟡 3 条 | mall→order, order→package 跨服务调用 |
| 启动阻塞 | 🔴 2 项 | payment-service / user-service 缺失导致构建失败 |
| post-service 风险 | 🟢 低 | 独立模块，零外部依赖，可安全合并 |

**结论**：变更范围广泛，触及全部三个已有服务和全部 14 条执行流。**优先处理两项严重风险**（R1 PaymentFeignClient 缺失、R2 user-service POM 不一致）后可继续推进。
