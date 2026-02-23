package senadev.usermanagement.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import senadev.usermanagement.dto.CreateUserRequest;
import senadev.usermanagement.dto.UpdatePasswordRequest;
import senadev.usermanagement.entity.*;
import senadev.usermanagement.repository.*;
import senadev.usermanagement.util.Md5Util;

import java.time.*;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final StringRedisTemplate redis;
    private final EventPublisher publisher;

    @Transactional
    public void create(CreateUserRequest req, UUID adminId) {

        String roleCacheKey = "USER_ROLE:" + adminId;
        String roleName = redis.opsForValue().get(roleCacheKey);
        if (roleName != null && !roleName.isBlank()) {
            log.debug("[UserService] Found caller role in Redis: {} for callerId={}", roleName, adminId);
        } else {
            var adminUser = userRepo.findById(adminId)
                    .orElseThrow(() -> new RuntimeException("Admin user tidak ditemukan"));
            var adminRole = adminUser.getRole();
            roleName = adminRole != null ? adminRole.getRoleName() : null;
            if (roleName != null) {
                redis.opsForValue().set(roleCacheKey, roleName, Duration.ofHours(1));
                log.debug("[UserService] Cached caller role '{}' in Redis for callerId={}", roleName, adminId);
            }
        }

        boolean isAdmin = false;
        if (roleName != null) {
            String normalized = roleName.toUpperCase();
            if (normalized.startsWith("ROLE_")) {
                normalized = normalized.substring(5);
            }
            isAdmin = "ADMIN".equals(normalized);
        }
        if (!isAdmin) {
            throw new org.springframework.security.access.AccessDeniedException("Hanya user dengan role ADMIN");
        }

        if (userRepo.existsByUserName(req.getUserName())) {
            log.warn("Attempt to create user with duplicate username: {}", req.getUserName());
            throw new IllegalArgumentException("Username '" + req.getUserName() + "' sudah terdaftar");
        }

        if (userRepo.existsByEmailIgnoreCase(req.getEmail())) {
            log.warn("Attempt to create user with duplicate email: {}", req.getEmail());
            throw new IllegalArgumentException("Email '" + req.getEmail() + "' sudah terdaftar");
        }

        Role role = roleRepo.findById(req.getRoleId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role dengan ID " + req.getRoleId() + " tidak ditemukan"));

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFullName(req.getFullName());
        user.setUserName(req.getUserName());
        user.setEmail(req.getEmail());
        user.setPassword(Md5Util.hash(req.getPassword()));
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());

        try {
            userRepo.save(user);
            log.info("User created successfully: id={}, username={}, email={}",
                    user.getId(), user.getUserName(), user.getEmail());
        } catch (DataIntegrityViolationException e) {
            log.error("Race condition detected during user creation: {}", e.getMessage());

            if (userRepo.existsByUserName(req.getUserName())) {
                throw new IllegalArgumentException(
                        "Username '" + req.getUserName() + "' sudah terdaftar");
            }
            if (userRepo.existsByEmailIgnoreCase(req.getEmail())) {
                throw new IllegalArgumentException(
                        "Email '" + req.getEmail() + "' sudah terdaftar");
            }

            throw new IllegalArgumentException(
                    "Gagal membuat user: " + e.getMessage());
        }

        publisher.publish(user, adminId);
    }

    public void updatePassword(UUID userId, UpdatePasswordRequest req) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User tidak ditemukan"));

        String oldMd5 = Md5Util.hash(req.getOldPassword());
        if (!user.getPassword().equals(oldMd5)) {
            throw new IllegalArgumentException("Password lama tidak cocok");
        }

        String newMd5 = Md5Util.hash(req.getNewPassword());
        user.setPassword(newMd5);
        userRepo.save(user);

        redis.opsForValue().set("LOGIN:" + user.getUserName(), newMd5, Duration.ofHours(24));
    }

}
