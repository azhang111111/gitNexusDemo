package com.example.interaction.service;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.dto.CommentRequest;
import com.example.interaction.entity.Comment;
import com.example.interaction.feign.PostFeignClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private static final Logger logger = LoggerFactory.getLogger(CommentService.class);

    @Autowired
    private PostFeignClient postFeignClient;

    private final ConcurrentHashMap<Long, Comment> commentMap = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(4);

    public CommentService() {
        LocalDateTime now = LocalDateTime.now();
        Comment c1 = new Comment(1L, 1L, 2L, null, null, "好美！求链接", 0, 0, now);
        Comment c2 = new Comment(2L, 1L, 1L, 1L, 2L, "某宝搜轻熟风就有", 0, 0, now);
        Comment c3 = new Comment(3L, 2L, 3L, null, null, "干皮能用吗", 0, 0, now);
        commentMap.put(1L, c1);
        commentMap.put(2L, c2);
        commentMap.put(3L, c3);
    }

    public Comment createComment(CommentRequest req) {
        Comment comment = new Comment();
        comment.setId(idGenerator.getAndIncrement());
        comment.setPostId(req.getPostId());
        comment.setUserId(req.getUserId());
        comment.setParentId(req.getParentId());
        comment.setReplyToUserId(req.getReplyToUserId());
        comment.setContent(req.getContent());
        comment.setLikeCount(0);
        comment.setStatus(0);
        comment.setCreateTime(LocalDateTime.now());
        commentMap.put(comment.getId(), comment);
        try {
            postFeignClient.updatePostStats(req.getPostId(), statsMap("commentCount", 1));
        } catch (Exception e) {
            logger.warn("Feign调用失败: " + e.getMessage());
        }
        return comment;
    }

    public CommentListResponse getCommentsByPostId(Long postId, int page, int size) {
        List<Comment> allActive = commentMap.values().stream()
                .filter(c -> c.getPostId().equals(postId) && c.getStatus() == 0)
                .collect(Collectors.toList());

        // 一级评论（parentId 为 null）
        List<Comment> topLevel = allActive.stream()
                .filter(c -> c.getParentId() == null)
                .collect(Collectors.toList());

        // 分页一级评论
        long total = topLevel.size();
        int from = (page - 1) * size;
        int to = Math.min(from + size, topLevel.size());
        List<Comment> pagedTopLevel = topLevel.subList(Math.min(from, topLevel.size()), to);

        // 组装回复到一级评论
        List<Comment> result = new ArrayList<>();
        for (Comment parent : pagedTopLevel) {
            result.add(parent);
            List<Comment> replies = allActive.stream()
                    .filter(c -> parent.getId().equals(c.getParentId()))
                    .collect(Collectors.toList());
            result.addAll(replies);
        }

        return new CommentListResponse(result, total, page, size);
    }

    public Map<String, Object> deleteComment(Long id, Long userId) {
        Comment comment = commentMap.get(id);
        if (comment == null) {
            throw new RuntimeException("评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除");
        }
        comment.setStatus(1);
        try {
            postFeignClient.updatePostStats(comment.getPostId(), statsMap("commentCount", -1));
        } catch (Exception e) {
            logger.warn("Feign调用失败: " + e.getMessage());
        }
        return Collections.singletonMap("success", true);
    }

    public void updateCommentLikeCount(Long id, Integer delta) {
        Comment comment = commentMap.get(id);
        if (comment != null) {
            comment.setLikeCount(comment.getLikeCount() + delta);
        }
    }

    private Map<String, Object> statsMap(String field, int delta) {
        Map<String, Object> map = new HashMap<>();
        map.put("field", field);
        map.put("delta", delta);
        return map;
    }
}
