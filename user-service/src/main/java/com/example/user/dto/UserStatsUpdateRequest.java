package com.example.user.dto;

import lombok.Data;

@Data
public class UserStatsUpdateRequest {
    private String field;
    private Integer delta;
}
