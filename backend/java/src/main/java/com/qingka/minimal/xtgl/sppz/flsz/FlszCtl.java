package com.qingka.minimal.xtgl.sppz.flsz;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszBulkRequest;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszDeleteRequest;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszListItem;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSaveRequest;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSortRequest;
import com.qingka.minimal.xtgl.sppz.flsz.exception.FlszBizEx;
import com.qingka.minimal.xtgl.sppz.flsz.service.FlszSvc;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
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

@RestController("xtglSppzFlszCtl")
@RequestMapping({ "/api/xtgl/sppz/flsz", "/api/system/fenlei", "/api/system/legacy-fenlei" })
public class FlszCtl {
  private final FlszSvc flszSvc;

  public FlszCtl(FlszSvc flszSvc) {
    this.flszSvc = flszSvc;
  }

  @GetMapping({ "", "/", "/list" })
  public Resp<PageData<FlszListItem>> list(
    @RequestParam(name = "current", required = false) Integer current,
    @RequestParam(name = "page", required = false) Integer page,
    @RequestParam(defaultValue = "15") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String display,
    @RequestParam(required = false) String recommend,
    HttpServletRequest request
  ) {
    try {
      int safePage = current != null ? current : (page == null ? 1 : page);
      return Resp.success(flszSvc.list(uid(request), safePage, size, keyword, display, recommend));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping({ "", "/", "/save" })
  public Resp<Integer> create(@RequestBody FlszSaveRequest body, HttpServletRequest request) {
    try {
      return Resp.success(flszSvc.create(uid(request), body));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PutMapping({ "/{id}", "/update/{id}" })
  public Resp<Boolean> update(@PathVariable Integer id, @RequestBody FlszSaveRequest body, HttpServletRequest request) {
    try {
      flszSvc.update(uid(request), id, body);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({ "/{id}", "/delete/{id}" })
  public Resp<Boolean> deleteOne(@PathVariable Integer id, HttpServletRequest request) {
    try {
      flszSvc.deleteOne(uid(request), id);
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @DeleteMapping({ "", "/", "/batch-delete" })
  public Resp<Boolean> deleteBatch(@RequestBody(required = false) FlszDeleteRequest body, HttpServletRequest request) {
    try {
      flszSvc.deleteBatch(uid(request), body == null ? null : body.getIds());
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/bulk")
  public Resp<Boolean> bulk(@RequestBody(required = false) FlszBulkRequest body, HttpServletRequest request) {
    try {
      flszSvc.bulk(uid(request), body == null ? null : body.getOp(), body == null ? null : body.getIds());
      return Resp.success(true);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sort")
  public Resp<Map<String, Object>> sort(@RequestBody(required = false) FlszSortRequest body, HttpServletRequest request) {
    try {
      int updated = flszSvc.saveSort(uid(request), body == null ? null : body.getList());
      Map<String, Object> result = new LinkedHashMap<>();
      result.put("updated", updated);
      return Resp.success(result);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/hot-recommend")
  public Resp<Map<String, Object>> hotRecommend(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      int topn = toInt(payload == null ? null : payload.get("topn"), 5);
      List<Integer> selected = flszSvc.hotRecommend(uid(request), topn);
      Map<String, Object> result = new LinkedHashMap<>();
      result.put("selected", selected);
      result.put("count", selected.size());
      return Resp.success(result);
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    if (ses == null || ses.getUserId() == null || ses.getUserId() <= 0) {
      throw new FlszBizEx(401, "Unauthorized");
    }
    return ses.getUserId();
  }

  private int toInt(Object value, int fallback) {
    if (value == null) {
      return fallback;
    }
    if (value instanceof Number n) {
      return n.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof FlszBizEx bizEx) {
      return Resp.fail(bizEx.getCode(), bizEx.getMessage());
    }
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
