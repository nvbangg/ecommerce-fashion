package com.example.SpringBoot_BE.dto.request.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateProfileRequest {
    private String fullName;
    private String phone;
    private String address;
}
