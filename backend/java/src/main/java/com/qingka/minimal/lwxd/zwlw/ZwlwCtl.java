package com.qingka.minimal.lwxd.zwlw;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.lwxd.zwlw.exception.ZwlwBizEx;
import com.qingka.minimal.lwxd.zwlw.service.ZwlwSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("lwxdZwlwCtl")
@RequestMapping("/api/lwxd/zwlw")
public class ZwlwCtl {
  private final ZwlwSvc zwlwSvc;

  public ZwlwCtl(ZwlwSvc zwlwSvc) {
    this.zwlwSvc = zwlwSvc;
  }

  @GetMapping("/health")
  public Resp<Map<String, Object>> health(HttpServletRequest request) {
    try {
      return Resp.success(zwlwSvc.health(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/price")
  public Resp<Map<String, Object>> price(HttpServletRequest request) {
    try {
      return Resp.success(zwlwSvc.priceInfo(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/titles")
  public Resp<Map<String, Object>> titles(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.generateTitles(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/outline")
  public Resp<Map<String, Object>> outline(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.generateOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/outline-status")
  public Resp<Map<String, Object>> outlineStatus(
    @RequestParam("orderId") String orderId,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.outlineStatus(uid(request), orderId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper/submit")
  public Resp<Map<String, Object>> submitPaper(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.submitPaper(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/dedup/count-words")
  public Resp<Map<String, Object>> dedupCountWords(
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.countWords(uid(request), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/dedup/file")
  public Resp<Map<String, Object>> dedupFile(
    @RequestParam("file") MultipartFile file,
    @RequestParam(required = false) Map<String, String> form,
    HttpServletRequest request
  ) {
    try {
      Map<String, Object> payload = new LinkedHashMap<>();
      if (form != null) payload.putAll(form);
      return Resp.success(zwlwSvc.submitFileDedup(uid(request), file, payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/dedup/text/rewrite")
  public Resp<Map<String, Object>> dedupTextRewrite(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.submitTextRewrite(uid(request), payload, false));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/dedup/text/rewrite-aigc")
  public Resp<Map<String, Object>> dedupTextRewriteAigc(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.submitTextRewrite(uid(request), payload, true));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/para-edit")
  public Resp<Map<String, Object>> paraEdit(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.submitParaEdit(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/list")
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String title,
    @RequestParam(required = false) String shopname,
    @RequestParam(required = false) String studentName,
    @RequestParam(required = false) String state,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.list(uid(request), page, size, title, shopname, studentName, state));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/download")
  public Resp<Map<String, Object>> download(
    @RequestParam("orderId") String orderId,
    @RequestParam(required = false) String fileName,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.download(uid(request), orderId, fileName));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/addon/taskbook/generate")
  public Resp<Map<String, Object>> generateTaskbook(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String orderId = first(payload == null ? null : payload.get("orderId"), payload == null ? null : payload.get("id"));
      return Resp.success(zwlwSvc.generateTaskbook(uid(request), orderId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/addon/proposal/generate")
  public Resp<Map<String, Object>> generateProposal(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String orderId = first(payload == null ? null : payload.get("orderId"), payload == null ? null : payload.get("id"));
      return Resp.success(zwlwSvc.generateProposal(uid(request), orderId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/template/list")
  public Resp<Map<String, Object>> templateList(
    @RequestParam(defaultValue = "1") int pageNum,
    @RequestParam(defaultValue = "20") int pageSize,
    @RequestParam(required = false) String name,
    @RequestParam(required = false) Integer isPublic,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.templateList(uid(request), pageNum, pageSize, name, isPublic));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/upload-cover")
  public Resp<Map<String, Object>> templateUploadCover(
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.templateUploadCover(uid(request), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/save")
  public Resp<Map<String, Object>> templateSave(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(zwlwSvc.templateSave(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private String first(Object... values) {
    if (values == null) return "";
    for (Object value : values) {
      String text = value == null ? "" : String.valueOf(value).trim();
      if (!text.isEmpty()) return text;
    }
    return "";
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof ZwlwBizEx bx) return Resp.fail(bx.getCode(), bx.getMessage());
    return Resp.fail(Code.ERROR, ex.getMessage());
  }
}
