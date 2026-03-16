package com.qingka.minimal.dto;

public class LoginRes {
    private String token;
    private String refreshToken;

    public LoginRes(String token, String refreshToken) {
        this.token = token;
        this.refreshToken = refreshToken;
    }

    public String getToken() {
        return token;
    }

    public String getRefreshToken() {
        return refreshToken;
    }
}

