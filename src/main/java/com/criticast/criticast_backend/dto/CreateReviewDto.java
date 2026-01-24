package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateReviewDto {
    @NotNull @Min(1)
    private Long ideaId;

    @NotNull @Min(1)
    private Long reviewerId; // later this will come from login/JWT, for now pass it

    @Min(1) @Max(5)
    private int rating;

    @NotBlank @Size(max = 500)
    private String comment;
}