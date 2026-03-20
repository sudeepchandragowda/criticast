package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;

public class UpdateRoleDto {

    @NotBlank(message = "Role is required")
    private String role;

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
