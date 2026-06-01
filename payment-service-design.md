# 支付模块设计文档

## 1. 需求分析

### 1.1 业务背景

基于现有的微服务架构（订单服务、套餐包服务、商城服务），需要新增支付模块以完成完整的电商交易流程。

### 1.2 功能需求

| 序号 | 功能点 | 描述 | 关联服务 |
| :--- | :--- | :--- | :--- |
| 1 | 创建支付订单 | 用户提交订单后，生成支付订单 | order-service |
| 2 | 支付处理 | 支持多种支付方式（模拟） | - |
| 3 | 支付回调 | 处理支付结果通知 | order-service |
| 4 | 支付查询 | 查询支付状态 | mall-service |
| 5 | 支付退款 | 支持订单退款 | order-service |
| 6 | 支付记录查询 | 查询用户支付历史 | - |

### 1.3 非功能需求

- 高可用：支持服务降级和熔断
- 安全性：支付信息加密传输
- 幂等性：防止重复支付
- 事务一致性：保证支付与订单状态同步

---

## 2. 技术选型

| 分类 | 技术 | 版本 | 说明 |
| :--- | :--- | :--- | :--- |
| 语言 | Java | 1.8 | 与现有服务保持一致 |
| 框架 | Spring Boot | 2.7.18 | 与现有服务保持一致 |
| 服务调用 | Spring Cloud OpenFeign | 2021.0.8 | 与现有服务保持一致 |
| 数据库 | 内存存储（Mock） | - | 与现有服务保持一致，使用ConcurrentHashMap |
| 构建工具 | Maven | 3.8+ | 与现有服务保持一致 |

---

## 3. 架构设计

### 3.1 模块定位

```
┌─────────────────────────────────────────────────────────────────┐
│                        微服务架构                               │
├─────────────────────────────────────────────────────────────────┤
│  mall-service (8083)  ←→  order-service (8081)                │
│       ↓                          ↓                            │
│  payment-service (8084) ←→  package-service (8082)            │
└─────────────────────────────────────────────────────────────────┘
```

### 3.2 服务间调用关系

| 调用方 | 被调用方 | 调用方式 | 接口用途 |
| :--- | :--- | :--- | :--- |
| mall-service | payment-service | Feign | 创建支付订单、查询支付状态 |
| payment-service | order-service | Feign | 更新订单支付状态 |

### 3.3 核心流程图

#### 3.3.1 支付流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Mall as mall-service
    participant Payment as payment-service
    participant Order as order-service

    Client->>Mall: 发起支付请求
    Mall->>Payment: createPayment(orderId, amount)
    Payment->>Payment: 生成支付订单
    Payment-->>Mall: 返回支付订单信息
    Mall-->>Client: 返回支付页面/链接
    
    Client->>Payment: 确认支付
    Payment->>Payment: 处理支付逻辑
    Payment->>Order: updateOrderStatus(orderId, 已支付)
    Order-->>Payment: 更新成功
    Payment-->>Client: 支付成功
```

#### 3.3.2 退款流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant Mall as mall-service
    participant Payment as payment-service
    participant Order as order-service

    Client->>Mall: 发起退款请求
    Mall->>Payment: createRefund(paymentId, amount)
    Payment->>Payment: 生成退款记录
    Payment->>Order: updateOrderStatus(orderId, 已退款)
    Order-->>Payment: 更新成功
    Payment-->>Client: 退款成功
```

---

## 4. 目录结构

```
payment-service/
├── src/main/java/com/example/payment/
│   ├── PaymentServiceApplication.java    # 启动类
│   ├── controller/
│   │   └── PaymentController.java        # 支付控制器
│   ├── entity/
│   │   ├── Payment.java                  # 支付订单实体
│   │   └── Refund.java                   # 退款记录实体
│   ├── feign/
│   │   └── OrderFeignClient.java         # 订单服务Feign客户端
│   ├── service/
│   │   └── PaymentService.java           # 支付服务
│   └── enums/
│       ├── PaymentStatus.java            # 支付状态枚举
│       └── PaymentMethod.java            # 支付方式枚举
├── src/main/resources/
│   └── application.yml                   # 配置文件
└── pom.xml                               # Maven配置
```

---

## 5. 关键类与方法设计

### 5.1 枚举类

#### 5.1.1 PaymentStatus（支付状态）

| 枚举值 | 描述 | 说明 |
| :--- | :--- | :--- |
| PENDING | 待支付 | 支付订单已创建，等待用户支付 |
| SUCCESS | 支付成功 | 支付已完成 |
| FAILED | 支付失败 | 支付失败 |
| CANCELLED | 已取消 | 用户取消支付 |
| REFUNDED | 已退款 | 已完成退款 |

#### 5.1.2 PaymentMethod（支付方式）

| 枚举值 | 描述 | 说明 |
| :--- | :--- | :--- |
| ALIPAY | 支付宝 | 模拟支付宝支付 |
| WECHAT | 微信支付 | 模拟微信支付 |
| CARD | 银行卡 | 模拟银行卡支付 |

### 5.2 实体类

#### 5.2.1 Payment（支付订单实体）

| 字段名 | 类型 | 含义 | 约束 |
| :--- | :--- | :--- | :--- |
| id | Long | 支付订单ID | 主键，自增 |
| paymentNo | String | 支付订单号 | 唯一，格式：PAY+时间戳 |
| orderId | Long | 关联订单ID | 非空 |
| userId | Long | 用户ID | 非空 |
| amount | BigDecimal | 支付金额 | 非空，>0 |
| method | PaymentMethod | 支付方式 | 非空 |
| status | PaymentStatus | 支付状态 | 非空，默认PENDING |
| createTime | LocalDateTime | 创建时间 | 非空 |
| payTime | LocalDateTime | 支付时间 | 可为空 |
| refundAmount | BigDecimal | 退款金额 | 可为空 |

#### 5.2.2 Refund（退款记录实体）

| 字段名 | 类型 | 含义 | 约束 |
| :--- | :--- | :--- | :--- |
| id | Long | 退款记录ID | 主键，自增 |
| refundNo | String | 退款单号 | 唯一，格式：REF+时间戳 |
| paymentId | Long | 关联支付订单ID | 非空 |
| orderId | Long | 关联订单ID | 非空 |
| amount | BigDecimal | 退款金额 | 非空，>0 |
| status | String | 退款状态 | 非空（SUCCESS/FAILED） |
| createTime | LocalDateTime | 创建时间 | 非空 |

### 5.3 Feign客户端

#### 5.3.1 OrderFeignClient

| 方法名 | 参数 | 返回值 | 用途 |
| :--- | :--- | :--- | :--- |
| updateOrderStatus | orderId: Long, status: Integer | Map<String, Object> | 更新订单状态为已支付 |

### 5.4 Service层

#### 5.4.1 PaymentService

| 方法名 | 参数 | 返回值 | 功能描述 |
| :--- | :--- | :--- | :--- |
| createPayment | orderId: Long, userId: Long, amount: BigDecimal, method: String | Payment | 创建支付订单 |
| getPaymentById | id: Long | Payment | 根据ID查询支付订单 |
| getPaymentsByUserId | userId: Long | List<Payment> | 查询用户支付记录 |
| processPayment | paymentId: Long | Payment | 处理支付 |
| cancelPayment | paymentId: Long | boolean | 取消支付 |
| createRefund | paymentId: Long, amount: BigDecimal | Refund | 创建退款 |
| getRefundById | id: Long | Refund | 查询退款记录 |

### 5.5 Controller层

#### 5.5.1 PaymentController

| API路径 | HTTP方法 | 参数 | 返回值 | 功能描述 |
| :--- | :--- | :--- | :--- | :--- |
| /api/payments | POST | orderId, userId, amount, method | Payment | 创建支付订单 |
| /api/payments/{id} | GET | id | Payment | 查询支付订单 |
| /api/payments/user/{userId} | GET | userId | List<Payment> | 查询用户支付记录 |
| /api/payments/{id}/pay | POST | id | Payment | 确认支付 |
| /api/payments/{id}/cancel | POST | id | Map | 取消支付 |
| /api/refunds | POST | paymentId, amount | Refund | 创建退款 |
| /api/refunds/{id} | GET | id | Refund | 查询退款记录 |

---

## 6. 数据库与数据结构设计

### 6.1 内存存储结构

```java
// 支付订单存储
private final Map<Long, Payment> paymentMap = new ConcurrentHashMap<>();

// 退款记录存储
private final Map<Long, Refund> refundMap = new ConcurrentHashMap<>();

// ID生成器
private final AtomicLong paymentIdGenerator = new AtomicLong(1);
private final AtomicLong refundIdGenerator = new AtomicLong(1);
```

### 6.2 Mock数据初始化

| 支付订单ID | 支付订单号 | 订单ID | 用户ID | 金额 | 状态 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | PAY20240101001 | 1 | 1001 | 99.00 | SUCCESS |
| 2 | PAY20240101002 | 2 | 1002 | 199.00 | PENDING |
| 3 | PAY20240101003 | 3 | 1001 | 299.00 | SUCCESS |

---

## 7. API接口设计

### 7.1 创建支付订单

**URL**: `POST /api/payments`

**请求参数**:

| 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| orderId | Long | 是 | 关联订单ID |
| userId | Long | 是 | 用户ID |
| amount | BigDecimal | 是 | 支付金额 |
| method | String | 是 | 支付方式（ALIPAY/WECHAT/CARD） |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "paymentNo": "PAY20240101001",
    "orderId": 1,
    "userId": 1001,
    "amount": 99.00,
    "method": "ALIPAY",
    "status": "PENDING",
    "createTime": "2024-01-01T10:00:00"
}
```

### 7.2 查询支付订单

**URL**: `GET /api/payments/{id}`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 支付订单ID |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "paymentNo": "PAY20240101001",
    "orderId": 1,
    "userId": 1001,
    "amount": 99.00,
    "method": "ALIPAY",
    "status": "SUCCESS",
    "createTime": "2024-01-01T10:00:00",
    "payTime": "2024-01-01T10:05:00"
}
```

### 7.3 查询用户支付记录

**URL**: `GET /api/payments/user/{userId}`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| userId | Long | 用户ID |

**成功响应** (200 OK):

```json
[
    {
        "id": 1,
        "paymentNo": "PAY20240101001",
        "orderId": 1,
        "userId": 1001,
        "amount": 99.00,
        "method": "ALIPAY",
        "status": "SUCCESS",
        "createTime": "2024-01-01T10:00:00",
        "payTime": "2024-01-01T10:05:00"
    }
]
```

### 7.4 确认支付

**URL**: `POST /api/payments/{id}/pay`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 支付订单ID |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "paymentNo": "PAY20240101001",
    "orderId": 1,
    "userId": 1001,
    "amount": 99.00,
    "method": "ALIPAY",
    "status": "SUCCESS",
    "createTime": "2024-01-01T10:00:00",
    "payTime": "2024-01-01T10:05:00"
}
```

### 7.5 取消支付

**URL**: `POST /api/payments/{id}/cancel`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 支付订单ID |

**成功响应** (200 OK):

```json
{
    "success": true,
    "message": "支付已取消"
}
```

### 7.6 创建退款

**URL**: `POST /api/refunds`

**请求参数**:

| 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| paymentId | Long | 是 | 支付订单ID |
| amount | BigDecimal | 是 | 退款金额 |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "refundNo": "REF20240101001",
    "paymentId": 1,
    "orderId": 1,
    "amount": 99.00,
    "status": "SUCCESS",
    "createTime": "2024-01-01T11:00:00"
}
```

### 7.7 查询退款记录

**URL**: `GET /api/refunds/{id}`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 退款记录ID |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "refundNo": "REF20240101001",
    "paymentId": 1,
    "orderId": 1,
    "amount": 99.00,
    "status": "SUCCESS",
    "createTime": "2024-01-01T11:00:00"
}
```

---

## 8. 部署与集成方案

### 8.1 依赖与环境

**pom.xml 依赖**:

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-openfeign</artifactId>
    </dependency>
</dependencies>
```

### 8.2 配置文件（application.yml）

```yaml
server:
  port: 8084

spring:
  application:
    name: payment-service

feign:
  client:
    config:
      default:
        connectTimeout: 5000
        readTimeout: 5000
```

### 8.3 启动顺序

1. **package-service** (8082) - 套餐包服务
2. **order-service** (8081) - 订单服务
3. **payment-service** (8084) - 支付服务
4. **mall-service** (8083) - 商城服务

---

## 9. 安全性考虑

| 安全点 | 措施 |
| :--- | :--- |
| 参数校验 | 对金额、订单ID等进行有效性校验 |
| 幂等性 | 支付订单号唯一，防止重复支付 |
| 状态校验 | 只能对PENDING状态的订单进行支付 |
| 权限校验 | 验证用户与订单的归属关系 |
| 异常处理 | 支付失败时回滚状态，保证一致性 |

---

## 10. 代码安全性

### 10.1 注意事项

1. **禁止明文存储敏感信息**：支付信息不应明文存储，虽然本项目使用Mock数据，但正式环境应加密处理
2. **防止SQL注入**：虽然本项目使用内存存储，但如果后续接入数据库，应使用参数化查询
3. **日志脱敏**：日志中不应记录完整的支付信息
4. **接口限流**：防止恶意请求攻击

### 10.2 输入验证示例

```java
// 参数校验示例
public Payment createPayment(Long orderId, Long userId, BigDecimal amount, String method) {
    if (orderId == null || userId == null || amount == null || method == null) {
        throw new IllegalArgumentException("参数不能为空");
    }
    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new IllegalArgumentException("支付金额必须大于0");
    }
    // 其他校验逻辑...
}
```

---

## 11. 与现有模块的集成

### 11.1 mall-service 调用支付服务

**新增Feign客户端**:

```java
@FeignClient(name = "payment-service", url = "http://localhost:8084")
public interface PaymentFeignClient {
    
    @PostMapping("/api/payments")
    Map<String, Object> createPayment(
            @RequestParam("orderId") Long orderId,
            @RequestParam("userId") Long userId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam("method") String method
    );
    
    @GetMapping("/api/payments/{id}")
    Map<String, Object> getPaymentById(@PathVariable("id") Long id);
    
    @PostMapping("/api/payments/{id}/pay")
    Map<String, Object> processPayment(@PathVariable("id") Long id);
}
```

**MallService新增支付方法**:

```java
public Map<String, Object> payOrder(Long orderId, Long userId, BigDecimal amount, String method) {
    return paymentFeignClient.createPayment(orderId, userId, amount, method);
}
```

---

## 12. 总结

本设计文档为支付模块提供了完整的架构设计和实现方案，与现有微服务架构保持一致，使用Feign进行服务间调用，支持支付创建、处理、查询和退款等核心功能。文档同时考虑了安全性和代码质量要求。
