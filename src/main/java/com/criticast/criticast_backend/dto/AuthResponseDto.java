package com.criticast.criticast_backend.dto;

public class AuthResponseDto {

    private String token;
    private String refreshToken;
    private long expiresIn;
    private boolean emailVerified;
    private long userId;
    private String role;

    public AuthResponseDto(String token, String refreshToken, long expiresIn, boolean emailVerified, long userId, String role) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.emailVerified = emailVerified;
        this.userId = userId;
        this.role = role;
    }

    public String  getToken()         { return token; }
    public String  getRefreshToken()  { return refreshToken; }
    public long    getExpiresIn()     { return expiresIn; }
    public boolean isEmailVerified()  { return emailVerified; }
    public long    getUserId()        { return userId; }
    public String  getRole()          { return role; }
}
