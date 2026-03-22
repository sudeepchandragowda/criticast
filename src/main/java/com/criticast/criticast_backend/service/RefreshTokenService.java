package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.entity.RefreshToken;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.repository.RefreshTokenRepository;
import com.criticast.criticast_backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final long REFRESH_TOKEN_DAYS = 30;

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    @Value("${app.jwt.expirationMinutes:120}")
    private long expirationMinutes;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public RefreshToken issue(User user) {
        // Revoke any existing active tokens for this user (single-session model)
        refreshTokenRepository.revokeAllActiveByUserId(user.getId());

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setToken(UUID.randomUUID().toString());
        rt.setExpiresAt(LocalDateTime.now().plusDays(REFRESH_TOKEN_DAYS));
        rt.setRevoked(false);
        return refreshTokenRepository.save(rt);
    }

    @Transactional
    public AuthResponseDto rotate(String tokenStr) {
        RefreshToken rt = refreshTokenRepository.findByToken(tokenStr)
                .orElseThrow(() -> new BadRequestException("Invalid refresh token"));

        if (rt.isRevoked()) {
            throw new BadRequestException("Refresh token has been revoked");
        }
        if (rt.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Refresh token has expired. Please log in again.");
        }

        // Rotate: revoke the old token and issue a fresh pair
        rt.setRevoked(true);
        refreshTokenRepository.save(rt);

        User user = rt.getUser();
        RefreshToken newRt = issue(user);
        String newAccessToken = jwtService.generateToken(user.getEmail());

        return new AuthResponseDto(newAccessToken, newRt.getToken(), expirationMinutes * 60, user.isEmailVerified());
    }

    @Transactional
    public void revoke(String tokenStr) {
        RefreshToken rt = refreshTokenRepository.findByToken(tokenStr)
                .orElseThrow(() -> new BadRequestException("Invalid refresh token"));
        rt.setRevoked(true);
        refreshTokenRepository.save(rt);
    }

    public AuthResponseDto buildResponse(String accessToken, RefreshToken rt, boolean emailVerified) {
        return new AuthResponseDto(accessToken, rt.getToken(), expirationMinutes * 60, emailVerified);
    }
}
