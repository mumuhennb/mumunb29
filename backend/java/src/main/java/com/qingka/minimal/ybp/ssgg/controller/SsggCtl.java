package com.qingka.minimal.ybp.ssgg.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.ybp.ssgg.dto.LbReq;
import com.qingka.minimal.ybp.ssgg.dto.PxReq;
import com.qingka.minimal.ybp.ssgg.dto.ScReq;
import com.qingka.minimal.ybp.ssgg.dto.SgReq;
import com.qingka.minimal.ybp.ssgg.service.SsggSvc;
import com.qingka.minimal.ybp.ssgg.vo.IdVo;
import com.qingka.minimal.ybp.ssgg.vo.PgVo;
import com.qingka.minimal.ybp.ssgg.vo.SgVo;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController("ybpSsggCtl")
@RequestMapping({"/api/xtgl/jcpz/ssgg", "/api/ybp/ssgg"})
public class SsggCtl {
    private final SsggSvc ssggSvc;

    public SsggCtl(@Qualifier("ybpSsggSvc") SsggSvc ssggSvc) {
        this.ssggSvc = ssggSvc;
    }

    @GetMapping("/lt")
    public Resp<List<SgVo>> lt(@RequestParam(defaultValue = "10") int limit, HttpServletRequest request) {
        try {
            return Resp.success(ssggSvc.lt(uid(request), limit));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @GetMapping("/lb")
    public Resp<PgVo<SgVo>> lb(@ModelAttribute LbReq req, HttpServletRequest request) {
        try {
            return Resp.success(ssggSvc.lb(uid(request), req));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/xz")
    public Resp<IdVo> xz(@RequestBody(required = false) SgReq req, HttpServletRequest request) {
        try {
            return Resp.success(new IdVo(ssggSvc.xz(uid(request), req)));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/xg/{id}")
    public Resp<Boolean> xg(
            @PathVariable("id") Integer id,
            @RequestBody(required = false) SgReq req,
            HttpServletRequest request
    ) {
        try {
            return Resp.success(ssggSvc.xg(uid(request), id, req));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/px/{id}")
    public Resp<Boolean> px(
            @PathVariable("id") Integer id,
            @RequestBody(required = false) PxReq req,
            HttpServletRequest request
    ) {
        try {
            String type = req == null ? null : req.type;
            return Resp.success(ssggSvc.px(uid(request), id, type));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    @PostMapping("/sc")
    public Resp<Boolean> sc(@RequestBody(required = false) ScReq req, HttpServletRequest request) {
        try {
            return Resp.success(ssggSvc.sc(uid(request), req == null ? null : req.ids));
        } catch (RuntimeException ex) {
            return Resp.fail(Code.ERROR, ex.getMessage());
        }
    }

    private Integer uid(HttpServletRequest request) {
        LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        return ses == null ? null : ses.getUserId();
    }
}
