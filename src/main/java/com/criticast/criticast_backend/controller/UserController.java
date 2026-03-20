package com.criticast.criticast_backend.controller;

import com.criticast.criticast_backend.dto.UpdateRoleDto;
import com.criticast.criticast_backend.dto.UserResponseDto;
import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Get own profile
    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> getMe(Authentication auth) {
        return ResponseEntity.ok(toDto(userService.getByEmail(auth.getName())));
    }

    // Self-service role upgrade: VIEWER → CREATOR or PRODUCER (not ADMIN)
    @PatchMapping("/me/role")
    public ResponseEntity<UserResponseDto> updateMyRole(
            @Valid @RequestBody UpdateRoleDto dto,
            Authentication auth
    ) {
        return ResponseEntity.ok(toDto(userService.updateRole(auth.getName(), dto.getRole())));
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
        return new UserResponseDto(user.getId(), user.getEmail(), user.getName(), user.getRole().name());
    }
}
