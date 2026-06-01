package com.example.user.service;

import com.example.user.dto.LoginRequest;
import com.example.user.dto.LoginResponse;
import com.example.user.dto.RegisterRequest;
import com.example.user.entity.User;
import com.example.user.feign.OrderFeignClient;
import com.example.user.feign.PackageFeignClient;
import com.example.user.feign.PaymentFeignClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class UserService {

    @Autowired
    private OrderFeignClient orderFeignClient;

    @Autowired
    private PaymentFeignClient paymentFeignClient;

    @Autowired
    private PackageFeignClient packageFeignClient;

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, User> userMap = new ConcurrentHashMap<>();

    public UserService() {
        initMockData();
    }

    private void initMockData() {
        LocalDateTime now = LocalDateTime.now();
        User user1 = new User(1L, "user1", md5Encrypt("123456"), "用户1", "user1@example.com", "13800138000", null, 1, "", 0, 0, 0, now, now);
        User user2 = new User(2L, "user2", md5Encrypt("123456"), "用户2", "user2@example.com", "13800138001", null, 1, "", 0, 0, 0, now, now);
        User user3 = new User(3L, "user3", md5Encrypt("123456"), "用户3", "user3@example.com", "13800138002", null, 1, "", 0, 0, 0, now, now);
        userMap.put(1L, user1);
        userMap.put(2L, user2);
        userMap.put(3L, user3);
        idGenerator.set(4);
    }

    private String md5Encrypt(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5加密失败", e);
        }
    }

    public User register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().length() < 3 || request.getUsername().length() > 20) {
            throw new IllegalArgumentException("用户名长度必须在3-20个字符之间");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6 || request.getPassword().length() > 20) {
            throw new IllegalArgumentException("密码长度必须在6-20个字符之间");
        }

        for (User user : userMap.values()) {
            if (user.getUsername().equals(request.getUsername())) {
                throw new IllegalArgumentException("用户名已存在");
            }
            if (request.getEmail() != null && request.getEmail().equals(user.getEmail())) {
                throw new IllegalArgumentException("邮箱已被使用");
            }
        }

        Long id = idGenerator.getAndIncrement();
        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setId(id);
        user.setUsername(request.getUsername());
        user.setPassword(md5Encrypt(request.getPassword()));
        user.setNickname(request.getNickname() != null ? request.getNickname() : request.getUsername());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(1);
        user.setCreateTime(now);
        user.setUpdateTime(now);
        userMap.put(id, user);
        return user;
    }

    public LoginResponse login(LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null) {
            return LoginResponse.failure("用户名或密码不能为空");
        }

        User user = getUserByUsername(request.getUsername());
        if (user == null) {
            return LoginResponse.failure("用户不存在");
        }
        if (user.getStatus() != 1) {
            return LoginResponse.failure("用户已禁用");
        }
        if (!user.getPassword().equals(md5Encrypt(request.getPassword()))) {
            return LoginResponse.failure("密码错误");
        }

        return LoginResponse.success(user.getId(), user.getUsername(), user.getNickname());
    }

    public User getUserById(Long id) {
        return userMap.get(id);
    }

    public User getUserByUsername(String username) {
        for (User user : userMap.values()) {
            if (user.getUsername().equals(username)) {
                return user;
            }
        }
        return null;
    }

    public User updateUser(User user) {
        User existingUser = userMap.get(user.getId());
        if (existingUser == null) {
            return null;
        }

        if (user.getNickname() != null) {
            existingUser.setNickname(user.getNickname());
        }
        if (user.getEmail() != null) {
            for (User u : userMap.values()) {
                if (!u.getId().equals(user.getId()) && user.getEmail().equals(u.getEmail())) {
                    throw new IllegalArgumentException("邮箱已被使用");
                }
            }
            existingUser.setEmail(user.getEmail());
        }
        if (user.getPhone() != null) {
            existingUser.setPhone(user.getPhone());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar());
        }
        existingUser.setUpdateTime(LocalDateTime.now());
        return existingUser;
    }

    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMap.get(userId);
        if (user == null) {
            return false;
        }
        if (!user.getPassword().equals(md5Encrypt(oldPassword))) {
            return false;
        }
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 20) {
            return false;
        }
        user.setPassword(md5Encrypt(newPassword));
        user.setUpdateTime(LocalDateTime.now());
        return true;
    }

    public User updateProfile(Long id, String bio, String avatar) {
        User user = userMap.get(id);
        if (user != null) {
            if (bio != null) user.setBio(bio);
            if (avatar != null) user.setAvatar(avatar);
            user.setUpdateTime(LocalDateTime.now());
        }
        return user;
    }

    public Map<String, Object> updateUserStats(Long id, String field, Integer delta) {
        User user = userMap.get(id);
        if (user == null) return Collections.singletonMap("success", false);
        switch (field) {
            case "postCount": user.setPostCount(user.getPostCount() + delta); break;
            case "followerCount": user.setFollowerCount(user.getFollowerCount() + delta); break;
            case "followingCount": user.setFollowingCount(user.getFollowingCount() + delta); break;
        }
        return Collections.singletonMap("success", true);
    }

    public List<Map<String, Object>> getUserOrders(Long userId) {
        try {
            return orderFeignClient.getOrdersByUserId(userId);
        } catch (Exception e) {
            return null;
        }
    }

    public List<Map<String, Object>> getUserPayments(Long userId) {
        try {
            return paymentFeignClient.getPaymentsByUserId(userId);
        } catch (Exception e) {
            return null;
        }
    }

    public List<Map<String, Object>> getUserPurchasedPackages(Long userId) {
        List<Map<String, Object>> orders = getUserOrders(userId);
        if (orders == null || orders.isEmpty()) {
            return new ArrayList<>();
        }

        List<Map<String, Object>> purchasedPackages = new ArrayList<>();
        for (Map<String, Object> order : orders) {
            Integer status = (Integer) order.get("status");
            if (status != null && status >= 1) {
                Long packageId = ((Number) order.get("packageId")).longValue();
                try {
                    Map<String, Object> pkg = packageFeignClient.getPackageById(packageId);
                    if (pkg != null && !pkg.isEmpty()) {
                        Map<String, Object> purchased = new HashMap<>(pkg);
                        purchased.put("orderId", order.get("id"));
                        purchased.put("orderNo", order.get("orderNo"));
                        purchased.put("orderStatus", order.get("status"));
                        purchased.put("createTime", order.get("createTime"));
                        purchasedPackages.add(purchased);
                    }
                } catch (Exception e) {
                    continue;
                }
            }
        }
        return purchasedPackages;
    }

}
