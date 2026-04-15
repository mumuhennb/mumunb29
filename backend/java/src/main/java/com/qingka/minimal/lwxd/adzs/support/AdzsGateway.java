package com.qingka.minimal.lwxd.adzs.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

@Component("lwxdAdzsGateway")
public class AdzsGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;

  public AdzsGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(8), Duration.ofSeconds(120));
  }

  public UpstreamResp getJson(UpstreamCfg cfg, String path, Map<String, Object> query) {
    String url = resolveUrl(cfg.baseUrl(), path) + buildQuery(query);
    return request(cfg, HttpMethod.GET, url, null, null);
  }

  public UpstreamResp postJson(UpstreamCfg cfg, String path, Object payload) {
    String url = resolveUrl(cfg.baseUrl(), path);
    return request(cfg, HttpMethod.POST, url, payload, MediaType.APPLICATION_JSON);
  }

  public UpstreamResp postMultipart(UpstreamCfg cfg, String path, Map<String, Object> payload) {
    String url = resolveUrl(cfg.baseUrl(), path);
    return requestMultipart(cfg, url, payload);
  }

  private UpstreamResp request(
    UpstreamCfg cfg,
    HttpMethod method,
    String url,
    Object payload,
    MediaType mediaType
  ) {
    try {
      HttpHeaders headers = buildHeaders(cfg.token());
      HttpEntity<?> entity;
      if (method == HttpMethod.GET || method == HttpMethod.DELETE) {
        entity = new HttpEntity<>(headers);
      } else {
        headers.setContentType(mediaType == null ? MediaType.APPLICATION_JSON : mediaType);
        entity = new HttpEntity<>(writeBody(payload), headers);
      }

      ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
      return normalize(response.getStatusCode().value(), response.getBody());
    } catch (HttpStatusCodeException ex) {
      return normalize(ex.getStatusCode().value(), ex.getResponseBodyAsString());
    } catch (RestClientException ex) {
      return new UpstreamResp(
        false,
        500,
        "network_error: " + text(ex.getMessage()),
        null,
        Map.of("rawBody", "")
      );
    } catch (Exception ex) {
      return new UpstreamResp(
        false,
        500,
        "request_failed: " + text(ex.getMessage()),
        null,
        Map.of("rawBody", "")
      );
    }
  }

  private UpstreamResp requestMultipart(UpstreamCfg cfg, String url, Map<String, Object> payload) {
    try {
      HttpHeaders headers = buildHeaders(cfg.token());
      headers.setContentType(MediaType.MULTIPART_FORM_DATA);

      MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
      if (payload != null && !payload.isEmpty()) {
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
          String key = text(entry.getKey());
          if (key.isEmpty()) continue;
          Object value = entry.getValue();
          if (value == null) continue;
          appendFormValue(form, key, value);
        }
      }

      HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(form, headers);
      ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
      return normalize(response.getStatusCode().value(), response.getBody());
    } catch (HttpStatusCodeException ex) {
      return normalize(ex.getStatusCode().value(), ex.getResponseBodyAsString());
    } catch (RestClientException ex) {
      return new UpstreamResp(
        false,
        500,
        "network_error: " + text(ex.getMessage()),
        null,
        Map.of("rawBody", "")
      );
    } catch (Exception ex) {
      return new UpstreamResp(
        false,
        500,
        "request_failed: " + text(ex.getMessage()),
        null,
        Map.of("rawBody", "")
      );
    }
  }

  private void appendFormValue(MultiValueMap<String, Object> form, String key, Object value) {
    if (value == null) return;
    if (value instanceof Iterable<?> list) {
      for (Object item : list) {
        appendFormValue(form, key, item);
      }
      return;
    }
    if (value.getClass().isArray()) {
      if (value instanceof Object[] arr) {
        for (Object item : arr) appendFormValue(form, key, item);
        return;
      }
      form.add(key, String.valueOf(value));
      return;
    }
    if (
      value instanceof org.springframework.core.io.Resource ||
      value instanceof org.springframework.http.HttpEntity<?>
    ) {
      form.add(key, value);
      return;
    }
    form.add(key, String.valueOf(value));
  }

  private UpstreamResp normalize(int httpStatus, String body) {
    String rawBody = body == null ? "" : body;
    if (rawBody.isBlank()) {
      return new UpstreamResp(
        false,
        httpStatus,
        "upstream_empty_response",
        null,
        Map.of("httpStatus", httpStatus, "rawBody", rawBody)
      );
    }

    Map<String, Object> raw;
    try {
      raw = objectMapper.readValue(rawBody, MAP_TYPE);
    } catch (Exception ex) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("httpStatus", httpStatus);
      out.put("rawBody", rawBody);
      boolean ok = httpStatus >= 200 && httpStatus < 300;
      return new UpstreamResp(ok, httpStatus, ok ? "ok" : "upstream_non_json", rawBody, out);
    }

    int code = parseInt(raw.get("code"), httpStatus == 200 ? 200 : httpStatus);
    boolean ok = code == 0 || code == 1 || code == 200;
    if (!ok && raw.get("success") instanceof Boolean b && b) ok = true;
    String msg = text(raw.get("msg"));
    if (msg.isEmpty()) msg = text(raw.get("message"));
    if (msg.isEmpty()) msg = ok ? "ok" : "upstream_failed";

    Object data = raw.get("data");
    if (data == null) data = raw;
    raw.put("httpStatus", httpStatus);
    raw.putIfAbsent("rawBody", rawBody);
    return new UpstreamResp(ok, httpStatus, msg, data, raw);
  }

  private String writeBody(Object payload) throws Exception {
    if (payload == null) return "{}";
    if (payload instanceof String s) return s;
    return objectMapper.writeValueAsString(payload);
  }

  private HttpHeaders buildHeaders(String token) {
    HttpHeaders headers = new HttpHeaders();
    String tk = text(token);
    if (!tk.isEmpty()) {
      headers.set("token", tk);
      headers.set("Token", tk);
      headers.set("Authorization", "Bearer " + tk);
    }
    headers.set("User-Agent", "Qingka-Adzs/1.0");
    headers.setAccept(List.of(MediaType.APPLICATION_JSON));
    return headers;
  }

  private String resolveUrl(String baseUrl, String path) {
    String base = text(baseUrl);
    if (base.isEmpty()) return text(path);
    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      base = "http://" + base;
    }
    while (base.endsWith("/")) {
      base = base.substring(0, base.length() - 1);
    }
    String p = text(path);
    if (p.isEmpty()) return base;
    if (!p.startsWith("/")) p = "/" + p;
    return base + p;
  }

  private String buildQuery(Map<String, Object> query) {
    if (query == null || query.isEmpty()) return "";
    List<String> pairs = new ArrayList<>();
    for (Map.Entry<String, Object> entry : query.entrySet()) {
      String key = text(entry.getKey());
      String value = text(entry.getValue());
      if (key.isEmpty() || value.isEmpty()) continue;
      pairs.add(
        URLEncoder.encode(key, StandardCharsets.UTF_8)
          + "="
          + URLEncoder.encode(value, StandardCharsets.UTF_8)
      );
    }
    return pairs.isEmpty() ? "" : "?" + String.join("&", pairs);
  }

  private RestTemplate buildTemplate(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) connectTimeout.toMillis());
    factory.setReadTimeout((int) readTimeout.toMillis());
    return new RestTemplate(factory);
  }

  private int parseInt(Object value, int dft) {
    if (value == null) return dft;
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  public record UpstreamCfg(String baseUrl, String token) {}

  public record UpstreamResp(
    boolean ok,
    int httpStatus,
    String msg,
    Object data,
    Map<String, Object> raw
  ) {}
}
