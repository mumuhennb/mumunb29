package com.qingka.minimal.ybp.gzt.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.ybp.gzt.dto.HdReq;
import com.qingka.minimal.ybp.gzt.dto.RzReq;
import com.qingka.minimal.ybp.gzt.service.GztSvc;
import com.qingka.minimal.ybp.gzt.vo.HdVo;
import com.qingka.minimal.ybp.gzt.vo.QdVo;
import com.qingka.minimal.ybp.gzt.vo.RzVo;
import com.qingka.minimal.ybp.gzt.vo.ZbVo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ybp/gzt")
public class GztCtl {
    private final GztSvc gztSvc;

    public GztCtl(GztSvc gztSvc) {
        this.gztSvc = gztSvc;
    }

    @GetMapping("/zb")
    public Resp<ZbVo> zb(HttpServletRequest request) {
        try {
            return Resp.success(gztSvc.zb(uid(request)));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @GetMapping("/rz")
    public Resp<List<RzVo>> rz(@ModelAttribute RzReq req, HttpServletRequest request) {
        try {
            return Resp.success(gztSvc.rz(uid(request), req));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @GetMapping("/hd")
    public Resp<List<HdVo>> hd(@ModelAttribute HdReq req, HttpServletRequest request) {
        try {
            return Resp.success(gztSvc.hd(uid(request), req));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/qd")
    public Resp<QdVo> qd(HttpServletRequest request) {
        try {
            return Resp.success(gztSvc.qd(uid(request)));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    private Integer uid(HttpServletRequest request) {
        LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        return ses == null ? null : ses.getUserId();
    }
}
