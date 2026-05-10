package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.user.UserChangePasswordRequest;
import com.example.SpringBoot_BE.dto.request.user.UserUpdateAvatarRequest;
import com.example.SpringBoot_BE.dto.request.user.UserUpdateProfileRequest;
import com.example.SpringBoot_BE.dto.response.user.UserResponse;
import com.example.SpringBoot_BE.service.UserService;
import com.example.SpringBoot_BE.util.UploadImage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UploadImage uploadImage;

    // 👥 GET all users (ADMIN only)
    @GetMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Page<UserResponse>> getAllUsers(@RequestParam(required = false) String keyword,
                                                          @RequestParam(required = false) String roleId,
                                                          Pageable pageable) {
        return ResponseEntity.ok(userService.getAllUsers(keyword, roleId, pageable));
    }

    // 🙍‍♂️ GET my profile (authenticated USER/EMPLOYEE/ADMIN)
    @GetMapping("/me")
    @PreAuthorize("hasAnyAuthority('USER','EMPLOYEE','ADMIN')")
    public ResponseEntity<UserResponse> getProfile() {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userService.getUserById(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 📝 UPDATE my profile (authenticated USER/EMPLOYEE/ADMIN)
    @PutMapping("/me")
    @PreAuthorize("hasAnyAuthority('USER','EMPLOYEE','ADMIN')")
    public ResponseEntity<UserResponse> updateProfile(@RequestBody UserUpdateProfileRequest req) {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return userService.updateProfile(userId, req)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 🖼️ UPDATE my avatar (authenticated USER/EMPLOYEE/ADMIN)
    @PutMapping("/me/avatar")
    @PreAuthorize("hasAnyAuthority('USER','EMPLOYEE','ADMIN')")
    public ResponseEntity<UserResponse> updateAvatar(@RequestParam("file") MultipartFile file) {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        String avatarUrl;
        try {
            avatarUrl = uploadImage.uploadImage(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return userService.updateAvatar(userId, new UserUpdateAvatarRequest(avatarUrl))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 🔐 CHANGE my password (authenticated USER/EMPLOYEE/ADMIN)
    @PutMapping("/me/password")
    @PreAuthorize("hasAnyAuthority('USER','EMPLOYEE','ADMIN')")
    public ResponseEntity<Void> changePassword(@RequestBody UserChangePasswordRequest req) {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        userService.changePassword(userId, req);
        return ResponseEntity.noContent().build();
    }

    // 🗑️ DELETE my account (authenticated USER)
    @DeleteMapping("/me")
    @PreAuthorize("hasAuthority('USER')")
    public ResponseEntity<Void> deleteAccount() {
        String userId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        userService.delete(userId);
        return ResponseEntity.noContent().build();
    }
}
