package com.qingka.minimal.wkgl.ljxd.support;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ProgressNormalizeUtils {
  private static final Pattern PERCENT_PATTERN = Pattern.compile("(\\d{1,3}(?:\\.\\d+)?)\\s*%");
  private static final Pattern FRACTION_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*/\\s*(\\d+(?:\\.\\d+)?)");
  private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d{1,3}(?:\\.\\d+)?$");

  private ProgressNormalizeUtils() {
  }

  public static Map<String, Object> normalizeForSync(Map<String, Object> upstream, Map<String, Object> localOrder) {
    Map<String, Object> src = upstream == null ? Map.of() : upstream;
    Map<String, Object> local = localOrder == null ? Map.of() : localOrder;

    String status = firstNonBlank(src.get("status_text"), src.get("status"), local.get("status"));
    String processRaw = firstNonBlank(src.get("process"), src.get("jindutiao"), src.get("jindu"));
    String remarksRaw = firstNonBlank(src.get("remarks"), src.get("msg"), src.get("message"));

    String localProcess = firstNonBlank(local.get("process"));
    String localRemarks = safeRemarks(firstNonBlank(local.get("remarks")));

    ParseRemarksResult parsedRemarks = parseFromRemarks(safeRemarks(remarksRaw));
    Double percent = parsedRemarks.percent;
    String remarks = parsedRemarks.cleanedRemarks;

    if (percent == null) {
      percent = parsePercentOrNumber(processRaw);
    }
    if (percent == null) {
      percent = parseFromFraction(remarksRaw);
    }
    if (percent == null) {
      percent = guessByStatus(status);
    }
    if (percent == null) {
      percent = parsePercentOrNumber(localProcess);
    }
    if (percent == null) {
      percent = 0D;
    }

    String normalizedProcess = formatPercent(percent);
    if (remarks.isBlank()) {
      remarks = safeRemarks(remarksRaw);
    }
    if (remarks.isBlank()) {
      String ext = safeRemarks(processRaw);
      if (!ext.isBlank() && parsePercentOrNumber(ext) == null) {
        remarks = ext;
      }
    }
    if (remarks.isBlank()) {
      remarks = localRemarks;
    }

    String name = firstNonBlank(src.get("name"), src.get("courseName"), local.get("name"));
    if (name.isBlank() || "undefined".equalsIgnoreCase(name)) {
      name = "null";
    }
    String yid = firstNonBlank(src.get("yid"), src.get("id"), local.get("yid"));
    String cst = firstNonBlank(src.get("courseStartTime"), src.get("kcks"), local.get("courseStartTime"));
    String cet = firstNonBlank(src.get("courseEndTime"), src.get("kcjs"), local.get("courseEndTime"));
    String est = firstNonBlank(src.get("examStartTime"), src.get("ksks"), local.get("examStartTime"));
    String eet = firstNonBlank(src.get("examEndTime"), src.get("ksjs"), local.get("examEndTime"));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("name", name);
    out.put("yid", yid);
    out.put("status", status);
    out.put("status_text", status);
    out.put("process", normalizedProcess);
    out.put("remarks", remarks);
    out.put("courseStartTime", cst);
    out.put("courseEndTime", cet);
    out.put("examStartTime", est);
    out.put("examEndTime", eet);
    out.put("kcks", cst);
    out.put("kcjs", cet);
    out.put("ksks", est);
    out.put("ksjs", eet);
    return out;
  }

  private static ParseRemarksResult parseFromRemarks(String remarksRaw) {
    if (remarksRaw == null || remarksRaw.isBlank()) {
      return new ParseRemarksResult(null, "");
    }
    Double best = null;
    Matcher matcher = PERCENT_PATTERN.matcher(remarksRaw);
    while (matcher.find()) {
      try {
        double v = clamp(Double.parseDouble(matcher.group(1)));
        if (best == null || v > best) {
          best = v;
        }
      } catch (Exception ignored) {
      }
    }
    String cleaned = remarksRaw;
    if (best != null) {
      cleaned = PERCENT_PATTERN.matcher(cleaned).replaceAll(" ");
      cleaned = cleaned
        .replaceAll("[\\t\\x0B\\f ]+", " ")
        .replaceAll(" *\\n *", "\n")
        .replaceAll(" +", " ")
        .trim();
    }
    return new ParseRemarksResult(best, cleaned);
  }

  private static Double parsePercentOrNumber(String raw) {
    String text = firstNonBlank(raw);
    if (text.isBlank()) {
      return null;
    }
    Matcher percentMatcher = PERCENT_PATTERN.matcher(text);
    if (percentMatcher.find()) {
      try {
        return clamp(Double.parseDouble(percentMatcher.group(1)));
      } catch (Exception ignored) {
        return null;
      }
    }
    if (NUMBER_PATTERN.matcher(text).matches()) {
      try {
        return clamp(Double.parseDouble(text));
      } catch (Exception ignored) {
        return null;
      }
    }
    return null;
  }

  private static Double parseFromFraction(String raw) {
    String text = firstNonBlank(raw);
    if (text.isBlank()) {
      return null;
    }
    Matcher matcher = FRACTION_PATTERN.matcher(text);
    Double best = null;
    while (matcher.find()) {
      try {
        double num = Double.parseDouble(matcher.group(1));
        double den = Double.parseDouble(matcher.group(2));
        if (den <= 0D) {
          continue;
        }
        double value = clamp((num * 100D) / den);
        if (best == null || value > best) {
          best = value;
        }
      } catch (Exception ignored) {
      }
    }
    return best;
  }

  private static Double guessByStatus(String statusRaw) {
    String status = firstNonBlank(statusRaw).toLowerCase(Locale.ROOT);
    if (status.isBlank()) {
      return null;
    }
    if (containsAny(status, "已完成", "完成", "等待下周", "已考试", "已完结", "done", "finished", "success", "passed")) {
      return 100D;
    }
    if (containsAny(status, "进行中", "处理中", "考试中", "队列中", "已提交", "平时分", "processing", "queue", "queued")) {
      return 50D;
    }
    return 0D;
  }

  private static boolean containsAny(String source, String... keywords) {
    if (source == null || source.isBlank() || keywords == null) {
      return false;
    }
    for (String keyword : keywords) {
      if (keyword == null || keyword.isBlank()) {
        continue;
      }
      if (source.contains(keyword.toLowerCase(Locale.ROOT))) {
        return true;
      }
    }
    return false;
  }

  private static String formatPercent(double value) {
    return String.format(Locale.ROOT, "%.2f%%", clamp(value));
  }

  private static double clamp(double value) {
    if (value < 0D) {
      return 0D;
    }
    if (value > 100D) {
      return 100D;
    }
    return value;
  }

  private static String safeRemarks(String text) {
    if (text == null || text.isBlank()) {
      return "";
    }
    String normalized = text
      .replace("\r\n", "\n")
      .replace('\r', '\n')
      .replace("\u0000", "")
      .trim();
    if ("null".equalsIgnoreCase(normalized) || "-".equals(normalized)) {
      return "";
    }
    return normalized;
  }

  private static String firstNonBlank(Object... values) {
    if (values == null) {
      return "";
    }
    for (Object value : values) {
      if (value == null) {
        continue;
      }
      String text = String.valueOf(value).trim();
      if (!text.isBlank()) {
        return text;
      }
    }
    return "";
  }

  private record ParseRemarksResult(Double percent, String cleanedRemarks) {
  }
}
