package com.qingka.minimal.lwxd.yylw;

import com.qingka.minimal.common.Code;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.lwxd.yylw.exception.YylwBizEx;
import com.qingka.minimal.lwxd.yylw.service.YylwSvc;
import com.qingka.minimal.security.LoginSes;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController("lwxdYylwCtl")
@RequestMapping("/api/lwxd/yylw")
public class YylwCtl {
  private final YylwSvc yylwSvc;

  public YylwCtl(YylwSvc yylwSvc) {
    this.yylwSvc = yylwSvc;
  }

  @GetMapping("/health")
  public Resp<Map<String, Object>> health(HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.health(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/price")
  public Resp<Map<String, Object>> price(HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.priceInfo(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/list")
  public Resp<PageData<Map<String, Object>>> list(
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) String taskType,
    @RequestParam(required = false) String status,
    @RequestParam(required = false) String keyword,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yylwSvc.list(uid(request), page, size, taskType, status, keyword));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/detail/{id}")
  public Resp<Map<String, Object>> detail(@PathVariable Integer id, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.detail(uid(request), id));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/titles")
  public Resp<Map<String, Object>> titles(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.generateTitles(uid(request), str(payload == null ? null : payload.get("major")), parseInt(payload == null ? null : payload.get("count"))));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/outline")
  public Resp<Map<String, Object>> outline(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.generateOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper/submit")
  public Resp<Map<String, Object>> submitPaper(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitPaper(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/rewrite/submit")
  public Resp<Map<String, Object>> submitRewrite(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitRewrite(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/rewrite/document/submit")
  public Resp<Map<String, Object>> submitRewriteDocument(
    @RequestParam("file") MultipartFile file,
    @RequestParam(required = false) Map<String, String> form,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yylwSvc.submitRewriteDocument(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/polish/submit")
  public Resp<Map<String, Object>> submitPolish(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitPolish(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/polish/document/submit")
  public Resp<Map<String, Object>> submitPolishDocument(
    @RequestParam("file") MultipartFile file,
    @RequestParam(required = false) Map<String, String> form,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yylwSvc.submitPolishDocument(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/taskbook/submit")
  public Resp<Map<String, Object>> submitTaskbook(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitTaskbook(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/taskbook/file/submit")
  public Resp<Map<String, Object>> submitTaskbookFile(@RequestParam("file") MultipartFile file, @RequestParam(required = false) Map<String, String> form, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitTaskbookFile(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/proposal/submit")
  public Resp<Map<String, Object>> submitProposal(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitProposal(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/proposal/file/submit")
  public Resp<Map<String, Object>> submitProposalFile(@RequestParam("file") MultipartFile file, @RequestParam(required = false) Map<String, String> form, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitProposalFile(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/internship/log/submit")
  public Resp<Map<String, Object>> submitInternshipLog(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitInternshipLog(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/internship/weekly/submit")
  public Resp<Map<String, Object>> submitInternshipWeekly(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitInternshipWeekly(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/internship/report/submit")
  public Resp<Map<String, Object>> submitInternshipReport(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitInternshipReport(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/format/submit")
  public Resp<Map<String, Object>> submitFormat(@RequestParam("file") MultipartFile file, @RequestParam(required = false) Map<String, String> form, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitFormat(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/literature/search")
  public Resp<Map<String, Object>> searchLiterature(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.searchLiterature(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/literature/submit")
  public Resp<Map<String, Object>> submitLiterature(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitLiterature(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tool/parse-word-count")
  public Resp<Map<String, Object>> parseWordCount(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.parseWordCount(uid(request), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/tool/parse-proposal")
  public Resp<Map<String, Object>> parseProposal(@RequestParam("file") MultipartFile file, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.parseProposal(uid(request), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/history/{historyType}")
  public Resp<Map<String, Object>> history(@PathVariable String historyType, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.queryHistory(uid(request), historyType));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper-management/list")
  public Resp<Map<String, Object>> paperManagementList(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.paperManagementList(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper-management/addon/{addonType}/generate")
  public Resp<Map<String, Object>> paperAddonGenerate(
    @PathVariable String addonType,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      return Resp.success(yylwSvc.paperAddonGenerate(uid(request), taskId, addonType));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper-management/addon/{addonType}/status")
  public Resp<Map<String, Object>> paperAddonStatus(
    @PathVariable String addonType,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      return Resp.success(yylwSvc.paperAddonStatus(uid(request), taskId, addonType));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/paper-management/download")
  public Resp<Map<String, Object>> paperManagementDownload(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      String fileType = str(payload == null ? null : payload.get("fileType"));
      if (fileType.isEmpty()) fileType = str(payload == null ? null : payload.get("file_type"));
      return Resp.success(yylwSvc.paperManagementDownload(uid(request), taskId, fileType));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/template/list")
  public Resp<List<Map<String, Object>>> templateList(
    @RequestParam(required = false) String keyword,
    @RequestParam(required = false) Boolean isPublic,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yylwSvc.templateList(uid(request), keyword, isPublic));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/template/detail/{templateId}")
  public Resp<Map<String, Object>> templateDetail(@PathVariable String templateId, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.templateDetail(uid(request), templateId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/create")
  public Resp<Map<String, Object>> templateCreate(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.templateCreate(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/update/{templateId}")
  public Resp<Map<String, Object>> templateUpdate(
    @PathVariable String templateId,
    @RequestBody(required = false) Map<String, Object> payload,
    HttpServletRequest request
  ) {
    try {
      return Resp.success(yylwSvc.templateUpdate(uid(request), templateId, payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/delete/{templateId}")
  public Resp<Map<String, Object>> templateDelete(@PathVariable String templateId, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.templateDelete(uid(request), templateId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/upload-cover")
  public Resp<Map<String, Object>> templateUploadCover(
    @RequestParam(value = "templateId", required = false) String templateId,
    @RequestParam(value = "template_id", required = false) String templateIdSnake,
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      String id = str(templateId);
      if (id.isEmpty()) id = str(templateIdSnake);
      return Resp.success(yylwSvc.templateUploadCover(uid(request), id, file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/delete-cover/{templateId}")
  public Resp<Map<String, Object>> templateDeleteCover(@PathVariable String templateId, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.templateDeleteCover(uid(request), templateId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/template/parse-format")
  public Resp<Map<String, Object>> templateParseFormat(
    @RequestParam(value = "templateId", required = false) String templateId,
    @RequestParam(value = "template_id", required = false) String templateIdSnake,
    @RequestParam("file") MultipartFile file,
    HttpServletRequest request
  ) {
    try {
      String id = str(templateId);
      if (id.isEmpty()) id = str(templateIdSnake);
      return Resp.success(yylwSvc.templateParseFormat(uid(request), id, file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/format/templates")
  public Resp<List<Map<String, Object>>> listFormatTemplates(HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.listFormatTemplates(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @GetMapping("/ppt/templates")
  public Resp<List<Map<String, Object>>> listPptTemplates(HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.listPptTemplates(uid(request)));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ppt/submit")
  public Resp<Map<String, Object>> submitPpt(@RequestParam("file") MultipartFile file, @RequestParam(required = false) Map<String, String> form, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.submitPpt(uid(request), map(form), file));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ppt/outline/update")
  public Resp<Map<String, Object>> updatePptOutline(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.updatePptOutline(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/ppt/generate")
  public Resp<Map<String, Object>> generatePpt(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      return Resp.success(yylwSvc.generatePpt(uid(request), payload));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/status")
  public Resp<Map<String, Object>> status(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      return Resp.success(yylwSvc.status(uid(request), id, taskId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/download")
  public Resp<Map<String, Object>> download(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      return Resp.success(yylwSvc.download(uid(request), id, taskId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  @PostMapping("/download/file")
  public ResponseEntity<byte[]> downloadFile(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      String fileType = str(payload == null ? null : payload.get("fileType"));
      if (fileType.isEmpty()) fileType = str(payload == null ? null : payload.get("file_type"));

      YylwSvc.FilePayload file = yylwSvc.downloadFile(uid(request), id, taskId, fileType);
      String contentType = str(file.contentType());
      if (contentType.isEmpty()) contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
      String name = str(file.fileName());
      if (name.isEmpty()) name = "download.docx";
      String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.parseMediaType(contentType));
      headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name.replace("\"", "") + "\"; filename*=UTF-8''" + encoded);
      headers.setCacheControl("no-store, no-cache, must-revalidate");
      byte[] body = file.bytes() == null ? new byte[0] : file.bytes();
      headers.setContentLength(body.length);
      return ResponseEntity.ok().headers(headers).body(body);
    } catch (RuntimeException ex) {
      return failDownload(ex);
    }
  }

  @PostMapping("/delete")
  public Resp<Map<String, Object>> delete(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request) {
    try {
      Integer id = parseInt(payload == null ? null : payload.get("id"));
      String taskId = str(payload == null ? null : payload.get("taskId"));
      if (taskId.isEmpty()) taskId = str(payload == null ? null : payload.get("task_id"));
      return Resp.success(yylwSvc.deleteTask(uid(request), id, taskId));
    } catch (RuntimeException ex) {
      return fail(ex);
    }
  }

  private Integer uid(HttpServletRequest request) {
    LoginSes ses = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
    return ses == null ? null : ses.getUserId();
  }

  private Integer parseInt(Object source) {
    if (source == null) return null;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private String str(Object source) {
    return source == null ? "" : String.valueOf(source).trim();
  }

  private Map<String, Object> map(Map<String, String> form) {
    Map<String, Object> out = new java.util.LinkedHashMap<>();
    if (form != null) out.putAll(form);
    return out;
  }

  private <T> Resp<T> fail(RuntimeException ex) {
    if (ex instanceof YylwBizEx bx) return Resp.fail(bx.getCode(), bx.getMessage());
    return Resp.fail(Code.ERROR, ex.getMessage());
  }

  private ResponseEntity<byte[]> failDownload(RuntimeException ex) {
    int status = 500;
    String msg = ex.getMessage();
    if (ex instanceof YylwBizEx bx) {
      status = bx.getCode();
      msg = bx.getMessage();
    }
    if (status < 100 || status > 599) status = 500;
    String safe = escapeJson(msg == null ? "download_failed" : msg);
    String json = "{\"code\":" + status + ",\"msg\":\"" + safe + "\",\"data\":null}";
    return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(json.getBytes(StandardCharsets.UTF_8));
  }

  private String escapeJson(String source) {
    return source
      .replace("\\", "\\\\")
      .replace("\"", "\\\"")
      .replace("\r", " ")
      .replace("\n", " ");
  }
}
