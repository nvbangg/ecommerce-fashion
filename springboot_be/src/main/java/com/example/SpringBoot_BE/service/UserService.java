package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.response.user.UserResponse;
import com.example.SpringBoot_BE.dto.request.user.UserChangePasswordRequest;
import com.example.SpringBoot_BE.dto.request.user.UserUpdateAvatarRequest;
import com.example.SpringBoot_BE.dto.request.user.UserUpdateProfileRequest;
import com.example.SpringBoot_BE.model.Role;
import com.example.SpringBoot_BE.model.User;
import com.example.SpringBoot_BE.repository.RoleRepository;
import com.example.SpringBoot_BE.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;

    // =====================================================
    // 🧱 Helper: map User → UserResponse
    // =====================================================
    private UserResponse toResponse(User user) {
        String roleName = roleRepo.findById(user.getRoleId())
                .map(Role::getName)
                .orElse(null);

        return UserResponse.builder()
                .id(user.getId().toHexString())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .address(user.getAddress())
                .avatarUrl(user.getAvatarUrl())
                .roleName(roleName)
                .hourlyRate(user.getHourlyRate())
                .build();
    }

    // =====================================================
    // 👤 Get user by ID
    // =====================================================
    public Optional<UserResponse> getUserById(String userIdHex) {
        ObjectId userId = new ObjectId(userIdHex);
        return userRepo.findById(userId).map(this::toResponse);
    }

    // =====================================================
    // ❌ Delete user
    // =====================================================
    public void delete(String userIdHex) {
        userRepo.deleteById(new ObjectId(userIdHex));
    }

    // =====================================================
    // 🔑 Change password
    // =====================================================
    public void changePassword(String userIdHex, UserChangePasswordRequest req) {
        ObjectId userId = new ObjectId(userIdHex);
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepo.save(user);
    }

    // =====================================================
    // 🪪 Update profile
    // =====================================================
    public Optional<UserResponse> updateProfile(String userIdHex, UserUpdateProfileRequest req) {
        ObjectId userId = new ObjectId(userIdHex);
        return userRepo.findById(userId).map(existing -> {
            existing.setFullName(req.getFullName());
            existing.setPhone(req.getPhone());
            existing.setAddress(req.getAddress());
            return toResponse(userRepo.save(existing));
        });
    }

    // =====================================================
    // 📃 Get all users (filter + search)
    // =====================================================
    public Page<UserResponse> getAllUsers(String keyword, String roleIdHex, Pageable pageable) {
        Page<User> users;

        // Convert roleId if not null
        ObjectId roleId = (roleIdHex != null && !roleIdHex.isEmpty())
                ? new ObjectId(roleIdHex)
                : null;

        if (roleId != null && (keyword == null || keyword.isEmpty())) {
            users = userRepo.findByRoleIdOrderByCreatedAtDesc(roleId, pageable);
        } else if (roleId != null && keyword != null && !keyword.isEmpty()) {
            users = userRepo.findByRoleIdAndEmailContainingIgnoreCaseOrRoleIdAndFullNameContainingIgnoreCaseOrderByCreatedAtDesc(
                    roleId, keyword, roleId, keyword, pageable
            );
        } else if (keyword != null && !keyword.isEmpty()) {
            users = userRepo.findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCaseOrderByCreatedAtDesc(keyword, keyword, pageable);
        } else {
            users = userRepo.findAll(pageable);
        }

        return users.map(this::toResponse);
    }

    // =====================================================
    // 🖼️ Update avatar
    // =====================================================
    public Optional<UserResponse> updateAvatar(String userIdHex, UserUpdateAvatarRequest req) {
        ObjectId userId = new ObjectId(userIdHex);
        return userRepo.findById(userId).map(user -> {
            user.setAvatarUrl(req.getAvatarUrl());
            return toResponse(userRepo.save(user));
        });
    }
}
