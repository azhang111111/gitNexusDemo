package com.example.mall.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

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

    @PostMapping("/api/payments/{id}/cancel")
    Map<String, Object> cancelPayment(@PathVariable("id") Long id);

    @PostMapping("/api/refunds")
    Map<String, Object> createRefund(
            @RequestParam("paymentId") Long paymentId,
            @RequestParam("amount") BigDecimal amount
    );

}
