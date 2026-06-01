package com.example.post.controller;

import com.example.post.dto.PostCreateRequest;
import com.example.post.dto.PostListResponse;
import com.example.post.entity.Post;
import com.example.post.service.PostService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired
    private PostService postService;

    @PostMapping
    public Post createPost(@RequestBody PostCreateRequest request) {
        return postService.createPost(request);
    }

    @GetMapping("/{id}")
    public Post getPostById(@PathVariable Long id) {
        Post post = postService.getPostById(id);
        if (post == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    @GetMapping
    public PostListResponse listPosts(@RequestParam(required = false) Long userId,
                                       @RequestParam(required = false) String category,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(defaultValue = "1") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        return postService.listPosts(userId, category, keyword, page, size);
    }

    @PutMapping("/{id}")
    public Post updatePost(@PathVariable Long id, @RequestBody PostCreateRequest request) {
        Post post = postService.updatePost(id, request);
        if (post == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在");
        }
        return post;
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deletePost(@PathVariable Long id) {
        return postService.deletePost(id);
    }

    @PutMapping("/{id}/stats")
    public Map<String, Object> updateStats(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String field = (String) body.get("field");
        Integer delta = body.get("delta") != null ? ((Number) body.get("delta")).intValue() : 0;
        return postService.updateStats(id, field, delta);
    }
}
