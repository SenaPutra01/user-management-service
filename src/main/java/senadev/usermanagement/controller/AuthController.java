package senadev.usermanagement.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import senadev.usermanagement.dto.*;
import senadev.usermanagement.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@RequestBody LoginRequest req) {
        try {
            TokenService.TokenPair tokenPair = authService.login(req.getUserName(), req.getPassword());
            LoginResponse response = new LoginResponse(
                    tokenPair.accessToken,
                    tokenPair.refreshToken,
                    tokenPair.accessTokenExpiration,
                    tokenPair.refreshTokenExpiration);
            return ResponseEntity.ok(ApiResponse.success("Login berhasil", response));
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(ApiResponse.error("Login gagal: " + e.getMessage()));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(@RequestBody RefreshTokenRequest req) {
        try {
            TokenService.TokenPair tokenPair = authService.refresh(req.getRefreshToken(), req.getUserId());
            LoginResponse response = new LoginResponse(
                    tokenPair.accessToken,
                    tokenPair.refreshToken,
                    tokenPair.accessTokenExpiration,
                    tokenPair.refreshTokenExpiration);
            return ResponseEntity.ok(ApiResponse.success("Token berhasil di-refresh", response));
        } catch (RuntimeException e) {
            return ResponseEntity.status(401).body(ApiResponse.error("Refresh gagal: " + e.getMessage()));
        }
    }
}