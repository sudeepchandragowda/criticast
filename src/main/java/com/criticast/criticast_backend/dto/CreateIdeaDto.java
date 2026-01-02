package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data  // Lombok
public class CreateIdeaDto {
    @NotBlank(message = "Title required") @Size(max = 200)
    private String title;

    @NotBlank(message = "Description required") @Size(max = 2000)
    private String description;

    @NotBlank(message = "Genre required") @Size(max = 50)
    private String genre;

    @NotNull(message = "Creator ID required") @Min(1)
    private Long creatorId;
}
