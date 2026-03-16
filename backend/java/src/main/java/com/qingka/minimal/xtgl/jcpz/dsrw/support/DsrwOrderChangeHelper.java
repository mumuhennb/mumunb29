package com.qingka.minimal.xtgl.jcpz.dsrw.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class DsrwOrderChangeHelper {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  public static final String NO_CHANGE_TEXT = "暂无变化";

  private DsrwOrderChangeHelper() {}

  public static Map<String, String> snapshot(Map<String, Object> row) {
    Map<String, String> out = new LinkedHashMap<>();
    out.put("status", rawField(row == null ? null : row.get("status")));
    out.put("process", rawField(row == null ? null : row.get("process")));
    out.put("remarks", rawField(row == null ? null : row.get("remarks")));
    return out;
  }

  public static Map<String, Object> buildChangePayload(Map<String, Object> before, Map<String, Object> after) {
    Map<String, String> b = snapshot(before);
    Map<String, String> a = snapshot(after);

    String statusBefore = b.get("status");
    String statusAfter = a.get("status");
    String processBefore = b.get("process");
    String processAfter = a.get("process");
    String remarksBefore = b.get("remarks");
    String remarksAfter = a.get("remarks");

    int showFlag = (Objects.equals(statusBefore, statusAfter)
      && Objects.equals(processBefore, processAfter)
      && Objects.equals(remarksBefore, remarksAfter))
      ? 0
      : 1;

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("statusBefore", statusBefore);
    payload.put("statusAfter", statusAfter);
    payload.put("processBefore", processBefore);
    payload.put("processAfter", processAfter);
    payload.put("remarksBefore", remarksBefore);
    payload.put("remarksAfter", remarksAfter);
    payload.put("showFlag", showFlag);
    return payload;
  }

  public static String toJson(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return null;
    }
    try {
      return OBJECT_MAPPER.writeValueAsString(payload);
    } catch (Exception ignore) {
      return null;
    }
  }

  public static String summarize(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return NO_CHANGE_TEXT;
    }
    int showFlag = normalizeShowFlag(payload.get("showFlag"), null);
    if (showFlag != 1) {
      return NO_CHANGE_TEXT;
    }
    return "状态/进度/日志有变化";
  }

  public static Map<String, Object> parse(String xqjson, String nr) {
    Map<String, Object> out = defaultPayload();
    if (xqjson == null || xqjson.isBlank()) {
      return out;
    }
    try {
      Map<String, Object> parsed = OBJECT_MAPPER.readValue(xqjson, MAP_TYPE);
      out.put("statusBefore", rawField(parsed.get("statusBefore")));
      out.put("statusAfter", rawField(parsed.get("statusAfter")));
      out.put("processBefore", rawField(parsed.get("processBefore")));
      out.put("processAfter", rawField(parsed.get("processAfter")));
      out.put("remarksBefore", rawField(parsed.get("remarksBefore")));
      out.put("remarksAfter", rawField(parsed.get("remarksAfter")));
      out.put("showFlag", normalizeShowFlag(parsed.get("showFlag"), nr));
      return out;
    } catch (Exception ignore) {
      return out;
    }
  }

  public static int normalizeShowFlag(Object raw, String fallbackText) {
    if (raw instanceof Number number) {
      return number.intValue() > 0 ? 1 : 0;
    }
    if (raw != null) {
      String text = String.valueOf(raw).trim();
      if ("1".equals(text) || "true".equalsIgnoreCase(text)) {
        return 1;
      }
      if ("0".equals(text) || "false".equalsIgnoreCase(text)) {
        return 0;
      }
    }
    String fallback = fallbackText == null ? "" : fallbackText.trim();
    return NO_CHANGE_TEXT.equals(fallback) ? 0 : 1;
  }

  public static String normalizeAfter(Object raw) {
    String value = rawField(raw);
    return value.isEmpty() ? "-" : value;
  }

  public static void forceShowAndAfter(Map<String, Object> payload, Map<String, Object> before, Map<String, Object> after) {
    if (payload == null) {
      return;
    }
    Map<String, String> b = snapshot(before);
    Map<String, String> a = snapshot(after);

    String statusAfter = rawField(payload.get("statusAfter"));
    String processAfter = rawField(payload.get("processAfter"));
    String remarksAfter = rawField(payload.get("remarksAfter"));

    if (statusAfter.isEmpty()) {
      statusAfter = a.getOrDefault("status", b.getOrDefault("status", ""));
    }
    if (processAfter.isEmpty()) {
      processAfter = a.getOrDefault("process", b.getOrDefault("process", ""));
    }
    if (remarksAfter.isEmpty()) {
      remarksAfter = a.getOrDefault("remarks", b.getOrDefault("remarks", ""));
    }

    payload.put("statusAfter", statusAfter);
    payload.put("processAfter", processAfter);
    payload.put("remarksAfter", remarksAfter);
    payload.put("showFlag", 1);
  }

  private static Map<String, Object> defaultPayload() {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("statusBefore", "");
    out.put("statusAfter", "");
    out.put("processBefore", "");
    out.put("processAfter", "");
    out.put("remarksBefore", "");
    out.put("remarksAfter", "");
    out.put("showFlag", 0);
    return out;
  }

  private static String rawField(Object raw) {
    return raw == null ? "" : String.valueOf(raw);
  }
}
