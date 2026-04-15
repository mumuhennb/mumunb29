package com.qingka.minimal.sxdk.baitan.support;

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

@Component("sxdkBaitanGateway")
public class BaitanGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;

  public BaitanGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(5), Duration.ofSeconds(12));
  }

  public GatewayResp searchPhoneInfo(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "selPlan", token, payload);
  }

  public GatewayResp order(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "order", token, payload);
  }

  public GatewayResp add(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "saveUser", token, payload);
  }

  public GatewayResp edit(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "editOrder", token, payload);
  }

  public GatewayResp del(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "deleteOrder", token, payload);
  }

  public GatewayResp sendAddDay(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "sendAddDay", token, payload);
  }

  public GatewayResp getLog(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "getLog", token, payload);
  }

  public GatewayResp getNotice(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "getNotice", token, payload);
  }

  public GatewayResp querySourceOrder(String baseUrl, String token, Map<String, Object> payload) {
    return postJson(baseUrl, "selectOrderById", token, payload);
  }

  public GatewayResp getBalance(String baseUrl, String token, Map<String, Object> payload) {
    String[] actions = { "getMoney", "getmoney", "money", "balance", "getBalance", "yue", "getYue" };
    GatewayResp last = null;
    for (String action : actions) {
      GatewayResp resp = postJson(baseUrl, action, token, payload);
      last = resp;
      if (!resp.ok()) {
        continue;
      }
      String money = extractMoney(resp.raw(), resp.data());
      if (!money.isEmpty()) {
        return resp;
      }
    }
    return last == null ? normalize(500, null, "network_error: no_balance_action") : last;
  }

  private GatewayResp postJson(String baseUrl, String action, String token, Object payload) {
    String url = joinUrl(baseUrl, action);
    try {
      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setAcceptCharset(java.util.List.of(StandardCharsets.UTF_8));
      if (token != null && !token.trim().isEmpty()) {
        String tk = token.trim();
        headers.set("token", tk);
        headers.set("Token", tk);
        headers.set("Authorization", "Bearer " + tk);
      }

      String body = payload instanceof String ? (String) payload : objectMapper.writeValueAsString(payload);
      ResponseEntity<String> response =
        restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);

      return normalize(response.getStatusCode().value(), response.getBody(), null);
    } catch (RestClientException ex) {
      String errorType = classifyTransportError(ex.getMessage());
      int httpStatus = "timeout".equals(errorType) ? 504 : 500;
      return normalize(httpStatus, null, errorType + ": " + safeText(ex.getMessage()));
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
      String errorType = transportError.startsWith("timeout:") ? "timeout" : "network_error";
      raw.put("transportError", transportError);
      raw.put("errorType", errorType);
      raw.put("httpStatus", httpStatus);
      msg = errorType;
      return new GatewayResp(false, code, httpStatus, msg, data, raw);
    }

    if (body == null || body.isBlank()) {
      raw.put("rawBody", "");
      raw.put("httpStatus", httpStatus);
      msg = "empty_response";
      return new GatewayResp(false, code, httpStatus, msg, data, raw);
    }

    try {
      raw = objectMapper.readValue(body, MAP_TYPE);
    } catch (Exception ignored) {
      raw = new LinkedHashMap<>();
      raw.put("rawBody", body);
      raw.put("httpStatus", httpStatus);
      msg = "non_json_response";
      return new GatewayResp(false, code, httpStatus, msg, data, raw);
    }

    int upstreamCode = parseCode(raw.get("code"), httpStatus);
    String upstreamMsg = safeText(raw.get("msg"));
    Object upstreamData = raw.get("data");

    boolean ok = upstreamCode == 200 || upstreamCode == 0;
    code = ok ? 200 : 500;
    msg = upstreamMsg.isEmpty() ? (ok ? "ok" : "upstream_failed") : upstreamMsg;
    data = upstreamData;
    raw.put("httpStatus", httpStatus);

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

  private int parseCode(Object source, int httpStatus) {
    if (source == null) {
      return httpStatus == 200 ? 200 : 500;
    }
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return httpStatus == 200 ? 200 : 500;
    }
  }

  private String safeText(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String extractMoney(Map<String, Object> raw, Object data) {
    String fromRaw = safeText(raw == null ? null : raw.get("money"));
    if (!fromRaw.isEmpty()) {
      return fromRaw;
    }

    if (data instanceof Number || data instanceof String) {
      String text = safeText(data);
      if (!text.isEmpty()) {
        return text;
      }
    }

    if (data instanceof Map<?, ?> map) {
      String direct = safeText(map.get("money"));
      if (!direct.isEmpty()) {
        return direct;
      }
      Object nested = map.get("data");
      if (nested instanceof Map<?, ?> nestedMap) {
        String nestedMoney = safeText(nestedMap.get("money"));
        if (!nestedMoney.isEmpty()) {
          return nestedMoney;
        }
      }
    }
    return "";
  }

  private String joinUrl(String baseUrl, String action) {
    String base = baseUrl == null ? "" : baseUrl.trim();
    if (base.isEmpty()) {
      return action;
    }
    if (!base.endsWith("/")) {
      base += "/";
    }
    String suffix = action == null ? "" : action.trim();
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
