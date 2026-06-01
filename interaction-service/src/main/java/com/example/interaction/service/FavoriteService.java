package com.example.interaction.service;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.entity.Comment;
import com.example.interaction.entity.Favorite;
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
public class FavoriteService {

    private static final Logger logger = LoggerFactory.getLogger(FavoriteService.class);

    @Autowired
    private PostFeignClient postFeignClient;

    private final ConcurrentHashMap<String, Favorite> favMap = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(3);

    public FavoriteService() {
        LocalDateTime now = LocalDateTime.now();
        Favorite f1 = new Favorite(1L, 1L, 2L, now);
        Favorite f2 = new Favorite(2L, 2L, 3L, now);
        favMap.put("1:2", f1);
        favMap.put("2:3", f2);
    }

    public Favorite addFavorite(Long userId, Long postId) {
        String key = userId + ":" + postId;
        Favorite existing = favMap.get(key);
        if (existing != null) {
            return existing;
        }
        Favorite fav = new Favorite();
        fav.setId(idGenerator.getAndIncrement());
        fav.setUserId(userId);
        fav.setPostId(postId);
        fav.setCreateTime(LocalDateTime.now());
        Favorite result = favMap.putIfAbsent(key, fav);
        if (result == null) {
            result = fav;
            try {
                postFeignClient.updatePostStats(postId, statsMap("collectCount", 1));
            } catch (Exception e) {
                logger.warn("Feign调用失败: " + e.getMessage());
            }
        }
        return result;
    }

    public Map<String, Boolean> removeFavorite(Long userId, Long postId) {
        String key = userId + ":" + postId;
        favMap.remove(key);
        try {
            postFeignClient.updatePostStats(postId, statsMap("collectCount", -1));
        } catch (Exception e) {
            logger.warn("Feign调用失败: " + e.getMessage());
        }
        return Collections.singletonMap("success", true);
    }

    public CommentListResponse getUserFavorites(Long userId, int page, int size) {
        List<Favorite> filtered = favMap.values().stream()
                .filter(f -> f.getUserId().equals(userId))
                .collect(Collectors.toList());
        long total = filtered.size();
        int from = (page - 1) * size;
        int to = Math.min(from + size, filtered.size());
        List<Favorite> pageList = filtered.subList(Math.min(from, filtered.size()), to);
        return new CommentListResponse(
                pageList.stream().map(f -> {
                    Comment c = new Comment();
                    c.setId(f.getId());
                    c.setUserId(f.getUserId());
                    c.setPostId(f.getPostId());
                    c.setCreateTime(f.getCreateTime());
                    return c;
                }).collect(Collectors.toList()),
                total, page, size);
    }

    public Map<String, Boolean> checkFavorited(Long userId, Long postId) {
        String key = userId + ":" + postId;
        return Collections.singletonMap("favorited", favMap.containsKey(key));
    }

    private Map<String, Object> statsMap(String field, int delta) {
        Map<String, Object> map = new HashMap<>();
        map.put("field", field);
        map.put("delta", delta);
        return map;
    }
}
