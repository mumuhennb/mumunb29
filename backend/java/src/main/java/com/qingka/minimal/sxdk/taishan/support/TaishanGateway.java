package com.qingka.minimal.sxdk.taishan.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component("sxdkTaishanGateway")
public class TaishanGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;

  public TaishanGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(5), Duration.ofSeconds(12));
  }

  public GatewayResp addOrder(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "addOrder", admin, token, payload);
  }

  public GatewayResp editOrder(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "editOrder", admin, token, payload);
  }

  public GatewayResp deleteOrder(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "deleteOrder", admin, token, payload);
  }

  public GatewayResp searchPhoneInfo(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "searchPhoneInfo", admin, token, payload);
  }

  public GatewayResp getLog(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "getLog", admin, token, payload);
  }

  public GatewayResp getNotice(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "getNotice", admin, token, payload);
  }

  public GatewayResp selectOrderById(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "selectOrderById", admin, token, payload);
  }

  public GatewayResp setCheckCode(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "setCheckCode", admin, token, payload);
  }

  public GatewayResp setHolidayCode(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "setHolidayCode", admin, token, payload);
  }

  public GatewayResp nowCheck(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "nowCheck", admin, token, payload);
  }

  public GatewayResp buPapers(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "buPapers", admin, token, payload);
  }

  public GatewayResp getAsyncTask(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "getAsyncTask", admin, token, payload);
  }

  public GatewayResp xybBindWx(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "xybBindWx", admin, token, payload);
  }

  public GatewayResp getWxPush(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "getWxPush", admin, token, payload);
  }

  public GatewayResp xxyGetSchoolList(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "xxyGetSchoolList", admin, token, payload);
  }

  public GatewayResp xxtGetSchoolList(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "xxtGetSchoolList", admin, token, payload);
  }

  public GatewayResp hzjGetSchoolList(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "hzjGetSchoolList", admin, token, payload);
  }

  public GatewayResp xxyAddressSearchPoi(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "xxyAddressSearchPoi", admin, token, payload);
  }

  public GatewayResp wxpush(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "wxpush", admin, token, payload);
  }

  public GatewayResp getCommentList(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "getCommentList", admin, token, payload);
  }

  public GatewayResp addComment(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "addComment", admin, token, payload);
  }

  public GatewayResp yunOrder(String baseUrl, String admin, String token, Map<String, Object> payload) {
    return call(baseUrl, "yunOrder", admin, token, payload);
  }

  public GatewayResp call(String baseUrl, String action, String admin, String token, Map<String, Object> payload) {
    Map<String, Object> request = new LinkedHashMap<>();
    if (payload != null) {
      request.putAll(payload);
    }
    request.put("admin", safeText(admin));
    request.put("token", safeText(token));
    return postJson(baseUrl, action, token, request);
  }

  private GatewayResp postJson(String baseUrl, String action, String token, Map<String, Object> payload) {
    String url = joinUrl(baseUrl, action);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setAcceptCharset(java.util.List.of(StandardCharsets.UTF_8));
      if (token != null && !token.trim().isEmpty()) {
        String tk = token.trim();
        headers.set("token", tk);
        headers.set("Token", tk);
      }

      String body = objectMapper.writeValueAsString(payload == null ? Map.of() : payload);
      ResponseEntity<String> response =
        restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int status = "timeout".equals(errorType) ? 504 : 500;
      return normalize(status, null, errorType + ": " + safeText(ex.getMessage()));
    } catch (Exception ex) {
      return normalize(500, null, "request_failed: " + safeText(ex.getMessage()));
    }
  }

  private GatewayResp normalize(int httpStatus, String body, String transportError) {
    Map<String, Object> raw = new LinkedHashMap<>();
    int code = 500;
    String msg;
    Object data = null;

    if (transportError != null && !transportError.isBlank()) {
      raw.put("transportError", transportError);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "network_error", data, raw);
    }

    if (body == null || body.isBlank()) {
      raw.put("rawBody", "");
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "empty_response", data, raw);
    }

    try {
      raw = objectMapper.readValue(body, MAP_TYPE);
    } catch (Exception ignored) {
      raw = new LinkedHashMap<>();
      raw.put("rawBody", body);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, code, httpStatus, "non_json_response", data, raw);
    }

    int upstreamCode = parseCode(raw.get("code"), Integer.MIN_VALUE);
    String upstreamMsg = safeText(raw.get("msg"));
    Object upstreamData = raw.get("data");
    boolean ok = upstreamCode == 0 || upstreamCode == 200 || (upstreamCode == Integer.MIN_VALUE && httpStatus / 100 == 2);

    code = ok ? 200 : 500;
    msg = upstreamMsg.isEmpty() ? (ok ? "ok" : "upstream_failed") : upstreamMsg;
    data = upstreamData;
    raw.put("httpStatus", httpStatus);
    if (upstreamCode != Integer.MIN_VALUE) {
      raw.put("upstreamCode", upstreamCode);
    }
    return new GatewayResp(ok, code, httpStatus, msg, data, raw);
  }

  private String classifyTransportError(String message) {
    String text = safeText(message).toLowerCase(Locale.ROOT);
    if (
      text.contains("timed out") ||
      text.contains("timeout") ||
      text.contains("read timed out") ||
      text.contains("connect timed out")
    ) {
      return "timeout";
    }
    return "network_error";
  }

  private int parseCode(Object source, int dft) {
    if (source == null) return dft;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private String safeText(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String joinUrl(String baseUrl, String action) {
    String base = safeText(baseUrl);
    if (base.isEmpty()) {
      return safeText(action);
    }
    if (!base.endsWith("/")) {
      base += "/";
    }
    String suffix = safeText(action);
    while (suffix.startsWith("/")) {
      suffix = suffix.substring(1);
    }
    return base + suffix;
  }

  private RestTemplate buildTemplate(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) connectTimeout.toMillis());
    factory.setReadTimeout((int) readTimeout.toMillis());
    return new RestTemplate(factory);
  }

  public record GatewayResp(
    boolean ok,
    int code,
    int httpStatus,
    String msg,
    Object data,
    Map<String, Object> raw
  ) {}
}
