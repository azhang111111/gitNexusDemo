package com.example.payment.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "order-service", url = "http://localhost:8081")
public interface OrderFeignClient {

    @PutMapping("/api/orders/{id}/status")
    Map<String, Object> updateOrderStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status);

}
