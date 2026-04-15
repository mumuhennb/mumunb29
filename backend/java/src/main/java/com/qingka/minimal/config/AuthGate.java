package com.qingka.minimal.config;

import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.security.TokenBox;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthGate implements HandlerInterceptor {
    public static final String LOGIN_SESSION_ATTR = "loginSession";
    private static final String UNAUTHORIZED_MSG =
            "\u672a\u767b\u5f55\u6216\u767b\u5f55\u5df2\u8fc7\u671f\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55";

    private final TokenBox tokenStore;

    public AuthGate(TokenBox tokenStore) {
        this.tokenStore = tokenStore;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("Authorization");
        if (!StringUtils.hasText(token)) {
            writeUnauthorized(response);
            return false;
        }

        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        LoginSes session = tokenStore.getSession(token);
        if (session == null) {
            writeUnauthorized(response);
            return false;
        }

        request.setAttribute(LOGIN_SESSION_ATTR, session);
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        String json = "{\"code\":401,\"msg\":\"" + UNAUTHORIZED_MSG + "\",\"data\":null}";
        response.getWriter().write(json);
    }
}

