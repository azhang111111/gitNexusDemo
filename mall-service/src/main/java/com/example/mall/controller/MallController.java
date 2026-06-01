package com.example.mall.controller;

import com.example.mall.service.MallService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mall")
public class MallController {

    @Autowired
    private MallService mallService;

    @GetMapping("/cart/total/{userId}")
    public BigDecimal getCartTotal(@PathVariable Long userId) {
        return mallService.calculateCartTotal(userId);
    }

    @PostMapping("/order/submit")
    public Map<String, Object> submitOrderFromCart(@RequestParam Long userId, @RequestParam List<Long> cartItemIds) {
        return mallService.submitOrderFromCart(userId, cartItemIds);
    }

    @PostMapping("/order/single")
    public Map<String, Object> submitSingleOrder(@RequestParam Long userId, @RequestParam Long packageId) {
        return mallService.submitSingleOrder(userId, packageId);
    }

    @PostMapping("/order/pay/{orderId}")
    public Map<String, Object> payOrder(@PathVariable Long orderId) {
        return mallService.payOrder(orderId);
    }

    @PostMapping("/payment/create")
    public Map<String, Object> createPayment(@RequestParam Long orderId, @RequestParam Long userId,
                                              @RequestParam BigDecimal amount, @RequestParam String method) {
        return mallService.createPayment(orderId, userId, amount, method);
    }

    @PostMapping("/payment/{paymentId}/pay")
    public Map<String, Object> processPayment(@PathVariable Long paymentId) {
        return mallService.processPayment(paymentId);
    }

    @PostMapping("/payment/{paymentId}/cancel")
    public Map<String, Object> cancelPayment(@PathVariable Long paymentId) {
        return mallService.cancelPayment(paymentId);
    }

    @PostMapping("/refund")
    public Map<String, Object> createRefund(@RequestParam Long paymentId, @RequestParam BigDecimal amount) {
        return mallService.createRefund(paymentId, amount);
    }

}
