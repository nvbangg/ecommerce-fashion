package com.example.SpringBoot_BE.dto.response.auth;

import com.example.SpringBoot_BE.dto.response.user.UserResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {
    private String message;
    private String accessToken;
    private String refreshToken;
}
