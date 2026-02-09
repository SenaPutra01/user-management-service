package senadev.usermanagement.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import senadev.usermanagement.dto.CreateUserRequest;
import senadev.usermanagement.dto.UpdatePasswordRequest;
import senadev.usermanagement.entity.*;
import senadev.usermanagement.repository.*;
import senadev.usermanagement.util.Md5Util;

import java.time.*;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final StringRedisTemplate redis;
    private final EventPublisher publisher;

    public void create(CreateUserRequest req, UUID adminId) {

        String roleCacheKey = "USER_ROLE:" + adminId;
        String roleName = redis.opsForValue().get(roleCacheKey);
        if (roleName != null && !roleName.isBlank()) {
            System.out.println("[UserService] Found caller role in Redis: " + roleName + " for callerId=" + adminId);
        } else {
            var adminUser = userRepo.findById(adminId)
                    .orElseThrow(() -> new RuntimeException("Admin user tidak ditemukan"));
            var adminRole = adminUser.getRole();
            roleName = adminRole != null ? adminRole.getRoleName() : null;
            if (roleName != null) {
                redis.opsForValue().set(roleCacheKey, roleName, Duration.ofHours(1));
                System.out.println(
                        "[UserService] Cached caller role '" + roleName + "' in Redis for callerId=" + adminId);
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

        if (req.getUserName() == null || req.getUserName().trim().isEmpty()) {
            throw new IllegalArgumentException("Username tidak boleh kosong");
        }
        if (req.getPassword() == null || req.getPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password tidak boleh kosong");
        }
        if (req.getEmail() == null || req.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email tidak boleh kosong");
        }

        if (userRepo.findByUserName(req.getUserName()).isPresent()) {
            throw new IllegalArgumentException("Username '" + req.getUserName() + "' sudah terdaftar");
        }

        boolean emailExists = userRepo.findAll().stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(req.getEmail()));
        if (emailExists) {
            throw new IllegalArgumentException("Email '" + req.getEmail() + "' sudah terdaftar");
        }

        Role role = roleRepo.findById(req.getRoleId())
                .orElseThrow(
                        () -> new IllegalArgumentException("Role dengan ID " + req.getRoleId() + " tidak ditemukan"));

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setFullName(req.getFullName());
        user.setUserName(req.getUserName());
        user.setEmail(req.getEmail());
        user.setPassword(Md5Util.hash(req.getPassword()));
        user.setRole(role);
        user.setCreatedAt(LocalDateTime.now());

        userRepo.save(user);

        publisher.publish(user, adminId);
    }

    public void updatePassword(UUID userId, UpdatePasswordRequest req) {
        if (req.getOldPassword() == null || req.getOldPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password lama tidak boleh kosong");
        }
        if (req.getNewPassword() == null || req.getNewPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password baru tidak boleh kosong");
        }

        User user = userRepo.findById(userId).orElseThrow(() -> new RuntimeException("User tidak ditemukan"));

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
