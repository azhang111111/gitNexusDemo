package com.example.mall.service;

import com.example.mall.entity.CartItem;
import com.example.mall.feign.OrderFeignClient;
import com.example.mall.feign.PackageFeignClient;
import com.example.mall.feign.PaymentFeignClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
public class MallService {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderFeignClient orderFeignClient;

    @Autowired
    private PackageFeignClient packageFeignClient;

    @Autowired
    private PaymentFeignClient paymentFeignClient;

    public BigDecimal calculateCartTotal(Long userId) {
        List<CartItem> cartItems = cartService.getCartByUserId(userId);
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            BigDecimal itemTotal = item.getPrice().multiply(new BigDecimal(item.getQuantity()));
            total = total.add(itemTotal);
        }
        return total;
    }

    public Map<String, Object> submitOrderFromCart(Long userId, List<Long> cartItemIds) {
        List<CartItem> cartItems = cartService.getCartByUserId(userId);
        List<CartItem> selectedItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            if (cartItemIds.contains(item.getId())) {
                selectedItems.add(item);
            }
        }

        if (selectedItems.isEmpty()) {
            throw new RuntimeException("请选择要购买的商品");
        }

        List<Map<String, Object>> createdOrders = new ArrayList<>();
        for (CartItem item : selectedItems) {
            for (int i = 0; i < item.getQuantity(); i++) {
                Map<String, Object> order = orderFeignClient.createOrder(userId, item.getPackageId());
                createdOrders.add(order);
            }
        }

        cartItemIds.forEach(itemId -> cartService.removeFromCart(userId, itemId));

        Map<String, Object> result = new HashMap<>();
        result.put("orders", createdOrders);
        result.put("totalAmount", calculateCartTotal(userId));
        return result;
    }

    public Map<String, Object> submitSingleOrder(Long userId, Long packageId) {
        Map<String, Object> order = orderFeignClient.createOrder(userId, packageId);
        Map<String, Object> result = new HashMap<>();
        result.put("order", order);
        return result;
    }

    public Map<String, Object> payOrder(Long orderId) {
        Map<String, Object> result = orderFeignClient.updateOrderStatus(orderId, 1);
        return result;
    }

    public Map<String, Object> createPayment(Long orderId, Long userId, BigDecimal amount, String method) {
        return paymentFeignClient.createPayment(orderId, userId, amount, method);
    }

    public Map<String, Object> processPayment(Long paymentId) {
        return paymentFeignClient.processPayment(paymentId);
    }

    public Map<String, Object> cancelPayment(Long paymentId) {
        return paymentFeignClient.cancelPayment(paymentId);
    }

    public Map<String, Object> createRefund(Long paymentId, BigDecimal amount) {
        return paymentFeignClient.createRefund(paymentId, amount);
    }

}
