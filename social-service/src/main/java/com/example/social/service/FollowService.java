package com.example.social.service;

import com.example.social.dto.FollowRequest;
import com.example.social.entity.Follow;
import com.example.social.feign.UserFeignClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class FollowService {

    private static final Logger logger = LoggerFactory.getLogger(FollowService.class);

    private final UserFeignClient userFeignClient;

    private final ConcurrentHashMap<String, Follow> followMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Follow> idMap = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(0);

    public FollowService(UserFeignClient userFeignClient) {
        this.userFeignClient = userFeignClient;
    }

    @PostConstruct
    public void init() {
        Follow f1 = new Follow(1L, 1L, 2L, LocalDateTime.now());
        Follow f2 = new Follow(2L, 1L, 3L, LocalDateTime.now());
        Follow f3 = new Follow(3L, 2L, 1L, LocalDateTime.now());
        putFollow(f1);
        putFollow(f2);
        putFollow(f3);
        idGenerator.set(3);
    }

    private void putFollow(Follow follow) {
        String key = follow.getFollowerId() + ":" + follow.getFollowingId();
        followMap.put(key, follow);
        idMap.put(follow.getId(), follow);
    }

    public Follow follow(FollowRequest req) {
        Long followerId = req.getFollowerId();
        Long followingId = req.getFollowingId();
        String key = followerId + ":" + followingId;
        Follow existing = followMap.get(key);
        if (existing != null) {
            return existing;
        }
        long id = idGenerator.incrementAndGet();
        Follow follow = new Follow(id, followerId, followingId, LocalDateTime.now());
        Follow result = followMap.putIfAbsent(key, follow);
        if (result == null) {
            idMap.put(id, follow);
            try {
                Map<String, Object> incFollowing = new HashMap<>();
                incFollowing.put("field", "followingCount");
                incFollowing.put("delta", 1);
                userFeignClient.updateUserStats(followerId, incFollowing);

                Map<String, Object> incFollower = new HashMap<>();
                incFollower.put("field", "followerCount");
                incFollower.put("delta", 1);
                userFeignClient.updateUserStats(followingId, incFollower);
            } catch (Exception e) {
                logger.warn("Feign调用失败: " + e.getMessage());
            }
            return follow;
        }
        return result;
    }

    public Map<String, Object> unfollow(Long followerId, Long followingId) {
        String key = followerId + ":" + followingId;
        Follow removed = followMap.remove(key);
        Map<String, Object> result = new HashMap<>();
        if (removed != null) {
            idMap.remove(removed.getId());
            result.put("success", true);
            try {
                Map<String, Object> decFollowing = new HashMap<>();
                decFollowing.put("field", "followingCount");
                decFollowing.put("delta", -1);
                userFeignClient.updateUserStats(followerId, decFollowing);

                Map<String, Object> decFollower = new HashMap<>();
                decFollower.put("field", "followerCount");
                decFollower.put("delta", -1);
                userFeignClient.updateUserStats(followingId, decFollower);
            } catch (Exception e) {
                logger.warn("Feign调用失败: " + e.getMessage());
            }
        } else {
            result.put("success", false);
        }
        return result;
    }

    public Map<String, Object> getFollowers(Long userId, int page, int size) {
        List<Follow> list = followMap.values().stream()
                .filter(f -> f.getFollowingId().equals(userId))
                .collect(Collectors.toList());
        return paginate(list, page, size);
    }

    public Map<String, Object> getFollowing(Long userId, int page, int size) {
        List<Follow> list = followMap.values().stream()
                .filter(f -> f.getFollowerId().equals(userId))
                .collect(Collectors.toList());
        return paginate(list, page, size);
    }

    private Map<String, Object> paginate(List<Follow> list, int page, int size) {
        int total = list.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);
        List<Follow> records = fromIndex < total ? list.subList(fromIndex, toIndex) : Collections.emptyList();
        Map<String, Object> result = new HashMap<>();
        result.put("records", records);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);
        return result;
    }

    public Map<String, Object> checkFollow(Long followerId, Long followingId) {
        String key = followerId + ":" + followingId;
        Map<String, Object> result = new HashMap<>();
        result.put("following", followMap.containsKey(key));
        return result;
    }

    public Map<String, Object> getFollowStats(Long userId) {
        long followerCount = followMap.values().stream()
                .filter(f -> f.getFollowingId().equals(userId))
                .count();
        long followingCount = followMap.values().stream()
                .filter(f -> f.getFollowerId().equals(userId))
                .count();
        Map<String, Object> result = new HashMap<>();
        result.put("followerCount", followerCount);
        result.put("followingCount", followingCount);
        return result;
    }
}
