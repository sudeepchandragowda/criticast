package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AssistRequestDto {

    @NotBlank
    private String title;

    @NotBlank
    private String genre;

    @NotBlank
    private String content;

    private boolean selectionOnly = false;

    private String category = "";
}
