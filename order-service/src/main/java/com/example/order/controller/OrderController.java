package com.example.order.controller;

import com.example.order.dto.EligibilityRequest;
import com.example.order.dto.EligibilityResponse;
import com.example.order.entity.Order;
import com.example.order.service.OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @GetMapping
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/{id}")
    public Order getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @GetMapping("/user/{userId}")
    public List<Order> getOrdersByUserId(@PathVariable Long userId) {
        return orderService.getOrdersByUserId(userId);
    }

    @GetMapping("/status/{status}")
    public List<Order> getOrdersByStatus(@PathVariable Integer status) {
        return orderService.getOrdersByStatus(status);
    }

    @PostMapping
    public Map<String, Object> createOrder(@RequestParam Long userId, @RequestParam Long packageId) {
        Order order = orderService.createOrder(userId, packageId);
        Map<String, Object> result = new HashMap<>();
        result.put("id", order.getId());
        result.put("orderNo", order.getOrderNo());
        result.put("userId", order.getUserId());
        result.put("packageId", order.getPackageId());
        result.put("amount", order.getAmount());
        result.put("status", order.getStatus());
        result.put("createTime", order.getCreateTime());
        result.put("updateTime", order.getUpdateTime());
        return result;
    }

    @PutMapping("/{id}/status")
    public Map<String, Object> updateOrderStatus(@PathVariable Long id, @RequestParam Integer status) {
        Order order = orderService.updateOrderStatus(id, status);
        Map<String, Object> result = new HashMap<>();
        if (order != null) {
            result.put("success", true);
            result.put("id", order.getId());
            result.put("status", order.getStatus());
            result.put("updateTime", order.getUpdateTime());
        } else {
            result.put("success", false);
            result.put("message", "订单不存在");
        }
        return result;
    }

    @PostMapping("/check-eligibility")
    public EligibilityResponse checkEligibility(@RequestBody EligibilityRequest request) {
        return orderService.checkPurchaseEligibility(request.getUserId(), request.getPackageId());
    }

}
