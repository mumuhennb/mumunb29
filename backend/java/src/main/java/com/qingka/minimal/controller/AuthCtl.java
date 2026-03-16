package com.qingka.minimal.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.dto.ForgetPasswordResetReq;
import com.qingka.minimal.dto.LoginReq;
import com.qingka.minimal.dto.LoginRes;
import com.qingka.minimal.dto.RegisterReq;
import com.qingka.minimal.dto.RegisterSendCodeReq;
import com.qingka.minimal.service.AuthSvc;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class AuthCtl {
    private final AuthSvc authService;

    public AuthCtl(AuthSvc authService) {
        this.authService = authService;
    }

    @PostMapping("/api/auth/login")
    public Resp<LoginRes> login(@RequestBody LoginReq request) {
        try {
            Map<String, String> tokenData = authService.login(request);
            LoginRes data = new LoginRes(tokenData.get("token"), tokenData.get("refreshToken"));
            return Resp.success(data);
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/api/auth/register/send-code")
    public Resp<Map<String, Object>> sendRegisterCode(@RequestBody RegisterSendCodeReq request) {
        try {
            return Resp.success(authService.sendRegisterCode(request));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/api/auth/login/send-code")
    public Resp<Map<String, Object>> sendLoginCode(@RequestBody RegisterSendCodeReq request) {
        try {
            return Resp.success(authService.sendLoginCode(request));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/api/auth/forget-password/send-code")
    public Resp<Map<String, Object>> sendForgetPasswordCode(@RequestBody RegisterSendCodeReq request) {
        try {
            return Resp.success(authService.sendForgetPasswordCode(request));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/api/auth/forget-password/reset")
    public Resp<Map<String, Object>> resetForgetPassword(@RequestBody ForgetPasswordResetReq request) {
        try {
            return Resp.success(authService.resetForgetPassword(request));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/api/auth/register")
    public Resp<Map<String, Object>> register(@RequestBody RegisterReq request) {
        try {
            return Resp.success(authService.register(request));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @GetMapping("/api/health")
    public Resp<String> health() {
        return Resp.success("ok");
    }
}

