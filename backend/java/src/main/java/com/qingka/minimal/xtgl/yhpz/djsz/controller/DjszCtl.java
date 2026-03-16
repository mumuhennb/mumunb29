package com.qingka.minimal.xtgl.yhpz.djsz.controller;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszSaveReq;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszUpdateReq;
import com.qingka.minimal.xtgl.yhpz.djsz.exception.DjszBizEx;
import com.qingka.minimal.xtgl.yhpz.djsz.service.DjszSvc;
import com.qingka.minimal.xtgl.yhpz.djsz.vo.DjszItemVo;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController("xtglYhpzDjszCtl")
@RequestMapping({
  "/api/xtgl/yhpz/djsz",
  "/api/system/user-levels",
  "/api/system/legacy-user-levels",
  "/api/user-levels",
  "/system/user-levels"
})
public class DjszCtl {
  private final DjszSvc djszSvc;

  public DjszCtl(DjszSvc djszSvc) {
    this.djszSvc = djszSvc;
  }

  @GetMapping({"", "/"})
  public Resp<PageData<DjszItemVo>> list(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer enabled,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(djszSvc.list(uid(request), pos(page, 1), pos(size, 25), keyword, enabled));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/list")
  public Resp<PageData<DjszItemVo>> listAlias(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer enabled,
    HttpServletRequest request
  ) {
    return list(page, size, keyword, enabled, request);
  }

  @GetMapping("/lb")
  public Resp<Map<String, Object>> lb(
    @RequestParam(defaultValue = "1") Integer page,
    @RequestParam(defaultValue = "25") Integer size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Integer enabled,
    HttpServletRequest request
  ) {
    try {
      PageData<DjszItemVo> data = djszSvc.list(uid(request), pos(page, 1), pos(size, 25), keyword, enabled);
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("records", data.getList());
      out.put("total", data.getTotal());
      out.put("current", data.getPage());
      out.put("size", data.getSize());
      return Resp.success(out);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<DjszItemVo> detail(@PathVariable("id") Integer id, HttpServletRequest request) {
    try {
      return Resp.success(djszSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({"", "/"})
  public Resp<Integer> create(@RequestBody(required = false) DjszSaveReq req, HttpServletRequest request) {
    try {
      return Resp.success(djszSvc.create(uid(request), req));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/save")
  public Resp<Integer> saveAlias(@RequestBody(required = false) DjszSaveReq req, HttpServletRequest request) {
    return create(req, request);
  }

  @PutMapping("/{id}")
  public Resp<Boolean> update(
    @PathVariable("id") Integer id,
    @RequestBody(required = false) DjszUpdateReq req,
    HttpServletRequest request
  ) {
    try {
      djszSvc.update(uid(request), id, req);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping("/{id}")
  public Resp<Boolean> delete(@PathVariable("id") Integer id, HttpServletRequest request) {
    try {
      djszSvc.delete(uid(request), id);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/remove")
  public Resp<Boolean> removeAlias(@RequestParam("id") Integer id, HttpServletRequest request) {
    return delete(id, request);
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private int pos(Integer value, int dft) {
    if (value == null || value <= 0) {
      return dft;
    }
    return value;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof DjszBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
