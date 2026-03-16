package com.qingka.minimal.grzx.tzsz.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.tzsz.dto.TzszSaveReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszSettingsRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocQrcodeRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszShowdocScanRes;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestReq;
import com.qingka.minimal.grzx.tzsz.dto.TzszTestRes;
import com.qingka.minimal.grzx.tzsz.mapper.TzszMap;
import com.qingka.minimal.grzx.tzsz.service.TzszSvc;
import com.qingka.minimal.grzx.tzsz.support.ChannelSendResult;
import com.qingka.minimal.grzx.tzsz.support.TzszNotifyChannelSvc;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TzszSvcImpl implements TzszSvc {
  private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final TzszMap tzszMap;
  private final TzszNotifyChannelSvc channelService;
  private final ObjectMapper objectMapper;

  public TzszSvcImpl(TzszMap tzszMap, TzszNotifyChannelSvc channelService, ObjectMapper objectMapper) {
    this.tzszMap = tzszMap;
    this.channelService = channelService;
    this.objectMapper = objectMapper;
  }

  @Override
  public TzszSettingsRes getSettings(Integer uid) {
    UserCtx ctx = loadUserContext(uid);

    TzszSettingsRes res = new TzszSettingsRes();
    if (!ctx.hasUserSettingsColumn) {
      res.setSettings(buildDefaultSettings());
      res.setCreds(buildCreds(ctx));
      res.setHint("缺少 user_settings 字段，请执行: ALTER TABLE `qingka_wangke_user` ADD COLUMN `user_settings` JSON NULL;");
      return res;
    }

    res.setSettings(mergeDefaults(parseSettings(asString(ctx.user.get("user_settings")))));
    res.setCreds(buildCreds(ctx));
    return res;
  }

  @Override
  @Transactional
  public void saveAll(Integer uid, TzszSaveReq request) {
    UserCtx ctx = loadUserContext(uid);
    if (!ctx.hasUserSettingsColumn) {
      throw new BizException(400, "数据库缺少字段 user_settings，执行: ALTER TABLE `qingka_wangke_user` ADD COLUMN `user_settings` JSON NULL;");
    }
    if (request == null) {
      throw new BizException(400, "请求参数不能为空");
    }

    Map<String, Object> oldSettings = mergeDefaults(parseSettings(asString(ctx.user.get("user_settings"))));
    Map<String, Object> newSettings = buildSettingsFromRequest(oldSettings, request, isAdmin(ctx.uid));

    String settingsJson;
    try {
      settingsJson = objectMapper.writeValueAsString(newSettings);
    } catch (Exception ex) {
      throw new BizException(500, "保存通知配置失败");
    }

    Map<String, Object> updates = new LinkedHashMap<>();
    updates.put("user_settings", settingsJson);

    TzszSaveReq.Creds creds = request.getCreds();
    if (creds != null) {
      if (creds.getShowdoc() != null) {
        updates.put("wxshowdoc", creds.getShowdoc().trim());
      }
      if (creds.getEmail() != null) {
        updates.put("email", creds.getEmail().trim());
      }
      if (ctx.hasTgBotTokenColumn && creds.getTgBotToken() != null) {
        updates.put("tg_bot_token", creds.getTgBotToken().trim());
      }
      if (ctx.hasTgChatIdColumn && creds.getTgChatId() != null) {
        updates.put("tg_chat_id", creds.getTgChatId().trim());
      }
    }

    if (tzszMap.updateUserByUid(ctx.uid, updates) <= 0) {
      throw new BizException(500, "保存通知设置失败");
    }
  }

  @Override
  public TzszTestRes testNotify(Integer uid, TzszTestReq request) {
    UserCtx ctx = loadUserContext(uid);

    Map<String, Object> settings = mergeDefaults(parseSettings(asString(ctx.user.get("user_settings"))));
    @SuppressWarnings("unchecked")
    Map<String, Integer> channels = (Map<String, Integer>) settings.get("channels");

    String content = request == null || trim(request.getContent()) == null ? "这是一条测试通知" : request.getContent().trim();
    String title = "通知设置测试";

    Map<String, String> detail = new LinkedHashMap<>();
    boolean okAny = false;

    String showdocUrl = trim(readString(ctx.user, "wxshowdoc"));
    if (intFlag(channels.get("showdoc")) == 1 && showdocUrl != null) {
      ChannelSendResult r = channelService.sendShowdoc(showdocUrl, title, buildHtmlCard(title, content));
      detail.put("ShowDoc", human(r.isOk(), r.getMsg()));
      okAny = okAny || r.isOk();
    } else {
      detail.put("ShowDoc", "跳过（未开启或未配置）");
    }

    String notifyEmail = resolveNotifyEmail(ctx);
    if (intFlag(channels.get("email")) == 1 && notifyEmail != null) {
      ChannelSendResult r = sendEmailByPool(notifyEmail, title, buildHtmlCard(title, content));
      detail.put("邮箱", human(r.isOk(), r.getMsg()));
      okAny = okAny || r.isOk();
    } else {
      detail.put("邮箱", "跳过（未开启或未配置）");
    }

    String tgBotToken = trim(readString(ctx.user, "tgBotToken"));
    String tgChatId = trim(readString(ctx.user, "tgChatId"));
    if (intFlag(channels.get("tg")) == 1 && tgBotToken != null && tgChatId != null) {
      ChannelSendResult r = channelService.sendTelegram(tgBotToken, tgChatId, title, content);
      detail.put("TG", human(r.isOk(), r.getMsg()));
      okAny = okAny || r.isOk();
    } else {
      detail.put("TG", "跳过（未开启或未配置）");
    }

    TzszTestRes res = new TzszTestRes();
    res.setOkAny(okAny);
    res.setMsg(okAny ? "ok" : "通知发送失败：未找到可用通道或配置");
    res.setDetail(detail);
    return res;
  }

  @Override
  public TzszShowdocQrcodeRes getShowdocQrcode() {
    JsonNode node = channelService.getShowdocQrcode();
    if (node == null || node.path("data").isMissingNode()) {
      throw new BizException(500, "获取 ShowDoc 二维码失败");
    }

    String url = trim(node.path("data").path("url").asText(null));
    String qrscene = trim(node.path("data").path("qrscene").asText(null));
    if (url == null || qrscene == null) {
      throw new BizException(500, "获取 ShowDoc 二维码失败");
    }

    TzszShowdocQrcodeRes res = new TzszShowdocQrcodeRes();
    res.setUrl(url);
    res.setQrscene(qrscene);
    return res;
  }

  @Override
  @Transactional
  public TzszShowdocScanRes checkShowdocScan(Integer uid, TzszShowdocScanReq request) {
    UserCtx ctx = loadUserContext(uid);
    if (request == null || trim(request.getQrscene()) == null) {
      throw new BizException(400, "qrscene 不能为空");
    }

    String qrscene = request.getQrscene().trim();
    JsonNode statusNode = channelService.getShowdocScanStatus(qrscene);
    if (statusNode == null) {
      throw new BizException(500, "查询 ShowDoc 扫码状态失败");
    }

    TzszShowdocScanRes res = new TzszShowdocScanRes();
    res.setBound(false);
    res.setStatus(statusNode.path("data").path("status").asInt(0));

    int errorCode = statusNode.path("error_code").asInt(-1);
    if (errorCode != 0) {
      res.setMsg("等待扫码");
      return res;
    }

    if (statusNode.path("data").path("status").asInt(0) != 1) {
      res.setMsg("等待扫码确认");
      return res;
    }

    String userToken = trim(statusNode.path("data").path("user_info").path("user_token").asText(null));
    if (userToken == null) {
      res.setMsg("未获取到 user_token");
      return res;
    }

    JsonNode tokenNode = channelService.getShowdocPushToken(userToken);
    String token = tokenNode == null ? null : trim(tokenNode.path("data").path("token").asText(null));
    if (token == null) {
      res.setMsg("未获取到 token");
      return res;
    }

    String fullUrl = "https://push.showdoc.com.cn/server/api/push/" + token;
    Map<String, Object> showdocUpdate = new LinkedHashMap<>();
    showdocUpdate.put("wxshowdoc", fullUrl);
    if (tzszMap.updateUserByUid(ctx.uid, showdocUpdate) <= 0) {
      throw new BizException(500, "绑定 ShowDoc 失败");
    }

    res.setBound(true);
    res.setMsg("ShowDoc 绑定成功");
    res.setToken(token);
    res.setUrl(fullUrl);
    res.setStatus(1);
    return res;
  }

  private Map<String, Object> buildSettingsFromRequest(
    Map<String, Object> oldSettings,
    TzszSaveReq request,
    boolean admin
  ) {
    Map<String, Object> settings = mergeDefaults(oldSettings);

    @SuppressWarnings("unchecked")
    Map<String, Integer> oldEvents = (Map<String, Integer>) settings.get("events");
    @SuppressWarnings("unchecked")
    Map<String, Object> oldThresholds = (Map<String, Object>) settings.get("thresholds");

    Map<String, Integer> channels = normalizeChannels(request.getChannels());
    Map<String, Integer> events = normalizeEvents(request.getEvents());
    Map<String, Object> thresholds = normalizeThresholds(request.getThresholds());
    Map<String, String> quietHours = normalizeQuietHours(request.getQuietHours());

    if (!admin) {
      events.put("huoyuan_yue", intFlag(oldEvents.get("huoyuan_yue")));
      thresholds.put("hyyeyzsz", toScale2(asDecimal(oldThresholds.get("hyyeyzsz"))));
    }

    settings.put("channels", channels);
    settings.put("events", events);
    settings.put("quiet_hours", quietHours);
    settings.put("thresholds", thresholds);
    return settings;
  }

  private Map<String, Integer> normalizeChannels(Map<String, Integer> input) {
    Map<String, Integer> map = new LinkedHashMap<>();
    map.put("showdoc", intFlag(input == null ? null : input.get("showdoc")));
    map.put("email", intFlag(input == null ? null : input.get("email")));
    map.put("tg", intFlag(input == null ? null : input.get("tg")));
    return map;
  }

  private Map<String, Integer> normalizeEvents(Map<String, Integer> input) {
    Map<String, Integer> map = new LinkedHashMap<>();
    map.put("login", intFlag(getMapInt(input, "login", 1)));
    map.put("logout", intFlag(getMapInt(input, "logout", 1)));
    map.put("gongdan", intFlag(getMapInt(input, "gongdan", 1)));
    map.put("gonggao", intFlag(getMapInt(input, "gonggao", 0)));
    map.put("ddwc", intFlag(getMapInt(input, "ddwc", 0)));
    map.put("ddyckg", intFlag(getMapInt(input, "ddyckg", 1)));
    map.put("yeyjkg", intFlag(getMapInt(input, "yeyjkg", 1)));
    map.put("yqzckg", intFlag(getMapInt(input, "yqzckg", 1)));
    map.put("xgmmkg", intFlag(getMapInt(input, "xgmmkg", 1)));
    map.put("mrsjkg", intFlag(getMapInt(input, "mrsjkg", 0)));
    map.put("huoyuan_yue", intFlag(getMapInt(input, "huoyuan_yue", 0)));
    return map;
  }

  private Map<String, String> normalizeQuietHours(TzszSaveReq.QuietHours quietHours) {
    String start = quietHours == null ? null : trim(quietHours.getStart());
    String end = quietHours == null ? null : trim(quietHours.getEnd());
    if (!isHHmm(start)) {
      start = "22:00";
    }
    if (!isHHmm(end)) {
      end = "08:00";
    }
    Map<String, String> map = new LinkedHashMap<>();
    map.put("start", formatHHmm(start));
    map.put("end", formatHHmm(end));
    return map;
  }

  private Map<String, Object> normalizeThresholds(TzszSaveReq.Thresholds thresholdInput) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("yeyzsz", toScale2(nonNegative(thresholdInput == null ? null : thresholdInput.getYeyzsz())));
    map.put("apiyeyzsz", toScale2(nonNegative(thresholdInput == null ? null : thresholdInput.getApiyeyzsz())));
    map.put("hyyeyzsz", toScale2(nonNegative(thresholdInput == null ? null : thresholdInput.getHyyeyzsz())));
    return map;
  }

  private Map<String, String> buildCreds(UserCtx ctx) {
    Map<String, String> creds = new LinkedHashMap<>();
    String email = trim(readString(ctx.user, "email"));
    String account = trim(readString(ctx.user, "user"));
    if (email == null && account != null && account.matches("^[1-9]\\d{4,11}$")) {
      email = account + "@qq.com";
    }
    creds.put("showdoc", defaultText(readString(ctx.user, "wxshowdoc")));
    creds.put("email", defaultText(email));
    creds.put("tgBotToken", ctx.hasTgBotTokenColumn ? defaultText(readString(ctx.user, "tgBotToken")) : "");
    creds.put("tgChatId", ctx.hasTgChatIdColumn ? defaultText(readString(ctx.user, "tgChatId")) : "");
    return creds;
  }

  private Map<String, Object> parseSettings(String userSettingsJson) {
    String json = trim(userSettingsJson);
    if (json == null) {
      return new HashMap<>();
    }
    try {
      return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
    } catch (Exception ex) {
      return new HashMap<>();
    }
  }

  private Map<String, Object> mergeDefaults(Map<String, Object> input) {
    Map<String, Object> base = buildDefaultSettings();
    if (input == null || input.isEmpty()) {
      return base;
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> channels = (Map<String, Object>) base.get("channels");
    channels.putAll(asMap(input.get("channels")));

    @SuppressWarnings("unchecked")
    Map<String, Object> events = (Map<String, Object>) base.get("events");
    events.putAll(asMap(input.get("events")));

    @SuppressWarnings("unchecked")
    Map<String, Object> quietHours = (Map<String, Object>) base.get("quiet_hours");
    quietHours.putAll(asMap(input.get("quiet_hours")));
    quietHours.put("start", formatHHmm(isHHmm(asString(quietHours.get("start"))) ? asString(quietHours.get("start")) : "22:00"));
    quietHours.put("end", formatHHmm(isHHmm(asString(quietHours.get("end"))) ? asString(quietHours.get("end")) : "08:00"));

    @SuppressWarnings("unchecked")
    Map<String, Object> thresholds = (Map<String, Object>) base.get("thresholds");
    thresholds.putAll(asMap(input.get("thresholds")));
    thresholds.put("yeyzsz", toScale2(nonNegative(asDecimal(thresholds.get("yeyzsz")))));
    thresholds.put("apiyeyzsz", toScale2(nonNegative(asDecimal(thresholds.get("apiyeyzsz")))));
    thresholds.put("hyyeyzsz", toScale2(nonNegative(asDecimal(thresholds.get("hyyeyzsz")))));

    base.put("channels", normalizeChannels(toIntMap(channels)));
    base.put("events", normalizeEvents(toIntMap(events)));
    base.put("quiet_hours", Map.of("start", quietHours.get("start"), "end", quietHours.get("end")));
    base.put("thresholds", thresholds);
    return base;
  }

  private Map<String, Object> buildDefaultSettings() {
    Map<String, Object> settings = new LinkedHashMap<>();

    Map<String, Integer> channels = new LinkedHashMap<>();
    channels.put("showdoc", 1);
    channels.put("email", 0);
    channels.put("tg", 0);
    settings.put("channels", channels);

    Map<String, Integer> events = new LinkedHashMap<>();
    events.put("login", 1);
    events.put("logout", 1);
    events.put("gongdan", 1);
    events.put("gonggao", 0);
    events.put("ddwc", 0);
    events.put("ddyckg", 1);
    events.put("yeyjkg", 1);
    events.put("yqzckg", 1);
    events.put("xgmmkg", 1);
    events.put("mrsjkg", 0);
    events.put("huoyuan_yue", 0);
    settings.put("events", events);

    Map<String, String> quietHours = new LinkedHashMap<>();
    quietHours.put("start", "22:00");
    quietHours.put("end", "08:00");
    settings.put("quiet_hours", quietHours);

    Map<String, Object> thresholds = new LinkedHashMap<>();
    thresholds.put("yeyzsz", BigDecimal.ZERO);
    thresholds.put("apiyeyzsz", BigDecimal.ZERO);
    thresholds.put("hyyeyzsz", BigDecimal.ZERO);
    settings.put("thresholds", thresholds);
    return settings;
  }

  private String buildHtmlCard(String title, String content) {
    String now = LocalDateTime.now().format(DATE_TIME_FMT);
    return "<div style=\"max-width:520px;margin:24px auto;background:#ffffff;border-radius:14px;padding:18px;"
      + "font-family:Arial,sans-serif;border:1px solid #e9eef5;\">"
      + "<div style=\"font-size:18px;font-weight:700;color:#1677ff;margin-bottom:8px;\">通知：" + escapeHtml(defaultText(title)) + "</div>"
      + "<div style=\"font-size:14px;color:#333;\">时间：" + escapeHtml(now) + "</div>"
      + "<div style=\"font-size:14px;color:#333;margin-top:4px;\">内容：" + escapeHtml(defaultText(content)) + "</div>"
      + "</div>";
  }

  private ChannelSendResult sendEmailByPool(String to, String title, String htmlContent) {
    List<Map<String, Object>> rows;
    try {
      rows = tzszMap.selectNotifyEmailAccounts();
    } catch (DataAccessException ex) {
      return ChannelSendResult.fail("邮箱通道表不存在或不可用");
    }

    String err = "无可用邮箱账号";
    for (Map<String, Object> account : rows) {
      Long id = toLong(account.get("id"), null);
      if (id == null) {
        continue;
      }
      if (!cooldownOk(account.get("cooldown_until"))) {
        err = "邮箱账号冷却中";
        continue;
      }

      int limit = toInt(account.get("daily_limit"), 0);
      int sent = toInt(account.get("daily_sent"), 0);
      if (limit > 0 && sent >= limit) {
        err = "邮箱账号当日发送上限已满";
        continue;
      }

      String host = trim(text(account.get("smtp_host")));
      String user = trim(text(account.get("smtp_user")));
      String pass = trim(text(account.get("smtp_pass")));
      String secure = nvl(trim(text(account.get("smtp_secure"))), "ssl").toLowerCase(Locale.ROOT);
      int port = toInt(account.get("smtp_port"), 465);
      String fromEmail = nvl(trim(text(account.get("from_email"))), user);
      String fromName = nvl(trim(text(account.get("from_name"))), "通知中心");

      if (host == null || user == null || pass == null || fromEmail == null) {
        err = "邮箱账号配置不完整";
        continue;
      }

      try {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setUsername(user);
        sender.setPassword(pass);

        var props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "ssl".equals(secure) ? "true" : "false");
        props.put("mail.smtp.starttls.enable", "tls".equals(secure) ? "true" : "false");

        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(fromEmail, fromName, StandardCharsets.UTF_8.name()));
        helper.setTo(to);
        helper.setSubject(title);
        helper.setText(htmlContent, true);
        sender.send(message);

        tzszMap.markNotifyEmailAccountSuccess(id, LocalDate.now().toString());
        return ChannelSendResult.ok();
      } catch (Exception ex) {
        err = nvl(trim(ex.getMessage()), "邮件发送失败");
        int failStreak = toInt(account.get("fail_streak"), 0) + 1;
        String cooldownUntil = failStreak >= 3 ? LocalDateTime.now().plusMinutes(5).format(DATE_TIME_FMT) : null;
        tzszMap.markNotifyEmailAccountFail(id, failStreak, cooldownUntil, err);
      }
    }
    return ChannelSendResult.fail(err);
  }

  private String resolveNotifyEmail(UserCtx ctx) {
    String email = trim(readString(ctx.user, "email"));
    if (email != null) {
      return email;
    }
    String account = trim(readString(ctx.user, "user"));
    if (account != null && account.matches("^[1-9]\\d{4,11}$")) {
      return account + "@qq.com";
    }
    return null;
  }

  private String human(boolean ok, String msg) {
    return ok ? "成功" : "失败（" + defaultText(msg) + "）";
  }

  private UserCtx loadUserContext(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "未登录");
    }

    boolean hasUserSettings = tzszMap.hasUserColumn("user_settings");
    boolean hasTgBotToken = tzszMap.hasUserColumn("tg_bot_token");
    boolean hasTgChatId = tzszMap.hasUserColumn("tg_chat_id");

    Map<String, Object> user = tzszMap.selectUserByUid(uid, hasUserSettings, hasTgBotToken, hasTgChatId);
    if (user == null) {
      throw new BizException(404, "用户不存在");
    }

    return new UserCtx(uid, user, hasUserSettings, hasTgBotToken, hasTgChatId);
  }

  private boolean isAdmin(Integer uid) {
    return uid != null && uid == 1;
  }

  private boolean isHHmm(String value) {
    return value != null && value.matches("^((2[0-3])|([01]?\\d)):[0-5]\\d$");
  }

  private String formatHHmm(String value) {
    if (value == null) {
      return "00:00";
    }
    String[] parts = value.split(":");
    if (parts.length != 2) {
      return value;
    }
    String hh = parts[0].length() == 1 ? "0" + parts[0] : parts[0];
    return hh + ":" + parts[1];
  }

  private int intFlag(Integer value) {
    return value != null && value == 1 ? 1 : 0;
  }

  private int intFlag(Object value) {
    if (value == null) {
      return 0;
    }
    if (value instanceof Number number) {
      return number.intValue() == 1 ? 1 : 0;
    }
    try {
      return Integer.parseInt(String.valueOf(value)) == 1 ? 1 : 0;
    } catch (Exception ex) {
      return 0;
    }
  }

  private Integer getMapInt(Map<String, Integer> map, String key, int defaultValue) {
    if (map == null || !map.containsKey(key)) {
      return defaultValue;
    }
    Integer val = map.get(key);
    return val == null ? defaultValue : val;
  }

  private BigDecimal toScale2(BigDecimal value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    return value.setScale(2, RoundingMode.HALF_UP);
  }

  private BigDecimal nonNegative(BigDecimal value) {
    if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
      return BigDecimal.ZERO;
    }
    return value;
  }

  private BigDecimal asDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal decimal) {
      return decimal;
    }
    try {
      return new BigDecimal(String.valueOf(value));
    } catch (Exception ex) {
      return BigDecimal.ZERO;
    }
  }

  @SuppressWarnings("unchecked")
  private Map<String, Object> asMap(Object value) {
    if (value instanceof Map<?, ?> map) {
      return (Map<String, Object>) map;
    }
    return new HashMap<>();
  }

  private Map<String, Integer> toIntMap(Map<String, Object> map) {
    Map<String, Integer> result = new HashMap<>();
    if (map == null) {
      return result;
    }
    for (Map.Entry<String, Object> entry : map.entrySet()) {
      result.put(entry.getKey(), intFlag(entry.getValue()));
    }
    return result;
  }

  private String asString(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private String text(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private String nvl(String value, String defaultValue) {
    return trim(value) == null ? defaultValue : value;
  }

  private int toInt(Object value, int defaultValue) {
    try {
      return value == null ? defaultValue : Integer.parseInt(String.valueOf(value));
    } catch (Exception ex) {
      return defaultValue;
    }
  }

  private Long toLong(Object value, Long defaultValue) {
    try {
      return value == null ? defaultValue : Long.parseLong(String.valueOf(value));
    } catch (Exception ex) {
      return defaultValue;
    }
  }

  private LocalDateTime parseDateTime(String value) {
    try {
      return LocalDateTime.parse(nvl(value, LocalDateTime.now().format(DATE_TIME_FMT)), DATE_TIME_FMT);
    } catch (Exception ex) {
      return LocalDateTime.now();
    }
  }

  private boolean cooldownOk(Object value) {
    String val = trim(text(value));
    return val == null || !parseDateTime(val).isAfter(LocalDateTime.now());
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String defaultText(String value) {
    return value == null ? "" : value;
  }

  private String escapeHtml(String value) {
    return defaultText(value)
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
      .replace("'", "&#39;");
  }

  private String readString(Map<String, Object> row, String... keys) {
    if (row == null || keys == null) {
      return null;
    }
    for (String key : keys) {
      if (key == null) {
        continue;
      }
      if (row.containsKey(key)) {
        return asString(row.get(key));
      }
      for (Map.Entry<String, Object> entry : row.entrySet()) {
        if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
          return asString(entry.getValue());
        }
      }
    }
    return null;
  }

  private static final class UserCtx {
    private final Integer uid;
    private final Map<String, Object> user;
    private final boolean hasUserSettingsColumn;
    private final boolean hasTgBotTokenColumn;
    private final boolean hasTgChatIdColumn;

    private UserCtx(
      Integer uid,
      Map<String, Object> user,
      boolean hasUserSettingsColumn,
      boolean hasTgBotTokenColumn,
      boolean hasTgChatIdColumn
    ) {
      this.uid = uid;
      this.user = user;
      this.hasUserSettingsColumn = hasUserSettingsColumn;
      this.hasTgBotTokenColumn = hasTgBotTokenColumn;
      this.hasTgChatIdColumn = hasTgChatIdColumn;
    }
  }
}
