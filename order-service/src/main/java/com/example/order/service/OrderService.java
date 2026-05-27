package com.example.order.service;

import com.example.order.entity.Order;
import com.example.order.feign.PackageClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderService {

    @Autowired
    private PackageClient packageClient;

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, Order> orderMap = new ConcurrentHashMap<>();

    public OrderService() {
        initMockData();
    }

    private void initMockData() {
        LocalDateTime now = LocalDateTime.now();
        Order order1 = new Order(1L, "ORD20240101001", 1001L, 1L, new BigDecimal("99.00"), 1, now, now);
        Order order2 = new Order(2L, "ORD20240101002", 1002L, 2L, new BigDecimal("199.00"), 0, now, now);
        Order order3 = new Order(3L, "ORD20240101003", 1001L, 3L, new BigDecimal("299.00"), 1, now, now);
        orderMap.put(1L, order1);
        orderMap.put(2L, order2);
        orderMap.put(3L, order3);
    }

    public List<Order> getAllOrders() {
        return new ArrayList<>(orderMap.values());
    }

    public Order getOrderById(Long id) {
        return orderMap.get(id);
    }

    public List<Order> getOrdersByUserId(Long userId) {
        List<Order> result = new ArrayList<>();
        for (Order order : orderMap.values()) {
            if (order.getUserId().equals(userId)) {
                result.add(order);
            }
        }
        return result;
    }

    public Order createOrder(Long userId, Long packageId) {
        Map<String, Object> packageInfo = packageClient.getPackageById(packageId);
        if (packageInfo == null || packageInfo.isEmpty()) {
            throw new RuntimeException("套餐包不存在");
        }

        BigDecimal price = new BigDecimal(packageInfo.get("price").toString());
        LocalDateTime now = LocalDateTime.now();
        Long id = idGenerator.getAndIncrement();
        String orderNo = "ORD" + System.currentTimeMillis();
        Order order = new Order(id, orderNo, userId, packageId, price, 0, now, now);
        orderMap.put(id, order);
        return order;
    }

    public Order updateOrderStatus(Long id, Integer status) {
        Order order = orderMap.get(id);
        if (order == null) {
            return null;
        }
        order.setStatus(status);
        order.setUpdateTime(LocalDateTime.now());
        return order;
    }

}
