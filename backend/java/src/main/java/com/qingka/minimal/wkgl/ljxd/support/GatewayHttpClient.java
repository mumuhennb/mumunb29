package com.qingka.minimal.wkgl.ljxd.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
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
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class GatewayHttpClient {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
  };
  private static final Charset GBK = Charset.forName("GBK");

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper;

  public GatewayHttpClient(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.restTemplate = buildTemplate(Duration.ofSeconds(5), Duration.ofSeconds(12));
  }

  public Map<String, Object> postForm(String url, Map<String, ?> form, Map<String, String> headers) {
    try {
      HttpHeaders httpHeaders = createHeaders(headers);
      httpHeaders.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
      MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
      if (form != null) {
        for (Map.Entry<String, ?> entry : form.entrySet()) {
          if (entry.getValue() == null) {
            continue;
          }
          body.add(entry.getKey(), String.valueOf(entry.getValue()));
        }
      }
      ResponseEntity<byte[]> response =
        restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, httpHeaders), byte[].class);
      return parseJson(response.getBody(), response.getStatusCode().value(), response.getHeaders().getContentType());
    } catch (RestClientException ex) {
      return error("请求失败: " + ex.getMessage());
    }
  }

  public Map<String, Object> postJson(String url, Object payload, Map<String, String> headers) {
    try {
      HttpHeaders httpHeaders = createHeaders(headers);
      httpHeaders.setContentType(MediaType.APPLICATION_JSON);
      String body = payload instanceof String ? (String) payload : objectMapper.writeValueAsString(payload);
      ResponseEntity<byte[]> response =
        restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(body, httpHeaders), byte[].class);
      return parseJson(response.getBody(), response.getStatusCode().value(), response.getHeaders().getContentType());
    } catch (Exception ex) {
      return error("请求失败: " + ex.getMessage());
    }
  }

  public Map<String, Object> getJson(String url, Map<String, String> headers) {
    try {
      HttpHeaders httpHeaders = createHeaders(headers);
      ResponseEntity<byte[]> response =
        restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(httpHeaders), byte[].class);
      return parseJson(response.getBody(), response.getStatusCode().value(), response.getHeaders().getContentType());
    } catch (RestClientException ex) {
      return error("请求失败: " + ex.getMessage());
    }
  }

  private RestTemplate buildTemplate(Duration connectTimeout, Duration readTimeout) {
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout((int) connectTimeout.toMillis());
    factory.setReadTimeout((int) readTimeout.toMillis());
    return new RestTemplate(factory);
  }

  private HttpHeaders createHeaders(Map<String, String> headers) {
    HttpHeaders httpHeaders = new HttpHeaders();
    httpHeaders.set(HttpHeaders.ACCEPT_CHARSET, StandardCharsets.UTF_8.name());
    if (headers != null) {
      for (Map.Entry<String, String> entry : headers.entrySet()) {
        if (entry.getKey() == null || entry.getValue() == null) {
          continue;
        }
        httpHeaders.set(entry.getKey(), entry.getValue());
      }
    }
    return httpHeaders;
  }

  private Map<String, Object> parseJson(byte[] rawBytes, int statusCode, MediaType contentType) {
    String body = decodeBody(rawBytes, contentType);
    if (body == null || body.isBlank()) {
      return error("上游返回空响应");
    }
    try {
      Map<String, Object> ret = objectMapper.readValue(body, MAP_TYPE);
      if (!ret.containsKey("httpStatus")) {
        ret.put("httpStatus", statusCode);
      }
      ret.putIfAbsent("rawBody", body);
      return ret;
    } catch (Exception ignored) {
      Map<String, Object> ret = new LinkedHashMap<>();
      ret.put("code", statusCode == 200 ? -1 : statusCode);
      ret.put("msg", "上游返回非 JSON");
      ret.put("rawBody", body);
      ret.put("httpStatus", statusCode);
      return ret;
    }
  }

  private String decodeBody(byte[] rawBytes, MediaType contentType) {
    if (rawBytes == null || rawBytes.length == 0) {
      return "";
    }

    Charset declared = contentType == null ? null : contentType.getCharset();
    if (declared != null) {
      try {
        return new String(rawBytes, declared);
      } catch (Exception ignored) {
        // fallback below
      }
    }

    if (isValidUtf8(rawBytes)) {
      return new String(rawBytes, StandardCharsets.UTF_8);
    }
    return new String(rawBytes, GBK);
  }

  private boolean isValidUtf8(byte[] bytes) {
    CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();
    decoder.onMalformedInput(CodingErrorAction.REPORT);
    decoder.onUnmappableCharacter(CodingErrorAction.REPORT);
    try {
      CharBuffer ignored = decoder.decode(ByteBuffer.wrap(bytes));
      return true;
    } catch (CharacterCodingException ex) {
      return false;
    }
  }

  private Map<String, Object> error(String msg) {
    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("code", -1);
    ret.put("msg", msg);
    return ret;
  }
}
