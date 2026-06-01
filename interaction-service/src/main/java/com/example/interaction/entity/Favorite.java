package com.example.interaction.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Favorite {

    private Long id;
    private Long userId;
    private Long postId;
    private LocalDateTime createTime;
}
