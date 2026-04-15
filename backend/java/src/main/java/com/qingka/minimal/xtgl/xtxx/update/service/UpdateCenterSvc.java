package com.qingka.minimal.xtgl.xtxx.update.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service("xtglXtxxUpdateCenterSvc")
public class UpdateCenterSvc {
  private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?");
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  @Value("${app.version:1.2.1}")
  private String appVersion;

  public UpdateCenterSvc(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
  }

  public Map<String, Object> info() {
    return buildInfo(false);
  }

  public Map<String, Object> checkLatest() {
    return buildInfo(true);
  }

  public Map<String, Object> runUpgrade() {
    String command = text(config("update_command"));
    if (!StringUtils.hasText(command)) {
      command = text(System.getenv("UPDATE_COMMAND"));
    }
    if (!StringUtils.hasText(command)) {
      throw new RuntimeException("update_command not configured");
    }

    if (!isCommandAllowed(command)) {
      throw new RuntimeException("update command blocked by safety policy");
    }

    Process process = null;
    StringBuilder output = new StringBuilder();
    int exit = -1;
    boolean timeout = false;

    try {
      ProcessBuilder pb = isWindows()
        ? new ProcessBuilder("cmd", "/c", command)
        : new ProcessBuilder("sh", "-c", command);
      pb.redirectErrorStream(true);
      process = pb.start();

      try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(process.getInputStream(), isWindows() ? Charset.defaultCharset() : StandardCharsets.UTF_8)
      )) {
        String line;
        while ((line = reader.readLine()) != null) {
          output.append(line).append('\n');
          if (output.length() > 20000) {
            output.delete(0, output.length() - 20000);
          }
        }
      }

      boolean done = process.waitFor(15, TimeUnit.MINUTES);
      if (!done) {
        timeout = true;
        process.destroyForcibly();
      } else {
        exit = process.exitValue();
      }
    } catch (Exception ex) {
      throw new RuntimeException("run upgrade failed: " + safeMsg(ex));
    } finally {
      if (process != null) {
        process.destroy();
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("success", !timeout && exit == 0);
    out.put("timeout", timeout);
    out.put("exitCode", exit);
    out.put("output", output.toString());
    out.put("executedAt", now());
    return out;
  }

  private Map<String, Object> buildInfo(boolean forceRemote) {
    String current = currentVersion();
    LatestVersion latest = resolveLatest(current, forceRemote);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("currentVersion", current);
    out.put("latestVersion", latest.version());
    out.put("upToDate", compareVersion(current, latest.version()) >= 0);
    out.put("provider", latest.provider());
    out.put("note", latest.note());
    out.put("checkedAt", now());
    out.put("canUpgrade", StringUtils.hasText(text(config("update_command"))) || StringUtils.hasText(System.getenv("UPDATE_COMMAND")));
    out.put("changelog", buildFallbackChangelog(current, latest.version(), latest.note()));
    return out;
  }

  private LatestVersion resolveLatest(String current, boolean forceRemote) {
    String fixed = text(config("update_latest_version"));
    if (StringUtils.hasText(fixed) && !forceRemote) {
      return new LatestVersion(fixed, "config:update_latest_version", "from local config");
    }

    String url = text(config("update_latest_version_url"));
    if (!StringUtils.hasText(url)) {
      return new LatestVersion(StringUtils.hasText(fixed) ? fixed : current, "local", "no remote version source configured");
    }

    try {
      HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(4))
        .header("User-Agent", "coursex-update-center")
        .GET()
        .build();
      HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
        return new LatestVersion(StringUtils.hasText(fixed) ? fixed : current, url, "remote status=" + resp.statusCode());
      }
      String body = text(resp.body());
      if (!StringUtils.hasText(body)) {
        return new LatestVersion(StringUtils.hasText(fixed) ? fixed : current, url, "remote empty response");
      }

      if (body.startsWith("{")) {
        JsonNode node = objectMapper.readTree(body);
        String version = text(node.path("version").asText(""));
        String note = text(node.path("note").asText(""));
        if (StringUtils.hasText(version)) {
          return new LatestVersion(version, url, StringUtils.hasText(note) ? note : "from remote json");
        }
      }

      String plain = extractVersion(body);
      if (StringUtils.hasText(plain)) {
        return new LatestVersion(plain, url, "from remote text");
      }

      return new LatestVersion(StringUtils.hasText(fixed) ? fixed : current, url, "cannot parse remote version");
    } catch (Exception ex) {
      return new LatestVersion(StringUtils.hasText(fixed) ? fixed : current, url, "remote error: " + safeMsg(ex));
    }
  }

  private List<Map<String, Object>> buildFallbackChangelog(String current, String latest, String note) {
    List<Map<String, Object>> list = new ArrayList<>();

    Map<String, Object> latestItem = new LinkedHashMap<>();
    latestItem.put("version", latest);
    latestItem.put("date", LocalDate.now().toString());
    latestItem.put("title", "Latest Version");
    latestItem.put("detail", List.of(StringUtils.hasText(note) ? note : "No release note provided"));
    list.add(latestItem);

    if (!latest.equals(current)) {
      Map<String, Object> currentItem = new LinkedHashMap<>();
      currentItem.put("version", current);
      currentItem.put("date", LocalDate.now().toString());
      currentItem.put("title", "Current Installed");
      currentItem.put("detail", List.of("The application is not at the latest version."));
      list.add(currentItem);
    }

    return list;
  }

  private String currentVersion() {
    String dbVersion = text(config("version"));
    if (StringUtils.hasText(dbVersion)) {
      return dbVersion;
    }
    return StringUtils.hasText(appVersion) ? appVersion.trim() : "1.2.1";
  }

  private String config(String key) {
    try {
      List<String> rows = jdbcTemplate.query(
        "select `k` from qingka_wangke_config where v = ? limit 1",
        (rs, rowNum) -> rs.getString(1),
        key
      );
      if (rows.isEmpty()) {
        return "";
      }
      return rows.get(0);
    } catch (Exception ignore) {
      return "";
    }
  }

  private boolean isCommandAllowed(String command) {
    String v = command.trim().toLowerCase(Locale.ROOT);
    return v.startsWith("git ")
      || v.startsWith("npm ")
      || v.startsWith("pnpm ")
      || v.startsWith("yarn ")
      || v.startsWith("mvn ")
      || v.startsWith("bash ")
      || v.startsWith("sh ")
      || v.startsWith("cmd ")
      || v.startsWith("powershell ");
  }

  private int compareVersion(String a, String b) {
    int[] va = parseVersion(a);
    int[] vb = parseVersion(b);
    for (int i = 0; i < 3; i++) {
      if (va[i] > vb[i]) {
        return 1;
      }
      if (va[i] < vb[i]) {
        return -1;
      }
    }
    return 0;
  }

  private int[] parseVersion(String raw) {
    int[] out = new int[] {0, 0, 0};
    if (!StringUtils.hasText(raw)) {
      return out;
    }
    Matcher matcher = VERSION_PATTERN.matcher(raw);
    if (!matcher.find()) {
      return out;
    }
    out[0] = parseInt(matcher.group(1));
    out[1] = parseInt(matcher.group(2));
    out[2] = parseInt(matcher.group(3));
    return out;
  }

  private int parseInt(String value) {
    if (!StringUtils.hasText(value)) {
      return 0;
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (Exception ignore) {
      return 0;
    }
  }

  private String extractVersion(String raw) {
    Matcher m = VERSION_PATTERN.matcher(raw == null ? "" : raw);
    if (!m.find()) {
      return "";
    }
    String major = text(m.group(1));
    String minor = text(m.group(2));
    String patch = text(m.group(3));
    if (!StringUtils.hasText(major)) {
      return "";
    }
    if (!StringUtils.hasText(minor)) {
      minor = "0";
    }
    if (!StringUtils.hasText(patch)) {
      patch = "0";
    }
    return major + "." + minor + "." + patch;
  }

  private String now() {
    return LocalDateTime.now().format(DT);
  }

  private String text(String value) {
    return value == null ? "" : value.trim();
  }

  private String safeMsg(Throwable ex) {
    if (ex == null || !StringUtils.hasText(ex.getMessage())) {
      return "unknown";
    }
    String msg = ex.getMessage().replace("\r", " ").replace("\n", " ").trim();
    return msg.length() > 200 ? msg.substring(0, 200) : msg;
  }

  private boolean isWindows() {
    String os = System.getProperty("os.name", "");
    return os.toLowerCase(Locale.ROOT).contains("windows");
  }

  private record LatestVersion(String version, String provider, String note) {}
}
