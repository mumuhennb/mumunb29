package com.qingka.minimal.lwxd.yylw.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Component("lwxdYylwGateway")
public class YylwGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final Pattern AUTH_TOKEN_PATTERN = Pattern.compile("auth_token=([^;\\s]+)");

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;
  private final ConcurrentMap<String, String> directTokenCache = new ConcurrentHashMap<>();

  public YylwGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(10), Duration.ofSeconds(180));
  }

  public GatewayResp generateTitles(GatewayCfg cfg, String major, int count) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("major", major);
    payload.put("count", count);
    return postAct(cfg, "generate_titles", payload);
  }

  public GatewayResp generateOutline(GatewayCfg cfg, Map<String, Object> payload) {
    return postAct(cfg, "generate_outline", payload);
  }

  public GatewayResp submitPaper(GatewayCfg cfg, Map<String, Object> payload) {
    return postAct(cfg, "generate_paper", payload);
  }

  public GatewayResp submitRewrite(GatewayCfg cfg, boolean documentMode, Map<String, Object> payload) {
    return postAct(cfg, documentMode ? "rewrite_document" : "rewrite_text", payload);
  }

  public GatewayResp submitPolish(GatewayCfg cfg, boolean documentMode, Map<String, Object> payload) {
    return postAct(cfg, documentMode ? "polish_document" : "polish_text", payload);
  }

  public GatewayResp postJson(GatewayCfg cfg, String path, Object payload) {
    return requestDirectPath(cfg, HttpMethod.POST, path, payload, MediaType.APPLICATION_JSON, true);
  }

  public GatewayResp getJson(GatewayCfg cfg, String path) {
    return requestDirectPath(cfg, HttpMethod.GET, path, null, null, true);
  }

  public GatewayResp deleteJson(GatewayCfg cfg, String path) {
    return requestDirectPath(cfg, HttpMethod.DELETE, path, null, null, true);
  }

  public GatewayResp putJson(GatewayCfg cfg, String path, Object payload) {
    return requestDirectPath(cfg, HttpMethod.PUT, path, payload, MediaType.APPLICATION_JSON, true);
  }

  public BinaryResp downloadBinary(GatewayCfg cfg, String sourceUrl) {
    String raw = safeText(sourceUrl);
    if (raw.isEmpty()) {
      return new BinaryResp(false, 400, "download_url_empty", new byte[0], HttpHeaders.EMPTY);
    }

    boolean legacyMode = raw.contains("ajax.php?act=");
    String url = raw.startsWith("http://") || raw.startsWith("https://")
      ? raw
      : (legacyMode ? raw : resolveDirectUrl(cfg.baseUrl(), raw));

    if (legacyMode) {
      return requestBinary(url, buildLegacyHeaders(cfg));
    }
    return requestDirectBinary(cfg, url, true);
  }

  public String directUrl(GatewayCfg cfg, String path) {
    return resolveDirectUrl(cfg.baseUrl(), path);
  }

  public GatewayResp postForm(GatewayCfg cfg, String path, Map<String, Object> formFields) {
    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    if (formFields != null) {
      formFields.forEach((k, v) -> {
        if (k == null || k.isBlank() || v == null) return;
        body.add(k, String.valueOf(v));
      });
    }
    return requestDirectPath(cfg, HttpMethod.POST, path, body, MediaType.APPLICATION_FORM_URLENCODED, true);
  }

  public GatewayResp postMultipart(
    GatewayCfg cfg,
    String path,
    MultipartFile file,
    String fileField,
    String fileName,
    Map<String, Object> fields
  ) {
    if (file == null || file.isEmpty()) {
      return new GatewayResp(false, 500, 400, "upload_file_required", null, Map.of());
    }
    try {
      MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
      String partName = safeText(fileField);
      if (partName.isEmpty()) partName = "file";
      final String safeFileName = safeText(fileName).isEmpty() ? safeText(file.getOriginalFilename()) : safeText(fileName);
      body.add(
        partName,
        new ByteArrayResource(file.getBytes()) {
          @Override
          public String getFilename() {
            return safeFileName.isEmpty() ? "upload.docx" : safeFileName;
          }
        }
      );

      if (fields != null && !fields.isEmpty()) {
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
          String key = safeText(entry.getKey());
          Object value = entry.getValue();
          if (key.isEmpty() || value == null) continue;
          if (value instanceof Number || value instanceof Boolean || value instanceof CharSequence) {
            body.add(key, String.valueOf(value));
          } else {
            body.add(key, objectMapper.writeValueAsString(value));
          }
        }
      }

      return requestDirectPath(cfg, HttpMethod.POST, path, body, MediaType.MULTIPART_FORM_DATA, true);
    } catch (Exception ex) {
      return new GatewayResp(false, 500, 500, "upload_failed: " + safeText(ex.getMessage()), null, Map.of());
    }
  }

  public GatewayResp queryStatus(GatewayCfg cfg, String taskType, String taskId) {
    String action = actionForStatus(taskType);
    String encodedTaskId = URLEncoder.encode(taskId == null ? "" : taskId, StandardCharsets.UTF_8);
    String legacyUrl = resolveActUrl(cfg.baseUrl(), action) + "&task_id=" + encodedTaskId;

    GatewayResp legacyResp = requestJson(legacyUrl, HttpMethod.GET, null, buildLegacyHeaders(cfg), false);
    if (!shouldTryDirectApi(cfg, legacyResp)) {
      return legacyResp;
    }

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("task_id", taskId);
    GatewayResp directResp = requestDirectApi(cfg, action, payload, true);
    return directResp == null ? legacyResp : directResp;
  }

  public String buildDownloadUrl(GatewayCfg cfg, String taskType, String taskId) {
    String act = actionForDownload(taskType);
    String encodedTaskId = URLEncoder.encode(taskId == null ? "" : taskId, StandardCharsets.UTF_8);

    String base = safeText(cfg.baseUrl());
    if (base.contains("ajax.php")) {
      return resolveActUrl(base, act) + "&task_id=" + encodedTaskId;
    }

    String directPath = switch (safeText(taskType).toLowerCase(Locale.ROOT)) {
      case "paper" -> "/api/paper/download?task_id=" + encodedTaskId;
      case "rewrite" -> "/api/rewrite/download/" + encodedTaskId;
      case "polish" -> "/api/polish/download/" + encodedTaskId;
      case "taskbook" -> "/api/taskbook/download/" + encodedTaskId;
      case "proposal" -> "/api/proposal/download/" + encodedTaskId;
      case "internship_log" -> "/api/internship/log/download/" + encodedTaskId;
      case "internship_weekly" -> "/api/internship/weekly/download/" + encodedTaskId;
      case "internship_report" -> "/api/internship/report/download/" + encodedTaskId;
      case "format" -> "/api/format/download/" + encodedTaskId;
      case "literature_review" -> "/api/literature-review/download/" + encodedTaskId;
      case "ppt" -> "/api/ppt/download?task_id=" + encodedTaskId;
      default -> "";
    };
    if (directPath.isEmpty()) {
      return resolveActUrl(base, act) + "&task_id=" + encodedTaskId;
    }
    return resolveDirectUrl(base, directPath);
  }

  public GatewayResp callLegacyAction(GatewayCfg cfg, String action, Map<String, Object> payload) {
    return postAct(cfg, action, payload);
  }

  public GatewayResp callLegacyActionGet(GatewayCfg cfg, String action, Map<String, Object> query) {
    String legacyUrl = appendQuery(resolveActUrl(cfg.baseUrl(), action), query);
    GatewayResp legacyResp = requestJson(legacyUrl, HttpMethod.GET, null, buildLegacyHeaders(cfg), false);
    if (!shouldTryDirectApi(cfg, legacyResp)) {
      return legacyResp;
    }
    GatewayResp directResp = requestDirectApi(cfg, action, query, true);
    return directResp == null ? legacyResp : directResp;
  }

  public String buildLegacyActionUrl(GatewayCfg cfg, String action, Map<String, Object> query) {
    return appendQuery(resolveActUrl(cfg.baseUrl(), action), query);
  }

  private String actionForStatus(String taskType) {
    String type = safeText(taskType).toLowerCase(Locale.ROOT);
    if ("rewrite".equals(type)) return "get_rewrite_status";
    if ("polish".equals(type)) return "get_polish_status";
    if ("taskbook".equals(type)) return "get_taskbook_status";
    if ("proposal".equals(type)) return "get_proposal_status";
    if ("internship_log".equals(type)) return "internship_log_status";
    if ("internship_weekly".equals(type)) return "internship_weekly_status";
    if ("internship_report".equals(type)) return "internship_report_status";
    if ("format".equals(type)) return "get_format_status";
    if ("literature_review".equals(type)) return "literature_status";
    if ("ppt".equals(type)) return "ppt_status";
    return "get_task_status";
  }

  private String actionForDownload(String taskType) {
    String type = safeText(taskType).toLowerCase(Locale.ROOT);
    if ("rewrite".equals(type)) return "download_rewrite";
    if ("polish".equals(type)) return "download_polish";
    if ("taskbook".equals(type)) return "download_taskbook";
    if ("proposal".equals(type)) return "download_proposal";
    if ("internship_log".equals(type)) return "download_internship_log";
    if ("internship_weekly".equals(type)) return "download_internship_weekly";
    if ("internship_report".equals(type)) return "download_internship_report";
    if ("format".equals(type)) return "download_format_result";
    if ("literature_review".equals(type)) return "literature_download";
    if ("ppt".equals(type)) return "ppt_download";
    return "download_file";
  }

  private GatewayResp postAct(GatewayCfg cfg, String action, Object payload) {
    String legacyUrl = resolveActUrl(cfg.baseUrl(), action);
    GatewayResp legacyResp = requestJson(legacyUrl, HttpMethod.POST, payload, buildLegacyHeaders(cfg), false);

    if (!shouldTryDirectApi(cfg, legacyResp)) {
      return legacyResp;
    }

    GatewayResp directResp = requestDirectApi(cfg, action, payload, true);
    return directResp == null ? legacyResp : directResp;
  }

  private GatewayResp requestDirectApi(GatewayCfg cfg, String action, Object payload, boolean retryOnUnauthorized) {
    DirectRequest request = resolveDirectRequest(action, payload);
    if (request == null) return null;
    return requestDirectPath(cfg, request.method(), request.path(), request.body(), request.mediaType(), retryOnUnauthorized);
  }

  private GatewayResp requestDirectPath(
    GatewayCfg cfg,
    HttpMethod method,
    String path,
    Object body,
    MediaType mediaType,
    boolean retryOnUnauthorized
  ) {
    String token = ensureDirectApiToken(cfg, false);
    if (token.isEmpty()) {
      return new GatewayResp(false, 500, 401, "direct_api_login_failed", null, Map.of("mode", "direct"));
    }

    String url = resolveDirectUrl(cfg.baseUrl(), path);
    try {
      HttpHeaders headers = buildDirectHeaders(token);
      HttpEntity<?> entity;
      if (method == HttpMethod.GET || method == HttpMethod.DELETE) {
        entity = new HttpEntity<>(headers);
      } else if (body instanceof MultiValueMap<?, ?> mvBody) {
        headers.setContentType(mediaType == null ? MediaType.APPLICATION_FORM_URLENCODED : mediaType);
        entity = new HttpEntity<>(mvBody, headers);
      } else {
        headers.setContentType(mediaType == null ? MediaType.APPLICATION_JSON : mediaType);
        entity = new HttpEntity<>(writeBody(body), headers);
      }

      ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (HttpStatusCodeException ex) {
      int status = ex.getStatusCode().value();
      if (status == 401 && retryOnUnauthorized && hasDirectApiCredential(cfg)) {
        String refreshed = ensureDirectApiToken(cfg, true);
        if (!refreshed.isEmpty()) {
          return requestDirectPath(cfg, method, path, body, mediaType, false);
        }
      }
      return normalize(status, ex.getResponseBodyAsString(), null);
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int status = "timeout".equals(errorType) ? 504 : 500;
      return normalize(status, null, errorType + ": " + safeText(ex.getMessage()));
    } catch (Exception ex) {
      return normalize(500, null, "request_failed: " + safeText(ex.getMessage()));
    }
  }

  private BinaryResp requestDirectBinary(GatewayCfg cfg, String url, boolean retryOnUnauthorized) {
    String token = ensureDirectApiToken(cfg, false);
    if (token.isEmpty()) {
      return new BinaryResp(false, 401, "direct_api_login_failed", new byte[0], HttpHeaders.EMPTY);
    }

    try {
      HttpHeaders headers = buildDirectHeaders(token);
      headers.setAccept(List.of(MediaType.ALL));
      ResponseEntity<byte[]> response = restTemplate.exchange(
        url,
        HttpMethod.GET,
        new HttpEntity<>(headers),
        byte[].class
      );
      byte[] body = response.getBody() == null ? new byte[0] : response.getBody();
      return new BinaryResp(true, response.getStatusCode().value(), "ok", body, response.getHeaders());
    } catch (HttpStatusCodeException ex) {
      int status = ex.getStatusCode().value();
      if (status == 401 && retryOnUnauthorized && hasDirectApiCredential(cfg)) {
        String refreshed = ensureDirectApiToken(cfg, true);
        if (!refreshed.isEmpty()) {
          return requestDirectBinary(cfg, url, false);
        }
      }
      String msg = safeText(ex.getResponseBodyAsString());
      if (msg.isEmpty()) msg = "upstream_http_" + status;
      return new BinaryResp(false, status, msg, new byte[0], ex.getResponseHeaders() == null ? HttpHeaders.EMPTY : ex.getResponseHeaders());
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int status = "timeout".equals(errorType) ? 504 : 500;
      return new BinaryResp(false, status, errorType + ": " + safeText(ex.getMessage()), new byte[0], HttpHeaders.EMPTY);
    } catch (Exception ex) {
      return new BinaryResp(false, 500, "request_failed: " + safeText(ex.getMessage()), new byte[0], HttpHeaders.EMPTY);
    }
  }

  private BinaryResp requestBinary(String url, HttpHeaders headers) {
    try {
      HttpHeaders requestHeaders = headers == null ? new HttpHeaders() : new HttpHeaders(headers);
      requestHeaders.setAccept(List.of(MediaType.ALL));
      ResponseEntity<byte[]> response = restTemplate.exchange(
        url,
        HttpMethod.GET,
        new HttpEntity<>(requestHeaders),
        byte[].class
      );
      byte[] body = response.getBody() == null ? new byte[0] : response.getBody();
      return new BinaryResp(true, response.getStatusCode().value(), "ok", body, response.getHeaders());
    } catch (HttpStatusCodeException ex) {
      int status = ex.getStatusCode().value();
      String msg = safeText(ex.getResponseBodyAsString());
      if (msg.isEmpty()) msg = "upstream_http_" + status;
      return new BinaryResp(false, status, msg, new byte[0], ex.getResponseHeaders() == null ? HttpHeaders.EMPTY : ex.getResponseHeaders());
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int status = "timeout".equals(errorType) ? 504 : 500;
      return new BinaryResp(false, status, errorType + ": " + safeText(ex.getMessage()), new byte[0], HttpHeaders.EMPTY);
    } catch (Exception ex) {
      return new BinaryResp(false, 500, "request_failed: " + safeText(ex.getMessage()), new byte[0], HttpHeaders.EMPTY);
    }
  }

  private GatewayResp requestJson(String url, HttpMethod method, Object payload, HttpHeaders headers, boolean includeEmptyBody) {
    try {
      String body = payload == null ? "" : writeBody(payload);
      HttpEntity<String> entity =
        method == HttpMethod.GET
          ? new HttpEntity<>(headers)
          : new HttpEntity<>(body.isEmpty() && !includeEmptyBody ? "{}" : body, headers);
      ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (HttpStatusCodeException ex) {
      return normalize(ex.getStatusCode().value(), ex.getResponseBodyAsString(), null);
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int status = "timeout".equals(errorType) ? 504 : 500;
      return normalize(status, null, errorType + ": " + safeText(ex.getMessage()));
    } catch (Exception ex) {
      return normalize(500, null, "request_failed: " + safeText(ex.getMessage()));
    }
  }

  private HttpHeaders buildLegacyHeaders(GatewayCfg cfg) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));

    String token = safeText(cfg.token());
    if (!token.isEmpty()) {
      headers.set("token", token);
      headers.set("Token", token);
      headers.set("Authorization", "Bearer " + token);
      headers.set("Cookie", "auth_token=" + token);
    }
    return headers;
  }

  private HttpHeaders buildDirectHeaders(String token) {
    HttpHeaders headers = new HttpHeaders();
    headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));
    if (!safeText(token).isEmpty()) {
      headers.set("Cookie", "auth_token=" + token);
      headers.set("Authorization", "Bearer " + token);
      headers.set("token", token);
      headers.set("Token", token);
    }
    return headers;
  }

  private boolean shouldTryDirectApi(GatewayCfg cfg, GatewayResp legacyResp) {
    if (!hasDirectApiCredential(cfg)) return false;
    if (legacyResp.ok()) return false;
    return true;
  }

  private boolean hasDirectApiCredential(GatewayCfg cfg) {
    return !safeText(cfg.username()).isEmpty() && !safeText(cfg.password()).isEmpty();
  }

  private String ensureDirectApiToken(GatewayCfg cfg, boolean forceRefresh) {
    String manualToken = safeText(cfg.token());
    if (!manualToken.isEmpty() && !forceRefresh) {
      return manualToken;
    }
    if (!hasDirectApiCredential(cfg)) {
      return manualToken;
    }

    String key = buildDirectTokenCacheKey(cfg);
    if (!forceRefresh) {
      String cached = safeText(directTokenCache.get(key));
      if (!cached.isEmpty()) {
        return cached;
      }
    }

    String token = loginDirectApi(cfg);
    if (!token.isEmpty()) {
      directTokenCache.put(key, token);
    } else if (forceRefresh) {
      directTokenCache.remove(key);
    }
    return token;
  }

  private String loginDirectApi(GatewayCfg cfg) {
    try {
      String url = resolveDirectUrl(cfg.baseUrl(), "/api/user/login");
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("username", safeText(cfg.username()));
      payload.put("password", safeText(cfg.password()));

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));

      ResponseEntity<String> response = restTemplate.exchange(
        url,
        HttpMethod.POST,
        new HttpEntity<>(writeBody(payload), headers),
        String.class
      );

      String token = extractAuthToken(response.getHeaders(), response.getBody());
      if (!token.isEmpty()) return token;
      return safeText(cfg.token());
    } catch (Exception ignored) {
      return "";
    }
  }

  private String extractAuthToken(HttpHeaders headers, String body) {
    List<String> cookies = headers.get(HttpHeaders.SET_COOKIE);
    if (cookies != null) {
      for (String cookie : cookies) {
        Matcher matcher = AUTH_TOKEN_PATTERN.matcher(safeText(cookie));
        if (matcher.find()) {
          return safeText(matcher.group(1));
        }
      }
    }

    try {
      Map<String, Object> parsed = body == null || body.isBlank() ? Map.of() : objectMapper.readValue(body, MAP_TYPE);
      Object data = parsed.get("data");
      if (data instanceof Map<?, ?> dataMap) {
        Object token = dataMap.get("token");
        if (token != null) return safeText(token);
      }
      Object token = parsed.get("token");
      return token == null ? "" : safeText(token);
    } catch (Exception ignored) {
      return "";
    }
  }

  private String buildDirectTokenCacheKey(GatewayCfg cfg) {
    return resolveDirectUrl(cfg.baseUrl(), "") + "|" + safeText(cfg.username()) + "|" + safeText(cfg.password());
  }

  private DirectRequest resolveDirectRequest(String action, Object payload) {
    String safeAction = safeText(action).toLowerCase(Locale.ROOT);
    if (safeAction.isEmpty()) return null;

    return switch (safeAction) {
      case "generate_titles" -> new DirectRequest(HttpMethod.POST, "/api/paper/generate-titles", payload, MediaType.APPLICATION_JSON);
      case "generate_outline" -> new DirectRequest(HttpMethod.POST, "/api/paper/generate-outline", payload, MediaType.APPLICATION_JSON);
      case "generate_paper" -> new DirectRequest(HttpMethod.POST, "/api/paper/generate", payload, MediaType.APPLICATION_JSON);
      case "rewrite_text" -> new DirectRequest(HttpMethod.POST, "/api/rewrite/text", payload, MediaType.APPLICATION_JSON);
      case "polish_text" -> new DirectRequest(HttpMethod.POST, "/api/polish/text", payload, MediaType.APPLICATION_JSON);
      case "generate_taskbook" -> new DirectRequest(HttpMethod.POST, "/api/taskbook/generate-by-title", payload, MediaType.APPLICATION_JSON);
      case "generate_proposal" -> new DirectRequest(HttpMethod.POST, "/api/proposal/generate-by-title", payload, MediaType.APPLICATION_JSON);
      case "generate_internship_log" -> new DirectRequest(HttpMethod.POST, "/api/internship/log/generate", payload, MediaType.APPLICATION_JSON);
      case "generate_internship_weekly" ->
        new DirectRequest(HttpMethod.POST, "/api/internship/weekly/generate", payload, MediaType.APPLICATION_JSON);
      case "generate_internship_report" ->
        new DirectRequest(HttpMethod.POST, "/api/internship/report/generate", payload, MediaType.APPLICATION_JSON);
      case "literature_search" -> new DirectRequest(HttpMethod.POST, "/api/literature-review/search", payload, MediaType.APPLICATION_JSON);
      case "literature_generate" -> new DirectRequest(HttpMethod.POST, "/api/literature-review/generate", payload, MediaType.APPLICATION_JSON);
      case "get_format_templates" -> new DirectRequest(HttpMethod.GET, "/api/format/templates", null, null);
      case "ppt_templates" -> new DirectRequest(HttpMethod.GET, "/api/ppt/local-templates", null, null);
      case "ppt_history" -> new DirectRequest(HttpMethod.GET, "/api/ppt/tasks", null, null);
      case "get_paper_list" -> new DirectRequest(HttpMethod.GET, "/api/paper/history", null, null);
      case "paper_history" -> new DirectRequest(HttpMethod.GET, "/api/paper/history", null, null);
      case "rewrite_history" -> new DirectRequest(HttpMethod.GET, "/api/rewrite/history", null, null);
      case "taskbook_history" -> new DirectRequest(HttpMethod.GET, "/api/taskbook/history", null, null);
      case "proposal_history" -> new DirectRequest(HttpMethod.GET, "/api/proposal/history", null, null);
      case "internship_log_history" -> new DirectRequest(HttpMethod.GET, "/api/internship/log/history", null, null);
      case "internship_weekly_history" -> new DirectRequest(HttpMethod.GET, "/api/internship/weekly/history", null, null);
      case "internship_report_history" -> new DirectRequest(HttpMethod.GET, "/api/internship/report/history", null, null);
      case "format_history" -> new DirectRequest(HttpMethod.GET, "/api/format/history", null, null);
      case "literature_history" -> new DirectRequest(HttpMethod.GET, "/api/literature-review/history", null, null);
      case "generate_paper_taskbook" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(
          HttpMethod.POST,
          "/api/paper-management/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8) + "/generate-taskbook",
          Map.of(),
          MediaType.APPLICATION_JSON
        );
      }
      case "generate_paper_proposal" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(
          HttpMethod.POST,
          "/api/paper-management/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8) + "/generate-proposal",
          Map.of(),
          MediaType.APPLICATION_JSON
        );
      }
      case "get_paper_taskbook_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(
          HttpMethod.GET,
          "/api/paper-management/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8) + "/taskbook-status",
          null,
          null
        );
      }
      case "get_paper_proposal_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(
          HttpMethod.GET,
          "/api/paper-management/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8) + "/proposal-status",
          null,
          null
        );
      }
      case "get_task_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/paper/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "get_rewrite_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/rewrite/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "get_polish_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/polish/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "get_taskbook_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/taskbook/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "get_proposal_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/proposal/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "internship_log_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/internship/log/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "internship_weekly_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/internship/weekly/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "internship_report_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/internship/report/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "get_format_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/format/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "literature_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/literature-review/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "ppt_status" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.GET, "/api/ppt/status/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_taskbook" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/taskbook/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_proposal" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/proposal/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_internship_log" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/internship/log/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_internship_weekly" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/internship/weekly/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_internship_report" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/internship/report/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "delete_format_task" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/format/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      case "literature_delete" -> {
        String taskId = resolveTaskId(payload);
        if (taskId.isEmpty()) yield null;
        yield new DirectRequest(HttpMethod.DELETE, "/api/literature-review/task/" + URLEncoder.encode(taskId, StandardCharsets.UTF_8), null, null);
      }
      default -> null;
    };
  }

  private String resolveTaskId(Object payload) {
    if (payload instanceof Map<?, ?> map) {
      Object taskId = map.get("task_id");
      if (taskId == null) taskId = map.get("taskId");
      if (taskId == null) taskId = map.get("id");
      return safeText(taskId);
    }
    return "";
  }

  private String writeBody(Object payload) throws Exception {
    if (payload == null) return "{}";
    return payload instanceof String ? (String) payload : objectMapper.writeValueAsString(payload);
  }

  private GatewayResp normalize(int httpStatus, String body, String transportError) {
    Map<String, Object> raw = new LinkedHashMap<>();
    int code = 500;
    String msg;
    Object data = null;

    if (transportError != null && !transportError.isBlank()) {
      raw.put("transportError", transportError);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "network_error", null, raw);
    }

    if (body == null || body.isBlank()) {
      raw.put("rawBody", "");
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "empty_response", null, raw);
    }

    try {
      raw = objectMapper.readValue(body, MAP_TYPE);
    } catch (Exception ignored) {
      raw = new LinkedHashMap<>();
      raw.put("rawBody", body);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "non_json_response", null, raw);
    }

    int upstreamCode = parseCode(raw.get("code"), httpStatus);
    msg = safeText(raw.get("msg"));
    if (msg.isEmpty()) msg = safeText(raw.get("message"));
    data = raw.get("data");
    if (data == null && !raw.isEmpty()) data = raw;

    boolean ok = upstreamCode == 0 || upstreamCode == 200;
    if (!ok && raw.get("success") instanceof Boolean b && b) ok = true;

    code = ok ? 200 : 500;
    if (msg.isEmpty()) msg = ok ? "ok" : "upstream_failed";
    raw.put("httpStatus", httpStatus);
    return new GatewayResp(ok, code, httpStatus, msg, data, raw);
  }

  private String classifyTransportError(String message) {
    String text = safeText(message).toLowerCase(Locale.ROOT);
    if (text.contains("timed out") || text.contains("timeout") || text.contains("read timed out") || text.contains("connect timed out")) {
      return "timeout";
    }
    return "network_error";
  }

  private int parseCode(Object source, int httpStatus) {
    if (source == null) return httpStatus == 200 ? 0 : 500;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return httpStatus == 200 ? 0 : 500;
    }
  }

  private String resolveActUrl(String baseUrl, String action) {
    String base = safeText(baseUrl);
    if (base.isEmpty()) return "ajax.php?act=" + action;

    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      base = "http://" + base;
    }

    if (base.contains("ajax.php")) {
      return base + (base.contains("?") ? "&" : "?") + "act=" + action;
    }

    if (!base.endsWith("/")) base = base + "/";
    return base + "ajax.php?act=" + action;
  }

  private String appendQuery(String url, Map<String, Object> query) {
    if (query == null || query.isEmpty()) return url;
    StringBuilder sb = new StringBuilder(url);
    boolean first = !url.contains("?");
    for (Map.Entry<String, Object> entry : query.entrySet()) {
      String key = safeText(entry.getKey());
      String value = safeText(entry.getValue());
      if (key.isEmpty() || value.isEmpty()) continue;
      sb
        .append(first ? '?' : '&')
        .append(URLEncoder.encode(key, StandardCharsets.UTF_8))
        .append('=')
        .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
      first = false;
    }
    return sb.toString();
  }

  private String resolveDirectUrl(String baseUrl, String path) {
    String base = safeText(baseUrl);
    if (base.isEmpty()) return safeText(path);
    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      base = "http://" + base;
    }
    while (base.endsWith("/")) {
      base = base.substring(0, base.length() - 1);
    }
    String safePath = safeText(path);
    if (safePath.isEmpty()) return base;
    if (!safePath.startsWith("/")) safePath = "/" + safePath;
    return base + safePath;
  }

  private RestTemplate buildTemplate(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) connectTimeout.toMillis());
    factory.setReadTimeout((int) readTimeout.toMillis());
    return new RestTemplate(factory);
  }

  private String safeText(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private record DirectRequest(HttpMethod method, String path, Object body, MediaType mediaType) {}

  public record GatewayCfg(String baseUrl, String token, String username, String password) {}

  public record GatewayResp(boolean ok, int code, int httpStatus, String msg, Object data, Map<String, Object> raw) {}

  public record BinaryResp(boolean ok, int httpStatus, String msg, byte[] body, HttpHeaders headers) {}
}
