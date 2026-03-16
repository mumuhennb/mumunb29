package com.qingka.minimal.wkgl.ljxd.support;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("wkglLjxdLogSvc")
public class LjxdLogSvc {
  private static final Logger LOG = LoggerFactory.getLogger(LjxdLogSvc.class);
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final JdbcTemplate jdbc;
  private final HttpServletRequest request;

  public LjxdLogSvc(JdbcTemplate jdbc, HttpServletRequest request) {
    this.jdbc = jdbc;
    this.request = request;
  }

  public void wlog(Integer uid, String type, String text, String money) {
    try {
      jdbc.update(
        "INSERT INTO qingka_wangke_log(uid,type,text,money,ip,addtime) VALUES(?,?,?,?,?,?)",
        uid == null ? 0 : uid,
        safe(type),
        safe(text),
        safe(money),
        getClientIp(),
        LocalDateTime.now().format(DATETIME)
      );
    } catch (Exception ex) {
      LOG.warn("skip ljxd wlog insert: {}", ex.getMessage());
    }
  }

  public String getClientIp() {
    String ip = request.getHeader("X-Forwarded-For");
    if (ip != null && !ip.isBlank()) {
      int idx = ip.indexOf(',');
      return (idx > 0 ? ip.substring(0, idx) : ip).trim();
    }
    ip = request.getHeader("X-Real-IP");
    if (ip != null && !ip.isBlank()) {
      return ip.trim();
    }
    return request.getRemoteAddr();
  }

  private String safe(String value) {
    return value == null ? "" : value;
  }
}
