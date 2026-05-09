package com.criticast.criticast_backend.dto;

public record CoWriteResponseDto(
    String reply,   // notes / conversational text
    String prose,   // phrase-level improvement (---IMPROVED---)
    String story    // full story replacement (---STORY---), null when not applicable
) {}
