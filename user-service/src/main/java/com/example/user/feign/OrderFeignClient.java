package com.example.user.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Map;

@FeignClient(name = "order-service", url = "http://localhost:8081")
public interface OrderFeignClient {

    @GetMapping("/api/orders/user/{userId}")
    List<Map<String, Object>> getOrdersByUserId(@PathVariable("userId") Long userId);

}
