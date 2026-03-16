package com.qingka.minimal.controller;

import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.dao.UserDao;
import com.qingka.minimal.dto.UserInfoRes;
import com.qingka.minimal.security.LoginSes;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class UserCtl {
    private final UserDao userDao;

    public UserCtl(UserDao userDao) {
        this.userDao = userDao;
    }

    @GetMapping("/api/user/info")
    public Resp<UserInfoRes> info(HttpServletRequest request) {
        LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);

        Map<String, Object> profile = buildProfile(session);
        String account = toStringValue(profile.get("user"));
        String nickName = toStringValue(profile.get("name"));
        String email = toStringValue(profile.get("email"));
        String avatar = toStringValue(profile.get("qq_avatar"));

        UserInfoRes data = new UserInfoRes(
                List.of(),
                session.getRoles(),
                session.getUserId(),
                account,
                email,
                avatar,
                nickName,
                account,
                profile
        );

        return Resp.success(data);
    }

    @GetMapping("/api/user/profile")
    public Resp<Map<String, Object>> profile(HttpServletRequest request) {
        LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        return Resp.success(buildProfile(session));
    }

    private Map<String, Object> buildProfile(LoginSes session) {
        Map<String, Object> dbProfile = userDao.findDetailByUid(session.getUserId());
        Map<String, Object> profile = new LinkedHashMap<>();
        if (dbProfile != null) {
            profile.putAll(dbProfile);
        }

        String account = toStringValue(profile.get("user"));
        if (account.isEmpty()) {
            account = session.getUserName();
            profile.put("user", account);
        }
        String nickName = toStringValue(profile.get("name"));
        if (nickName.isEmpty()) {
            nickName = account;
            profile.put("name", nickName);
        }
        String email = toStringValue(profile.get("email"));
        if (email.isEmpty()) {
            email = session.getEmail();
            profile.put("email", email);
        }

        String avatar = "";
        if (!account.isEmpty()) {
            avatar = "http://q2.qlogo.cn/headimg_dl?dst_uin="
                    + URLEncoder.encode(account, StandardCharsets.UTF_8)
                    + "&spec=100";
        }
        profile.put("qq_avatar", avatar);
        return profile;
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}

