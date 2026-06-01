package com.example.interaction.controller;

import com.example.interaction.dto.CommentListResponse;
import com.example.interaction.entity.Favorite;
import com.example.interaction.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @PostMapping
    public Favorite addFavorite(@RequestBody Map<String, Long> body) {
        return favoriteService.addFavorite(body.get("userId"), body.get("postId"));
    }

    @DeleteMapping
    public Map<String, Boolean> removeFavorite(@RequestParam Long userId,
                                               @RequestParam Long postId) {
        return favoriteService.removeFavorite(userId, postId);
    }

    @GetMapping("/user/{userId}")
    public CommentListResponse getUserFavorites(@PathVariable Long userId,
                                                @RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return favoriteService.getUserFavorites(userId, page, size);
    }

    @GetMapping("/check")
    public Map<String, Boolean> checkFavorited(@RequestParam Long userId,
                                               @RequestParam Long postId) {
        return favoriteService.checkFavorited(userId, postId);
    }
}
