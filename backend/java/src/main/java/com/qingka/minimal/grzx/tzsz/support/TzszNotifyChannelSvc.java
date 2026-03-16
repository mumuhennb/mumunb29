package com.qingka.minimal.grzx.tzsz.support;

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

@Service
public class TzszNotifyChannelSvc {
  private static final Duration TIMEOUT = Duration.ofSeconds(12);
  private static final String SHOWDOC_QR_API = "https://push.showdoc.com.cn/server/api/wechat/getQrcodeUrl";
  private static final String SHOWDOC_SCAN_API = "https://push.showdoc.com.cn/server/api/wechat/checkOrcodeStatus";
  private static final String SHOWDOC_TOKEN_API = "https://push.showdoc.com.cn/server/api/push/getToken";

  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  public TzszNotifyChannelSvc(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
  }

  public ChannelSendResult sendShowdoc(String showdocTokenOrUrl, String title, String htmlContent) {
    String tokenOrUrl = trim(showdocTokenOrUrl);
    if (tokenOrUrl == null) {
      return ChannelSendResult.fail("showdoc credential is empty");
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

  public JsonNode getShowdocQrcode() {
    try {
      String body = get(SHOWDOC_QR_API);
      return safeJson(body);
    } catch (Exception ex) {
      return null;
    }
  }

  public JsonNode getShowdocScanStatus(String qrscene) {
    String scene = trim(qrscene);
    if (scene == null) {
      return null;
    }
    try {
      String body = get(SHOWDOC_SCAN_API + "?qrscene=" + urlEncode(scene));
      return safeJson(body);
    } catch (Exception ex) {
      return null;
    }
  }

  public JsonNode getShowdocPushToken(String userToken) {
    String token = trim(userToken);
    if (token == null) {
      return null;
    }
    try {
      String form = "redirect_login=false&user_token=" + urlEncode(token);
      String body = postForm(SHOWDOC_TOKEN_API, form);
      return safeJson(body);
    } catch (Exception ex) {
      return null;
    }
  }

  private String get(String url) throws Exception {
    HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).timeout(TIMEOUT).GET().build();
    return httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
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
    } catch (Exception ex) {
      return null;
    }
  }

  private boolean isCodeZero(JsonNode node, String key) {
    return node != null && node.has(key) && node.get(key).asInt(-1) == 0;
  }

  private String urlEncode(String text) {
    return URLEncoder.encode(defaultText(text), StandardCharsets.UTF_8);
  }

  private String truncate(String str, int maxLen) {
    String val = defaultText(str);
    if (val.length() <= maxLen) {
      return val;
    }
    return val.substring(0, maxLen) + "...";
  }

  private String trim(String str) {
    if (str == null) {
      return null;
    }
    String val = str.trim();
    return val.isEmpty() ? null : val;
  }

  private String defaultText(String text) {
    return text == null ? "" : text;
  }
}
