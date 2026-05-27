# 微服务示例项目

这是一个基于Spring Boot和Spring Cloud OpenFeign的微服务示例项目，包含订单服务和套餐包服务两个模块。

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

## 注意事项

- 由于 `package` 是Java关键字，套餐包实体类命名为 `ServicePackage`
- 所有数据均为Mock数据，存储在内存中
- 服务间通过Feign进行HTTP调用
