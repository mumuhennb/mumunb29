package com.qingka.minimal.security;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenBox {
    private static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7);

    private final Map<String, SessionTicket> sessionMap = new ConcurrentHashMap<>();
    private final Map<String, String> accessToSessionMap = new ConcurrentHashMap<>();
    private final Map<String, String> refreshToSessionMap = new ConcurrentHashMap<>();

    public synchronized TokenPair issueTokens(LoginSes session) {
        if (session == null) {
            return null;
        }
        Instant now = Instant.now();
        cleanupExpiredSessions(now);

        String sessionId = generateToken("s_");
        String accessToken = generateToken("a_");
        String refreshToken = generateToken("r_");

        SessionTicket ticket = new SessionTicket(
                session,
                accessToken,
                refreshToken,
                now.plus(ACCESS_TOKEN_TTL),
                now.plus(REFRESH_TOKEN_TTL)
        );
        sessionMap.put(sessionId, ticket);
        accessToSessionMap.put(accessToken, sessionId);
        refreshToSessionMap.put(refreshToken, sessionId);

        return new TokenPair(accessToken, refreshToken, ticket.accessExpireAt.toEpochMilli(), ticket.refreshExpireAt.toEpochMilli());
    }

    public synchronized TokenPair refreshTokens(String refreshToken) {
        Instant now = Instant.now();
        cleanupExpiredSessions(now);

        String normalized = normalizeToken(refreshToken);
        if (!StringUtils.hasText(normalized)) {
            return null;
        }

        String sessionId = refreshToSessionMap.get(normalized);
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }

        SessionTicket ticket = sessionMap.get(sessionId);
        if (ticket == null) {
            refreshToSessionMap.remove(normalized);
            return null;
        }
        if (ticket.revoked || now.isAfter(ticket.refreshExpireAt) || !normalized.equals(ticket.refreshToken)) {
            revokeSession(sessionId, ticket);
            return null;
        }

        String oldAccessToken = ticket.accessToken;
        String oldRefreshToken = ticket.refreshToken;
        String newAccessToken = generateToken("a_");
        String newRefreshToken = generateToken("r_");
        ticket.accessToken = newAccessToken;
        ticket.refreshToken = newRefreshToken;
        ticket.accessExpireAt = now.plus(ACCESS_TOKEN_TTL);
        ticket.refreshExpireAt = now.plus(REFRESH_TOKEN_TTL);

        if (StringUtils.hasText(oldAccessToken)) {
            accessToSessionMap.remove(oldAccessToken);
        }
        if (StringUtils.hasText(oldRefreshToken)) {
            refreshToSessionMap.remove(oldRefreshToken);
        }
        accessToSessionMap.put(newAccessToken, sessionId);
        refreshToSessionMap.put(newRefreshToken, sessionId);

        return new TokenPair(newAccessToken, newRefreshToken, ticket.accessExpireAt.toEpochMilli(), ticket.refreshExpireAt.toEpochMilli());
    }

    public synchronized LoginSes getSession(String accessToken) {
        Instant now = Instant.now();
        cleanupExpiredSessions(now);

        String normalized = normalizeToken(accessToken);
        if (!StringUtils.hasText(normalized)) {
            return null;
        }

        String sessionId = accessToSessionMap.get(normalized);
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }
        SessionTicket ticket = sessionMap.get(sessionId);
        if (ticket == null) {
            accessToSessionMap.remove(normalized);
            return null;
        }
        if (ticket.revoked || now.isAfter(ticket.accessExpireAt) || !normalized.equals(ticket.accessToken)) {
            accessToSessionMap.remove(normalized);
            if (now.isAfter(ticket.refreshExpireAt) || ticket.revoked) {
                revokeSession(sessionId, ticket);
            }
            return null;
        }
        return ticket.session;
    }

    public synchronized LoginSes invalidateByAccessToken(String accessToken) {
        Instant now = Instant.now();
        cleanupExpiredSessions(now);

        String normalized = normalizeToken(accessToken);
        if (!StringUtils.hasText(normalized)) {
            return null;
        }

        String sessionId = accessToSessionMap.get(normalized);
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }

        SessionTicket ticket = sessionMap.get(sessionId);
        if (ticket == null) {
            accessToSessionMap.remove(normalized);
            return null;
        }

        LoginSes session = ticket.session;
        revokeSession(sessionId, ticket);
        return session;
    }

    private void cleanupExpiredSessions(Instant now) {
        for (Map.Entry<String, SessionTicket> entry : sessionMap.entrySet()) {
            String sessionId = entry.getKey();
            SessionTicket ticket = entry.getValue();
            if (ticket == null) {
                sessionMap.remove(sessionId);
                continue;
            }

            if (StringUtils.hasText(ticket.accessToken) && now.isAfter(ticket.accessExpireAt)) {
                accessToSessionMap.remove(ticket.accessToken);
                ticket.accessToken = null;
                ticket.accessExpireAt = now;
            }

            if (ticket.revoked || now.isAfter(ticket.refreshExpireAt)) {
                revokeSession(sessionId, ticket);
            }
        }
    }

    private void revokeSession(String sessionId, SessionTicket ticket) {
        if (!StringUtils.hasText(sessionId)) {
            return;
        }

        SessionTicket removed = ticket == null ? sessionMap.remove(sessionId) : ticket;
        if (removed == null) {
            return;
        }

        removed.revoked = true;
        if (StringUtils.hasText(removed.accessToken)) {
            accessToSessionMap.remove(removed.accessToken);
        }
        if (StringUtils.hasText(removed.refreshToken)) {
            refreshToSessionMap.remove(removed.refreshToken);
        }
        sessionMap.remove(sessionId);
    }

    private String generateToken(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "");
    }

    private String normalizeToken(String token) {
        if (token == null) {
            return null;
        }
        String out = token.trim();
        return out.isEmpty() ? null : out;
    }

    private static final class SessionTicket {
        private final LoginSes session;
        private String accessToken;
        private String refreshToken;
        private Instant accessExpireAt;
        private Instant refreshExpireAt;
        private boolean revoked;

        private SessionTicket(
                LoginSes session,
                String accessToken,
                String refreshToken,
                Instant accessExpireAt,
                Instant refreshExpireAt
        ) {
            this.session = session;
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.accessExpireAt = accessExpireAt;
            this.refreshExpireAt = refreshExpireAt;
            this.revoked = false;
        }
    }

    public static final class TokenPair {
        private final String token;
        private final String refreshToken;
        private final long tokenExpireAt;
        private final long refreshTokenExpireAt;

        private TokenPair(String token, String refreshToken, long tokenExpireAt, long refreshTokenExpireAt) {
            this.token = token;
            this.refreshToken = refreshToken;
            this.tokenExpireAt = tokenExpireAt;
            this.refreshTokenExpireAt = refreshTokenExpireAt;
        }

        public String getToken() {
            return token;
        }

        public String getRefreshToken() {
            return refreshToken;
        }

        public long getTokenExpireAt() {
            return tokenExpireAt;
        }

        public long getRefreshTokenExpireAt() {
            return refreshTokenExpireAt;
        }
    }
}

