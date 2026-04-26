package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.dto.UpdateProfileDto;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.IdeaRepository;
import com.criticast.criticast_backend.repository.RefreshTokenRepository;
import com.criticast.criticast_backend.repository.ReviewRepository;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ReviewRepository reviewRepository;
    private final IdeaRepository ideaRepository;

    public UserService(UserRepository userRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       ReviewRepository reviewRepository,
                       IdeaRepository ideaRepository) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.reviewRepository = reviewRepository;
        this.ideaRepository = ideaRepository;
    }

    public User getByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new com.criticast.criticast_backend.exception.NotFoundException("User not found"));
    }

    public User save(User user) {
        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Transactional
    public User updateProfile(String email, UpdateProfileDto dto) {
        User user = getByEmail(email);
        user.setName(dto.getName().trim());
        user.setBio(dto.getBio() != null ? dto.getBio().trim() : null);
        user.setWebsiteUrl(dto.getWebsiteUrl() != null ? dto.getWebsiteUrl().trim() : null);
        user.setYoutubeUrl(dto.getYoutubeUrl() != null ? dto.getYoutubeUrl().trim() : null);
        user.setInstagramUrl(dto.getInstagramUrl() != null ? dto.getInstagramUrl().trim() : null);
        user.setFacebookUrl(dto.getFacebookUrl() != null ? dto.getFacebookUrl().trim() : null);
        user.setXUrl(dto.getXUrl() != null ? dto.getXUrl().trim() : null);
        if (dto.getSkills() != null) {
            user.setSkills(dto.getSkills().isBlank() ? null : dto.getSkills().trim());
        }
        return userRepository.save(user);
    }

    @Transactional
    public User updateRole(String email, String newRoleStr) {
        User user = getByEmail(email);
        UserRole newRole = parseRole(newRoleStr);

        // Self-service: CRITIC <-> CREATOR only. SCOUT and ADMIN are admin-assigned only.
        if (newRole == UserRole.ADMIN) {
            throw new BadRequestException("Cannot self-assign ADMIN role");
        }
        if (newRole == UserRole.SCOUT) {
            throw new BadRequestException("Scout role is request-only and must be assigned by an admin");
        }

        user.setRole(newRole);
        return userRepository.save(user);
    }

    @Transactional
    public User adminSetRole(Long userId, String newRoleStr) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setRole(parseRole(newRoleStr));
        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new BadRequestException("You cannot delete your own account");
        }
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));

        // 1. Delete refresh tokens (no DB cascade from users)
        refreshTokenRepository.deleteByUserId(userId);
        // 2. Delete reviews written by this user on other people's ideas (no DB cascade)
        reviewRepository.deleteByReviewerId(userId);
        // 3. Delete all ideas created by this user (DB cascades reviews/ai_insights/shortlists on those ideas)
        ideaRepository.findByCreatorId(userId).forEach(idea -> ideaRepository.deleteById(idea.getId()));
        // 4. Delete user — DB cascades: notifications, conversations, messages, follows, shortlists
        userRepository.deleteById(userId);
    }

    private UserRole parseRole(String role) {
        if (role == null || role.isBlank()) return UserRole.CRITIC;
        try {
            return UserRole.valueOf(role.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + role + ". Valid values: CRITIC, CREATOR, SCOUT, ADMIN");
        }
    }
}
