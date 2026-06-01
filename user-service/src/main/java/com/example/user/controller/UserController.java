package com.example.user.controller;

import com.example.user.dto.LoginRequest;
import com.example.user.dto.LoginResponse;
import com.example.user.dto.RegisterRequest;
import com.example.user.entity.User;
import com.example.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping("/register")
    public User register(@RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        return userService.login(request);
    }

    @GetMapping("/{id}")
    public User getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PutMapping("/{id}")
    public User updateUser(@PathVariable Long id, @RequestBody User user) {
        user.setId(id);
        return userService.updateUser(user);
    }

    @PutMapping("/{id}/password")
    public Map<String, Object> changePassword(@PathVariable Long id,
                                               @RequestParam String oldPassword,
                                               @RequestParam String newPassword) {
        boolean success = userService.changePassword(id, oldPassword, newPassword);
        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("message", success ? "密码修改成功" : "密码修改失败");
        return result;
    }

    @GetMapping("/{id}/orders")
    public List<Map<String, Object>> getUserOrders(@PathVariable Long id) {
        return userService.getUserOrders(id);
    }

    @GetMapping("/{id}/payments")
    public List<Map<String, Object>> getUserPayments(@PathVariable Long id) {
        return userService.getUserPayments(id);
    }

    @GetMapping("/{id}/packages")
    public List<Map<String, Object>> getUserPurchasedPackages(@PathVariable Long id) {
        return userService.getUserPurchasedPackages(id);
    }

    @GetMapping("/{id}/profile")
    public ResponseEntity<?> getProfile(@PathVariable Long id) {
        User user = userService.getUserById(id);
        if (user == null) return ResponseEntity.notFound().build();
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("nickname", user.getNickname());
        profile.put("avatar", user.getAvatar());
        profile.put("bio", user.getBio());
        profile.put("postCount", user.getPostCount());
        profile.put("followerCount", user.getFollowerCount());
        profile.put("followingCount", user.getFollowingCount());
        profile.put("createTime", user.getCreateTime());
        return ResponseEntity.ok(profile);
    }

    @PutMapping("/{id}/profile")
    public ResponseEntity<?> updateProfile(@PathVariable Long id,
                                            @RequestBody Map<String, Object> body) {
        String bio = (String) body.get("bio");
        String avatar = (String) body.get("avatar");
        User user = userService.updateProfile(id, bio, avatar);
        if (user == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(user);
    }

    @PutMapping("/{id}/stats")
    public ResponseEntity<?> updateStats(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body) {
        String field = (String) body.get("field");
        Object deltaObj = body.get("delta");
        Integer delta = deltaObj instanceof Number ? ((Number) deltaObj).intValue() : null;
        if (field == null || delta == null) {
            return ResponseEntity.badRequest().body(Collections.singletonMap("error", "缺少field或delta"));
        }
        Map<String, Object> result = userService.updateUserStats(id, field, delta);
        return ResponseEntity.ok(result);
    }

}
