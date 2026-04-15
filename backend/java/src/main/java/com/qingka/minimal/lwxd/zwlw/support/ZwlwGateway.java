package com.qingka.minimal.lwxd.zwlw.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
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

@Component("lwxdZwlwGateway")
public class ZwlwGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;
  private final ConcurrentMap<String, String> tokenCache = new ConcurrentHashMap<>();

  public ZwlwGateway(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(8), Duration.ofSeconds(180));
  }

  public UpstreamResp getJson(UpstreamCfg cfg, String path, Map<String, Object> query) {
    String url = resolveUrl(cfg.baseUrl(), path) + buildQuery(query);
    return request(cfg, HttpMethod.GET, url, null, null, true);
  }

  public UpstreamResp postJson(UpstreamCfg cfg, String path, Object payload) {
    String url = resolveUrl(cfg.baseUrl(), path);
    return request(cfg, HttpMethod.POST, url, payload, MediaType.APPLICATION_JSON, true);
  }

  public UpstreamResp postMultipart(
    UpstreamCfg cfg,
    String path,
    MultipartFile file,
    String fileField,
    Map<String, Object> form
  ) {
    if (file == null || file.isEmpty()) {
      return new UpstreamResp(false, 400, "upload_file_required", null, Map.of());
    }
    try {
      MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
      String part = text(fileField);
      if (part.isEmpty()) part = "file";
      final String finalFileName = safeFileName(file.getOriginalFilename());
      body.add(
        part,
        new ByteArrayResource(file.getBytes()) {
          @Override
          public String getFilename() {
            return finalFileName;
          }
        }
      );
      if (form != null) {
        for (Map.Entry<String, Object> entry : form.entrySet()) {
          String key = text(entry.getKey());
          Object value = entry.getValue();
          if (key.isEmpty() || value == null) continue;
          if (value instanceof Number || value instanceof Boolean || value instanceof CharSequence) {
            body.add(key, String.valueOf(value));
          } else {
            body.add(key, objectMapper.writeValueAsString(value));
          }
        }
      }
      String url = resolveUrl(cfg.baseUrl(), path);
      return request(cfg, HttpMethod.POST, url, body, MediaType.MULTIPART_FORM_DATA, true);
    } catch (Exception ex) {
      return new UpstreamResp(false, 500, "upload_failed: " + text(ex.getMessage()), null, Map.of());
    }
  }

  public StreamResp streamJson(UpstreamCfg cfg, String path, Object payload) {
    String url = resolveUrl(cfg.baseUrl(), path);
    UpstreamResp resp = request(cfg, HttpMethod.POST, url, payload, MediaType.APPLICATION_JSON, true, true);
    if (!resp.ok()) {
      return new StreamResp(false, resp.httpStatus(), resp.msg(), "", "", List.of(), resp.raw());
    }

    String body = text(resp.raw().get("rawBody"));
    if (body.isEmpty()) {
      Object data = resp.data();
      if (data != null) body = text(data);
    }
    return parseStreamBody(resp.httpStatus(), body);
  }

  private UpstreamResp request(
    UpstreamCfg cfg,
    HttpMethod method,
    String url,
    Object payload,
    MediaType mediaType,
    boolean retryOnUnauthorized
  ) {
    return request(cfg, method, url, payload, mediaType, retryOnUnauthorized, false);
  }

  private UpstreamResp request(
    UpstreamCfg cfg,
    HttpMethod method,
    String url,
    Object payload,
    MediaType mediaType,
    boolean retryOnUnauthorized,
    boolean streamMode
  ) {
    String token = ensureToken(cfg, false);
    if (token.isEmpty()) {
      return new UpstreamResp(false, 401, "upstream_login_failed", null, Map.of());
    }

    try {
      HttpHeaders headers = buildHeaders(token);
      if (streamMode) {
        headers.setAccept(List.of(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_JSON));
      }

      HttpEntity<?> entity;
      if (method == HttpMethod.GET || method == HttpMethod.DELETE) {
        entity = new HttpEntity<>(headers);
      } else if (payload instanceof MultiValueMap<?, ?> multi) {
        headers.setContentType(mediaType == null ? MediaType.APPLICATION_FORM_URLENCODED : mediaType);
        entity = new HttpEntity<>(multi, headers);
      } else {
        headers.setContentType(mediaType == null ? MediaType.APPLICATION_JSON : mediaType);
        entity = new HttpEntity<>(writeBody(payload), headers);
      }

      ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
      return normalize(response.getStatusCode().value(), response.getBody());
    } catch (HttpStatusCodeException ex) {
      int status = ex.getStatusCode().value();
      if (status == 401 && retryOnUnauthorized) {
        String refreshed = ensureToken(cfg, true);
        if (!refreshed.isEmpty()) {
          return request(cfg, method, url, payload, mediaType, false, streamMode);
        }
      }
      return normalize(status, ex.getResponseBodyAsString());
    } catch (RestClientException ex) {
      return new UpstreamResp(false, 500, "network_error: " + text(ex.getMessage()), null, Map.of("rawBody", ""));
    } catch (Exception ex) {
      return new UpstreamResp(false, 500, "request_failed: " + text(ex.getMessage()), null, Map.of("rawBody", ""));
    }
  }

  private UpstreamResp normalize(int httpStatus, String body) {
    String rawBody = body == null ? "" : body;
    if (rawBody.isBlank()) {
      return new UpstreamResp(false, httpStatus, "upstream_empty_response", null, Map.of("httpStatus", httpStatus, "rawBody", rawBody));
    }

    Map<String, Object> raw;
    try {
      raw = objectMapper.readValue(rawBody, MAP_TYPE);
    } catch (Exception ex) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("httpStatus", httpStatus);
      out.put("rawBody", rawBody);
      return new UpstreamResp(httpStatus >= 200 && httpStatus < 300, httpStatus, httpStatus >= 200 && httpStatus < 300 ? "ok" : "upstream_non_json", rawBody, out);
    }

    int code = parseInt(raw.get("code"), httpStatus == 200 ? 200 : httpStatus);
    boolean ok = code == 0 || code == 200;
    if (!ok && raw.get("success") instanceof Boolean b && b) ok = true;
    String msg = text(raw.get("msg"));
    if (msg.isEmpty()) msg = text(raw.get("message"));
    if (msg.isEmpty()) msg = ok ? "ok" : "upstream_failed";
    Object data = raw.get("data");
    if (data == null && raw.containsKey("rows")) data = raw;
    if (data == null) data = raw;
    raw.put("httpStatus", httpStatus);
    raw.putIfAbsent("rawBody", rawBody);
    return new UpstreamResp(ok, httpStatus, msg, data, raw);
  }

  private StreamResp parseStreamBody(int httpStatus, String body) {
    String raw = body == null ? "" : body;
    if (raw.isBlank()) {
      return new StreamResp(false, httpStatus, "stream_empty_response", "", "", List.of(), Map.of("rawBody", raw));
    }

    String trimmed = raw.trim();
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
      try {
        Map<String, Object> parsed = objectMapper.readValue(trimmed, MAP_TYPE);
        int code = parseInt(parsed.get("code"), 500);
        if (code != 0 && code != 200) {
          return new StreamResp(false, httpStatus, firstText(parsed, "msg", "message"), "", "", List.of(), parsed);
        }
        String content = text(parsed.get("data"));
        return new StreamResp(true, httpStatus, "ok", content, "completed", List.of(), parsed);
      } catch (Exception ignore) {
        // fall through as text content
      }
    }

    List<Map<String, String>> events = new ArrayList<>();
    StringBuilder content = new StringBuilder();
    String status = "";

    String normalized = raw.replace("\r\n", "\n");
    String[] blocks = normalized.split("\n\n");
    for (String block : blocks) {
      String item = block == null ? "" : block.trim();
      if (item.isEmpty()) continue;

      String eventName = "";
      StringBuilder dataBuilder = new StringBuilder();
      String[] lines = item.split("\n");
      for (String line : lines) {
        if (line == null) continue;
        if (line.startsWith("event:")) {
          eventName = line.substring(6).trim();
        } else if (line.startsWith("data:")) {
          if (dataBuilder.length() > 0) dataBuilder.append('\n');
          dataBuilder.append(line.substring(5).trim());
        }
      }

      String decoded = decodeSseData(dataBuilder.toString());
      Map<String, String> evt = new LinkedHashMap<>();
      evt.put("event", eventName);
      evt.put("data", decoded);
      events.add(evt);

      String lowered = text(eventName).toLowerCase(Locale.ROOT);
      if ("error".equals(lowered)) {
        String msg = decoded.isEmpty() ? "stream_error" : decoded;
        return new StreamResp(false, httpStatus, msg, content.toString(), status, events, Map.of("rawBody", raw));
      }
      if ("chunk".equals(lowered)) {
        content.append(decoded);
      } else if ("status".equals(lowered)) {
        status = decoded;
      }
    }

    if (events.isEmpty()) {
      return new StreamResp(true, httpStatus, "ok", raw, "completed", List.of(), Map.of("rawBody", raw));
    }
    if (status.isEmpty()) status = "completed";
    return new StreamResp(true, httpStatus, "ok", content.toString(), status, events, Map.of("rawBody", raw));
  }

  private String decodeSseData(String data) {
    String text = data == null ? "" : data.trim();
    if (text.isEmpty()) return "";
    try {
      JsonNode node = objectMapper.readTree(text);
      if (node.isTextual()) return node.asText();
      return node.toString();
    } catch (Exception ignore) {
      return text;
    }
  }

  private HttpHeaders buildHeaders(String token) {
    HttpHeaders headers = new HttpHeaders();
    if (!text(token).isEmpty()) {
      headers.set("Authorization", "Bearer " + token);
      headers.set("token", token);
      headers.set("Token", token);
    }
    return headers;
  }

  private String ensureToken(UpstreamCfg cfg, boolean forceRefresh) {
    String fixedToken = text(cfg.token());
    if (!fixedToken.isEmpty() && !forceRefresh) {
      return fixedToken;
    }
    if (text(cfg.username()).isEmpty() || text(cfg.password()).isEmpty()) {
      return fixedToken;
    }

    String cacheKey = cacheKey(cfg);
    if (!forceRefresh) {
      String cached = text(tokenCache.get(cacheKey));
      if (!cached.isEmpty()) return cached;
    }

    String token = login(cfg);
    if (!token.isEmpty()) {
      tokenCache.put(cacheKey, token);
      return token;
    }
    if (forceRefresh) tokenCache.remove(cacheKey);
    return fixedToken;
  }

  private String login(UpstreamCfg cfg) {
    try {
      String url = resolveUrl(cfg.baseUrl(), "/prod-api/login");
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("username", cfg.username());
      payload.put("password", cfg.password());

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      ResponseEntity<String> response = restTemplate.exchange(
        url,
        HttpMethod.POST,
        new HttpEntity<>(writeBody(payload), headers),
        String.class
      );
      if (response.getStatusCode().value() < 200 || response.getStatusCode().value() >= 300) {
        return "";
      }
      Map<String, Object> map = objectMapper.readValue(text(response.getBody()), MAP_TYPE);
      if (parseInt(map.get("code"), 500) != 0 && parseInt(map.get("code"), 500) != 200) {
        return "";
      }

      String token = text(map.get("token"));
      if (!token.isEmpty()) return token;
      Object data = map.get("data");
      if (data instanceof Map<?, ?> dataMap) {
        String nested = text(dataMap.get("token"));
        if (!nested.isEmpty()) return nested;
        nested = text(dataMap.get("access_token"));
        if (!nested.isEmpty()) return nested;
      }
      return "";
    } catch (Exception ignore) {
      return "";
    }
  }

  private String writeBody(Object payload) throws Exception {
    if (payload == null) return "{}";
    if (payload instanceof String s) return s;
    return objectMapper.writeValueAsString(payload);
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

  private String cacheKey(UpstreamCfg cfg) {
    return resolveUrl(cfg.baseUrl(), "") + "|" + text(cfg.username()) + "|" + text(cfg.password());
  }

  private String buildQuery(Map<String, Object> query) {
    if (query == null || query.isEmpty()) return "";
    List<String> pairs = new ArrayList<>();
    for (Map.Entry<String, Object> entry : query.entrySet()) {
      String key = text(entry.getKey());
      String value = text(entry.getValue());
      if (key.isEmpty() || value.isEmpty()) continue;
      pairs.add(URLEncoder.encode(key, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8));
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

  private String firstText(Map<String, Object> map, String... keys) {
    if (map == null || keys == null) return "";
    for (String key : keys) {
      String val = text(map.get(key));
      if (!val.isEmpty()) return val;
    }
    return "";
  }

  private String safeFileName(String value) {
    String out = text(value);
    if (out.isEmpty()) out = "upload.docx";
    out = out.replaceAll("[\\\\/:*?\"<>|\\r\\n]+", "_");
    return out.isEmpty() ? "upload.docx" : out;
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  public record UpstreamCfg(String baseUrl, String token, String username, String password) {}

  public record UpstreamResp(boolean ok, int httpStatus, String msg, Object data, Map<String, Object> raw) {}

  public record StreamResp(
    boolean ok,
    int httpStatus,
    String msg,
    String content,
    String status,
    List<Map<String, String>> events,
    Map<String, Object> raw
  ) {}
}
