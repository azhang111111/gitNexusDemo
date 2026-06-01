package com.example.mall.controller;

import com.example.mall.entity.CartItem;
import com.example.mall.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartService cartService;

    @GetMapping("/user/{userId}")
    public List<CartItem> getCart(@PathVariable Long userId) {
        return cartService.getCartByUserId(userId);
    }

    @PostMapping("/add")
    public CartItem addToCart(@RequestParam Long userId, @RequestParam Long packageId, @RequestParam(defaultValue = "1") Integer quantity) {
        return cartService.addToCart(userId, packageId, quantity);
    }

    @DeleteMapping("/item/{cartItemId}")
    public Map<String, Object> removeFromCart(@RequestParam Long userId, @PathVariable Long cartItemId) {
        boolean success = cartService.removeFromCart(userId, cartItemId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        return result;
    }

    @DeleteMapping("/user/{userId}")
    public Map<String, Object> clearCart(@PathVariable Long userId) {
        boolean success = cartService.clearCart(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        return result;
    }

    @PutMapping("/item/{cartItemId}/quantity")
    public Map<String, Object> updateQuantity(@RequestParam Long userId, @PathVariable Long cartItemId, @RequestParam Integer quantity) {
        boolean success = cartService.updateCartItemQuantity(userId, cartItemId, quantity);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        return result;
    }

}
