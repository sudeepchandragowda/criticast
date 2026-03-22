package com.criticast.criticast_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserResponseDto {
    private Long    id;
    private String  email;
    private String  name;
    private String  role;
    private boolean emailVerified;
}
