# 个人信息模块设计文档

## 1. 需求分析

### 1.1 业务背景

基于现有的微服务架构（订单服务、套餐包服务、商城服务、支付服务），需要新增个人信息模块以管理用户信息，实现用户注册、登录、个人信息管理等功能。

### 1.2 功能需求

| 序号 | 功能点 | 描述 | 关联服务 |
| :--- | :--- | :--- | :--- |
| 1 | 用户注册 | 用户注册新账号 | - |
| 2 | 用户登录 | 用户登录系统 | - |
| 3 | 查询用户信息 | 根据用户ID查询用户信息 | mall-service |
| 4 | 更新用户信息 | 更新用户个人信息 | - |
| 5 | 修改密码 | 用户修改登录密码 | - |
| 6 | 查询用户订单 | 查询用户的订单列表 | order-service |
| 7 | 查询用户支付记录 | 查询用户的支付记录 | payment-service |

### 1.3 非功能需求

- 高可用：支持服务降级和熔断
- 安全性：密码加密存储，Token验证
- 数据一致性：与其他服务保持数据同步
- 并发安全：使用线程安全的数据结构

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
│       ↓                                                       │
│  user-service (8085)                                          │
└─────────────────────────────────────────────────────────────────┘
```

### 3.2 服务间调用关系

| 调用方 | 被调用方 | 调用方式 | 接口用途 |
| :--- | :--- | :--- | :--- |
| mall-service | user-service | Feign | 查询用户信息 |
| user-service | order-service | Feign | 查询用户订单列表 |
| user-service | payment-service | Feign | 查询用户支付记录 |

### 3.3 核心流程图

#### 3.3.1 用户注册流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant User as user-service

    Client->>User: POST /api/users/register
    User->>User: 验证用户名是否存在
    User->>User: 加密密码
    User->>User: 保存用户信息
    User-->>Client: 返回用户信息
```

#### 3.3.2 用户登录流程

```mermaid
sequenceDiagram
    participant Client as 客户端
    participant User as user-service

    Client->>User: POST /api/users/login
    User->>User: 验证用户名和密码
    User-->>Client: 返回登录结果和用户信息
```

---

## 4. 目录结构

```
user-service/
├── src/main/java/com/example/user/
│   ├── UserServiceApplication.java    # 启动类
│   ├── controller/
│   │   └── UserController.java        # 用户控制器
│   ├── entity/
│   │   └── User.java                  # 用户实体
│   ├── feign/
│   │   ├── OrderFeignClient.java      # 订单服务Feign客户端
│   │   └── PaymentFeignClient.java    # 支付服务Feign客户端
│   ├── service/
│   │   └── UserService.java           # 用户服务
│   └── dto/
│       ├── LoginRequest.java          # 登录请求DTO
│       ├── LoginResponse.java         # 登录响应DTO
│       └── RegisterRequest.java       # 注册请求DTO
├── src/main/resources/
│   └── application.yml                   # 配置文件
└── pom.xml                               # Maven配置
```

---

## 5. 关键类与方法设计

### 5.1 实体类

#### 5.1.1 User（用户实体）

| 字段名 | 类型 | 含义 | 约束 |
| :--- | :--- | :--- | :--- |
| id | Long | 用户ID | 主键，自增 |
| username | String | 用户名 | 唯一，非空 |
| password | String | 密码（加密） | 非空 |
| nickname | String | 昵称 | 可为空 |
| email | String | 邮箱 | 唯一，可为空 |
| phone | String | 手机号 | 可为空 |
| avatar | String | 头像URL | 可为空 |
| status | Integer | 状态：0-禁用，1-启用 | 默认1 |
| createTime | LocalDateTime | 创建时间 | 非空 |
| updateTime | LocalDateTime | 更新时间 | 非空 |

### 5.2 DTO类

#### 5.2.1 RegisterRequest（注册请求）

| 字段名 | 类型 | 含义 | 约束 |
| :--- | :--- | :--- | :--- |
| username | String | 用户名 | 必填，3-20字符 |
| password | String | 密码 | 必填，6-20字符 |
| nickname | String | 昵称 | 可选 |
| email | String | 邮箱 | 可选 |
| phone | String | 手机号 | 可选 |

#### 5.2.2 LoginRequest（登录请求）

| 字段名 | 类型 | 含义 | 约束 |
| :--- | :--- | :--- | :--- |
| username | String | 用户名 | 必填 |
| password | String | 密码 | 必填 |

#### 5.2.3 LoginResponse（登录响应）

| 字段名 | 类型 | 含义 |
| :--- | :--- | :--- |
| success | Boolean | 是否成功 |
| message | String | 提示信息 |
| userId | Long | 用户ID |
| username | String | 用户名 |
| nickname | String | 昵称 |

### 5.3 Feign客户端

#### 5.3.1 OrderFeignClient

| 方法名 | 参数 | 返回值 | 用途 |
| :--- | :--- | :--- | :--- |
| getOrdersByUserId | userId: Long | List<Map<String, Object>> | 查询用户订单列表 |

#### 5.3.2 PaymentFeignClient

| 方法名 | 参数 | 返回值 | 用途 |
| :--- | :--- | :--- | :--- |
| getPaymentsByUserId | userId: Long | List<Map<String, Object>> | 查询用户支付记录 |

### 5.4 Service层

#### 5.4.1 UserService

| 方法名 | 参数 | 返回值 | 功能描述 |
| :--- | :--- | :--- | :--- |
| register | RegisterRequest | User | 用户注册 |
| login | LoginRequest | LoginResponse | 用户登录 |
| getUserById | id: Long | User | 根据ID查询用户 |
| getUserByUsername | username: String | User | 根据用户名查询用户 |
| updateUser | user: User | User | 更新用户信息 |
| changePassword | userId: Long, oldPassword: String, newPassword: String | boolean | 修改密码 |
| getUserOrders | userId: Long | List<Map<String, Object>> | 查询用户订单 |
| getUserPayments | userId: Long | List<Map<String, Object>> | 查询用户支付记录 |

### 5.5 Controller层

#### 5.5.1 UserController

| API路径 | HTTP方法 | 参数 | 返回值 | 功能描述 |
| :--- | :--- | :--- | :--- | :--- |
| /api/users/register | POST | RegisterRequest | User | 用户注册 |
| /api/users/login | POST | LoginRequest | LoginResponse | 用户登录 |
| /api/users/{id} | GET | id | User | 查询用户信息 |
| /api/users/{id} | PUT | User | User | 更新用户信息 |
| /api/users/{id}/password | PUT | oldPassword, newPassword | Map | 修改密码 |
| /api/users/{id}/orders | GET | id | List | 查询用户订单 |
| /api/users/{id}/payments | GET | id | List | 查询用户支付记录 |

---

## 6. 数据库与数据结构设计

### 6.1 内存存储结构

```java
// 用户存储
private final Map<Long, User> userMap = new ConcurrentHashMap<>();

// ID生成器
private final AtomicLong idGenerator = new AtomicLong(1);
```

### 6.2 Mock数据初始化

| 用户ID | 用户名 | 密码 | 昵称 | 状态 |
| :--- | :--- | :--- | :--- | :--- |
| 1 | user1 | 123456 | 用户1 | 1 |
| 2 | user2 | 123456 | 用户2 | 1 |
| 3 | user3 | 123456 | 用户3 | 1 |

---

## 7. API接口设计

### 7.1 用户注册

**URL**: `POST /api/users/register`

**请求体**:

```json
{
    "username": "string (必填, 3-20字符)",
    "password": "string (必填, 6-20字符)",
    "nickname": "string (可选)",
    "email": "string (可选)",
    "phone": "string (可选)"
}
```

**成功响应** (200 OK):

```json
{
    "id": 1,
    "username": "user1",
    "nickname": "用户1",
    "email": null,
    "phone": null,
    "avatar": null,
    "status": 1,
    "createTime": "2024-01-01T10:00:00",
    "updateTime": "2024-01-01T10:00:00"
}
```

### 7.2 用户登录

**URL**: `POST /api/users/login`

**请求体**:

```json
{
    "username": "string (必填)",
    "password": "string (必填)"
}
```

**成功响应** (200 OK):

```json
{
    "success": true,
    "message": "登录成功",
    "userId": 1,
    "username": "user1",
    "nickname": "用户1"
}
```

### 7.3 查询用户信息

**URL**: `GET /api/users/{id}`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 用户ID |

**成功响应** (200 OK):

```json
{
    "id": 1,
    "username": "user1",
    "nickname": "用户1",
    "email": "user1@example.com",
    "phone": "13800138000",
    "avatar": null,
    "status": 1,
    "createTime": "2024-01-01T10:00:00",
    "updateTime": "2024-01-01T10:00:00"
}
```

### 7.4 更新用户信息

**URL**: `PUT /api/users/{id}`

**请求体**:

```json
{
    "nickname": "string (可选)",
    "email": "string (可选)",
    "phone": "string (可选)",
    "avatar": "string (可选)"
}
```

**成功响应** (200 OK):

```json
{
    "id": 1,
    "username": "user1",
    "nickname": "新昵称",
    "email": "new@example.com",
    "phone": "13900139000",
    "avatar": "http://example.com/avatar.jpg",
    "status": 1,
    "createTime": "2024-01-01T10:00:00",
    "updateTime": "2024-01-01T12:00:00"
}
```

### 7.5 修改密码

**URL**: `PUT /api/users/{id}/password`

**请求参数**:

| 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| oldPassword | String | 是 | 旧密码 |
| newPassword | String | 是 | 新密码 |

**成功响应** (200 OK):

```json
{
    "success": true,
    "message": "密码修改成功"
}
```

### 7.6 查询用户订单

**URL**: `GET /api/users/{id}/orders`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 用户ID |

**成功响应** (200 OK):

```json
[
    {
        "id": 1,
        "orderNo": "ORD20240101001",
        "userId": 1,
        "packageId": 1,
        "amount": 99.00,
        "status": 1
    }
]
```

### 7.7 查询用户支付记录

**URL**: `GET /api/users/{id}/payments`

**路径参数**:

| 参数名 | 类型 | 说明 |
| :--- | :--- | :--- |
| id | Long | 用户ID |

**成功响应** (200 OK):

```json
[
    {
        "id": 1,
        "paymentNo": "PAY20240101001",
        "orderId": 1,
        "userId": 1,
        "amount": 99.00,
        "method": "ALIPAY",
        "status": "SUCCESS"
    }
]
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
  port: 8085

spring:
  application:
    name: user-service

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
4. **user-service** (8085) - 用户服务
5. **mall-service** (8083) - 商城服务

---

## 9. 安全性考虑

| 安全点 | 措施 |
| :--- | :--- |
| 参数校验 | 对用户名、密码等进行有效性校验 |
| 密码加密 | 使用MD5加密存储密码 |
| 用户名校验 | 用户名唯一，防止重复注册 |
| 状态校验 | 禁用用户无法登录 |
| 权限校验 | 修改密码需要验证旧密码 |

---

## 10. 代码安全性

### 10.1 注意事项

1. **禁止明文存储密码**：密码必须加密后存储
2. **防止SQL注入**：使用参数化操作
3. **日志脱敏**：日志中不应记录密码信息
4. **接口限流**：防止恶意注册和登录攻击

---

## 11. 与现有模块的集成

### 11.1 mall-service 调用用户服务

**新增Feign客户端**:

```java
@FeignClient(name = "user-service", url = "http://localhost:8085")
public interface UserFeignClient {
    
    @GetMapping("/api/users/{id}")
    Map<String, Object> getUserById(@PathVariable("id") Long id);
    
    @PostMapping("/api/users/login")
    Map<String, Object> login(@RequestBody Map<String, Object> request);
}
```

---

## 12. 总结

本设计文档为个人信息模块提供了完整的架构设计和实现方案，与现有微服务架构保持一致，使用Feign进行服务间调用，支持用户注册、登录、信息管理、订单查询和支付记录查询等核心功能。
