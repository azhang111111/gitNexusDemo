package com.example.interaction.controller;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.dto.LikeRequest;
import com.example.interaction.entity.Like;
import com.example.interaction.service.LikeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/likes")
public class LikeController {

    @Autowired
    private LikeService likeService;

    @PostMapping
    public Like like(@RequestBody LikeRequest request) {
        return likeService.like(request);
    }

    @DeleteMapping
    public Map<String, Boolean> unlike(@RequestParam Long userId,
                                       @RequestParam String targetType,
                                       @RequestParam Long targetId) {
        return likeService.unlike(userId, targetType, targetId);
    }

    @GetMapping("/count")
    public Map<String, Long> getLikeCount(@RequestParam String targetType,
                                          @RequestParam Long targetId) {
        return likeService.getLikeCount(targetType, targetId);
    }

    @GetMapping("/check")
    public Map<String, Boolean> checkLiked(@RequestParam Long userId,
                                           @RequestParam String targetType,
                                           @RequestParam Long targetId) {
        return likeService.checkLiked(userId, targetType, targetId);
    }

    @GetMapping("/user/{userId}")
    public CommentListResponse getUserLikes(@PathVariable Long userId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return likeService.getUserLikes(userId, page, size);
    }
}
