package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.IdeaResponseDto;
import com.criticast.criticast_backend.dto.UpdateProfileDto;
import com.criticast.criticast_backend.dto.UpdateRoleDto;
import com.criticast.criticast_backend.dto.UserResponseDto;
import com.criticast.criticast_backend.entity.Idea;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.service.IdeaService;
import com.criticast.criticast_backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final IdeaService ideaService;

    public UserController(UserService userService, IdeaService ideaService) {
        this.userService = userService;
        this.ideaService = ideaService;
    }

    // Get own profile
    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> getMe(Authentication auth) {
        return ResponseEntity.ok(toDto(userService.getByEmail(auth.getName())));
    }

    // Update own name
    @PatchMapping("/me")
    public ResponseEntity<UserResponseDto> updateMe(
            @Valid @RequestBody UpdateProfileDto dto,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(userService.updateProfile(auth.getName(), dto.getName())));
    }

    // Self-service role upgrade: VIEWER → CREATOR or PRODUCER (not ADMIN)
    @PatchMapping("/me/role")
    public ResponseEntity<UserResponseDto> updateMyRole(
            @Valid @RequestBody UpdateRoleDto dto,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(userService.updateRole(auth.getName(), dto.getRole())));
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

    // Admin: list all users
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponseDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers().stream().map(this::toDto).toList());
    }

    // Admin: get any user by ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDto> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(u -> ResponseEntity.ok(toDto(u)))
                .orElse(ResponseEntity.notFound().build());
    }

    // Admin: assign any role including ADMIN
    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponseDto> adminSetRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleDto dto
    ) {
        return ResponseEntity.ok(toDto(userService.adminSetRole(id, dto.getRole())));
    }

    private UserResponseDto toDto(User user) {
        return new UserResponseDto(user.getId(), user.getEmail(), user.getName(), user.getRole().name(), user.isEmailVerified());
    }

    private IdeaResponseDto toIdeaDto(Idea idea) {
        return new IdeaResponseDto(
                idea.getId(), idea.getTitle(), idea.getDescription(),
                idea.getCategory().name(), idea.getGenre().name(), idea.getStatus().name(),
                idea.getCreator().getId(), idea.getCreator().getName(),
                idea.getCreatedAt(), idea.getUpdatedAt(), idea.getTotalReviews(), idea.getAvgRating(),
                idea.getScriptUrl(), idea.getVideoUrl(), false,
                idea.getViewCount(), 0
        );
    }
}
