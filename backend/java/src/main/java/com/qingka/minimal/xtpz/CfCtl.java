package com.qingka.minimal.xtpz;

import com.qingka.minimal.common.Resp;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/xtpz")
public class CfCtl {
    private final CfSvc cfSvc;

    public CfCtl(CfSvc cfSvc) {
        this.cfSvc = cfSvc;
    }

    @GetMapping("/cf")
    public Resp<Map<String, String>> cf(@RequestParam(value = "keys", required = false) String keys) {
        return Resp.success(cfSvc.byKeys(keys));
    }
}

