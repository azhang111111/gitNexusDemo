package com.example.payment.controller;

import com.example.payment.entity.Payment;
import com.example.payment.entity.Refund;
import com.example.payment.service.PaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/payments")
    public Payment createPayment(@RequestParam Long orderId, @RequestParam Long userId,
                                  @RequestParam BigDecimal amount, @RequestParam String method) {
        return paymentService.createPayment(orderId, userId, amount, method);
    }

    @GetMapping("/payments/{id}")
    public Payment getPaymentById(@PathVariable Long id) {
        return paymentService.getPaymentById(id);
    }

    @GetMapping("/payments/user/{userId}")
    public List<Payment> getPaymentsByUserId(@PathVariable Long userId) {
        return paymentService.getPaymentsByUserId(userId);
    }

    @PostMapping("/payments/{id}/pay")
    public Payment processPayment(@PathVariable Long id) {
        return paymentService.processPayment(id);
    }

    @PostMapping("/payments/{id}/cancel")
    public Map<String, Object> cancelPayment(@PathVariable Long id) {
        boolean success = paymentService.cancelPayment(id);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("message", success ? "支付已取消" : "取消失败");
        return result;
    }

    @PostMapping("/refunds")
    public Refund createRefund(@RequestParam Long paymentId, @RequestParam BigDecimal amount) {
        return paymentService.createRefund(paymentId, amount);
    }

    @GetMapping("/refunds/{id}")
    public Refund getRefundById(@PathVariable Long id) {
        return paymentService.getRefundById(id);
    }

}
