package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.dto.LoginRequestDto;
import com.criticast.criticast_backend.dto.RefreshTokenRequestDto;
import com.criticast.criticast_backend.dto.RegisterRequestDto;
import com.criticast.criticast_backend.service.AuthService;
import com.criticast.criticast_backend.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    public AuthController(AuthService authService, RefreshTokenService refreshTokenService) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(@Valid @RequestBody RegisterRequestDto dto) {
        return ResponseEntity.ok(authService.register(dto));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
        return ResponseEntity.ok(authService.login(dto));
    }

    // Exchange a valid refresh token for a new access token + rotated refresh token
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDto> refresh(@Valid @RequestBody RefreshTokenRequestDto dto) {
        return ResponseEntity.ok(refreshTokenService.rotate(dto.getRefreshToken()));
    }

    // Revoke the refresh token (logout)
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequestDto dto) {
        refreshTokenService.revoke(dto.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    // Verify email via token link (clicked from email)
    @GetMapping("/verify-email")
    public ResponseEntity<Map<String, String>> verifyEmail(@RequestParam String token) {
        authService.verifyEmail(token);
        return ResponseEntity.ok(Map.of("message", "Email verified successfully. You can now log in."));
    }

    // Resend verification email — authenticated, for users who didn't receive it
    @PostMapping("/resend-verification")
    public ResponseEntity<Map<String, String>> resendVerification(Authentication auth) {
        authService.resendVerification(auth.getName());
        return ResponseEntity.ok(Map.of("message", "Verification email sent."));
    }
}
