package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.ScoutRequestDto;
import com.criticast.criticast_backend.dto.ShortlisterDto;
import com.criticast.criticast_backend.dto.UpdateProfileDto;
import com.criticast.criticast_backend.dto.UpdateRoleDto;
import com.criticast.criticast_backend.dto.UserProfileDto;
import com.criticast.criticast_backend.dto.UserResponseDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.ScoutRequest;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.exception.BadRequestException;
import com.criticast.criticast_backend.exception.NotFoundException;
import com.criticast.criticast_backend.repository.FollowRepository;
import com.criticast.criticast_backend.repository.ScoutRequestRepository;
import com.criticast.criticast_backend.service.CollaborationService;
import com.criticast.criticast_backend.service.EmailService;
import com.criticast.criticast_backend.service.IdeaService;
import com.criticast.criticast_backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final IdeaService ideaService;
    private final FollowRepository followRepository;
    private final CollaborationService collaborationService;
    private final EmailService emailService;
    private final ScoutRequestRepository scoutRequestRepository;

    public UserController(UserService userService, IdeaService ideaService,
                          FollowRepository followRepository, CollaborationService collaborationService,
                          EmailService emailService, ScoutRequestRepository scoutRequestRepository) {
        this.userService = userService;
        this.ideaService = ideaService;
        this.followRepository = followRepository;
        this.collaborationService = collaborationService;
        this.emailService = emailService;
        this.scoutRequestRepository = scoutRequestRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> getMe(Authentication auth) {
        return ResponseEntity.ok(toDto(userService.getByEmail(auth.getName())));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserResponseDto> updateMe(
            @Valid @RequestBody UpdateProfileDto dto,
            Authentication auth
    ) {
        // AI-validate skills before saving (only if skills field was provided)
        if (dto.getSkills() != null && !dto.getSkills().isBlank()) {
            String normalized = collaborationService.validateAndNormalizeSkills(dto.getSkills());
            dto.setSkills(normalized);
        }
        return ResponseEntity.ok(toDto(userService.updateProfile(auth.getName(), dto)));
    }

    @PatchMapping("/me/role")
    public ResponseEntity<UserResponseDto> updateMyRole(
            @Valid @RequestBody UpdateRoleDto dto,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(userService.updateRole(auth.getName(), dto.getRole())));
    }

    @PostMapping("/me/request-scout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> requestScoutAccess(
            @RequestBody java.util.Map<String, String> body,
            Authentication auth
    ) {
        User user = userService.getByEmail(auth.getName());
        String message = body.getOrDefault("message", "").trim();
        if (message.isBlank()) {
            throw new BadRequestException("Please include a message with your request.");
        }
        if (scoutRequestRepository.existsByUserIdAndStatus(user.getId(), "PENDING")) {
            throw new BadRequestException("You already have a pending Scout request.");
        }
        ScoutRequest req = new ScoutRequest();
        req.setUser(user);
        req.setMessage(message);
        scoutRequestRepository.save(req);
        emailService.sendScoutRequest(user.getEmail(), user.getName(), message);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/scout-request")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ScoutRequestDto> getMyScoutRequest(Authentication auth) {
        User user = userService.getByEmail(auth.getName());
        return scoutRequestRepository.findByUserIdAndStatus(user.getId(), "PENDING")
                .map(this::toScoutRequestDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    // Public: profile page
    @GetMapping("/{id}/profile")
    public ResponseEntity<UserProfileDto> getProfile(@PathVariable Long id) {
        User user = userService.getUserById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        long followerCount = followRepository.countByCreatorId(id);
        long followingCount = followRepository.countByFollowerId(id);
        return ResponseEntity.ok(toProfileDto(user, followerCount, followingCount));
    }

    // Public: list followers of a user
    @GetMapping("/{id}/followers")
    public ResponseEntity<List<ShortlisterDto>> getFollowers(@PathVariable Long id) {
        List<ShortlisterDto> followers = followRepository.findByCreatorId(id)
                .stream()
                .map(f -> new ShortlisterDto(f.getFollower().getId(), f.getFollower().getName()))
                .toList();
        return ResponseEntity.ok(followers);
    }

    // Public: list users that a given user is following
    @GetMapping("/{id}/following")
    public ResponseEntity<List<ShortlisterDto>> getFollowing(@PathVariable Long id) {
        List<ShortlisterDto> following = followRepository.findByFollowerId(id)
                .stream()
                .map(f -> new ShortlisterDto(f.getCreator().getId(), f.getCreator().getName()))
                .toList();
        return ResponseEntity.ok(following);
    }

    // Public: list all ideas by a creator
    @GetMapping("/{id}/ideas")
    public ResponseEntity<Page<IdeaResponseDto>> getIdeasByCreator(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ideaService.getIdeasByCreatorId(id, page, size).map(this::toIdeaDto));
    }

    // Upload avatar (authenticated user only)
    @PostMapping("/me/avatar")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            Authentication auth
    ) throws java.io.IOException {
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("File must be an image");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BadRequestException("Image must be under 5 MB");
        }
        User user = userService.getByEmail(auth.getName());
        user.setAvatar(file.getBytes());
        user.setAvatarContentType(contentType);
        userService.save(user);
        return ResponseEntity.noContent().build();
    }

    // Delete avatar
    @DeleteMapping("/me/avatar")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteAvatar(Authentication auth) {
        User user = userService.getByEmail(auth.getName());
        user.setAvatar(null);
        user.setAvatarContentType(null);
        userService.save(user);
        return ResponseEntity.noContent().build();
    }

    // Serve avatar image (public)
    @GetMapping("/{id}/avatar")
    public ResponseEntity<byte[]> getAvatar(@PathVariable Long id) {
        User user = userService.getUserById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getAvatar() == null) return ResponseEntity.notFound().build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(user.getAvatarContentType()));
        headers.setCacheControl("public, max-age=86400");
        return new ResponseEntity<>(user.getAvatar(), headers, HttpStatus.OK);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponseDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers().stream().map(this::toDto).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(u -> ResponseEntity.ok(toDto(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> adminDeleteUser(
            @PathVariable Long id,
            Authentication auth
    ) {
        User admin = userService.getByEmail(auth.getName());
        userService.deleteUser(id, admin.getId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDto> adminSetRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleDto dto
    ) {
        return ResponseEntity.ok(toDto(userService.adminSetRole(id, dto.getRole())));
    }

    @PostMapping("/{id}/force-verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDto> adminForceVerify(@PathVariable Long id) {
        User user = userService.getById(id);
        user.setEmailVerified(true);
        userService.save(user);
        return ResponseEntity.ok(toDto(user));
    }

    // ── Admin: Scout Requests ──────────────────────────────────────────────────

    @GetMapping("/admin/scout-requests")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ScoutRequestDto>> adminGetScoutRequests(
            @RequestParam(defaultValue = "PENDING") String status
    ) {
        List<ScoutRequest> requests = status.equals("ALL")
                ? scoutRequestRepository.findAllByOrderByCreatedAtDesc()
                : scoutRequestRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase());
        return ResponseEntity.ok(requests.stream().map(this::toScoutRequestDto).toList());
    }

    @PostMapping("/admin/scout-requests/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ScoutRequestDto> adminApproveScoutRequest(@PathVariable Long id) {
        ScoutRequest req = scoutRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Scout request not found"));
        req.setStatus("APPROVED");
        req.setReviewedAt(java.time.LocalDateTime.now());
        scoutRequestRepository.save(req);
        userService.adminSetRole(req.getUser().getId(), "SCOUT");
        return ResponseEntity.ok(toScoutRequestDto(req));
    }

    @PostMapping("/admin/scout-requests/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ScoutRequestDto> adminRejectScoutRequest(@PathVariable Long id) {
        ScoutRequest req = scoutRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Scout request not found"));
        req.setStatus("REJECTED");
        req.setReviewedAt(java.time.LocalDateTime.now());
        scoutRequestRepository.save(req);
        return ResponseEntity.ok(toScoutRequestDto(req));
    }

    private ScoutRequestDto toScoutRequestDto(ScoutRequest req) {
        User u = req.getUser();
        return new ScoutRequestDto(
                req.getId(), u.getId(), u.getName(), u.getEmail(),
                req.getMessage(), req.getStatus(), req.getCreatedAt(), req.getReviewedAt()
        );
    }

    private UserResponseDto toDto(User user) {
        return new UserResponseDto(
                user.getId(), user.getEmail(), user.getName(), user.getRole().name(),
                user.isEmailVerified(), user.getBio(), user.getWebsiteUrl(),
                user.getYoutubeUrl(), user.getInstagramUrl(), user.getFacebookUrl(),
                user.getXUrl(), user.getSkills()
        );
    }

    private UserProfileDto toProfileDto(User user, long followerCount, long followingCount) {
        return new UserProfileDto(
                user.getId(), user.getName(), user.getRole().name(),
                user.getBio(), user.getWebsiteUrl(), user.getYoutubeUrl(),
                user.getInstagramUrl(), user.getFacebookUrl(), user.getXUrl(),
                followerCount, followingCount, user.getCreatedAt(),
                user.getAvatar() != null, user.getSkills()
        );
    }

    private IdeaResponseDto toIdeaDto(Idea idea) {
        return new IdeaResponseDto(
                idea.getId(), idea.getTitle(), idea.getDescription(),
                idea.getCategory().name(), idea.getGenre().name(), idea.getStatus().name(),
                idea.getCreator().getId(), idea.getCreator().getName(),
                idea.getCreatedAt(), idea.getUpdatedAt(), idea.getTotalReviews(), idea.getAvgRating(),
                idea.getScriptUrl(), idea.getVideoUrl(), false,
                idea.getViewCount(), 0, 0, idea.getWordCount(),
                idea.getCritiScore(), idea.getCritiScoreLabel()
        );
    }
}
