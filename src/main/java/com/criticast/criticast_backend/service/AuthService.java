package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.dto.LoginRequestDto;
import com.criticast.criticast_backend.dto.RegisterRequestDto;
import com.criticast.criticast_backend.entity.RefreshToken;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.repository.UserRepository;
import com.criticast.criticast_backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.jwt.expirationMinutes:120}")
    private long expirationMinutes;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto dto) {
        String email = dto.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BadRequestException("Email already registered");
        }

        User user = new User();
        user.setEmail(email);
        user.setName(dto.getName().trim());
        user.setRole(parseRole(dto.getRole()));
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        userRepository.save(user);

        String accessToken = jwtService.generateToken(user.getEmail());
        RefreshToken rt = refreshTokenService.issue(user);
        return refreshTokenService.buildResponse(accessToken, rt);
    }

    @Transactional
    public AuthResponseDto login(LoginRequestDto dto) {
        String email = dto.getEmail().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, dto.getPassword())
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        String accessToken = jwtService.generateToken(email);
        RefreshToken rt = refreshTokenService.issue(user);
        return refreshTokenService.buildResponse(accessToken, rt);
    }

    private UserRole parseRole(String role) {
        if (role == null || role.isBlank()) return UserRole.VIEWER;
        try {
            return UserRole.valueOf(role.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (Exception e) {
            return UserRole.VIEWER;
        }
    }
}
