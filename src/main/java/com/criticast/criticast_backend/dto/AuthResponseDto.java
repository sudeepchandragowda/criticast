package com.criticast.criticast_backend.dto;

public class AuthResponseDto {

    private String token;          // JWT access token
    private String refreshToken;   // long-lived refresh token (UUID)
    private long expiresIn;        // access token lifetime in seconds
    private boolean emailVerified;

    public AuthResponseDto(String token, String refreshToken, long expiresIn, boolean emailVerified) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.emailVerified = emailVerified;
    }

    public String  getToken()         { return token; }
    public String  getRefreshToken()  { return refreshToken; }
    public long    getExpiresIn()     { return expiresIn; }
    public boolean isEmailVerified()  { return emailVerified; }
}
