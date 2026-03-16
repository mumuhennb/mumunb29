package com.qingka.minimal.controller;

import com.qingka.minimal.common.Resp;
import com.qingka.minimal.xtpz.CfSvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PublicCtl {
    private final CfSvc cfSvc;

    public PublicCtl(CfSvc cfSvc) {
        this.cfSvc = cfSvc;
    }

    @GetMapping("/api/public/brand")
    public Resp<Map<String, String>> brand() {
        return Resp.success(cfSvc.publicBranding());
    }
}
