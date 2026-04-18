package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.AuthResponseDto;
import com.criticast.criticast_backend.dto.LoginRequestDto;
import com.criticast.criticast_backend.dto.RegisterRequestDto;
import com.criticast.criticast_backend.entity.RefreshToken;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.UserRepository;
import com.criticast.criticast_backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;

    @Value("${app.jwt.expirationMinutes:120}")
    private long expirationMinutes;

    @Value("${turnstile.secret.key:}")
    private String turnstileSecretKey;

    private final RestClient restClient = RestClient.create();

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager,
                       RefreshTokenService refreshTokenService,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
    }

    private void verifyTurnstile(String token) {
        if (turnstileSecretKey == null || turnstileSecretKey.isBlank()) return; // skip if not configured
        if (token == null || token.isBlank()) {
            throw new BadRequestException("CAPTCHA verification required.");
        }
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("secret", turnstileSecretKey);
            form.add("response", token);
            @SuppressWarnings("unchecked")
            Map<String, Object> result = restClient.post()
                    .uri("https://challenges.cloudflare.com/turnstile/v0/siteverify")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (result == null || !Boolean.TRUE.equals(result.get("success"))) {
                throw new BadRequestException("CAPTCHA verification failed. Please try again.");
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("CAPTCHA verification unavailable. Please try again.");
        }
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto dto) {
        verifyTurnstile(dto.getCfTurnstileToken());
        String email = dto.getEmail().trim().toLowerCase();
        if (userRepository.findByEmail(email).isPresent()) {
            throw new BadRequestException("Email already registered");
        }

        User user = new User();
        user.setEmail(email);
        user.setName(dto.getName().trim());
        user.setRole(parseRole(dto.getRole()));
        user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
        user.setEmailVerified(false);
        issueVerificationToken(user);
        userRepository.save(user);

        // Send verification email — fails silently if key not configured
        emailService.sendVerificationEmail(user.getEmail(), user.getName(), user.getVerificationToken());

        String accessToken = jwtService.generateToken(user.getEmail());
        RefreshToken rt = refreshTokenService.issue(user);
        return refreshTokenService.buildResponse(accessToken, rt, false);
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
        return refreshTokenService.buildResponse(accessToken, rt, user.isEmailVerified());
    }

    @Transactional
    public void verifyEmail(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid verification token"));

        if (user.getVerificationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Verification token has expired. Request a new one.");
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiresAt(null);
        userRepository.save(user);
    }

    @Transactional
    public void resendVerification(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));

        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }

        issueVerificationToken(user);
        userRepository.save(user);

        emailService.sendVerificationEmail(user.getEmail(), user.getName(), user.getVerificationToken());
    }

    // --- helpers ---

    private void issueVerificationToken(User user) {
        user.setVerificationToken(UUID.randomUUID().toString());
        user.setVerificationTokenExpiresAt(LocalDateTime.now().plusHours(24));
    }

    private UserRole parseRole(String role) {
        if (role == null || role.isBlank()) return UserRole.CRITIC;
        try {
            return UserRole.valueOf(role.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (Exception e) {
            return UserRole.CRITIC;
        }
    }
}
