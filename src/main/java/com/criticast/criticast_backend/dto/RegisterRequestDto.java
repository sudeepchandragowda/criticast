package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterRequestDto {

    @Email
    @NotBlank
    private String email;

    @NotBlank
    @Size(max = 100)
    private String name;

    // Optional — defaults to VIEWER if omitted
    private String role;

    @NotBlank
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    private String cfTurnstileToken;
    public String getCfTurnstileToken() { return cfTurnstileToken; }
    public void setCfTurnstileToken(String cfTurnstileToken) { this.cfTurnstileToken = cfTurnstileToken; }
}
