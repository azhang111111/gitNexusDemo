package com.example.mall.service;

import com.example.mall.entity.CartItem;
import com.example.mall.feign.PackageFeignClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class CartService {

    @Autowired
    private PackageFeignClient packageFeignClient;

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, CartItem> cartMap = new ConcurrentHashMap<>();

    public List<CartItem> getCartByUserId(Long userId) {
        List<CartItem> result = new ArrayList<>();
        for (CartItem item : cartMap.values()) {
            if (item.getUserId().equals(userId)) {
                result.add(item);
            }
        }
        return result;
    }

    public CartItem addToCart(Long userId, Long packageId, Integer quantity) {
        Map<String, Object> packageInfo = packageFeignClient.getPackageById(packageId);
        if (packageInfo == null || packageInfo.isEmpty()) {
            throw new RuntimeException("套餐包不存在");
        }

        for (CartItem item : cartMap.values()) {
            if (item.getUserId().equals(userId) && item.getPackageId().equals(packageId)) {
                item.setQuantity(item.getQuantity() + quantity);
                return item;
            }
        }

        Long id = idGenerator.getAndIncrement();
        CartItem cartItem = new CartItem(
                id,
                userId,
                packageId,
                (String) packageInfo.get("name"),
                new BigDecimal(packageInfo.get("price").toString()),
                quantity,
                LocalDateTime.now()
        );
        cartMap.put(id, cartItem);
        return cartItem;
    }

    public boolean removeFromCart(Long userId, Long cartItemId) {
        CartItem item = cartMap.get(cartItemId);
        if (item != null && item.getUserId().equals(userId)) {
            cartMap.remove(cartItemId);
            return true;
        }
        return false;
    }

    public boolean clearCart(Long userId) {
        List<CartItem> items = getCartByUserId(userId);
        for (CartItem item : items) {
            cartMap.remove(item.getId());
        }
        return true;
    }

    public boolean updateCartItemQuantity(Long userId, Long cartItemId, Integer quantity) {
        CartItem item = cartMap.get(cartItemId);
        if (item != null && item.getUserId().equals(userId)) {
            item.setQuantity(quantity);
            return true;
        }
        return false;
    }

}
