package com.qingka.minimal.xtgl.tzpz.tdzh.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("xtglTzpzTdzhNotifyChannelSvc")
public class TdzhNotifyChannelSvc {
  private static final Duration TIMEOUT = Duration.ofSeconds(12);

  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  public TdzhNotifyChannelSvc(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
  }

  public ChannelSendResult sendShowdoc(String showdocTokenOrUrl, String title, String htmlContent) {
    String tokenOrUrl = trim(showdocTokenOrUrl);
    if (tokenOrUrl == null) {
      return ChannelSendResult.fail("showdoc receiver is empty");
    }
    String pushUrl = tokenOrUrl.startsWith("http")
      ? tokenOrUrl
      : "https://www.showdoc.com.cn/server/api/push?token=" + urlEncode(tokenOrUrl);

    String form = "title=" + urlEncode(defaultText(title)) + "&content=" + urlEncode(defaultText(htmlContent));
    try {
      String body = postForm(pushUrl, form);
      JsonNode node = safeJson(body);
      if (isCodeZero(node, "error_code") || isCodeZero(node, "code") || isCodeZero(node, "errorCode")) {
        return ChannelSendResult.ok();
      }
      return ChannelSendResult.fail(truncate(body, 260));
    } catch (Exception ex) {
      return ChannelSendResult.fail(ex.getMessage());
    }
  }

  public ChannelSendResult sendTelegram(String botToken, String chatId, String title, String textContent) {
    String token = trim(botToken);
    String targetChatId = trim(chatId);
    if (token == null || targetChatId == null) {
      return ChannelSendResult.fail("tg bot token or chat id is empty");
    }

    String url = "https://api.telegram.org/bot" + token + "/sendMessage";
    String text = (defaultText(title) + "\n" + defaultText(textContent)).trim();
    try {
      String payload = objectMapper.writeValueAsString(Map.of("chat_id", targetChatId, "text", text));
      String body = postJson(url, payload);
      JsonNode node = safeJson(body);
      if (node != null && node.path("ok").asBoolean(false)) {
        return ChannelSendResult.ok();
      }
      return ChannelSendResult.fail(truncate(body, 260));
    } catch (Exception ex) {
      return ChannelSendResult.fail(ex.getMessage());
    }
  }

  private String postJson(String url, String jsonBody) throws Exception {
    HttpRequest req = HttpRequest.newBuilder()
      .uri(URI.create(url))
      .timeout(TIMEOUT)
      .header("Content-Type", "application/json; charset=utf-8")
      .POST(HttpRequest.BodyPublishers.ofString(defaultText(jsonBody), StandardCharsets.UTF_8))
      .build();
    return httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
  }

  private String postForm(String url, String formBody) throws Exception {
    HttpRequest req = HttpRequest.newBuilder()
      .uri(URI.create(url))
      .timeout(TIMEOUT)
      .header("Content-Type", "application/x-www-form-urlencoded")
      .POST(HttpRequest.BodyPublishers.ofString(defaultText(formBody), StandardCharsets.UTF_8))
      .build();
    return httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
  }

  private JsonNode safeJson(String body) {
    try {
      return objectMapper.readTree(defaultText(body));
    } catch (Exception ignored) {
      return null;
    }
  }

  private boolean isCodeZero(JsonNode node, String key) {
    return node != null && node.has(key) && node.get(key).asInt(-1) == 0;
  }

  private String urlEncode(String text) {
    return URLEncoder.encode(defaultText(text), StandardCharsets.UTF_8);
  }

  private String truncate(String text, int maxLen) {
    String value = defaultText(text);
    if (value.length() <= maxLen) {
      return value;
    }
    return value.substring(0, maxLen) + "...";
  }

  private String trim(String text) {
    if (text == null) {
      return null;
    }
    String value = text.trim();
    return value.isEmpty() ? null : value;
  }

  private String defaultText(String text) {
    return text == null ? "" : text;
  }
}

