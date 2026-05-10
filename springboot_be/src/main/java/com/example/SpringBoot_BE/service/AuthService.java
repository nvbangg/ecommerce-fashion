package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.config.FirebaseConfig;
import com.example.SpringBoot_BE.dto.request.auth.*;
import com.example.SpringBoot_BE.dto.response.auth.AuthResponse;
import com.example.SpringBoot_BE.dto.response.user.UserResponse;
import com.example.SpringBoot_BE.model.*;
import com.example.SpringBoot_BE.repository.*;
import com.example.SpringBoot_BE.config.JwtUtils;
import com.example.SpringBoot_BE.util.EmailTemplateBuilder;
import com.example.SpringBoot_BE.util.SendMail;
import com.google.firebase.auth.*;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final FirebaseConfig firebaseConfig;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final SendMail sendMail;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // ----------------------------------------------------------------
    private UserResponse toResponse(User user) {
        String roleName = roleRepository.findById(user.getRoleId()).map(Role::getName).orElse(null);

        return UserResponse.builder().id(user.getId().toHexString()).fullName(user.getFullName()).email(user.getEmail()).phone(user.getPhone()).address(user.getAddress()).avatarUrl(user.getAvatarUrl()).roleName(roleName).hourlyRate(user.getHourlyRate()).build();
    }

    // ----------------------------------------------------------------
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            throw new RuntimeException("Email already exists");
        }

        Role role = roleRepository.findByName("USER").orElseThrow(() -> new RuntimeException("Role 'USER' not found"));

        User user = new User();
        user.setFullName(req.getFullName());
        user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRoleId(role.getId());
        userRepository.save(user);

        return AuthResponse.builder().message("Register success").build();
    }

    // ----------------------------------------------------------------
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmail(req.getEmail()).orElseThrow(() -> new RuntimeException("User not found"));
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new RuntimeException("Wrong password");
        }

        Role role = roleRepository.findById(user.getRoleId()).orElseThrow(() -> new RuntimeException("Role not found"));

        String access = jwtUtils.generateAccessToken(user.getId().toHexString(), role.getName());
        String refresh = jwtUtils.generateRefreshToken(user.getId().toHexString(), role.getName());

        return AuthResponse.builder().message("Login success")

                .accessToken(access).refreshToken(refresh).build();
    }

    // ----------------------------------------------------------------
    public AuthResponse socialLogin(SocialLoginRequest req) {
        firebaseConfig.initialize();
        try {
            FirebaseToken decoded = FirebaseAuth.getInstance().verifyIdToken(req.getIdToken());
            String uid = decoded.getUid();
            String email = decoded.getEmail();
            String fullName = Optional.ofNullable(decoded.getClaims().get("name")).map(Object::toString).orElse(null);
            String avatar = Optional.ofNullable(decoded.getClaims().get("picture")).map(Object::toString).orElse(null);

            User user = userRepository.findBySocialProviderAndSocialId(req.getProvider(), uid).orElseGet(() -> {
                if (email != null) {
                    Optional<User> existing = userRepository.findByEmail(email);
                    if (existing.isPresent()) {
                        User exist = existing.get();
                        exist.setSocialProvider(req.getProvider());
                        exist.setSocialId(uid);
                        exist.setFullName(fullName);
                        exist.setAvatarUrl(avatar);
                        return userRepository.save(exist);
                    }
                }
                Role role = roleRepository.findByName("USER").orElseThrow(() -> new RuntimeException("Role 'USER' not found"));
                User u = new User();
                u.setSocialProvider(req.getProvider());
                u.setSocialId(uid);
                u.setEmail(email);
                u.setFullName(fullName);
                u.setAvatarUrl(avatar);
                u.setRoleId(role.getId());
                return userRepository.save(u);
            });

            Role role = roleRepository.findById(user.getRoleId()).orElseThrow(() -> new RuntimeException("Role not found"));

            String access = jwtUtils.generateAccessToken(user.getId().toHexString(), role.getName());
            String refresh = jwtUtils.generateRefreshToken(user.getId().toHexString(), role.getName());

            return AuthResponse.builder().message("Social login success")

                    .accessToken(access).refreshToken(refresh).build();

        } catch (FirebaseAuthException e) {
            throw new RuntimeException("Invalid Firebase token", e);
        }
    }

    // ----------------------------------------------------------------
    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtUtils.validateJwtToken(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }

        ObjectId userId = new ObjectId(jwtUtils.getUserIdFromJwtToken(refreshToken));
        String roleName = jwtUtils.getRoleFromJwtToken(refreshToken);

        String newAccess = jwtUtils.generateAccessToken(userId.toHexString(), roleName);
        String newRefresh = jwtUtils.generateRefreshToken(userId.toHexString(), roleName);

        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        return AuthResponse.builder().message("Token refreshed")

                .accessToken(newAccess).refreshToken(newRefresh).build();
    }

    // ----------------------------------------------------------------
    public String forgotPassword(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

        String token = UUID.randomUUID().toString();
        PasswordResetToken reset = PasswordResetToken.builder().token(token).userId(user.getId()).expiryDate(LocalDateTime.now().plusMinutes(10)).build();
        passwordResetTokenRepository.save(reset);

        String link = "http://localhost:3000/auth/reset-password?token=" + token;
        String name = Optional.ofNullable(user.getFullName()).filter(s -> !s.isEmpty()).orElse(email.split("@")[0]);

        String html = EmailTemplateBuilder.build(name, "Reset Your Password", """
                <p>We received a request to <b style='color:#3182CE;'>reset your password</b>.</p>
                <p>Click the button below to continue.</p>
                <p style='color:#E53E3E;font-weight:bold;'>⚠️ Do not share this link with anyone.</p>
                """, "Reset Password", link);

        boolean sent = sendMail.sendMail(email, "Trendify - Reset Password", html);

        if (!sent) {
            System.err.println("⚠️ Email could not be sent.");
        }

        return "Reset link sent";
    }

    // ----------------------------------------------------------------
    public String resetPassword(String token, String newPassword) {
        PasswordResetToken reset = passwordResetTokenRepository.findByToken(token).orElseThrow(() -> new RuntimeException("Invalid token"));
        if (reset.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Token expired");
        }

        User user = userRepository.findById(reset.getUserId()).orElseThrow(() -> new RuntimeException("User not found"));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        passwordResetTokenRepository.delete(reset);
        return "Password reset successful";
    }
}
