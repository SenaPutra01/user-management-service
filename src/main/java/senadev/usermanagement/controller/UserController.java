package senadev.usermanagement.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import senadev.usermanagement.dto.ApiResponse;
import senadev.usermanagement.dto.CreateUserRequest;
import senadev.usermanagement.service.UserService;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import senadev.usermanagement.dto.UpdatePasswordRequest;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<ApiResponse<String>> create(@RequestBody CreateUserRequest req, Authentication auth) {
        try {
            userService.create(req, UUID.fromString(auth.getName()));
            return ResponseEntity.ok(ApiResponse.success("User berhasil dibuat dengan username: " + req.getUserName()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Input tidak valid: " + e.getMessage()));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(403).body(ApiResponse.error("Access denied: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(500).body(ApiResponse.error("Gagal membuat user: " + e.getMessage()));
        }
    }

    @PutMapping("/password")
    public ResponseEntity<ApiResponse<String>> updatePassword(@RequestBody UpdatePasswordRequest req,
            Authentication auth) {
        try {
            userService.updatePassword(UUID.fromString(auth.getName()), req);
            return ResponseEntity.ok(ApiResponse.success("Password berhasil diupdate"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Gagal update password: " + e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.status(500).body(ApiResponse.error("Gagal update password: " + e.getMessage()));
        }
    }
}
