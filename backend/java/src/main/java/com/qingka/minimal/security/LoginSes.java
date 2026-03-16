package com.qingka.minimal.security;

import java.util.List;

public class LoginSes {
    private Integer userId;
    private String userName;
    private String email;
    private List<String> roles;

    public LoginSes(Integer userId, String userName, String email, List<String> roles) {
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.roles = roles;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getEmail() {
        return email;
    }

    public List<String> getRoles() {
        return roles;
    }
}

