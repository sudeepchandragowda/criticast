package com.criticast.criticast_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateIdeaDto {

    @NotBlank(message = "Title required")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Category required")
    @Size(max = 50)
    private String category;

    @NotBlank(message = "Description required")
    private String description;

    @NotBlank(message = "Genre required")
    @Size(max = 50)
    private String genre;

    // Optional: path or URL to an uploaded script file
    @Size(max = 500)
    private String scriptUrl;

    // Optional: YouTube or Vimeo embed URL
    @Size(max = 500)
    private String videoUrl;
}
