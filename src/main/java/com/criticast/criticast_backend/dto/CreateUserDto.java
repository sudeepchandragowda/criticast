package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateUserDto {
    @Email @NotBlank
    private String email;

    @NotBlank
    private String name;

    // Optional: CREATOR / VIEWER / PRODUCER (default CREATOR)
    private String role;
}