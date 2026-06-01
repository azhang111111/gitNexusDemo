package com.example.social.dto;

import lombok.Data;

@Data
public class UserStatsUpdateRequest {
    private String field;
    private Integer delta;
}
