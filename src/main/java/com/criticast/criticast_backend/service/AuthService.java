package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.dto.LoginRequestDto;
import com.criticast.criticast_backend.dto.RegisterRequestDto;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.repository.UserRepository;
import com.criticast.criticast_backend.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponseDto register(RegisterRequestDto dto) {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new BadRequestException("Email already registered");
        }

        User user = new User();
        user.setEmail(dto.getEmail().trim().toLowerCase());
        user.setName(dto.getName().trim());
        user.setRole(parseRole(dto.getRole()));
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));

        userRepository.save(user);

        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponseDto(token);
    }

    public AuthResponseDto login(LoginRequestDto dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getEmail().trim().toLowerCase(), dto.getPassword())
        );

        String token = jwtService.generateToken(dto.getEmail().trim().toLowerCase());
        return new AuthResponseDto(token);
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