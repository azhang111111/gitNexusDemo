package com.example.interaction.controller;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.dto.CommentRequest;
import com.example.interaction.entity.Comment;
import com.example.interaction.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @PostMapping
    public Comment createComment(@RequestBody CommentRequest request) {
        return commentService.createComment(request);
    }

    @GetMapping("/post/{postId}")
    public CommentListResponse getCommentsByPostId(@PathVariable Long postId,
                                                    @RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size) {
        return commentService.getCommentsByPostId(postId, page, size);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteComment(@PathVariable Long id,
                                             @RequestParam Long userId) {
        return commentService.deleteComment(id, userId);
    }

    @PutMapping("/{id}/like-count")
    public Map<String, Object> updateCommentLikeCount(@PathVariable Long id,
                                                       @RequestBody Map<String, Object> body) {
        Integer delta = ((Number) body.get("delta")).intValue();
        commentService.updateCommentLikeCount(id, delta);
        return Collections.singletonMap("success", true);
    }
}
