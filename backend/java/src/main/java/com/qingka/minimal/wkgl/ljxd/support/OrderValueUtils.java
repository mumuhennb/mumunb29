package com.qingka.minimal.wkgl.ljxd.support;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class OrderValueUtils {
  public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private OrderValueUtils() {
  }

  public static String now() {
    return LocalDateTime.now().format(DATE_TIME_FMT);
  }

  public static String str(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  public static int intVal(Object value) {
    if (value == null) {
      return 0;
    }
    if (value instanceof Boolean bool) {
      return bool ? 1 : 0;
    }
    if (value instanceof Number num) {
      return num.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if ("true".equalsIgnoreCase(text)) {
        return 1;
      }
      if ("false".equalsIgnoreCase(text)) {
        return 0;
      }
      return Integer.parseInt(text);
    } catch (Exception ex) {
      return 0;
    }
  }

  public static long longVal(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Boolean bool) {
      return bool ? 1L : 0L;
    }
    if (value instanceof Number num) {
      return num.longValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if ("true".equalsIgnoreCase(text)) {
        return 1L;
      }
      if ("false".equalsIgnoreCase(text)) {
        return 0L;
      }
      return Long.parseLong(text);
    } catch (Exception ex) {
      return 0L;
    }
  }

  public static BigDecimal dec(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal decimal) {
      return decimal;
    }
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ex) {
      return BigDecimal.ZERO;
    }
  }

  public static BigDecimal round2(BigDecimal value) {
    if (value == null) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    return value.setScale(2, RoundingMode.HALF_UP);
  }

  public static boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }

  public static boolean successCode(Object code) {
    String val = str(code);
    return "0".equals(val) || "1".equals(val) || "200".equals(val);
  }

  public static String withHttp(String raw) {
    String v = str(raw);
    if (v.startsWith("http://") || v.startsWith("https://")) {
      return v;
    }
    return "http://" + v;
  }

  public static String joinUrl(String base, String pathWithQuery) {
    String b = withHttp(base);
    if (b.endsWith("/") && pathWithQuery.startsWith("/")) {
      return b + pathWithQuery.substring(1);
    }
    if (!b.endsWith("/") && !pathWithQuery.startsWith("/")) {
      return b + "/" + pathWithQuery;
    }
    return b + pathWithQuery;
  }

  @SuppressWarnings("unchecked")
  public static List<Map<String, Object>> mapList(Object data) {
    if (data == null) {
      return List.of();
    }
    if (data instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object row : list) {
        if (row instanceof Map<?, ?> map) {
          out.add((Map<String, Object>) map);
        }
      }
      return out;
    }
    if (data instanceof Collection<?> collection) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object row : collection) {
        if (row instanceof Map<?, ?> map) {
          out.add((Map<String, Object>) map);
        }
      }
      return out;
    }
    return List.of();
  }
}
