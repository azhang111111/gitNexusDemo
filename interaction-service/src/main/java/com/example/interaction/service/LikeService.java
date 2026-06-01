package com.example.interaction.service;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.dto.LikeRequest;
import com.example.interaction.entity.Like;
import com.example.interaction.feign.PostFeignClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class LikeService {

    private static final Logger logger = LoggerFactory.getLogger(LikeService.class);

    @Autowired
    private PostFeignClient postFeignClient;

    private final ConcurrentHashMap<String, Like> likeMap = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(4);

    public LikeService() {
        LocalDateTime now = LocalDateTime.now();
        Like like1 = new Like(1L, 1L, "POST", 2L, now);
        Like like2 = new Like(2L, 2L, "POST", 1L, now);
        Like like3 = new Like(3L, 3L, "POST", 1L, now);
        likeMap.put("1:POST:2", like1);
        likeMap.put("2:POST:1", like2);
        likeMap.put("3:POST:1", like3);
    }

    public Like like(LikeRequest req) {
        String key = req.getUserId() + ":" + req.getTargetType() + ":" + req.getTargetId();
        Like existing = likeMap.get(key);
        if (existing != null) {
            return existing;
        }
        Like like = new Like();
        like.setId(idGenerator.getAndIncrement());
        like.setUserId(req.getUserId());
        like.setTargetType(req.getTargetType());
        like.setTargetId(req.getTargetId());
        like.setCreateTime(LocalDateTime.now());
        Like result = likeMap.putIfAbsent(key, like);
        if (result == null) {
            result = like;
            try {
                postFeignClient.updatePostStats(req.getTargetId(), statsMap("likeCount", 1));
            } catch (Exception e) {
                logger.warn("Feign调用失败: " + e.getMessage());
            }
        }
        return result;
    }

    public Map<String, Boolean> unlike(Long userId, String targetType, Long targetId) {
        String key = userId + ":" + targetType + ":" + targetId;
        likeMap.remove(key);
        try {
            postFeignClient.updatePostStats(targetId, statsMap("likeCount", -1));
        } catch (Exception e) {
            logger.warn("Feign调用失败: " + e.getMessage());
        }
        return Collections.singletonMap("success", true);
    }

    public Map<String, Long> getLikeCount(String targetType, Long targetId) {
        long count = likeMap.values().stream()
                .filter(l -> l.getTargetType().equals(targetType) && l.getTargetId().equals(targetId))
                .count();
        return Collections.singletonMap("count", count);
    }

    public Map<String, Boolean> checkLiked(Long userId, String targetType, Long targetId) {
        String key = userId + ":" + targetType + ":" + targetId;
        return Collections.singletonMap("liked", likeMap.containsKey(key));
    }

    public CommentListResponse getUserLikes(Long userId, int page, int size) {
        List<Like> filtered = likeMap.values().stream()
                .filter(l -> l.getUserId().equals(userId))
                .collect(Collectors.toList());
        long total = filtered.size();
        int from = (page - 1) * size;
        int to = Math.min(from + size, filtered.size());
        List<Like> pageList = filtered.subList(Math.min(from, filtered.size()), to);
        CommentListResponse response = new CommentListResponse();
        response.setRecords(pageList.stream().map(l -> {
            com.example.interaction.entity.Comment c = new com.example.interaction.entity.Comment();
            c.setId(l.getId());
            c.setUserId(l.getUserId());
            c.setContent(l.getTargetType());
            c.setPostId(l.getTargetId());
            c.setCreateTime(l.getCreateTime());
            return c;
        }).collect(Collectors.toList()));
        response.setTotal(total);
        response.setPage(page);
        response.setSize(size);
        return response;
    }

    private Map<String, Object> statsMap(String field, int delta) {
        Map<String, Object> map = new HashMap<>();
        map.put("field", field);
        map.put("delta", delta);
        return map;
    }
}
