package com.example.payment.service;

import com.example.payment.entity.Payment;
import com.example.payment.entity.Refund;
import com.example.payment.enums.PaymentMethod;
import com.example.payment.enums.PaymentStatus;
import com.example.payment.feign.OrderFeignClient;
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
public class PaymentService {

    @Autowired
    private OrderFeignClient orderFeignClient;

    private final AtomicLong paymentIdGenerator = new AtomicLong(1);
    private final AtomicLong refundIdGenerator = new AtomicLong(1);
    private final Map<Long, Payment> paymentMap = new ConcurrentHashMap<>();
    private final Map<Long, Refund> refundMap = new ConcurrentHashMap<>();

    public PaymentService() {
        initMockData();
    }

    private void initMockData() {
        LocalDateTime now = LocalDateTime.now();
        Payment payment1 = new Payment(1L, "PAY20240101001", 1L, 1001L, new BigDecimal("99.00"),
                PaymentMethod.ALIPAY, PaymentStatus.SUCCESS, now, now.plusMinutes(5), BigDecimal.ZERO);
        Payment payment2 = new Payment(2L, "PAY20240101002", 2L, 1002L, new BigDecimal("199.00"),
                PaymentMethod.WECHAT, PaymentStatus.PENDING, now, null, null);
        Payment payment3 = new Payment(3L, "PAY20240101003", 3L, 1001L, new BigDecimal("299.00"),
                PaymentMethod.CARD, PaymentStatus.SUCCESS, now, now.plusMinutes(3), BigDecimal.ZERO);
        paymentMap.put(1L, payment1);
        paymentMap.put(2L, payment2);
        paymentMap.put(3L, payment3);
        paymentIdGenerator.set(4);
    }

    public Payment createPayment(Long orderId, Long userId, BigDecimal amount, String methodStr) {
        if (orderId == null || userId == null || amount == null || methodStr == null) {
            throw new IllegalArgumentException("参数不能为空");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额必须大于0");
        }

        PaymentMethod method;
        try {
            method = PaymentMethod.valueOf(methodStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("不支持的支付方式");
        }

        Long id = paymentIdGenerator.getAndIncrement();
        String paymentNo = "PAY" + System.currentTimeMillis();
        Payment payment = new Payment(id, paymentNo, orderId, userId, amount, method,
                PaymentStatus.PENDING, LocalDateTime.now(), null, null);
        paymentMap.put(id, payment);
        return payment;
    }

    public Payment getPaymentById(Long id) {
        return paymentMap.get(id);
    }

    public List<Payment> getPaymentsByUserId(Long userId) {
        List<Payment> result = new ArrayList<>();
        for (Payment payment : paymentMap.values()) {
            if (payment.getUserId().equals(userId)) {
                result.add(payment);
            }
        }
        return result;
    }

    public Payment processPayment(Long paymentId) {
        Payment payment = paymentMap.get(paymentId);
        if (payment == null) {
            throw new RuntimeException("支付订单不存在");
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new RuntimeException("只能处理待支付状态的订单");
        }

        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPayTime(LocalDateTime.now());

        try {
            orderFeignClient.updateOrderStatus(payment.getOrderId(), 1);
        } catch (Exception e) {
            payment.setStatus(PaymentStatus.FAILED);
            throw new RuntimeException("订单状态更新失败: " + e.getMessage());
        }

        return payment;
    }

    public boolean cancelPayment(Long paymentId) {
        Payment payment = paymentMap.get(paymentId);
        if (payment == null) {
            return false;
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return false;
        }
        payment.setStatus(PaymentStatus.CANCELLED);
        return true;
    }

    public Refund createRefund(Long paymentId, BigDecimal amount) {
        Payment payment = paymentMap.get(paymentId);
        if (payment == null) {
            throw new RuntimeException("支付订单不存在");
        }
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new RuntimeException("只能对已支付的订单发起退款");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("退款金额必须大于0");
        }
        if (amount.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("退款金额不能超过支付金额");
        }

        Long id = refundIdGenerator.getAndIncrement();
        String refundNo = "REF" + System.currentTimeMillis();
        Refund refund = new Refund(id, refundNo, paymentId, payment.getOrderId(), amount, "SUCCESS", LocalDateTime.now());
        refundMap.put(id, refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundAmount(payment.getRefundAmount() != null ?
                payment.getRefundAmount().add(amount) : amount);

        try {
            orderFeignClient.updateOrderStatus(payment.getOrderId(), 2);
        } catch (Exception e) {
            throw new RuntimeException("订单状态更新失败: " + e.getMessage());
        }

        return refund;
    }

    public Refund getRefundById(Long id) {
        return refundMap.get(id);
    }

}
