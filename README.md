# 微服务示例项目

这是一个基于Spring Boot和Spring Cloud OpenFeign的微服务示例项目，包含订单服务、套餐包服务、商城服务、支付服务和用户服务五个模块。

## 项目结构

```
microservice-demo/
├── order-service/          # 订单服务模块（端口8081）
│   ├── src/main/java/
│   │   └── com/example/order/
│   │       ├── OrderServiceApplication.java
│   │       ├── controller/
│   │       │   └── OrderController.java
│   │       ├── entity/
│   │       │   └── Order.java
│   │       ├── feign/
│   │       │   └── PackageClient.java
│   │       └── service/
│   │           └── OrderService.java
│   └── src/main/resources/
│       └── application.yml
├── package-service/        # 套餐包服务模块（端口8082）
│   ├── src/main/java/
│   │   └── com/example/package/
│   │       ├── PackageServiceApplication.java
│   │       ├── controller/
│   │       │   └── PackageController.java
│   │       ├── entity/
│   │       │   └── ServicePackage.java
│   │       └── service/
│   │           └── PackageService.java
│   └── src/main/resources/
│       └── application.yml
├── mall-service/        # 商城服务模块（端口8083）
│   ├── src/main/java/
│   │   └── com/example/mall/
│   │       ├── MallServiceApplication.java
│   │       ├── controller/
│   │       │   ├── CartController.java
│   │       │   └── MallController.java
│   │       ├── entity/
│   │       │   └── CartItem.java
│   │       ├── feign/
│   │       │   ├── PackageFeignClient.java
│   │       │   ├── OrderFeignClient.java
│   │       │   └── PaymentFeignClient.java
│   │       └── service/
│   │           ├── CartService.java
│   │           └── MallService.java
│   └── src/main/resources/
│       └── application.yml
├── payment-service/        # 支付服务模块（端口8084）
│   ├── src/main/java/
│   │   └── com/example/payment/
│   │       ├── PaymentServiceApplication.java
│   │       ├── controller/
│   │       │   └── PaymentController.java
│   │       ├── entity/
│   │       │   ├── Payment.java
│   │       │   └── Refund.java
│   │       ├── enums/
│   │       │   ├── PaymentStatus.java
│   │       │   └── PaymentMethod.java
│   │       ├── feign/
│   │       │   └── OrderFeignClient.java
│   │       └── service/
│   │           └── PaymentService.java
│   └── src/main/resources/
│       └── application.yml
├── user-service/        # 用户服务模块（端口8085）
│   ├── src/main/java/
│   │   └── com/example/user/
│   │       ├── UserServiceApplication.java
│   │       ├── controller/
│   │       │   └── UserController.java
│   │       ├── entity/
│   │       │   └── User.java
│   │       ├── dto/
│   │       │   ├── LoginRequest.java
│   │       │   ├── LoginResponse.java
│   │       │   └── RegisterRequest.java
│   │       ├── feign/
│   │       │   ├── OrderFeignClient.java
│   │       │   └── PaymentFeignClient.java
│   │       └── service/
│   │           └── UserService.java
│   └── src/main/resources/
│       └── application.yml
└── pom.xml                 # 父POM文件
```

## 技术栈

- Spring Boot 2.7.18
- Spring Cloud 2021.0.8
- Spring Cloud OpenFeign
- Lombok

## 功能说明

### 订单服务 (order-service)

- 查询所有订单
- 根据ID查询订单
- 根据用户ID查询订单
- 创建订单（创建时会调用套餐包服务获取套餐信息）
- 更新订单状态

### 套餐包服务 (package-service)

- 查询所有套餐包
- 根据ID查询套餐包
- 查询上架的套餐包

### 商城服务 (mall-service)

- 购物车管理：添加商品、查看购物车、删除商品、清空购物车、修改数量
- 订单提交：从购物车提交订单、直接购买单个商品
- 支付相关：创建支付订单、确认支付、取消支付、退款

### 支付服务 (payment-service)

- 创建支付订单
- 查询支付订单
- 查询用户支付记录
- 确认支付（更新订单状态）
- 取消支付
- 创建退款
- 查询退款记录

### 用户服务 (user-service)

- 用户注册
- 用户登录
- 查询用户信息
- 更新用户信息
- 修改密码
- 查询用户订单
- 查询用户支付记录

## 运行步骤

1. 先启动套餐包服务：
```bash
cd package-service
mvn spring-boot:run
```

2. 再启动订单服务：
```bash
cd order-service
mvn spring-boot:run
```

3. 启动支付服务：
```bash
cd payment-service
mvn spring-boot:run
```

4. 启动用户服务：
```bash
cd user-service
mvn spring-boot:run
```

5. 最后启动商城服务：
```bash
cd mall-service
mvn spring-boot:run
```

## API 接口示例

### 套餐包服务接口

- 获取所有套餐包：`GET http://localhost:8082/api/packages`
- 根据ID获取套餐包：`GET http://localhost:8082/api/packages/1`
- 获取上架套餐包：`GET http://localhost:8082/api/packages/available`

### 订单服务接口

- 获取所有订单：`GET http://localhost:8081/api/orders`
- 根据ID获取订单：`GET http://localhost:8081/api/orders/1`
- 根据用户ID获取订单：`GET http://localhost:8081/api/orders/user/1001`
- 创建订单：`POST http://localhost:8081/api/orders?userId=1001&packageId=1`
- 更新订单状态：`PUT http://localhost:8081/api/orders/1/status?status=1`

### 商城服务接口

#### 购物车相关

- 获取用户购物车：`GET http://localhost:8083/api/cart/user/1001`
- 添加商品到购物车：`POST http://localhost:8083/api/cart/add?userId=1001&packageId=1&quantity=1`
- 删除购物车商品：`DELETE http://localhost:8083/api/cart/item/1?userId=1001`
- 清空购物车：`DELETE http://localhost:8083/api/cart/user/1001`
- 修改购物车商品数量：`PUT http://localhost:8083/api/cart/item/1/quantity?userId=1001&quantity=2`

#### 订单相关

- 计算购物车总价：`GET http://localhost:8083/api/mall/cart/total/1001`
- 从购物车提交订单：`POST http://localhost:8083/api/mall/order/submit?userId=1001&cartItemIds=1,2,3`
- 直接购买单个商品：`POST http://localhost:8083/api/mall/order/single?userId=1001&packageId=1`
- 订单支付（直接更新状态）：`POST http://localhost:8083/api/mall/order/pay/1`

#### 支付相关

- 创建支付订单：`POST http://localhost:8083/api/mall/payment/create?orderId=1&userId=1001&amount=99.00&method=ALIPAY`
- 确认支付：`POST http://localhost:8083/api/mall/payment/1/pay`
- 取消支付：`POST http://localhost:8083/api/mall/payment/1/cancel`
- 创建退款：`POST http://localhost:8083/api/mall/refund?paymentId=1&amount=99.00`

### 支付服务接口

- 创建支付订单：`POST http://localhost:8084/api/payments?orderId=1&userId=1001&amount=99.00&method=ALIPAY`
- 查询支付订单：`GET http://localhost:8084/api/payments/1`
- 查询用户支付记录：`GET http://localhost:8084/api/payments/user/1001`
- 确认支付：`POST http://localhost:8084/api/payments/1/pay`
- 取消支付：`POST http://localhost:8084/api/payments/1/cancel`
- 创建退款：`POST http://localhost:8084/api/refunds?paymentId=1&amount=99.00`
- 查询退款记录：`GET http://localhost:8084/api/refunds/1`

### 用户服务接口

- 用户注册：`POST http://localhost:8085/api/users/register`
- 用户登录：`POST http://localhost:8085/api/users/login`
- 查询用户信息：`GET http://localhost:8085/api/users/1`
- 更新用户信息：`PUT http://localhost:8085/api/users/1`
- 修改密码：`PUT http://localhost:8085/api/users/1/password?oldPassword=123456&newPassword=654321`
- 查询用户订单：`GET http://localhost:8085/api/users/1/orders`
- 查询用户支付记录：`GET http://localhost:8085/api/users/1/payments`

## 注意事项

- 由于 `package` 是Java关键字，套餐包实体类命名为 `ServicePackage`
- 所有数据均为Mock数据，存储在内存中
- 服务间通过Feign进行HTTP调用
- 支付方式支持：ALIPAY（支付宝）、WECHAT（微信支付）、CARD（银行卡）
- 用户密码使用MD5加密存储
- 默认用户账号：user1/user2/user3，密码均为123456
