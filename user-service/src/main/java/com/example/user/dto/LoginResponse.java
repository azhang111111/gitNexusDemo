package com.example.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {

    private Boolean success;

    private String message;

    private Long userId;

    private String username;

    private String nickname;

    public static LoginResponse success(Long userId, String username, String nickname) {
        return new LoginResponse(true, "登录成功", userId, username, nickname);
    }

    public static LoginResponse failure(String message) {
        return new LoginResponse(false, message, null, null, null);
    }

}
