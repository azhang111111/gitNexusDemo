package com.example.user.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String email;

    private String phone;

    private String avatar;

    private Integer status;

    private String bio = "";

    private Integer postCount = 0;

    private Integer followerCount = 0;

    private Integer followingCount = 0;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
