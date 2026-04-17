package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CollaborateRequestDto {

    @NotBlank
    @Size(max = 100)
    private String role;
}
