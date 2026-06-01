package com.example.post.dto;

import lombok.Data;

@Data
public class PostCreateRequest {
    private Long userId;
    private String title;
    private String content;
    private String images;
    private String tags;
    private String category;
}
