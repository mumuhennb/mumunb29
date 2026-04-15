package com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class ChakeGatewaySupport {
  private static final Set<String> SUPPORTED = Set.of(
    "29",
    "xuemei",
    "axx",
    "aixuexi",
    "tom",
    "liunian",
    "cy",
    "hzw",
    "benz",
    "skyriver",
    "tianhe",
    "yqsl",
    "xg",
    "yl",
    "xxtgf",
    "29oid",
    "zjygf",
    "moocgf",
    "zykgf"
  );
  private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final GatewayHttpClient httpClient;
  private final ObjectMapper objectMapper;

  public ChakeGatewaySupport(GatewayHttpClient httpClient, ObjectMapper objectMapper) {
    this.httpClient = httpClient;
    this.objectMapper = objectMapper;
  }

  public boolean supports(String providerType) {
    return SUPPORTED.contains(LegacyGatewaySupportUtils.pt(providerType));
  }

  public Map<String, Object> execute(String providerType,
                                     Map<String, Object> huoyuan,
                                     Map<String, Object> classRow,
                                     String school,
                                     String username,
                                     String password) {
    String pt = LegacyGatewaySupportUtils.pt(providerType);
    return switch (pt) {
      case "29", "xuemei", "tom", "liunian", "cy", "benz", "yqsl", "xg" ->
        plainGet(huoyuan, classRow, school, username, password, true);
      case "axx", "aixuexi" -> axxGet(huoyuan, classRow, school, username, password);
      case "skyriver", "tianhe" -> plainGet(huoyuan, classRow, school, username, password, true);
      case "hzw", "29oid" -> plainGet(huoyuan, classRow, school, username, password, false);
      case "yl" -> yl(huoyuan, classRow, school, username, password);
      case "xxtgf" -> xxtgf(huoyuan, school, username, password);
      case "zjygf" -> zjygfLike(huoyuan, school, username, password, "1");
      case "moocgf" -> zjygfLike(huoyuan, school, username, password, "2");
      case "zykgf" -> zjygfLike(huoyuan, school, username, password, "3");
      default -> null;
    };
  }

  private Map<String, Object> plainGet(Map<String, Object> huoyuan,
                                       Map<String, Object> classRow,
                                       String school,
                                       String username,
                                       String password,
                                       boolean includeKcid) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=get");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("school", school);
    form.put("user", username);
    form.put("pass", password);
    form.put("platform", LegacyGatewaySupportUtils.text(classRow.get("getnoun")));
    if (includeKcid) {
      String kcid = LegacyGatewaySupportUtils.trimToNull(classRow.get("kcid"));
      if (kcid != null) {
        form.put("kcid", kcid);
      }
    }
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> yl(Map<String, Object> huoyuan,
                                 Map<String, Object> classRow,
                                 String school,
                                 String username,
                                 String password) {
    String schoolText = LegacyGatewaySupportUtils.text(school);
    String userinfo = "閼奉亜濮╃拠鍡楀焼".equals(schoolText)
      ? (LegacyGatewaySupportUtils.text(username) + " " + LegacyGatewaySupportUtils.text(password))
      : (schoolText + " " + LegacyGatewaySupportUtils.text(username) + " " + LegacyGatewaySupportUtils.text(password));

    String aesKey = "AES_Encryptwords";
    String hash2 = String.valueOf(System.currentTimeMillis());
    String hash3 = OrderValueUtils.str(md5(hash2 + "bzdnzgsm"));
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("cid", LegacyGatewaySupportUtils.text(classRow.get("getnoun")));
    form.put("userinfo", userinfo);
    form.put("hash", aesEcb(userinfo, aesKey));
    form.put("hash2", hash2);
    form.put("hash3", hash3);
    form.put("hash4", aesEcb(hash2, aesKey));
    form.put("hash5", aesEcb(hash3, aesKey));

    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("token", LegacyGatewaySupportUtils.text(huoyuan.get("token")));
    String cookie = LegacyGatewaySupportUtils.trimToNull(huoyuan.get("cookie"));
    if (cookie != null) {
      headers.put("cookie", cookie);
    }
    headers.put("User-Agent", "Mozilla/5.0");

    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/ajax.php?act=getwk");
    return httpClient.postForm(url, form, headers);
  }

  private Map<String, Object> xxtgf(Map<String, Object> huoyuan,
                                    String school,
                                    String username,
                                    String password) {
    Map<String, Object> script = queryXxtgfScript(huoyuan, school, username, password);
    if (LegacyGatewaySupportUtils.successCode(script.get("code"))) {
      String schoolText = LegacyGatewaySupportUtils.text(school);
      script.putIfAbsent("school", schoolText);
      if (LegacyGatewaySupportUtils.trimToNull(script.get("userinfo")) == null) {
        List<String> parts = new ArrayList<>();
        String userName = LegacyGatewaySupportUtils.trimToNull(script.get("userName"));
        if (userName != null) {
          parts.add(userName);
        }
        if (!schoolText.isEmpty() && !"閼奉亜濮╃拠鍡楀焼".equals(schoolText)) {
          parts.add(schoolText);
        }
        parts.add(LegacyGatewaySupportUtils.text(username));
        parts.add(LegacyGatewaySupportUtils.text(password));
        script.put("userinfo", LegacyGatewaySupportUtils.joinParts(parts));
      }
      return script;
    }
    return queryXxtgfNative(school, username, password);
  }

  private Map<String, Object> queryXxtgfScript(Map<String, Object> huoyuan,
                                               String school,
                                               String username,
                                               String password) {
    try {
      String base = OrderValueUtils.withHttp(LegacyGatewaySupportUtils.text(huoyuan.get("url")));
      StringBuilder url = new StringBuilder(base).append("/Checkorder/xxtgf.php")
        .append("?name=").append(URLEncoder.encode(LegacyGatewaySupportUtils.text(username), StandardCharsets.UTF_8))
        .append("&pwd=").append(URLEncoder.encode(LegacyGatewaySupportUtils.text(password), StandardCharsets.UTF_8));
      String schoolText = LegacyGatewaySupportUtils.trimToNull(school);
      if (schoolText != null && !"请输入学校".equals(schoolText)) {
        url.append("&school=").append(URLEncoder.encode(schoolText, StandardCharsets.UTF_8));
      }
      return httpClient.getJson(url.toString(), null);
    } catch (Exception ex) {
      return LegacyGatewaySupportUtils.fail("学习通查课失败: " + ex.getMessage());
    }
  }

  private Map<String, Object> queryXxtgfNative(String school, String username, String password) {
    try {
      XxtHttpSession session = new XxtHttpSession(objectMapper);
      boolean mobile = MOBILE.matcher(LegacyGatewaySupportUtils.text(username)).matches();
      String schoolText = LegacyGatewaySupportUtils.text(school);
      String userName = "";

      if (!mobile) {
        if (schoolText.isEmpty() || "请输入学校".equals(schoolText)) {
          return LegacyGatewaySupportUtils.fail("Please enter school name");
        }
        String uniUrl = "https://passport2-api.chaoxing.com/org/searchUnis?filter="
          + LegacyGatewaySupportUtils.encode(schoolText) + "&product=1&type=";
        Map<String, Object> uniRet = session.getJson(uniUrl);
        Map<String, Object> from0 = LegacyGatewaySupportUtils.firstMap(
          toRawList(LegacyGatewaySupportUtils.map(uniRet).get("froms"))
        );
        String fid = LegacyGatewaySupportUtils.trimToNull(from0.get("schoolid"));
        if (fid == null) {
          return LegacyGatewaySupportUtils.fail("School not found");
        }

        Map<String, Object> loginRet = session.postFormJson(
          "https://sso.chaoxing.com/apis/login/userLogin4Uname.do",
          Map.of("uname", username, "code", password, "fid", fid)
        );
        userName = pickXxtName(loginRet);
        if (userName.isEmpty()) {
          Map<String, Object> fallbackRet = session.postFormJson(
            "https://passport2-api.chaoxing.com/v6/idNumberLogin?fid="
              + LegacyGatewaySupportUtils.encode(fid)
              + "&idNumber="
              + LegacyGatewaySupportUtils.encode(username),
            Map.of("pwd", password, "t", "0")
          );
          if (!LegacyGatewaySupportUtils.truthy(fallbackRet.get("status"))
            && !LegacyGatewaySupportUtils.successCode(fallbackRet.get("code"))) {
            return LegacyGatewaySupportUtils.fail(
              LegacyGatewaySupportUtils.firstNonBlank(fallbackRet.get("msg"), "Login failed, please check username/password")
            );
          }
        }
      } else {
        Map<String, Object> loginRet = session.postFormJson(
          "https://passport2-api.chaoxing.com/v11/loginregister?cx_xxt_passport=json",
          Map.of("uname", username, "code", password, "loginType", "1", "roleSelect", "true")
        );
        if (!LegacyGatewaySupportUtils.successCode(loginRet.get("code"))
          && !LegacyGatewaySupportUtils.truthy(loginRet.get("status"))) {
          String failMsg = LegacyGatewaySupportUtils.firstNonBlank(loginRet.get("msg"), "Login failed, please check username/password");
          return LegacyGatewaySupportUtils.fail(failMsg);
        }
        userName = pickXxtName(loginRet);
      }

      if (userName.isEmpty()) {
        Map<String, Object> infoRet = session.getJson("https://passport2-api.chaoxing.com/user/logininfo");
        userName = pickXxtName(infoRet);
      }

      Map<String, Object> courseRet = session.getJson("https://mooc1-api.chaoxing.com/mycourse/");
      if (LegacyGatewaySupportUtils.intVal(courseRet.get("result"), 0) != 1) {
        return LegacyGatewaySupportUtils.fail("学习通查课失败");
      }
      List<?> channelList = toRawList(courseRet.get("channelList"));
      if (channelList.isEmpty()) {
        return LegacyGatewaySupportUtils.fail("学习通查课失败");
      }

      List<Map<String, Object>> data = new ArrayList<>();
      for (Object item : channelList) {
        Map<String, Object> itemMap = LegacyGatewaySupportUtils.map(item);
        Map<String, Object> content = LegacyGatewaySupportUtils.map(itemMap.get("content"));
        Map<String, Object> course = extractXxtCourse(content);
        if (course.isEmpty()) {
          continue;
        }
        String name = LegacyGatewaySupportUtils.trimToNull(course.get("name"));
        if (name == null) {
          continue;
        }
        String id = LegacyGatewaySupportUtils.firstNonBlank(course.get("id"), itemMap.get("key"));
        int retire = LegacyGatewaySupportUtils.intVal(content.get("isretire"), 0);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("score", id);
        row.put("name", retire == 1 ? "[Archived] " + name : name);
        row.put("isretire", retire);
        data.add(row);
      }
      data.sort(Comparator.comparingInt(o -> LegacyGatewaySupportUtils.intVal(o.get("isretire"), 0)));
      data.forEach(item -> item.remove("isretire"));

      List<String> parts = new ArrayList<>();
      if (!userName.isEmpty()) {
        parts.add(userName);
      }
      if (!schoolText.isEmpty() && !"閼奉亜濮╃拠鍡楀焼".equals(schoolText)) {
        parts.add(schoolText);
      }
      parts.add(LegacyGatewaySupportUtils.text(username));
      parts.add(LegacyGatewaySupportUtils.text(password));

      Map<String, Object> out = LegacyGatewaySupportUtils.ok("查课成功", data);
      out.put("userName", userName);
      out.put("school", schoolText);
      out.put("userinfo", LegacyGatewaySupportUtils.joinParts(parts));
      return out;
    } catch (Exception ex) {
      return LegacyGatewaySupportUtils.fail("学习通查课失败: " + ex.getMessage());
    }
  }

  private Map<String, Object> axxGet(Map<String, Object> huoyuan,
                                     Map<String, Object> classRow,
                                     String school,
                                     String username,
                                     String password) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/get");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("token", LegacyGatewaySupportUtils.firstNonBlank(
      huoyuan.get("token"),
      huoyuan.get("pass"),
      huoyuan.get("user")
    ));
    form.put("platform", LegacyGatewaySupportUtils.text(classRow.get("getnoun")));
    form.put("school", school);
    form.put("user", username);
    form.put("pass", password);
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> zjygfLike(Map<String, Object> huoyuan,
                                        String school,
                                        String username,
                                        String password,
                                        String py) {
    String base = OrderValueUtils.withHttp(LegacyGatewaySupportUtils.text(huoyuan.get("url")));
    String url = base + "/Checkorder/zjygf.php?py="
      + LegacyGatewaySupportUtils.encode(py)
      + "&school="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(school))
      + "&user123456="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(username))
      + "&pwd123456="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(password));
    return httpClient.getJson(url, null);
  }

  private Map<String, Object> extractXxtCourse(Map<String, Object> content) {
    Map<String, Object> courseObj = LegacyGatewaySupportUtils.map(content.get("course"));
    Object dataObj = courseObj.get("data");
    if (dataObj instanceof List<?> list) {
      for (Object item : list) {
        Map<String, Object> row = LegacyGatewaySupportUtils.map(item);
        if (!row.isEmpty()) {
          return row;
        }
      }
    }
    return new LinkedHashMap<>();
  }

  private String pickXxtName(Map<String, Object> ret) {
    Map<String, Object> msg = LegacyGatewaySupportUtils.map(ret.get("msg"));
    return LegacyGatewaySupportUtils.firstNonBlank(msg.get("name"), msg.get("uname"), ret.get("name"));
  }

  private List<?> toRawList(Object value) {
    if (value instanceof List<?> list) {
      return list;
    }
    return List.of();
  }

  private String aesEcb(String text, String key) {
    try {
      javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/ECB/PKCS5Padding");
      javax.crypto.spec.SecretKeySpec keySpec =
        new javax.crypto.spec.SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
      cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, keySpec);
      byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
      return java.util.Base64.getEncoder().encodeToString(encrypted);
    } catch (Exception ex) {
      return "";
    }
  }

  private String md5(String text) {
    try {
      java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
      byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
      StringBuilder sb = new StringBuilder();
      for (byte b : digest) {
        String hex = Integer.toHexString((b & 0xff) | 0x100).substring(1, 3);
        sb.append(hex);
      }
      return sb.toString();
    } catch (Exception ex) {
      return "";
    }
  }

  private static final class XxtHttpSession {
    private final HttpClient client;
    private final ObjectMapper mapper;

    private XxtHttpSession(ObjectMapper mapper) {
      this.mapper = mapper;
      CookieManager cookieManager = new CookieManager();
      this.client = HttpClient.newBuilder()
        .cookieHandler(cookieManager)
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(8))
        .build();
    }

    private Map<String, Object> getJson(String url) throws Exception {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .header("User-Agent", "Mozilla/5.0")
        .GET()
        .timeout(Duration.ofSeconds(12))
        .build();
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      return parse(response.body());
    }

    private Map<String, Object> postFormJson(String url, Map<String, Object> form) throws Exception {
      String body = buildFormBody(form);
      HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .header("User-Agent", "Mozilla/5.0")
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
        .timeout(Duration.ofSeconds(12))
        .build();
      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      return parse(response.body());
    }

    @SuppressWarnings("unused")
    private String cookies() {
      List<HttpCookie> cookies = client.cookieHandler()
        .map(handler -> ((CookieManager) handler).getCookieStore().getCookies())
        .orElse(List.of());
      List<String> values = new ArrayList<>();
      for (HttpCookie cookie : cookies) {
        values.add(cookie.getName() + "=" + cookie.getValue());
      }
      return String.join("; ", values);
    }

    private Map<String, Object> parse(String body) {
      if (body == null || body.isBlank()) {
        return LegacyGatewaySupportUtils.fail("Upstream returned empty response");
      }
      try {
        return mapper.readValue(body, MAP_TYPE);
      } catch (Exception ex) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("code", -1);
        out.put("msg", "Failed to parse upstream response");
        out.put("rawBody", body);
        return out;
      }
    }

    private String buildFormBody(Map<String, Object> form) {
      if (form == null || form.isEmpty()) {
        return "";
      }
      StringBuilder sb = new StringBuilder();
      for (Map.Entry<String, Object> entry : form.entrySet()) {
        if (entry.getKey() == null || entry.getValue() == null) {
          continue;
        }
        if (sb.length() > 0) {
          sb.append('&');
        }
        sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
        sb.append('=');
        sb.append(URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8));
      }
      return sb.toString();
    }
  }
}
