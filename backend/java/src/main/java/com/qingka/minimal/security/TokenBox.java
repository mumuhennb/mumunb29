package com.qingka.minimal.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenBox {
    private final Map<String, LoginSes> sessionMap = new ConcurrentHashMap<>();

    public String createToken(LoginSes session) {
        String token = UUID.randomUUID().toString().replace("-", "");
        sessionMap.put(token, session);
        return token;
    }

    public String createRefreshToken() {
        return "r_" + UUID.randomUUID().toString().replace("-", "");
    }

    public LoginSes getSession(String token) {
        return sessionMap.get(token);
    }

    public void remove(String token) {
        sessionMap.remove(token);
    }
}

