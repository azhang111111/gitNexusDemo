package com.example.order.service;

import com.example.order.config.EligibilityConfig;
import com.example.order.dto.EligibilityResponse;
import com.example.order.dto.PackageDTO;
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

    @Autowired
    private EligibilityConfig eligibilityConfig;

    private final AtomicLong idGenerator = new AtomicLong(4);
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

    public List<Order> getOrdersByStatus(Integer status) {
        List<Order> result = new ArrayList<>();
        for (Order order : orderMap.values()) {
            if (order.getStatus().equals(status)) {
                result.add(order);
            }
        }
        return result;
    }

    public Order createOrder(Long userId, Long packageId) {
        PackageDTO packageInfo = packageClient.getPackageById(packageId);
        if (packageInfo == null) {
            throw new RuntimeException("套餐包不存在");
        }

        BigDecimal price = packageInfo.getPrice();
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

    public EligibilityResponse checkPurchaseEligibility(Long userId, Long packageId) {
        // 1. Check package exists and is available
        PackageDTO packageInfo;
        try {
            Map<String, Boolean> availability = packageClient.getPackageAvailability(packageId);
            if (availability == null || !Boolean.TRUE.equals(availability.get("available"))) {
                return EligibilityResponse.deny("套餐不存在或已下架");
            }
            packageInfo = packageClient.getPackageById(packageId);
        } catch (Exception e) {
            return EligibilityResponse.deny("套餐不存在或已下架");
        }

        // 2. Check blacklist
        if (eligibilityConfig.getBlacklistUserIds().contains(userId)) {
            return EligibilityResponse.deny("用户无购买权限");
        }

        // 3. Check whitelist (if configured, user must be in it)
        List<Long> whitelist = eligibilityConfig.getWhitelistUserIds();
        if (!whitelist.isEmpty() && !whitelist.contains(userId)) {
            return EligibilityResponse.deny("用户不在白名单中");
        }

        // 4. Check pending unpaid orders for the same package
        for (Order order : orderMap.values()) {
            if (order.getUserId().equals(userId)
                    && order.getPackageId().equals(packageId)
                    && order.getStatus().equals(0)) {
                return EligibilityResponse.deny("存在待支付订单", packageInfo);
            }
        }

        // 5. Check duplicate paid order for the same package
        for (Order order : orderMap.values()) {
            if (order.getUserId().equals(userId)
                    && order.getPackageId().equals(packageId)
                    && order.getStatus().equals(1)) {
                return EligibilityResponse.deny("已购买过该套餐", packageInfo);
            }
        }

        // 6. Check active subscription (any paid order still within validDays)
        LocalDateTime now = LocalDateTime.now();
        for (Order order : orderMap.values()) {
            if (order.getUserId().equals(userId) && order.getStatus().equals(1)) {
                PackageDTO orderedPackage = packageClient.getPackageById(order.getPackageId());
                if (orderedPackage != null) {
                    LocalDateTime expiryDate = order.getCreateTime().plusDays(orderedPackage.getValidDays());
                    if (now.isBefore(expiryDate)) {
                        return EligibilityResponse.deny("存在有效订阅", packageInfo);
                    }
                }
            }
        }

        // 7. Check purchase count limit
        long paidCount = orderMap.values().stream()
                .filter(o -> o.getUserId().equals(userId) && o.getStatus().equals(1))
                .count();
        if (paidCount >= eligibilityConfig.getMaxPurchasesPerUser()) {
            return EligibilityResponse.deny("超过购买次数限制", packageInfo);
        }

        return EligibilityResponse.allow(packageInfo);
    }

}
