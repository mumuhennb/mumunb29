package com.qingka.minimal.dto;

import java.util.Map;
import java.util.List;

public class UserInfoRes {
    private List<String> buttons;
    private List<String> roles;
    private Integer userId;
    private String userName;
    private String email;
    private String avatar;
    private String nickName;
    private String account;
    private Map<String, Object> profile;

    public UserInfoRes(
            List<String> buttons,
            List<String> roles,
            Integer userId,
            String userName,
            String email,
            String avatar,
            String nickName,
            String account,
            Map<String, Object> profile
    ) {
        this.buttons = buttons;
        this.roles = roles;
        this.userId = userId;
        this.userName = userName;
        this.email = email;
        this.avatar = avatar;
        this.nickName = nickName;
        this.account = account;
        this.profile = profile;
    }

    public List<String> getButtons() {
        return buttons;
    }

    public List<String> getRoles() {
        return roles;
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

    public String getAvatar() {
        return avatar;
    }

    public String getNickName() {
        return nickName;
    }

    public String getAccount() {
        return account;
    }

    public Map<String, Object> getProfile() {
        return profile;
    }
}

