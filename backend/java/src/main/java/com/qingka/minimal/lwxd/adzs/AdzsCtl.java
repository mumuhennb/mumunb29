package com.qingka.minimal.lwxd.adzs;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.lwxd.adzs.exception.AdzsBizEx;
import com.qingka.minimal.lwxd.adzs.service.AdzsSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("lwxdAdzsCtl")
@RequestMapping("/api/lwxd/adzs")
public class AdzsCtl {
  private final AdzsSvc adzsSvc;

  public AdzsCtl(AdzsSvc adzsSvc) {
    this.adzsSvc = adzsSvc;
  }

  @GetMapping("/health")
  public Resp<Map<String, Object>> health(HttpServletRequest request) {
    try {
      return Resp.success(adzsSvc.health(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/price")
  public Resp<Map<String, Object>> price(HttpServletRequest request) {
    try {
      return Resp.success(adzsSvc.priceInfo(uid(request)));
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
      return Resp.success(adzsSvc.generateTitles(uid(request), payload));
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
      return Resp.success(adzsSvc.generateOutline(uid(request), payload));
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
      return Resp.success(adzsSvc.submitPaper(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/paper/form-fields")
  public Resp<Map<String, Object>> paperFormFields(HttpServletRequest request) {
    try {
      return Resp.success(adzsSvc.paperFormFields(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/paper/templates")
  public Resp<Map<String, Object>> paperTemplates(
    @RequestParam(defaultValue = "public") String type,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(required = false) String name,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.paperTemplates(uid(request), page, name, type));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/kaiti/templates")
  public Resp<Map<String, Object>> kaitiTemplates(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(required = false) String name,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.kaitiTemplates(uid(request), page, name));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/kaiti/outline")
  public Resp<Map<String, Object>> kaitiOutline(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.kaitiOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/kaiti/submit")
  public Resp<Map<String, Object>> submitKaiti(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitKaiti(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/rws/templates")
  public Resp<Map<String, Object>> rwsTemplates(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(required = false) String name,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.rwsTemplates(uid(request), page, name));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/rws/outline")
  public Resp<Map<String, Object>> rwsOutline(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.rwsOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/rws/submit")
  public Resp<Map<String, Object>> submitRws(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitRws(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/sx/templates")
  public Resp<Map<String, Object>> sxTemplates(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(required = false) String name,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.sxTemplates(uid(request), page, name));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sx/submit")
  public Resp<Map<String, Object>> submitSx(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitSx(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/sxrz/submit")
  public Resp<Map<String, Object>> submitSxrz(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitSxrz(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/ppt/templates")
  public Resp<Map<String, Object>> pptTemplates(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(required = false) String name,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.pptTemplates(uid(request), page, name));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ppt/outline")
  public Resp<Map<String, Object>> pptOutline(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.pptOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ppt/submit")
  public Resp<Map<String, Object>> submitPpt(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitPpt(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/ppt/preview/{orderId}")
  public Resp<Map<String, Object>> pptPreview(
    @PathVariable String orderId,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.pptPreview(uid(request), orderId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/autodoc/create")
  public Resp<Map<String, Object>> createAutodoc(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.autodocCreate(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/autodoc/list")
  public Resp<Map<String, Object>> autodocList(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.autodocList(uid(request), page, size, keyword));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/autodoc/detail/{templateId}")
  public Resp<Map<String, Object>> autodocDetail(
    @PathVariable String templateId,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.autodocDetail(uid(request), templateId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/autodoc/delete/{templateId}")
  public Resp<Map<String, Object>> autodocDelete(
    @PathVariable String templateId,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.autodocDelete(uid(request), templateId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/autodoc/status/{templateId}")
  public Resp<Map<String, Object>> autodocStatus(
    @PathVariable String templateId,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      Integer status = null;
      if (payload != null && payload.get("status") != null) {
        try {
          status = Integer.parseInt(String.valueOf(payload.get("status")));
        } catch (Exception ignore) {
          status = null;
        }
      }
      return Resp.success(adzsSvc.autodocChangeStatus(uid(request), templateId, status));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/paper/services")
  public Resp<Map<String, Object>> paperServices(HttpServletRequest request) {
    try {
      return Resp.success(adzsSvc.paperServices(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/aigc/config")
  public Resp<Map<String, Object>> aigcConfig(HttpServletRequest request) {
    try {
      return Resp.success(adzsSvc.aigcConfig(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/aigc/estimate")
  public Resp<Map<String, Object>> aigcEstimate(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.aigcEstimate(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/aigc/submit")
  public Resp<Map<String, Object>> submitAigc(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.submitAigc(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tools/literature")
  public Resp<Map<String, Object>> toolLiterature(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.toolLiterature(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tools/rewrite")
  public Resp<Map<String, Object>> toolRewrite(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.toolRewrite(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tools/illustration")
  public Resp<Map<String, Object>> toolIllustration(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.toolIllustration(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tools/chart")
  public Resp<Map<String, Object>> toolChart(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.toolChart(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tools/outline")
  public Resp<Map<String, Object>> toolOutline(
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.toolOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping(value = "/check/wordcount", consumes = "multipart/form-data")
  public Resp<Map<String, Object>> checkWordcount(
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.checkWordcount(uid(request), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping(value = "/check/create-order", consumes = "multipart/form-data")
  public Resp<Map<String, Object>> checkCreateOrder(
    @RequestParam("file") MultipartFile file,
    @RequestParam(value = "reportFile", required = false) MultipartFile reportFile,
    @RequestParam(required = false) Map<String, String> form,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.checkCreateOrder(uid(request), file, reportFile, castPayload(form)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/list")
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String scene,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.list(uid(request), page, size, keyword, status, scene));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/orders/paper")
  public Resp<PageData<Map<String, Object>>> paperOrders(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.list(uid(request), page, size, keyword, status, "paper"));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/orders/ppt")
  public Resp<PageData<Map<String, Object>>> pptOrders(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.list(uid(request), page, size, keyword, status, "ppt"));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/orders/action")
  public Resp<PageData<Map<String, Object>>> actionOrders(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.list(uid(request), page, size, keyword, status, "action"));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/orders/check")
  public Resp<PageData<Map<String, Object>>> checkOrders(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) String status,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.list(uid(request), page, size, keyword, status, "check"));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/download/{orderId}")
  public Resp<Map<String, Object>> download(
    @PathVariable String orderId,
    @RequestParam(required = false) String scene,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.download(uid(request), orderId, scene));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/status/{orderId}")
  public Resp<Map<String, Object>> status(
    @PathVariable String orderId,
    @RequestParam(required = false) String scene,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(adzsSvc.queryStatus(uid(request), orderId, scene));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof AdzsBizEx bx) return Resp.fail(bx.getCode(), bx.getMessage());
    return Resp.fail(Code.ERROR, ex.getMessage());
  }

  private Map<String, Object> castPayload(Map<String, String> source) {
    if (source == null || source.isEmpty()) return Map.of();
    return source.entrySet().stream().collect(
      java.util.stream.Collectors.toMap(
        Map.Entry::getKey,
        Map.Entry::getValue,
        (a, b) -> b,
        java.util.LinkedHashMap::new
      )
    );
  }
}
