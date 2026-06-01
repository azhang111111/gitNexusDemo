package com.example.mall.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "order-service", url = "http://localhost:8081")
public interface OrderFeignClient {

    @PostMapping("/api/orders")
    Map<String, Object> createOrder(@RequestParam("userId") Long userId, @RequestParam("packageId") Long packageId);

    @PutMapping("/api/orders/{id}/status")
    Map<String, Object> updateOrderStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

}
