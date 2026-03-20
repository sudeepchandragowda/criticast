package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateReviewDto {

    @NotNull
    @Min(1)
    private Long ideaId;

    @Min(1) @Max(5)
    private int rating;

    @NotBlank
    @Size(max = 500)
    private String comment;
}
