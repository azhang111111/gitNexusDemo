package com.example.post.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Post {

    private Long id;
    private Long userId;
    private String title;
    private String content;
    private String images;
    private String tags;
    private String category;
    private Integer status = 1;
    private Integer likeCount = 0;
    private Integer commentCount = 0;
    private Integer collectCount = 0;
    private Integer viewCount = 0;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

}
