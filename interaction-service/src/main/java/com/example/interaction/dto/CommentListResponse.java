package com.example.interaction.dto;

import com.example.interaction.entity.Comment;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommentListResponse {
    private List<Comment> records;
    private long total;
    private int page;
    private int size;
}
