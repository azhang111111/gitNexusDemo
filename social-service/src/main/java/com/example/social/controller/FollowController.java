package com.example.social.controller;

import com.example.social.dto.FollowRequest;
import com.example.social.entity.Follow;
import com.example.social.service.FollowService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/follows")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PostMapping
    public Follow follow(@RequestBody FollowRequest req) {
        return followService.follow(req);
    }

    @DeleteMapping
    public Map<String, Object> unfollow(@RequestParam Long followerId,
                                         @RequestParam Long followingId) {
        return followService.unfollow(followerId, followingId);
    }

    @GetMapping("/followers/{userId}")
    public Map<String, Object> getFollowers(@PathVariable Long userId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return followService.getFollowers(userId, page, size);
    }

    @GetMapping("/following/{userId}")
    public Map<String, Object> getFollowing(@PathVariable Long userId,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return followService.getFollowing(userId, page, size);
    }

    @GetMapping("/check")
    public Map<String, Object> checkFollow(@RequestParam Long followerId,
                                            @RequestParam Long followingId) {
        return followService.checkFollow(followerId, followingId);
    }

    @GetMapping("/stats/{userId}")
    public Map<String, Object> getFollowStats(@PathVariable Long userId) {
        return followService.getFollowStats(userId);
    }
}
