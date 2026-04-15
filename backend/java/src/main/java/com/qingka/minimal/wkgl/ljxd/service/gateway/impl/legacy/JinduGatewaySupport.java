package com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class JinduGatewaySupport {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new TypeReference<>() {};
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final Set<String> SUPPORTED = Set.of(
    "29",
    "xuemei",
    "axx",
    "aixuexi",
    "tom",
    "liunian",
    "benz",
    "cy",
    "hzw",
    "skyriver",
    "tianhe",
    "xy",
    "yqsl",
    "xg",
    "29oid"
  );
  private static final Pattern FRACTION = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");

  private final GatewayHttpClient httpClient;

  public JinduGatewaySupport(GatewayHttpClient httpClient) {
    this.httpClient = httpClient;
  }

  public boolean supports(String providerType) {
    return SUPPORTED.contains(LegacyGatewaySupportUtils.pt(providerType));
  }

  public Map<String, Object> execute(String providerType,
                                     Map<String, Object> huoyuan,
                                     Map<String, Object> localOrder) {
    String pt = LegacyGatewaySupportUtils.pt(providerType);
    return switch (pt) {
      case "29", "xuemei", "tom", "yqsl", "xg", "29oid" ->
        plainChadan(huoyuan, localOrder);
      case "axx", "aixuexi" -> axx(localOrder, huoyuan);
      case "liunian" -> liunian(huoyuan, localOrder);
      case "xy" -> xy(huoyuan, localOrder);
      case "benz" -> benz(huoyuan, localOrder);
      case "cy" -> cy(huoyuan, localOrder);
      case "hzw" -> hzw(huoyuan, localOrder);
      case "skyriver", "tianhe" -> skyriver(huoyuan, localOrder);
      default -> null;
    };
  }

  private Map<String, Object> axx(Map<String, Object> localOrder, Map<String, Object> huoyuan) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/query");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("username", LegacyGatewaySupportUtils.text(localOrder.get("user")));
    String yid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("yid"));
    if (yid != null) {
      form.put("id", yid);
    }
    Map<String, Object> resp = httpClient.postForm(url, form, null);
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> plainChadan(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=chadan");
    Map<String, Object> resp = httpClient.postForm(
      url,
      Map.of("username", LegacyGatewaySupportUtils.text(localOrder.get("user"))),
      null
    );
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> liunian(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/chadan")
      + "?uid="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(huoyuan.get("user")))
      + "&key="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(huoyuan.get("pass")))
      + "&kcname="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("kcname")))
      + "&username="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("user")))
      + "&cid="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("noun")));
    Map<String, Object> resp = httpClient.getJson(url, null);
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> xy(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/search")
      + "?uid="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(huoyuan.get("user")))
      + "&key="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(huoyuan.get("pass")))
      + "&kcname="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("kcname")))
      + "&username="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("user")))
      + "&cid="
      + LegacyGatewaySupportUtils.encode(LegacyGatewaySupportUtils.text(localOrder.get("noun")));
    Map<String, Object> resp = httpClient.getJson(url, null);
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> benz(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=chadan");
    String uid = LegacyGatewaySupportUtils.text(huoyuan.get("user"));
    String key = LegacyGatewaySupportUtils.text(huoyuan.get("pass"));
    String username = LegacyGatewaySupportUtils.trimToNull(localOrder.get("user"));
    String school = LegacyGatewaySupportUtils.trimToNull(localOrder.get("school"));
    String yid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("yid"));

    List<Map<String, Object>> forms = new ArrayList<>();
    Set<String> signatures = new LinkedHashSet<>();
    if (yid != null) {
      addBenzForm(forms, signatures, uid, key, username, school, yid, false, true);
      addBenzForm(forms, signatures, uid, key, username, null, yid, false, false);
      addBenzForm(forms, signatures, uid, key, null, null, yid, false, false);
      addBenzForm(forms, signatures, uid, key, username, null, yid, true, false);
      addBenzForm(forms, signatures, uid, key, null, null, yid, true, false);
    }
    addBenzForm(forms, signatures, uid, key, username, school, null, false, true);
    addBenzForm(forms, signatures, uid, key, username, null, null, false, false);

    Map<String, Object> firstError = null;
    for (Map<String, Object> form : forms) {
      Map<String, Object> resp = httpClient.postForm(url, form, null);
      if (!LegacyGatewaySupportUtils.successCode(resp.get("code"))) {
        if (firstError == null) {
          firstError = resp;
        }
        continue;
      }
      if (!progressItems(resp).isEmpty()) {
        return adaptListProgress(resp, localOrder, false);
      }
    }
    if (firstError != null) {
      return firstError;
    }
    return LegacyGatewaySupportUtils.fail("上游未返回进度数据");
  }

  private void addBenzForm(List<Map<String, Object>> forms,
                           Set<String> signatures,
                           String uid,
                           String key,
                           String username,
                           String school,
                           String yid,
                           boolean useIdKey,
                           boolean includeSchool) {
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", uid);
    form.put("key", key);
    if (yid != null) {
      form.put(useIdKey ? "id" : "yid", yid);
    }
    if (username != null) {
      form.put("username", username);
    }
    if (includeSchool && school != null) {
      form.put("school", school);
    }
    if (!form.containsKey("yid") && !form.containsKey("id") && !form.containsKey("username")) {
      return;
    }
    String signature = buildSignature(form);
    if (signatures.add(signature)) {
      forms.add(form);
    }
  }

  private String buildSignature(Map<String, Object> form) {
    StringBuilder sb = new StringBuilder();
    for (Map.Entry<String, Object> entry : form.entrySet()) {
      sb.append(entry.getKey())
        .append('=')
        .append(LegacyGatewaySupportUtils.text(entry.getValue()))
        .append('&');
    }
    return sb.toString();
  }

  private Map<String, Object> cy(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=chadan");
    Map<String, Object> resp = httpClient.postForm(
      url,
      Map.of("username", LegacyGatewaySupportUtils.text(localOrder.get("user"))),
      null
    );
    return adaptListProgress(resp, localOrder, true);
  }

  private Map<String, Object> hzw(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=chadan");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("username", LegacyGatewaySupportUtils.text(localOrder.get("user")));
    form.put("id", LegacyGatewaySupportUtils.text(localOrder.get("yid")));
    Map<String, Object> resp = httpClient.postForm(url, form, null);
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> skyriver(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=jdtb");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("username", LegacyGatewaySupportUtils.text(localOrder.get("user")));
    form.put("pass", LegacyGatewaySupportUtils.text(localOrder.get("pass")));
    form.put("kcid", LegacyGatewaySupportUtils.text(localOrder.get("kcid")));
    form.put("noun", LegacyGatewaySupportUtils.text(localOrder.get("noun")));
    form.put("school", LegacyGatewaySupportUtils.text(localOrder.get("school")));
    form.put("kcname", LegacyGatewaySupportUtils.text(localOrder.get("kcname")));
    Map<String, Object> resp = httpClient.postForm(url, form, null);
    return adaptListProgress(resp, localOrder, false);
  }

  private Map<String, Object> adaptListProgress(Map<String, Object> resp,
                                                Map<String, Object> localOrder,
                                                boolean calcCyPercent) {
    if (!LegacyGatewaySupportUtils.successCode(resp.get("code"))) {
      return resp;
    }
    List<Map<String, Object>> list = progressItems(resp);
    if (list.isEmpty()) {
      return LegacyGatewaySupportUtils.fail("上游未返回进度数据");
    }

    Map<String, Object> matched = pickMatched(list, localOrder);
    if (calcCyPercent) {
      matched = applyCyProgressFix(matched);
    }

    Map<String, Object> outData = packProgressData(matched, localOrder);
    return LegacyGatewaySupportUtils.ok(
      LegacyGatewaySupportUtils.firstNonBlank(resp.get("msg"), "查询成功"),
      outData
    );
  }

  private List<Map<String, Object>> progressItems(Map<String, Object> resp) {
    Object data = resp == null ? null : resp.get("data");
    List<Map<String, Object>> list = LegacyGatewaySupportUtils.mapList(data);
    if (!list.isEmpty()) {
      return list;
    }
    Map<String, Object> asMap = LegacyGatewaySupportUtils.map(data);
    if (!asMap.isEmpty()) {
      return List.of(asMap);
    }
    if (data instanceof String rawText) {
      String text = rawText.trim();
      if (!text.isEmpty()) {
        try {
          if (text.startsWith("[")) {
            List<Map<String, Object>> parsed = JSON.readValue(text, LIST_MAP_TYPE);
            if (parsed != null && !parsed.isEmpty()) {
              return parsed;
            }
          } else if (text.startsWith("{")) {
            Map<String, Object> parsed = JSON.readValue(text, MAP_TYPE);
            if (parsed != null && !parsed.isEmpty()) {
              return List.of(parsed);
            }
          }
        } catch (Exception ignored) {
        }
      }
    }
    if (resp != null) {
      boolean hasProgressFields = resp.containsKey("id")
        || resp.containsKey("yid")
        || resp.containsKey("process")
        || resp.containsKey("status")
        || resp.containsKey("status_text");
      if (hasProgressFields) {
        return Collections.singletonList(resp);
      }
    }
    return List.of();
  }

  private Map<String, Object> pickMatched(List<Map<String, Object>> list, Map<String, Object> localOrder) {
    String yid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("yid"));
    String kcid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("kcid"));
    if (yid != null) {
      for (Map<String, Object> item : list) {
        String itemId = LegacyGatewaySupportUtils.firstNonBlank(item.get("id"), item.get("yid"));
        if (yid.equals(itemId)) {
          return item;
        }
      }
    }
    if (kcid != null) {
      for (Map<String, Object> item : list) {
        String itemKcid = LegacyGatewaySupportUtils.trimToNull(item.get("kcid"));
        if (kcid.equals(itemKcid)) {
          return item;
        }
      }
    }
    return list.get(0);
  }

  private Map<String, Object> packProgressData(Map<String, Object> raw, Map<String, Object> localOrder) {
    Map<String, Object> out = new LinkedHashMap<>();
    String itemId = LegacyGatewaySupportUtils.firstNonBlank(raw.get("id"), raw.get("yid"));
    String status = LegacyGatewaySupportUtils.firstNonBlank(raw.get("status_text"), raw.get("status"));
    String process = LegacyGatewaySupportUtils.firstNonBlank(raw.get("process"));
    String remarks = LegacyGatewaySupportUtils.firstNonBlank(raw.get("remarks"));

    String cst = LegacyGatewaySupportUtils.firstNonBlank(raw.get("courseStartTime"), raw.get("kcks"));
    String cet = LegacyGatewaySupportUtils.firstNonBlank(raw.get("courseEndTime"), raw.get("kcjs"));
    String est = LegacyGatewaySupportUtils.firstNonBlank(raw.get("examStartTime"), raw.get("ksks"));
    String eet = LegacyGatewaySupportUtils.firstNonBlank(raw.get("examEndTime"), raw.get("ksjs"));

    out.put("id", itemId);
    out.put("yid", itemId);
    out.put("oid", LegacyGatewaySupportUtils.firstNonBlank(raw.get("oid")));
    out.put("kcid", LegacyGatewaySupportUtils.firstNonBlank(raw.get("kcid"), localOrder.get("kcid")));
    out.put("cid", LegacyGatewaySupportUtils.firstNonBlank(raw.get("cid"), localOrder.get("noun")));
    out.put("kcname", LegacyGatewaySupportUtils.firstNonBlank(raw.get("kcname"), localOrder.get("kcname")));
    out.put("user", LegacyGatewaySupportUtils.firstNonBlank(raw.get("user"), localOrder.get("user")));
    out.put("pass", LegacyGatewaySupportUtils.firstNonBlank(raw.get("pass"), localOrder.get("pass")));
    out.put("status", status);
    out.put("status_text", status);
    out.put("process", process);
    out.put("remarks", remarks);

    out.put("courseStartTime", cst);
    out.put("courseEndTime", cet);
    out.put("examStartTime", est);
    out.put("examEndTime", eet);
    out.put("kcks", cst);
    out.put("kcjs", cet);
    out.put("ksks", est);
    out.put("ksjs", eet);

    String name = LegacyGatewaySupportUtils.trimToNull(raw.get("name"));
    if (name != null) {
      out.put("name", name);
    }
    return out;
  }

  private Map<String, Object> applyCyProgressFix(Map<String, Object> source) {
    Map<String, Object> out = new LinkedHashMap<>(source);
    String remarks = LegacyGatewaySupportUtils.text(source.get("remarks"));
    String upstreamProcess = LegacyGatewaySupportUtils.text(source.get("process"));
    Matcher matcher = FRACTION.matcher(remarks);
    if (!matcher.find()) {
      return out;
    }

    int num = LegacyGatewaySupportUtils.intVal(matcher.group(1), 0);
    int den = LegacyGatewaySupportUtils.intVal(matcher.group(2), 0);
    if (den <= 0) {
      return out;
    }
    double percent = (num * 100.0) / den;
    String calcProcess = String.format(java.util.Locale.ROOT, "%.2f%%", percent);
    out.put("process", calcProcess);
    if (remarks.isEmpty() && !upstreamProcess.isEmpty()) {
      out.put("remarks", "当前进度: " + upstreamProcess);
    }
    return out;
  }
}
