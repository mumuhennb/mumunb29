package com.qingka.minimal.ybp.dzsw.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.ybp.dzsw.service.DzswSvc;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ybp/dzsw")
public class DzswCtl {
    private final DzswSvc dzswSvc;

    public DzswCtl(DzswSvc dzswSvc) {
        this.dzswSvc = dzswSvc;
    }

    @GetMapping("/zb")
    public Resp<Map<String, Object>> zb(HttpServletRequest request) {
        try {
            return Resp.success(dzswSvc.zb(uid(request)));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    private Integer uid(HttpServletRequest request) {
        LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        return ses == null ? null : ses.getUserId();
    }
}
