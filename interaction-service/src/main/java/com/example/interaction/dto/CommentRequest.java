package com.example.interaction.dto;

import lombok.Data;

@Data
public class CommentRequest {
    private Long postId;
    private Long userId;
    private Long parentId;
    private Long replyToUserId;
    private String content;
}
