package com.qingka.minimal.install.controller;

import com.qingka.minimal.common.ApiHttpException;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.install.dto.InstallDbCheckReq;
import com.qingka.minimal.install.dto.InstallExecuteReq;
import com.qingka.minimal.install.service.InstallSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/install")
public class InstallCtl {
  private final InstallSvc installSvc;

  public InstallCtl(InstallSvc installSvc) {
    this.installSvc = installSvc;
  }

  @GetMapping("/status")
  public Resp<Map<String, Object>> status(HttpServletRequest request) {
    return Resp.success(installSvc.installStatus(request));
  }

  @GetMapping("/env-check")
  public Resp<List<Map<String, Object>>> envCheck() {
    return Resp.success(installSvc.envCheck());
  }

  @PostMapping("/db-check")
  public Resp<Map<String, Object>> dbCheck(@RequestBody InstallDbCheckReq req, HttpServletRequest request) {
    try {
      installSvc.assertInstallOperationAllowed(request, false);
      return Resp.success(installSvc.dbCheck(req == null ? null : req.getDb()));
    } catch (ApiHttpException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping("/execute")
  public Resp<Map<String, Object>> execute(@RequestBody InstallExecuteReq req, HttpServletRequest request) {
    try {
      installSvc.assertInstallOperationAllowed(request, true);
      return Resp.success(installSvc.executeInstall(req));
    } catch (ApiHttpException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping("/calibrate")
  public Resp<Map<String, Object>> calibrate(@RequestBody InstallExecuteReq req, HttpServletRequest request) {
    try {
      installSvc.assertInstallOperationAllowed(request, true);
      return Resp.success(installSvc.calibrateDatabase(req));
    } catch (ApiHttpException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }

  @PostMapping("/schema-preview")
  public Resp<Map<String, Object>> schemaPreview(@RequestBody InstallExecuteReq req, HttpServletRequest request) {
    try {
      installSvc.assertInstallOperationAllowed(request, false);
      return Resp.success(installSvc.schemaPreview(req));
    } catch (ApiHttpException ex) {
      return Resp.fail(ex.getCode(), ex.getMessage());
    } catch (RuntimeException ex) {
      return Resp.fail(Code.ERROR, ex.getMessage());
    }
  }
}
