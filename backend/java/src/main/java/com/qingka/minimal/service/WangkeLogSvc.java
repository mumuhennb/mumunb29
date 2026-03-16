package com.qingka.minimal.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class WangkeLogSvc {
  private static final Logger LOG = LoggerFactory.getLogger(WangkeLogSvc.class);
  private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String DEFAULT_IP = "0.0.0.0";
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;
  private final HttpClient httpClient;

  public WangkeLogSvc(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
    this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(600)).build();
  }

  public void wlog(Integer uid, String type, String text, String money) {
    wlog(uid, type, text, money, currentRequest());
  }

  public void recordAction(Integer uid, String type, String text, String money) {
    wlog(uid, type, text, money);
  }

  public void wlog(Integer uid, String type, String text, String money, HttpServletRequest request) {
    try {
      int safeUid = uid == null ? 0 : uid;
      String ip = resolveClientIp(request);
      String smoney = queryUserMoney(safeUid);
      Location location = resolveLocation(ip);
      jdbcTemplate.update(
        "INSERT INTO qingka_wangke_log(uid,`type`,`text`,money,smoney,ip,city,address,addtime) VALUES(?,?,?,?,?,?,?,?,?)",
        safeUid,
        safe(type),
        safe(text),
        safe(money),
        smoney,
        ip,
        location.city,
        location.address,
        nowText()
      );
    } catch (Exception ex) {
      LOG.warn("skip wlog insert: {}", ex.getMessage());
    }
  }

  public String resolveClientIp(HttpServletRequest request) {
    if (request == null) {
      return DEFAULT_IP;
    }

    List<String> candidates = new ArrayList<>();
    addHeader(candidates, request.getHeader("CF-Connecting-IP"));
    addHeader(candidates, request.getHeader("X-Forwarded-For"));
    addHeader(candidates, request.getHeader("X-Real-IP"));
    addHeader(candidates, request.getHeader("HTTP_CLIENT_IP"));
    addHeader(candidates, request.getHeader("Client-IP"));
    addHeader(candidates, request.getRemoteAddr());

    List<String> publicV4 = new ArrayList<>();
    List<String> allV4 = new ArrayList<>();
    List<String> publicV6 = new ArrayList<>();
    List<String> allV6 = new ArrayList<>();

    for (String raw : candidates) {
      String ip = sanitizeIp(raw);
      if (!isValidIpLiteral(ip)) {
        continue;
      }

      boolean ipv4 = ip.indexOf(':') < 0;
      boolean publicIp = !isPrivateOrReservedIp(ip);
      if (ipv4) {
        allV4.add(ip);
        if (publicIp) {
          publicV4.add(ip);
        }
      } else {
        allV6.add(ip);
        if (publicIp) {
          publicV6.add(ip);
        }
      }
    }

    if (!publicV4.isEmpty()) return publicV4.get(0);
    if (!allV4.isEmpty()) return allV4.get(0);
    if (!publicV6.isEmpty()) return publicV6.get(0);
    if (!allV6.isEmpty()) return allV6.get(0);
    return DEFAULT_IP;
  }

  private void addHeader(List<String> out, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    String[] parts = value.split(",");
    for (String part : parts) {
      String ip = sanitizeIp(part);
      if (!ip.isEmpty()) {
        out.add(ip);
      }
    }
  }

  private String sanitizeIp(String value) {
    if (value == null) {
      return "";
    }
    String out = value.trim();
    if (out.startsWith("[") && out.endsWith("]") && out.length() > 2) {
      out = out.substring(1, out.length() - 1).trim();
    }
    int zoneIndex = out.indexOf('%');
    if (zoneIndex > 0) {
      out = out.substring(0, zoneIndex);
    }
    return out;
  }

  private boolean isValidIpLiteral(String ip) {
    if (ip == null || ip.isBlank()) {
      return false;
    }
    if (ip.indexOf(':') < 0) {
      return ip.matches("^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$");
    }
    try {
      return InetAddress.getByName(ip).getHostAddress().contains(":");
    } catch (Exception ignore) {
      return false;
    }
  }

  private boolean isPrivateOrReservedIp(String ip) {
    try {
      InetAddress addr = InetAddress.getByName(ip);
      if (
        addr.isAnyLocalAddress() ||
        addr.isLoopbackAddress() ||
        addr.isLinkLocalAddress() ||
        addr.isSiteLocalAddress() ||
        addr.isMulticastAddress()
      ) {
        return true;
      }

      if (addr instanceof Inet4Address) {
        long v = ipv4ToLong(ip);
        if (between(v, "0.0.0.0", "0.255.255.255")) return true;
        if (between(v, "10.0.0.0", "10.255.255.255")) return true;
        if (between(v, "100.64.0.0", "100.127.255.255")) return true;
        if (between(v, "127.0.0.0", "127.255.255.255")) return true;
        if (between(v, "169.254.0.0", "169.254.255.255")) return true;
        if (between(v, "172.16.0.0", "172.31.255.255")) return true;
        if (between(v, "192.0.0.0", "192.0.0.255")) return true;
        if (between(v, "192.168.0.0", "192.168.255.255")) return true;
        if (between(v, "198.18.0.0", "198.19.255.255")) return true;
        if (between(v, "224.0.0.0", "255.255.255.255")) return true;
      } else {
        String lower = ip.toLowerCase(Locale.ROOT);
        if (lower.equals("::1") || lower.equals("::")) return true;
        if (lower.startsWith("fc") || lower.startsWith("fd")) return true;
        if (lower.startsWith("fe80")) return true;
      }
      return false;
    } catch (Exception ignore) {
      return false;
    }
  }

  private long ipv4ToLong(String ip) {
    String[] arr = ip.split("\\.");
    long n = 0L;
    for (int i = 0; i < 4; i++) {
      n = (n << 8) + Long.parseLong(arr[i]);
    }
    return n;
  }

  private boolean between(long value, String start, String end) {
    return value >= ipv4ToLong(start) && value <= ipv4ToLong(end);
  }

  private String queryUserMoney(int uid) {
    if (uid <= 0) {
      return "0";
    }
    try {
      BigDecimal money = jdbcTemplate.queryForObject(
        "SELECT CAST(IFNULL(money,0) AS DECIMAL(12,2)) FROM qingka_wangke_user WHERE uid=? LIMIT 1",
        BigDecimal.class,
        uid
      );
      if (money == null) {
        return "0";
      }
      return money.stripTrailingZeros().toPlainString();
    } catch (Exception ignore) {
      return "0";
    }
  }

  private Location resolveLocation(String ip) {
    if (!isValidIpLiteral(ip)) {
      return Location.empty();
    }
    if (isPrivateOrReservedIp(ip)) {
      return new Location("\u5185\u7f51", "\u5185\u7f51");
    }

    try {
      String url = "https://ipapi.co/" + URLEncoder.encode(ip, StandardCharsets.UTF_8) + "/json/";
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofMillis(1300))
        .header("User-Agent", "java-ipapi-v1.0")
        .GET()
        .build();
      HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (resp.statusCode() != 200) {
        return Location.empty();
      }

      Map<String, Object> data = objectMapper.readValue(resp.body(), MAP_TYPE);
      if (data == null || Boolean.TRUE.equals(data.get("error"))) {
        return Location.empty();
      }

      String country = text(data.get("country_name"));
      String region = text(data.get("region"));
      String cityName = text(data.get("city"));

      String city = deriveCity(country, region, cityName);
      String address = deriveAddress(country, region, cityName);
      return new Location(city, address);
    } catch (Exception ignore) {
      return Location.empty();
    }
  }

  private String deriveCity(String country, String region, String cityName) {
    if (isChina(country)) {
      if (!region.isEmpty()) return region;
      if (!cityName.isEmpty()) return cityName;
      return country.isEmpty() ? "" : country;
    }

    if (!region.isEmpty()) return region;
    if (!country.isEmpty()) return country;
    return cityName;
  }

  private String deriveAddress(String country, String region, String cityName) {
    Set<String> parts = new LinkedHashSet<>();
    if (!country.isEmpty()) parts.add(country);
    if (!region.isEmpty()) parts.add(region);
    if (!cityName.isEmpty()) parts.add(cityName);
    if (parts.isEmpty()) {
      return "";
    }
    return String.join("/", parts);
  }

  private boolean isChina(String country) {
    String normalized = country.trim();
    return "\u4e2d\u56fd".equals(normalized) ||
      "\u4e2d\u534e\u4eba\u6c11\u5171\u548c\u56fd".equals(normalized) ||
      "China".equalsIgnoreCase(normalized);
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String safe(String value) {
    return value == null ? "" : value.trim();
  }

  private String nowText() {
    return LocalDateTime.now().format(DATE_TIME_FMT);
  }

  private HttpServletRequest currentRequest() {
    try {
      RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
      if (attrs instanceof ServletRequestAttributes sra) {
        return sra.getRequest();
      }
    } catch (Exception ignore) {
      // no request context
    }
    return null;
  }

  private static final class Location {
    private final String city;
    private final String address;

    private Location(String city, String address) {
      this.city = city == null ? "" : city;
      this.address = address == null ? "" : address;
    }

    private static Location empty() {
      return new Location("", "");
    }
  }
}
