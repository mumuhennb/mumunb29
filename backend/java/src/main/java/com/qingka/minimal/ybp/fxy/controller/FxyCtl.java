package com.qingka.minimal.ybp.fxy.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.ybp.fxy.service.FxySvc;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class FxyCtl {
    private final FxySvc fxySvc;

    public FxyCtl(FxySvc fxySvc) {
        this.fxySvc = fxySvc;
    }

    @PostMapping("/analysis")
    public Resp<Map<String, Object>> analysis(HttpServletRequest request) {
        try {
            return Resp.success(fxySvc.analysis(uid(request)));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    private Integer uid(HttpServletRequest request) {
        LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        return ses == null ? null : ses.getUserId();
    }
}
