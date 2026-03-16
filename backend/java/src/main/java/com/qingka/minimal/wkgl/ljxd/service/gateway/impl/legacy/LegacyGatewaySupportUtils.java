package com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy;

import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class LegacyGatewaySupportUtils {
  private LegacyGatewaySupportUtils() {
  }

  static String pt(Object value) {
    return OrderValueUtils.str(value).toLowerCase();
  }

  static String text(Object value) {
    return OrderValueUtils.str(value);
  }

  static String trimToNull(Object value) {
    String v = OrderValueUtils.str(value);
    return v.isEmpty() ? null : v;
  }

  static String firstNonBlank(Object... values) {
    if (values == null) {
      return "";
    }
    for (Object value : values) {
      String v = trimToNull(value);
      if (v != null) {
        return v;
      }
    }
    return "";
  }

  static String buildUrl(Object base, String path) {
    return OrderValueUtils.joinUrl(OrderValueUtils.str(base), path);
  }

  static String encode(String value) {
    return URLEncoder.encode(OrderValueUtils.str(value), StandardCharsets.UTF_8);
  }

  static boolean successCode(Object code) {
    String v = OrderValueUtils.str(code).toLowerCase();
    return "0".equals(v) || "1".equals(v) || "200".equals(v) || "true".equals(v);
  }

  static int intVal(Object value, int fallback) {
    try {
      return Integer.parseInt(OrderValueUtils.str(value));
    } catch (Exception ignored) {
      return fallback;
    }
  }

  static List<Map<String, Object>> mapList(Object value) {
    return OrderValueUtils.mapList(value);
  }

  static Map<String, Object> map(Object value) {
    if (value instanceof Map<?, ?> source) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : source.entrySet()) {
        if (entry.getKey() != null) {
          out.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
      return out;
    }
    return new LinkedHashMap<>();
  }

  static Map<String, Object> fail(String msg) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("code", -1);
    out.put("msg", msg);
    return out;
  }

  static Map<String, Object> ok(String msg, Object data) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("code", 1);
    out.put("msg", msg);
    out.put("data", data);
    return out;
  }

  static Map<String, Object> ok(String msg) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("code", 1);
    out.put("msg", msg);
    return out;
  }

  static Map<String, Object> firstMap(List<?> list) {
    if (list == null || list.isEmpty()) {
      return new LinkedHashMap<>();
    }
    for (Object item : list) {
      if (item instanceof Map<?, ?>) {
        return map(item);
      }
    }
    return new LinkedHashMap<>();
  }

  static boolean truthy(Object value) {
    if (value instanceof Boolean bool) {
      return bool;
    }
    String v = OrderValueUtils.str(value).toLowerCase();
    return "1".equals(v) || "true".equals(v) || "yes".equals(v) || "ok".equals(v);
  }

  static String joinParts(Collection<String> parts) {
    StringBuilder sb = new StringBuilder();
    for (String part : parts) {
      String v = OrderValueUtils.str(part);
      if (v.isEmpty()) {
        continue;
      }
      if (sb.length() > 0) {
        sb.append(' ');
      }
      sb.append(v);
    }
    return sb.toString();
  }
}
