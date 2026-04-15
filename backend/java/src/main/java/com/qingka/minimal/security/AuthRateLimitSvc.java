package com.qingka.minimal.security;

import com.qingka.minimal.common.ApiHttpException;
import com.qingka.minimal.service.WangkeLogSvc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AuthRateLimitSvc {
  private static final Logger log = LoggerFactory.getLogger(AuthRateLimitSvc.class);

  private final InMemoryRateLimiter rateLimiter;
  private final WangkeLogSvc wangkeLogSvc;

  public AuthRateLimitSvc(InMemoryRateLimiter rateLimiter, WangkeLogSvc wangkeLogSvc) {
    this.rateLimiter = rateLimiter;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  public void checkLogin(String ip, String account) {
    enforce("login", "ip", ip, 30, 60, "登录尝试过于频繁，请稍后再试");
    enforce("login", "account", normalizeAccount(account), 10, 60, "账号登录尝试过于频繁，请稍后再试");
  }

  public void checkLoginCaptcha(String ip, String account) {
    enforce("login-captcha", "ip", ip, 50, 60, "验证码请求过于频繁，请稍后再试");
    enforce("login-captcha", "account", normalizeAccount(account), 15, 60, "验证码请求过于频繁，请稍后再试");
  }

  public void checkRegisterSendCode(String ip, String account) {
    enforce("register-send-code", "ip", ip, 20, 600, "发送验证码过于频繁，请稍后再试");
    enforce("register-send-code", "account", normalizeAccount(account), 5, 600, "该账号发送验证码过于频繁，请稍后再试");
  }

  public void checkForgetSendCode(String ip, String account) {
    enforce("forget-send-code", "ip", ip, 20, 600, "发送验证码过于频繁，请稍后再试");
    enforce("forget-send-code", "account", normalizeAccount(account), 5, 600, "该账号发送验证码过于频繁，请稍后再试");
  }

  public void checkForgetReset(String ip, String account) {
    enforce("forget-reset", "ip", ip, 15, 600, "重置密码请求过于频繁，请稍后再试");
    enforce("forget-reset", "account", normalizeAccount(account), 6, 600, "该账号重置密码请求过于频繁，请稍后再试");
  }

  private void enforce(String scene, String dimension, String value, int limit, int windowSeconds, String message) {
    String normalized = normalizeDimValue(value);
    if (!StringUtils.hasText(normalized)) {
      return;
    }
    String key = scene + "|" + dimension + "|" + normalized;
    if (rateLimiter.tryAcquire(key, limit, windowSeconds)) {
      return;
    }

    String logMsg = "触发认证限流 scene="
      + scene
      + ", dimension="
      + dimension
      + ", value="
      + sanitizeForLog(normalized)
      + ", limit="
      + limit
      + "/"
      + windowSeconds
      + "s";
    log.warn(logMsg);
    wangkeLogSvc.recordAction(0, "认证限流", logMsg, "0");

    throw new ApiHttpException(HttpStatus.TOO_MANY_REQUESTS.value(), message);
  }

  private String normalizeAccount(String account) {
    String raw = normalizeDimValue(account);
    return StringUtils.hasText(raw) ? raw.toLowerCase() : raw;
  }

  private String normalizeDimValue(String value) {
    if (!StringUtils.hasText(value)) {
      return "";
    }
    String trimmed = value.trim();
    return trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed;
  }

  private String sanitizeForLog(String value) {
    String clean = value.replace("\r", " ").replace("\n", " ").trim();
    return clean.length() > 64 ? clean.substring(0, 64) : clean;
  }
}
