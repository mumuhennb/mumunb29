package com.qingka.minimal.sxdk.appui.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component("sxdkAppuiGateway")
public class AppuiGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new TypeReference<>() {};

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;

  public AppuiGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(5), Duration.ofSeconds(15));
  }

  public GatewayResp getClassList(String baseUrl) {
    return get(baseUrl, "get_xm");
  }

  public GatewayResp getSchoolList(String baseUrl, String pid) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("pid", pid);
    return get(baseUrl, "get_school_list", query);
  }

  public GatewayResp getAccount(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "get", key, payload);
  }

  public GatewayResp chadan(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "chadan", key, payload);
  }

  public GatewayResp chadan2(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "chadan2", key, payload);
  }

  public GatewayResp add(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "add", key, payload);
  }

  public GatewayResp edit(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "edit", key, payload);
  }

  public GatewayResp chaLog(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "cha_log", key, payload);
  }

  public GatewayResp resetLog(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "reset_log", key, payload);
  }

  public GatewayResp addDays(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "jia", key, payload);
  }

  public GatewayResp tk(String baseUrl, String key, Map<String, Object> payload) {
    return post(baseUrl, "tk", key, payload);
  }

  private GatewayResp get(String baseUrl, String act) {
    return get(baseUrl, act, null);
  }

  private GatewayResp get(String baseUrl, String act, Map<String, Object> queryParams) {
    String url = buildUrl(baseUrl, act);
    if (queryParams != null && !queryParams.isEmpty()) {
      UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(url);
      queryParams.forEach((k, v) -> {
        if (v != null) {
          builder.queryParam(String.valueOf(k), String.valueOf(v));
        }
      });
      url = builder.build(true).toUriString();
    }
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));
      ResponseEntity<String> response = restTemplate.getForEntity(url, String.class);
      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (RestClientException ex) {
      return normalize(500, null, classifyTransportError(ex.getMessage()) + ": " + safeText(ex.getMessage()));
    } catch (Exception ex) {
      return normalize(500, null, "request_failed: " + safeText(ex.getMessage()));
    }
  }

  private GatewayResp post(String baseUrl, String act, String key, Map<String, Object> payload) {
    String url = buildUrl(baseUrl, act);
    try {
      MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
      if (key != null && !key.trim().isEmpty()) {
        form.add("key", key.trim());
      }
      if (payload != null) {
        payload.forEach((k, v) -> {
          if (v != null) {
            form.add(String.valueOf(k), String.valueOf(v));
          }
        });
      }

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
      headers.setAcceptCharset(List.of(StandardCharsets.UTF_8));

      ResponseEntity<String> response = restTemplate.postForEntity(url, new HttpEntity<>(form, headers), String.class);
      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (RestClientException ex) {
      return normalize(500, null, classifyTransportError(ex.getMessage()) + ": " + safeText(ex.getMessage()));
    } catch (Exception ex) {
      return normalize(500, null, "request_failed: " + safeText(ex.getMessage()));
    }
  }

  private GatewayResp normalize(int httpStatus, String body, String transportError) {
    Map<String, Object> raw = new LinkedHashMap<>();
    if (transportError != null && !transportError.isBlank()) {
      raw.put("transportError", transportError);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, 500, "network_error", null, raw);
    }

    if (body == null || body.isBlank()) {
      raw.put("rawBody", "");
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, 500, "empty_response", null, raw);
    }

    String text = body.trim();

    try {
      if (text.startsWith("[")) {
        List<Map<String, Object>> list = objectMapper.readValue(text, LIST_MAP_TYPE);
        raw.put("httpStatus", httpStatus);
        raw.put("rows", list);
        return new GatewayResp(true, 200, "ok", list, raw);
      }

      Map<String, Object> map = objectMapper.readValue(text, MAP_TYPE);
      raw = map == null ? new LinkedHashMap<>() : map;
      raw.put("httpStatus", httpStatus);

      int code = parseCode(raw.get("code"), Integer.MIN_VALUE);
      String msg = safeText(raw.get("msg"));
      Object data = raw.get("data");

      boolean ok;
      if (code == Integer.MIN_VALUE) {
        ok = httpStatus / 100 == 2;
      } else {
        ok = code == 1 || code == 0 || code == 200;
      }

      return new GatewayResp(ok, ok ? 200 : 500, msg.isEmpty() ? (ok ? "ok" : "upstream_failed") : msg, data, raw);
    } catch (Exception ignored) {
      raw = new LinkedHashMap<>();
      raw.put("rawBody", text);
      raw.put("httpStatus", httpStatus);
      return new GatewayResp(false, 500, "non_json_response", null, raw);
    }
  }

  private String buildUrl(String baseUrl, String act) {
    String base = normalizeBaseUrl(baseUrl);
    return base + "daka_api.php?act=" + act;
  }

  public String normalizeBaseUrl(String source) {
    String out = safeText(source);
    if (out.isEmpty()) return "";
    if (!out.startsWith("http://") && !out.startsWith("https://")) {
      out = "http://" + out;
    }
    String lower = out.toLowerCase(Locale.ROOT);
    int idx = lower.indexOf("daka_api.php");
    if (idx >= 0) {
      out = out.substring(0, idx);
    }
    if (!out.endsWith("/")) {
      out += "/";
    }
    return out;
  }

  private String classifyTransportError(String message) {
    String text = safeText(message).toLowerCase(Locale.ROOT);
    if (text.contains("timeout") || text.contains("timed out")) {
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

  private RestTemplate buildTemplate(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) connectTimeout.toMillis());
    factory.setReadTimeout((int) readTimeout.toMillis());
    return new RestTemplate(factory);
  }

  public record GatewayResp(boolean ok, int code, String msg, Object data, Map<String, Object> raw) {}
}
