package com.qingka.minimal.xtgl.tzpz.tdzh.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.tzpz.tdzh.exception.TdzhBizEx;
import com.qingka.minimal.xtgl.tzpz.tdzh.mapper.TdzhMap;
import com.qingka.minimal.xtgl.tzpz.tdzh.service.TdzhSvc;
import com.qingka.minimal.xtgl.tzpz.tdzh.support.ChannelSendResult;
import com.qingka.minimal.xtgl.tzpz.tdzh.support.TdzhNotifyChannelSvc;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglTzpzTdzhSvc")
public class TdzhSvcImpl implements TdzhSvc {
  private static final Set<String> CHANNELS = Set.of("showdoc", "email", "tg");
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final TdzhMap tdzhMap;
  private final ObjectMapper objectMapper;
  private final TdzhNotifyChannelSvc notifyChannelSvc;
  private final AdminRoleSupport adminRoleSupport;

  public TdzhSvcImpl(
    TdzhMap tdzhMap,
    ObjectMapper objectMapper,
    TdzhNotifyChannelSvc notifyChannelSvc,
    AdminRoleSupport adminRoleSupport
  ) {
    this.tdzhMap = tdzhMap;
    this.objectMapper = objectMapper;
    this.notifyChannelSvc = notifyChannelSvc;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> listAccounts(Integer currentUid, int page, int size, String keyword, Integer status) {
    ensureManager(currentUid);
    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    if (status != null) {
      where.add("status=?");
      args.add(status == 1 ? 1 : 0);
    }
    return queryPage(
      "FROM qingka_wangke_tzzh",
      "id,channel_type,account_name,smtp_host,smtp_port,smtp_secure,smtp_user,smtp_pass,from_name,from_email,"
        + "weight,sort,daily_limit,daily_sent,status,fail_streak,cooldown_until,last_error,remark,created_at,updated_at",
      page,
      size,
      keyword,
      where,
      args,
      "account_name,smtp_user,from_email",
      "ORDER BY sort ASC,id DESC"
    );
  }

  @Override
  @Transactional
  public Long saveAccount(Integer currentUid, Map<String, Object> payload) {
    ensureManager(currentUid);
    Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;

    Long id = toLong(source.get("id"), 0L);
    String accountName = required(source.get("accountName"), "accountName is required");
    String smtpHost = required(source.get("smtpHost"), "smtpHost is required");
    Integer smtpPort = toInt(source.get("smtpPort"), 465);
    String smtpSecure = defaultText(trim(text(source.get("smtpSecure"))), "ssl").toLowerCase(Locale.ROOT);
    String smtpUser = required(source.get("smtpUser"), "smtpUser is required");
    String smtpPass = required(source.get("smtpPass"), "smtpPass is required");
    String fromName = defaultText(trim(text(source.get("fromName"))), accountName);
    String fromEmail = required(source.get("fromEmail"), "fromEmail is required");
    Integer weight = Math.max(1, toInt(source.get("weight"), 1));
    Integer sort = Math.max(0, toInt(source.get("sort"), 100));
    Integer dailyLimit = Math.max(0, toInt(source.get("dailyLimit"), 0));
    Integer status = toInt(source.get("status"), 1) == 1 ? 1 : 0;
    String remark = trim(text(source.get("remark")));

    if (id != null && id > 0) {
      tdzhMap.update(
        "UPDATE qingka_wangke_tzzh SET account_name=?,smtp_host=?,smtp_port=?,smtp_secure=?,smtp_user=?,smtp_pass=?,"
          + "from_name=?,from_email=?,weight=?,sort=?,daily_limit=?,status=?,remark=?,updated_at=NOW() WHERE id=?",
        accountName,
        smtpHost,
        smtpPort,
        smtpSecure,
        smtpUser,
        smtpPass,
        fromName,
        fromEmail,
        weight,
        sort,
        dailyLimit,
        status,
        remark,
        id
      );
      return id;
    }

    tdzhMap.update(
      "INSERT INTO qingka_wangke_tzzh(channel_type,account_name,smtp_host,smtp_port,smtp_secure,smtp_user,smtp_pass,from_name,"
        + "from_email,weight,sort,daily_limit,daily_sent,status,fail_streak,remark,created_at,updated_at)"
        + " VALUES('email',?,?,?,?,?,?,?,?,?,?,?,0,?,0,?,NOW(),NOW())",
      accountName,
      smtpHost,
      smtpPort,
      smtpSecure,
      smtpUser,
      smtpPass,
      fromName,
      fromEmail,
      weight,
      sort,
      dailyLimit,
      status,
      remark
    );
    return tdzhMap.queryForLong("SELECT LAST_INSERT_ID()");
  }

  @Override
  @Transactional
  public boolean deleteAccounts(Integer currentUid, List<Long> ids) {
    ensureManager(currentUid);
    List<Long> safeIds = normalizeIds(ids);
    if (safeIds.isEmpty()) {
      throw new TdzhBizEx(400, "ids is required");
    }
    tdzhMap.update("DELETE FROM qingka_wangke_tzzh WHERE id IN (" + placeholders(safeIds.size()) + ")", safeIds.toArray());
    return true;
  }

  @Override
  public Map<String, Object> testAccount(Integer currentUid, Map<String, Object> payload) {
    ensureManager(currentUid);
    Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;
    String title = defaultText(trim(text(source.get("title"))), "通道账户测试");
    String content = defaultText(trim(text(source.get("content"))), "<p>这是一条账户测试消息。</p>");
    List<String> channels = parseChannels(source.get("channels"));
    if (channels.isEmpty()) {
      throw new TdzhBizEx(400, "channels is required");
    }
    Long accountId = toLong(source.get("accountId"), null);
    Map<String, Object> accountConfig = extractAccountConfig(source);
    return sendTestByChannels(channels, source, title, content, accountConfig, accountId);
  }

  @Override
  public PageData<Map<String, Object>> listTemplates(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    Integer enabled
  ) {
    ensureManager(currentUid);
    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    if (enabled != null) {
      where.add("enabled=?");
      args.add(enabled == 1 ? 1 : 0);
    }
    return queryPage(
      "FROM qingka_wangke_tzmb",
      "id,mb_code,mb_name,event_key,title_tpl,content_tpl,channel_default,variables_demo,enabled,is_system,sort,remark,created_at,updated_at",
      page,
      size,
      keyword,
      where,
      args,
      "mb_code,mb_name,title_tpl",
      "ORDER BY sort ASC,id DESC"
    );
  }

  @Override
  @Transactional
  public Long saveTemplate(Integer currentUid, Map<String, Object> payload) {
    ensureManager(currentUid);
    Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;

    Long id = toLong(source.get("id"), 0L);
    String mbCode = defaultText(trim(text(source.get("mbCode"))), "mb_" + System.currentTimeMillis());
    String mbName = required(source.get("mbName"), "mbName is required");
    String eventKey = normalizeEventKey(text(source.get("eventKey")));
    String titleTpl = defaultText(trim(text(source.get("titleTpl"))), "系统通知");
    String contentTpl = defaultText(trim(text(source.get("contentTpl"))), "");
    String channelDefault = normalizeChannels(source.get("channelDefault"));
    String variablesDemo = normalizeJson(source.get("variablesDemo"));
    Integer enabled = toInt(source.get("enabled"), 1) == 1 ? 1 : 0;
    Integer isSystem = toInt(source.get("isSystem"), 0) == 1 ? 1 : 0;
    Integer sort = Math.max(0, toInt(source.get("sort"), 100));
    String remark = trim(text(source.get("remark")));

    if (id != null && id > 0) {
      tdzhMap.update(
        "UPDATE qingka_wangke_tzmb SET mb_code=?,mb_name=?,event_key=?,title_tpl=?,content_tpl=?,channel_default=?,variables_demo=?,"
          + "enabled=?,is_system=?,sort=?,remark=?,updated_uid=?,updated_at=NOW() WHERE id=?",
        mbCode,
        mbName,
        eventKey,
        titleTpl,
        contentTpl,
        channelDefault,
        variablesDemo,
        enabled,
        isSystem,
        sort,
        remark,
        currentUid,
        id
      );
      return id;
    }

    tdzhMap.update(
      "INSERT INTO qingka_wangke_tzmb(mb_code,mb_name,event_key,title_tpl,content_tpl,channel_default,variables_demo,enabled,is_system,sort,remark,created_uid,updated_uid,created_at,updated_at)"
        + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,NOW(),NOW())",
      mbCode,
      mbName,
      eventKey,
      titleTpl,
      contentTpl,
      channelDefault,
      variablesDemo,
      enabled,
      isSystem,
      sort,
      remark,
      currentUid,
      currentUid
    );
    return tdzhMap.queryForLong("SELECT LAST_INSERT_ID()");
  }

  @Override
  @Transactional
  public boolean deleteTemplates(Integer currentUid, List<Long> ids) {
    ensureManager(currentUid);
    List<Long> safeIds = normalizeIds(ids);
    if (safeIds.isEmpty()) {
      throw new TdzhBizEx(400, "ids is required");
    }
    tdzhMap.update("DELETE FROM qingka_wangke_tzmb WHERE id IN (" + placeholders(safeIds.size()) + ")", safeIds.toArray());
    return true;
  }

  @Override
  public Map<String, Object> testTemplate(Integer currentUid, Map<String, Object> payload) {
    ensureManager(currentUid);
    Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;

    Long templateId = toLong(source.get("id"), toLong(source.get("mbId"), null));
    String titleTpl = trim(text(source.get("titleTpl")));
    String contentTpl = trim(text(source.get("contentTpl")));
    String variablesDemo = trim(text(source.get("variablesDemo")));
    List<String> channels = parseChannels(source.get("channels"));

    if (templateId != null && templateId > 0) {
      List<Map<String, Object>> rows = tdzhMap.queryForList(
        "SELECT title_tpl,content_tpl,channel_default,variables_demo FROM qingka_wangke_tzmb WHERE id=? LIMIT 1",
        templateId
      );
      if (!rows.isEmpty()) {
        Map<String, Object> row = rows.get(0);
        titleTpl = defaultText(titleTpl, text(row.get("title_tpl")));
        contentTpl = defaultText(contentTpl, text(row.get("content_tpl")));
        variablesDemo = defaultText(variablesDemo, text(row.get("variables_demo")));
        if (channels.isEmpty()) {
          channels = parseChannels(row.get("channel_default"));
        }
      }
    }

    if (trim(titleTpl) == null) {
      titleTpl = "通知模板测试";
    }
    if (trim(contentTpl) == null) {
      contentTpl = "<p>这是一条模板测试消息。</p>";
    }
    if (channels.isEmpty()) {
      throw new TdzhBizEx(400, "channels is required");
    }

    Map<String, String> vars = buildTestVariables(variablesDemo);
    String title = renderWithVariables(titleTpl, vars);
    String content = renderWithVariables(contentTpl, vars);
    Long accountId = toLong(source.get("accountId"), null);
    Map<String, Object> accountConfig = extractAccountConfig(source);
    return sendTestByChannels(channels, source, title, content, accountConfig, accountId);
  }

  @Override
  public List<Map<String, Object>> listUsers(Integer currentUid, String keyword, int limit) {
    ensureManager(currentUid);
    int safeLimit = Math.max(1, Math.min(limit, 5000));
    String kw = trim(keyword);
    String nonAdminWhere = nonAdminUserWhere("u");
    if (kw == null) {
      return tdzhMap.queryForList(
        "SELECT uid,`user`,name,active,email,wxshowdoc,tg_bot_token,tg_chat_id "
          + "FROM qingka_wangke_user u WHERE "
          + nonAdminWhere
          + " ORDER BY u.uid DESC LIMIT ?",
        safeLimit
      );
    }
    String like = "%" + kw + "%";
    return tdzhMap.queryForList(
      "SELECT uid,`user`,name,active,email,wxshowdoc,tg_bot_token,tg_chat_id "
        + "FROM qingka_wangke_user u "
        + "WHERE "
        + nonAdminWhere
        + " AND (CAST(u.uid AS CHAR) LIKE ? OR u.`user` LIKE ? OR u.name LIKE ? OR u.email LIKE ?) "
        + "ORDER BY u.uid DESC LIMIT ?",
      like,
      like,
      like,
      like,
      safeLimit
    );
  }

  @Override
  @Transactional
  public Long createTask(Integer currentUid, Map<String, Object> payload) {
    ensureManager(currentUid);
    Map<String, Object> source = payload == null ? new LinkedHashMap<>() : payload;

    Long mbId = toLong(source.get("mbId"), null);
    String titleTpl = trim(text(source.get("titleTpl")));
    String contentTpl = trim(text(source.get("contentTpl")));
    if (mbId != null && mbId > 0) {
      List<Map<String, Object>> tplRows = tdzhMap.queryForList(
        "SELECT title_tpl,content_tpl,channel_default,event_key FROM qingka_wangke_tzmb WHERE id=? LIMIT 1",
        mbId
      );
      if (!tplRows.isEmpty()) {
        Map<String, Object> tpl = tplRows.get(0);
        titleTpl = defaultText(titleTpl, text(tpl.get("title_tpl")));
        contentTpl = defaultText(contentTpl, text(tpl.get("content_tpl")));
        if (!source.containsKey("channels")) {
          source.put("channels", text(tpl.get("channel_default")));
        }
      }
    }

    String channelList = normalizeChannels(source.get("channels"));
    List<Integer> targetUids = parseIntList(source.get("targetUids"));
    String targetType = defaultText(trim(text(source.get("targetType"))), "multi_user");
    if ("all_agent".equals(targetType)) {
      List<Map<String, Object>> uidRows = tdzhMap.queryForList(
        "SELECT u.uid FROM qingka_wangke_user u WHERE u.active='1' AND "
          + nonAdminUserWhere("u")
          + " ORDER BY u.uid ASC"
      );
      targetUids =
        uidRows
          .stream()
          .map((row) -> toInteger(row.get("uid")))
          .filter(Objects::nonNull)
          .filter((uid) -> uid > 0)
          .distinct()
          .toList();
    } else if ("single_user".equals(targetType) && targetUids.isEmpty()) {
      Integer singleUid = toInteger(source.get("targetUid"));
      if (singleUid == null) {
        singleUid = toInteger(source.get("uid"));
      }
      if (singleUid != null && singleUid > 0) {
        targetUids = List.of(singleUid);
      }
    }
    targetUids = filterNonAdminUids(targetUids);
    if (targetUids.isEmpty()) {
      throw new TdzhBizEx(400, "target users is required");
    }

    String taskNo =
      "FSZX"
        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
        + ThreadLocalRandom.current().nextInt(100, 1000);
    String scheduleTime = normalizeDateTime(trim(text(source.get("scheduleTime"))));
    String payloadJson = toJson(source.get("payload") == null ? Map.of() : source.get("payload"));

    tdzhMap.update(
      "INSERT INTO qingka_wangke_tzrw(rw_no,rw_type,mb_id,mb_snapshot_title,mb_snapshot_content,target_type,target_uids,channel_list,payload_json,status,plan_total,sent_success,sent_fail,sent_skip,schedule_time,created_uid,created_name,created_at,updated_at)"
        + " VALUES(?,?,?,?,?,?,?,?,?,'pending',?,0,0,0,?,?,(SELECT name FROM qingka_wangke_user WHERE uid=? LIMIT 1),NOW(),NOW())",
      taskNo,
      "manual",
      mbId,
      defaultText(titleTpl, "系统通知"),
      defaultText(contentTpl, ""),
      targetType,
      toJson(targetUids),
      channelList,
      payloadJson,
      targetUids.size() * Math.max(1, channelList.split(",").length),
      scheduleTime,
      currentUid,
      currentUid
    );
    Long taskId = tdzhMap.queryForLong("SELECT LAST_INSERT_ID()");
    if (scheduleTime == null || !parseDateTime(scheduleTime).isAfter(LocalDateTime.now())) {
      runTaskInternal(taskId, false);
    }
    return taskId;
  }

  @Override
  public PageData<Map<String, Object>> listTasks(Integer currentUid, int page, int size, String keyword, String status) {
    ensureManager(currentUid);
    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    String safeStatus = trim(status);
    if (safeStatus != null) {
      where.add("status=?");
      args.add(safeStatus);
    }
    return queryPage(
      "FROM qingka_wangke_tzrw",
      "id,rw_no,rw_type,mb_id,mb_snapshot_title,target_type,target_uids,channel_list,status,plan_total,sent_success,sent_fail,sent_skip,schedule_time,start_time,finish_time,error_msg,created_uid,created_name,created_at,updated_at",
      page,
      size,
      keyword,
      where,
      args,
      "rw_no,created_name",
      "ORDER BY id DESC"
    );
  }

  @Override
  @Transactional
  public Map<String, Object> runTask(Integer currentUid, Long taskId) {
    ensureManager(currentUid);
    return runTaskInternal(taskId, true);
  }

  @Override
  @Transactional
  public Map<String, Object> runPending(Integer currentUid, int limit) {
    ensureManager(currentUid);
    int safeLimit = Math.max(1, Math.min(limit, 100));
    List<Map<String, Object>> idRows = tdzhMap.queryForList(
      "SELECT id FROM qingka_wangke_tzrw WHERE status='pending' AND (schedule_time IS NULL OR schedule_time<=NOW()) ORDER BY id ASC LIMIT ?",
      safeLimit
    );
    int done = 0;
    int failed = 0;
    for (Map<String, Object> row : idRows) {
      Long taskId = toLong(row.get("id"), null);
      if (taskId == null || taskId <= 0) {
        continue;
      }
      try {
        runTaskInternal(taskId, false);
        done++;
      } catch (Exception ignored) {
        failed++;
      }
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("total", idRows.size());
    result.put("done", done);
    result.put("failed", failed);
    return result;
  }

  @Override
  @Transactional
  public boolean cancelTask(Integer currentUid, Long taskId) {
    ensureManager(currentUid);
    tdzhMap.update(
      "UPDATE qingka_wangke_tzrw SET status='canceled',updated_at=NOW() WHERE id=? AND status IN ('pending','running')",
      taskId
    );
    return true;
  }

  @Override
  @Transactional
  public Map<String, Object> retryFailedTask(Integer currentUid, Long taskId) {
    ensureManager(currentUid);
    List<Map<String, Object>> taskRows = tdzhMap.queryForList(
      "SELECT id,status FROM qingka_wangke_tzrw WHERE id=? LIMIT 1",
      taskId
    );
    if (taskRows.isEmpty()) {
      throw new TdzhBizEx(404, "task not found");
    }
    String status = trim(text(taskRows.get(0).get("status")));
    if (!"failed".equals(status)) {
      throw new TdzhBizEx(400, "only failed task can retry");
    }
    tdzhMap.update(
      "UPDATE qingka_wangke_tzrw SET status='pending',sent_success=0,sent_fail=0,sent_skip=0,start_time=NULL,finish_time=NULL,error_msg=NULL,updated_at=NOW() WHERE id=?",
      taskId
    );
    return runTaskInternal(taskId, true);
  }

  @Override
  public PageData<Map<String, Object>> listLogs(
    Integer currentUid,
    int page,
    int size,
    Long rwId,
    Integer uid,
    String channel,
    String status,
    String keyword
  ) {
    ensureManager(currentUid);
    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    if (rwId != null && rwId > 0) {
      where.add("rw_id=?");
      args.add(rwId);
    }
    if (uid != null && uid > 0) {
      where.add("uid=?");
      args.add(uid);
    }
    String safeChannel = trim(channel);
    if (safeChannel != null) {
      where.add("channel=?");
      args.add(safeChannel);
    }
    String safeStatus = trim(status);
    if (safeStatus != null) {
      where.add("status=?");
      args.add(safeStatus);
    }
    return queryPage(
      "FROM qingka_wangke_tzlog",
      "id,rw_id,rw_no,uid,`user`,channel,receiver,zh_id,mb_id,title_text,content_text,response_text,status,error_code,error_message,send_time,created_at",
      page,
      size,
      keyword,
      where,
      args,
      "rw_no,`user`,receiver,error_message",
      "ORDER BY id DESC"
    );
  }

  @Override
  public List<Map<String, Object>> listChannelStats(Integer currentUid) {
    ensureManager(currentUid);
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT channel,"
        + " COUNT(*) AS total,"
        + " SUM(CASE WHEN status='success' THEN 1 ELSE 0 END) AS success,"
        + " SUM(CASE WHEN status='failed' THEN 1 ELSE 0 END) AS failed,"
        + " SUM(CASE WHEN status='skipped' THEN 1 ELSE 0 END) AS skipped"
        + " FROM qingka_wangke_tzlog"
        + " WHERE channel IN ('showdoc','email','tg')"
        + " GROUP BY channel"
    );
    Map<String, Map<String, Object>> bucket = new LinkedHashMap<>();
    for (String channel : List.of("showdoc", "email", "tg")) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("channel", channel);
      item.put("total", 0L);
      item.put("success", 0L);
      item.put("failed", 0L);
      item.put("skipped", 0L);
      bucket.put(channel, item);
    }
    for (Map<String, Object> row : rows) {
      String rowChannel = defaultText(trim(text(row.get("channel"))), "");
      Map<String, Object> item = bucket.get(rowChannel);
      if (item == null) {
        continue;
      }
      item.put("total", toLong(row.get("total"), 0L));
      item.put("success", toLong(row.get("success"), 0L));
      item.put("failed", toLong(row.get("failed"), 0L));
      item.put("skipped", toLong(row.get("skipped"), 0L));
    }
    return new ArrayList<>(bucket.values());
  }

  @Transactional
  public void triggerEventForUid(String eventKey, Integer targetUid, Map<String, Object> payload, Integer operatorUid) {
    if (targetUid == null || targetUid <= 0) {
      return;
    }
    triggerEventForUids(eventKey, List.of(targetUid), payload, operatorUid);
  }

  @Transactional
  public void triggerEventForAllActiveUsers(String eventKey, Map<String, Object> payload, Integer operatorUid) {
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT u.uid FROM qingka_wangke_user u WHERE u.active='1' AND "
        + nonAdminUserWhere("u")
        + " ORDER BY u.uid ASC"
    );
    List<Integer> uids =
      rows
        .stream()
        .map((row) -> toInteger(row.get("uid")))
        .filter(Objects::nonNull)
        .filter((uid) -> uid > 0)
        .distinct()
        .toList();
    if (uids.isEmpty()) {
      return;
    }
    triggerEventForUids(eventKey, uids, payload, operatorUid);
  }

  @Transactional
  public void triggerEventForUids(String eventKey, List<Integer> targetUids, Map<String, Object> payload, Integer operatorUid) {
    String safeEventKey = normalizeEventKey(eventKey);
    if (safeEventKey == null || targetUids == null || targetUids.isEmpty()) {
      return;
    }

    List<Integer> uids = filterNonAdminUids(targetUids);
    if (uids.isEmpty()) {
      return;
    }

    Map<String, Object> template = resolveEventTemplate(safeEventKey);
    if (template == null) {
      return;
    }

    Long mbId = toLong(template.get("id"), null);
    String titleTpl = defaultText(trim(text(template.get("title_tpl"))), defaultText(text(template.get("titleTpl")), "系统通知"));
    String contentTpl = defaultText(
      trim(text(template.get("content_tpl"))),
      defaultText(text(template.get("contentTpl")), "")
    );
    String channelList = normalizeChannels(
      defaultText(trim(text(template.get("channel_default"))), defaultText(text(template.get("channelDefault")), "showdoc,email,tg"))
    );

    String taskNo =
      "EVT"
        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
        + ThreadLocalRandom.current().nextInt(100, 1000);
    String payloadJson = toJson(payload == null ? Map.of() : payload);
    int channelCount = Math.max(1, parseChannels(channelList).size());
    int createdUid = operatorUid == null || operatorUid <= 0 ? 1 : operatorUid;

    tdzhMap.update(
      "INSERT INTO qingka_wangke_tzrw(rw_no,rw_type,trigger_event,mb_id,mb_snapshot_title,mb_snapshot_content,target_type,target_uids,channel_list,payload_json,status,plan_total,sent_success,sent_fail,sent_skip,schedule_time,created_uid,created_name,created_at,updated_at)"
        + " VALUES(?,?,?, ?,?,?,?,?,?,?, 'pending',?,0,0,0,NULL,?,(SELECT name FROM qingka_wangke_user WHERE uid=? LIMIT 1),NOW(),NOW())",
      taskNo,
      "trigger",
      safeEventKey,
      mbId,
      titleTpl,
      contentTpl,
      uids.size() == 1 ? "single_user" : "multi_user",
      toJson(uids),
      channelList,
      payloadJson,
      uids.size() * channelCount,
      createdUid,
      createdUid
    );
    Long taskId = tdzhMap.queryForLong("SELECT LAST_INSERT_ID()");
    if (taskId != null && taskId > 0) {
      runTaskInternal(taskId, false);
    }
  }

  private Map<String, Object> resolveEventTemplate(String eventKey) {
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT id,title_tpl,content_tpl,channel_default FROM qingka_wangke_tzmb WHERE enabled=1 AND event_key=? ORDER BY is_system DESC,sort ASC,id ASC LIMIT 1",
      eventKey
    );
    if (!rows.isEmpty()) {
      return rows.get(0);
    }
    return fallbackEventTemplate(eventKey);
  }

  private Map<String, Object> fallbackEventTemplate(String eventKey) {
    String key = normalizeEventKey(eventKey);
    if (key == null) {
      return null;
    }
    Map<String, Object> tpl = new LinkedHashMap<>();
    tpl.put("id", null);
    tpl.put("channelDefault", "showdoc,email,tg");
    switch (key) {
      case "login_notice" -> {
        tpl.put("titleTpl", "【系统通知】账号登录提醒");
        tpl.put("contentTpl", "账号：{{user}}\n登录IP：{{ip}}\n设备：{{device}}\n时间：{{time}}");
      }
      case "logout_notice" -> {
        tpl.put("titleTpl", "【系统通知】账号退出提醒");
        tpl.put("contentTpl", "账号：{{user}}\n退出IP：{{ip}}\n设备：{{device}}\n时间：{{time}}");
      }
      case "ticket_reply" -> {
        tpl.put("titleTpl", "【工单回复】工单 {{ticket_no}} 有新回复");
        tpl.put("contentTpl", "工单号：{{ticket_no}}\n回复人：{{reply_user}}\n回复内容：{{reply_text}}\n时间：{{time}}");
      }
      case "new_announcement" -> {
        tpl.put("titleTpl", "【新公告】{{announcement_title}}");
        tpl.put("contentTpl", "标题：{{announcement_title}}\n发布时间：{{time}}\n摘要：{{summary}}");
      }
      case "invite_register_owner" -> {
        tpl.put("titleTpl", "【邀请注册】你的邀请码有新用户注册");
        tpl.put("contentTpl", "邀请码：{{invite_code}}\n新用户：{{new_user}}\n注册时间：{{time}}");
      }
      case "password_changed" -> {
        tpl.put("titleTpl", "【系统通知】密码已修改");
        tpl.put("contentTpl", "账号：{{user}}\n操作IP：{{ip}}\n时间：{{time}}");
      }
      case "password_reset" -> {
        tpl.put("titleTpl", "【系统通知】密码已重置");
        tpl.put("contentTpl", "账号：{{user}}\n操作IP：{{ip}}\n时间：{{time}}");
      }
      default -> {
        return null;
      }
    }
    return tpl;
  }

  private Map<String, Object> runTaskInternal(Long taskId, boolean forceRun) {
    List<Map<String, Object>> rows = tdzhMap.queryForList("SELECT * FROM qingka_wangke_tzrw WHERE id=? LIMIT 1", taskId);
    if (rows.isEmpty()) {
      throw new TdzhBizEx(404, "task not found");
    }
    Map<String, Object> task = rows.get(0);
    String taskStatus = defaultText(trim(text(task.get("status"))), "");
    if (Set.of("completed", "failed", "canceled").contains(taskStatus)) {
      return Map.of("taskId", taskId, "status", taskStatus);
    }
    String schedule = normalizeDateTime(trim(text(task.get("schedule_time"))));
    if (!forceRun && schedule != null && parseDateTime(schedule).isAfter(LocalDateTime.now())) {
      return Map.of("taskId", taskId, "status", "pending");
    }

    tdzhMap.update(
      "UPDATE qingka_wangke_tzrw SET status='running',start_time=IFNULL(start_time,NOW()),updated_at=NOW() WHERE id=?",
      taskId
    );

    List<Integer> uids = parseIntList(task.get("target_uids"));
    List<String> channels = parseChannels(task.get("channel_list"));
    String titleTpl = defaultText(text(task.get("mb_snapshot_title")), "系统通知");
    String contentTpl = defaultText(text(task.get("mb_snapshot_content")), "");
    Long mbId = toLong(task.get("mb_id"), null);
    String rwNo = defaultText(text(task.get("rw_no")), "");

    int success = 0;
    int failed = 0;
    int skipped = 0;

    Map<String, String> payloadVars = parsePayloadVars(task.get("payload_json"));

    for (Integer uid : uids) {
      Map<String, Object> user = findUserByUid(uid);
      for (String channel : channels) {
        String renderedTitle = renderTemplate(titleTpl, user, payloadVars);
        String renderedContent = renderTemplate(contentTpl, user, payloadVars);
        SendRet sendRet = sendToUser(user, channel, renderedTitle, renderedContent);
        insertTaskLog(
          taskId,
          rwNo,
          uid,
          user == null ? "" : defaultText(text(user.get("user")), ""),
          channel,
          mbId,
          renderedTitle,
          renderedContent,
          sendRet
        );
        if ("success".equals(sendRet.status)) {
          success++;
        } else if ("failed".equals(sendRet.status)) {
          failed++;
        } else {
          skipped++;
        }
      }
    }

    String finalStatus = success == 0 && failed > 0 ? "failed" : "completed";
    tdzhMap.update(
      "UPDATE qingka_wangke_tzrw SET status=?,sent_success=?,sent_fail=?,sent_skip=?,finish_time=NOW(),error_msg=?,updated_at=NOW() WHERE id=?",
      finalStatus,
      success,
      failed,
      skipped,
      failed > 0 ? "partial or full send failed" : null,
      taskId
    );

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("taskId", taskId);
    result.put("status", finalStatus);
    result.put("success", success);
    result.put("failed", failed);
    result.put("skipped", skipped);
    return result;
  }

  private Map<String, Object> findUserByUid(Integer uid) {
    if (uid == null || uid <= 0) {
      return null;
    }
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT uid,`user`,name,active,email,wxshowdoc,tg_bot_token,tg_chat_id FROM qingka_wangke_user WHERE uid=? LIMIT 1",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  private SendRet sendToUser(Map<String, Object> user, String channel, String title, String content) {
    if (user == null || !"1".equals(defaultText(text(user.get("active")), ""))) {
      return SendRet.skip("user not found or disabled");
    }
    if ("showdoc".equals(channel)) {
      String receiver = trim(text(user.get("wxshowdoc")));
      if (receiver == null) {
        return SendRet.skip("showdoc receiver is empty");
      }
      ChannelSendResult channelSendResult = notifyChannelSvc.sendShowdoc(receiver, title, buildHtml(title, content));
      return channelSendResult.isOk()
        ? SendRet.ok(receiver, null, defaultText(channelSendResult.getMsg(), "ok"))
        : SendRet.fail(receiver, null, defaultText(channelSendResult.getMsg(), "showdoc send failed"));
    }
    if ("email".equals(channel)) {
      String receiver = trim(text(user.get("email")));
      if (receiver == null) {
        return SendRet.skip("email receiver is empty");
      }
      return sendEmailByPool(receiver, title, buildHtml(title, content));
    }
    if ("tg".equals(channel)) {
      String botToken = trim(text(user.get("tg_bot_token")));
      String chatId = trim(text(user.get("tg_chat_id")));
      if (botToken == null || chatId == null) {
        return SendRet.skip("telegram receiver is empty");
      }
      ChannelSendResult channelSendResult = notifyChannelSvc.sendTelegram(botToken, chatId, title, content);
      return channelSendResult.isOk()
        ? SendRet.ok(chatId, null, defaultText(channelSendResult.getMsg(), "ok"))
        : SendRet.fail(chatId, null, defaultText(channelSendResult.getMsg(), "telegram send failed"));
    }
    return SendRet.skip("unknown channel");
  }

  private SendRet sendEmailByPool(String to, String title, String html) {
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT * FROM qingka_wangke_tzzh WHERE status=1 AND channel_type='email' ORDER BY weight DESC,sort ASC,id ASC"
    );
    String lastError = "no available account";
    for (Map<String, Object> account : rows) {
      Long accountId = toLong(account.get("id"), null);
      if (accountId == null || accountId <= 0) {
        continue;
      }
      if (!cooldownOk(account.get("cooldown_until"))) {
        lastError = "account in cooldown";
        continue;
      }
      int dailyLimit = toInt(account.get("daily_limit"), 0);
      int dailySent = toInt(account.get("daily_sent"), 0);
      if (dailyLimit > 0 && dailySent >= dailyLimit) {
        lastError = "daily limit reached";
        continue;
      }

      try {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(text(account.get("smtp_host")));
        mailSender.setPort(toInt(account.get("smtp_port"), 465));
        mailSender.setUsername(text(account.get("smtp_user")));
        mailSender.setPassword(text(account.get("smtp_pass")));

        String secure = defaultText(trim(text(account.get("smtp_secure"))), "ssl");
        var props = mailSender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "ssl".equalsIgnoreCase(secure) ? "true" : "false");
        props.put("mail.smtp.starttls.enable", "tls".equalsIgnoreCase(secure) ? "true" : "false");

        String fromEmail = defaultText(trim(text(account.get("from_email"))), trim(text(account.get("smtp_user"))));
        String fromName = defaultText(trim(text(account.get("from_name"))), "通知中心");

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
        helper.setFrom(new InternetAddress(fromEmail, fromName, StandardCharsets.UTF_8.name()));
        helper.setTo(to);
        helper.setSubject(title);
        helper.setText(html, true);
        mailSender.send(message);

        tdzhMap.update(
          "UPDATE qingka_wangke_tzzh SET daily_sent=IFNULL(daily_sent,0)+1,daily_reset_date=?,fail_streak=0,cooldown_until=NULL,last_used_at=NOW(),last_success_at=NOW(),last_error=NULL,updated_at=NOW() WHERE id=?",
          LocalDate.now().toString(),
          accountId
        );
        return SendRet.ok(to, accountId, "ok");
      } catch (Exception ex) {
        lastError = defaultText(trim(ex.getMessage()), "email send failed");
        int failStreak = toInt(account.get("fail_streak"), 0) + 1;
        String cooldownUntil = failStreak >= 3 ? LocalDateTime.now().plusMinutes(5).format(DT) : null;
        tdzhMap.update(
          "UPDATE qingka_wangke_tzzh SET fail_streak=?,cooldown_until=?,last_error=?,last_fail_at=NOW(),last_used_at=NOW(),updated_at=NOW() WHERE id=?",
          failStreak,
          cooldownUntil,
          lastError,
          accountId
        );
      }
    }
    return SendRet.fail(to, null, lastError);
  }

  private void insertTaskLog(
    Long rwId,
    String rwNo,
    Integer uid,
    String user,
    String channel,
    Long mbId,
    String titleText,
    String contentText,
    SendRet sendRet
  ) {
    tdzhMap.update(
      "INSERT INTO qingka_wangke_tzlog(rw_id,rw_no,uid,`user`,channel,receiver,zh_id,mb_id,title_text,content_text,response_text,attempt_no,status,error_message,send_time,created_at)"
        + " VALUES(?,?,?,?,?,?,?,?,?,?,?,1,?,?,?,NOW())",
      rwId,
      rwNo,
      uid,
      user,
      channel,
      sendRet.receiver,
      sendRet.zhId,
      mbId,
      defaultText(titleText, ""),
      defaultText(contentText, ""),
      sendRet.msg,
      sendRet.status,
      "failed".equals(sendRet.status) || "skipped".equals(sendRet.status) ? sendRet.msg : null,
      LocalDateTime.now().format(DT)
    );
  }

  private Map<String, Object> sendTestByChannels(
    List<String> channels,
    Map<String, Object> payload,
    String title,
    String content,
    Map<String, Object> accountConfig,
    Long accountId
  ) {
    int success = 0;
    int failed = 0;
    int skipped = 0;
    List<Map<String, Object>> results = new ArrayList<>();

    String emailTo = trim(firstNonEmpty(text(payload.get("emailTo")), text(payload.get("receiverEmail")), text(payload.get("toEmail"))));
    String showdocTo = trim(
      firstNonEmpty(text(payload.get("showdocTo")), text(payload.get("receiverShowdoc")), text(payload.get("wxshowdoc")))
    );
    String tgBotToken = trim(
      firstNonEmpty(text(payload.get("tgBotToken")), text(payload.get("receiverTgToken")), text(payload.get("botToken")))
    );
    String tgChatId = trim(
      firstNonEmpty(text(payload.get("tgChatId")), text(payload.get("receiverTgChatId")), text(payload.get("chatId")))
    );

    for (String channel : channels) {
      SendRet ret;
      if ("email".equals(channel)) {
        if (emailTo == null) {
          ret = SendRet.fail("", null, "email receiver is empty");
        } else {
          ret = sendEmailByTestConfig(emailTo, title, content, accountConfig, accountId);
        }
      } else if ("showdoc".equals(channel)) {
        if (showdocTo == null) {
          ret = SendRet.fail("", null, "showdoc receiver is empty");
        } else {
          ChannelSendResult channelSendResult = notifyChannelSvc.sendShowdoc(showdocTo, title, content);
          ret = channelSendResult.isOk()
            ? SendRet.ok(showdocTo, null, defaultText(channelSendResult.getMsg(), "ok"))
            : SendRet.fail(showdocTo, null, defaultText(channelSendResult.getMsg(), "showdoc failed"));
        }
      } else if ("tg".equals(channel)) {
        if (tgBotToken == null || tgChatId == null) {
          ret = SendRet.fail("", null, "tg bot token/chat id is empty");
        } else {
          ChannelSendResult channelSendResult = notifyChannelSvc.sendTelegram(tgBotToken, tgChatId, title, content);
          ret = channelSendResult.isOk()
            ? SendRet.ok(tgChatId, null, defaultText(channelSendResult.getMsg(), "ok"))
            : SendRet.fail(tgChatId, null, defaultText(channelSendResult.getMsg(), "telegram failed"));
        }
      } else {
        ret = SendRet.skip("unknown channel: " + channel);
      }

      if ("success".equals(ret.status)) {
        success++;
      } else if ("failed".equals(ret.status)) {
        failed++;
      } else {
        skipped++;
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("channel", channel);
      item.put("status", ret.status);
      item.put("receiver", ret.receiver);
      item.put("message", ret.msg);
      results.add(item);
    }

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("total", channels.size());
    response.put("success", success);
    response.put("failed", failed);
    response.put("skipped", skipped);
    response.put("results", results);
    return response;
  }

  private SendRet sendEmailByTestConfig(
    String to,
    String title,
    String content,
    Map<String, Object> accountConfig,
    Long accountId
  ) {
    Map<String, Object> source = new LinkedHashMap<>();
    Long sourceAccountId = null;

    if (accountConfig != null && !accountConfig.isEmpty()) {
      source.putAll(accountConfig);
      sourceAccountId = toLong(source.get("id"), null);
    } else if (accountId != null && accountId > 0) {
      List<Map<String, Object>> rows = tdzhMap.queryForList("SELECT * FROM qingka_wangke_tzzh WHERE id=? LIMIT 1", accountId);
      if (!rows.isEmpty()) {
        source.putAll(rows.get(0));
        sourceAccountId = accountId;
      }
    }

    if (source.isEmpty()) {
      List<Map<String, Object>> rows = tdzhMap.queryForList(
        "SELECT * FROM qingka_wangke_tzzh WHERE status=1 AND channel_type='email' ORDER BY weight DESC,sort ASC,id ASC LIMIT 1"
      );
      if (rows.isEmpty()) {
        return SendRet.fail(to, null, "no available email account");
      }
      source.putAll(rows.get(0));
      sourceAccountId = toLong(source.get("id"), null);
    }

    String host = trim(firstNonEmpty(text(source.get("smtpHost")), text(source.get("smtp_host"))));
    String user = trim(firstNonEmpty(text(source.get("smtpUser")), text(source.get("smtp_user"))));
    String pass = trim(firstNonEmpty(text(source.get("smtpPass")), text(source.get("smtp_pass"))));
    String fromEmail = trim(firstNonEmpty(text(source.get("fromEmail")), text(source.get("from_email")), user));
    String fromName = trim(firstNonEmpty(text(source.get("fromName")), text(source.get("from_name")), "通知中心"));
    String secure = defaultText(
      trim(firstNonEmpty(text(source.get("smtpSecure")), text(source.get("smtp_secure")))),
      "ssl"
    ).toLowerCase(Locale.ROOT);
    int port = toInt(firstNonEmpty(text(source.get("smtpPort")), text(source.get("smtp_port"))), 465);

    if (host == null || user == null || pass == null || fromEmail == null) {
      return SendRet.fail(to, sourceAccountId, "email account config is incomplete");
    }

    try {
      JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
      mailSender.setHost(host);
      mailSender.setPort(port);
      mailSender.setUsername(user);
      mailSender.setPassword(pass);
      var props = mailSender.getJavaMailProperties();
      props.put("mail.smtp.auth", "true");
      props.put("mail.smtp.ssl.enable", "ssl".equals(secure) ? "true" : "false");
      props.put("mail.smtp.starttls.enable", "tls".equals(secure) ? "true" : "false");

      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(new InternetAddress(fromEmail, defaultText(fromName, "通知中心"), StandardCharsets.UTF_8.name()));
      helper.setTo(to);
      helper.setSubject(title);
      helper.setText(buildHtml(title, content), true);
      mailSender.send(message);

      return SendRet.ok(to, sourceAccountId, "ok");
    } catch (Exception ex) {
      return SendRet.fail(to, sourceAccountId, defaultText(trim(ex.getMessage()), "email send failed"));
    }
  }

  private Map<String, Object> extractAccountConfig(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return Collections.emptyMap();
    }
    Map<String, Object> account = new LinkedHashMap<>();
    Object nested = payload.get("account");
    if (nested instanceof Map<?, ?> nestedMap) {
      for (Map.Entry<?, ?> entry : nestedMap.entrySet()) {
        if (entry.getKey() != null) {
          account.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
    }

    List<String> keys = List.of(
      "id",
      "smtpHost",
      "smtpPort",
      "smtpSecure",
      "smtpUser",
      "smtpPass",
      "fromName",
      "fromEmail",
      "smtp_host",
      "smtp_port",
      "smtp_secure",
      "smtp_user",
      "smtp_pass",
      "from_name",
      "from_email"
    );
    for (String key : keys) {
      if (payload.containsKey(key)) {
        account.put(key, payload.get(key));
      }
    }
    return account;
  }

  private Map<String, String> buildTestVariables(String variablesDemo) {
    Map<String, String> vars = new LinkedHashMap<>();
    vars.put("uid", "10001");
    vars.put("user", "test_user");
    vars.put("name", "测试用户");
    vars.put("time", LocalDateTime.now().format(DT));

    String raw = trim(variablesDemo);
    if (raw == null) {
      return vars;
    }
    try {
      Map<String, Object> parsed = objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
      for (Map.Entry<String, Object> entry : parsed.entrySet()) {
        String key = trim(entry.getKey());
        if (key == null) {
          continue;
        }
        vars.put(key, defaultText(text(entry.getValue()), ""));
      }
    } catch (Exception ignored) {
    }
    return vars;
  }

  private String renderWithVariables(String template, Map<String, String> vars) {
    String output = defaultText(template, "");
    if (vars == null || vars.isEmpty()) {
      return output;
    }
    for (Map.Entry<String, String> entry : vars.entrySet()) {
      String key = entry.getKey();
      String value = defaultText(entry.getValue(), "");
      output = output.replace("{{" + key + "}}", value).replace("${" + key + "}", value);
    }
    return output;
  }

  private String buildHtml(String title, String content) {
    return "<div style=\"max-width:560px;margin:16px auto;padding:18px;border:1px solid #e5eaf3;border-radius:12px;font-family:Arial,sans-serif;background:#fff;\">"
      + "<div style=\"font-size:18px;font-weight:700;color:#1677ff;margin-bottom:10px;\">"
      + defaultText(title, "系统通知")
      + "</div>"
      + "<div style=\"font-size:14px;color:#333;line-height:1.7;white-space:pre-wrap;\">"
      + defaultText(content, "")
      + "</div>"
      + "<div style=\"margin-top:14px;font-size:12px;color:#909399;\">发送时间: "
      + LocalDateTime.now().format(DT)
      + "</div></div>";
  }

  private PageData<Map<String, Object>> queryPage(
    String fromSql,
    String fields,
    int page,
    int size,
    String keyword,
    List<String> extraWhere,
    List<Object> extraArgs,
    String searchCols,
    String orderBy
  ) {
    int safePage = Math.max(1, page);
    int safeSize = Math.max(1, Math.min(200, size));
    int offset = (safePage - 1) * safeSize;

    StringBuilder whereSql = new StringBuilder(" WHERE 1=1");
    List<Object> args = new ArrayList<>();
    if (extraWhere != null && !extraWhere.isEmpty()) {
      for (String where : extraWhere) {
        if (trim(where) != null) {
          whereSql.append(" AND ").append(where);
        }
      }
    }
    if (extraArgs != null && !extraArgs.isEmpty()) {
      args.addAll(extraArgs);
    }

    String kw = trim(keyword);
    if (kw != null && trim(searchCols) != null) {
      List<String> cols = Arrays.stream(searchCols.split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
      if (!cols.isEmpty()) {
        whereSql.append(" AND (");
        for (int index = 0; index < cols.size(); index++) {
          if (index > 0) {
            whereSql.append(" OR ");
          }
          whereSql.append(cols.get(index)).append(" LIKE ?");
          args.add("%" + kw + "%");
        }
        whereSql.append(")");
      }
    }

    long total = tdzhMap.queryForLong("SELECT COUNT(*) " + fromSql + whereSql, args.toArray());
    List<Map<String, Object>> list = new ArrayList<>();
    if (total > 0) {
      List<Object> listArgs = new ArrayList<>(args);
      listArgs.add(offset);
      listArgs.add(safeSize);
      list =
        tdzhMap.queryForList(
          "SELECT " + fields + " " + fromSql + whereSql + " " + orderBy + " LIMIT ?,?",
          listArgs.toArray()
        );
    }

    return PageData.of(list, total, safePage, safeSize);
  }

  private List<Integer> filterNonAdminUids(List<Integer> rawUids) {
    if (rawUids == null || rawUids.isEmpty()) {
      return new ArrayList<>();
    }
    List<Integer> candidates =
      rawUids.stream().filter(Objects::nonNull).filter((uid) -> uid > 0).distinct().toList();
    if (candidates.isEmpty()) {
      return new ArrayList<>();
    }
    List<Map<String, Object>> rows = tdzhMap.queryForList(
      "SELECT u.uid FROM qingka_wangke_user u WHERE u.uid IN (" + placeholders(candidates.size()) + ") AND " + nonAdminUserWhere("u"),
      candidates.toArray()
    );
    return rows.stream().map((row) -> toInteger(row.get("uid"))).filter(Objects::nonNull).distinct().toList();
  }

  private String nonAdminUserWhere(String alias) {
    String safeAlias = trim(alias);
    String prefix = safeAlias == null ? "u" : safeAlias;
    return "NOT EXISTS (SELECT 1 FROM qingka_wangke_user_role ur "
      + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
      + "WHERE ur.uid = "
      + prefix
      + ".uid AND COALESCE(r.status,1)=1 AND COALESCE(r.enabled,1)=1 "
      + "AND UPPER(TRIM(IFNULL(r.role_key,''))) IN ('R_SUPER','R_ADMIN','SUPER','ADMIN'))";
  }

  private void ensureManager(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new TdzhBizEx(401, "Unauthorized");
    }
    if (!adminRoleSupport.isAdminOrSuper(uid)) {
      throw new TdzhBizEx(403, "No permission");
    }
  }

  private String normalizeEventKey(String raw) {
    String value = trim(raw);
    if (value == null) {
      return null;
    }
    return value.toLowerCase(Locale.ROOT).replace("-", "_");
  }

  private String normalizeChannels(Object raw) {
    List<String> parsed = parseChannels(raw);
    return parsed.isEmpty() ? "showdoc" : String.join(",", parsed);
  }

  private List<String> parseChannels(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }
    if (raw instanceof Collection<?> collection) {
      return collection
        .stream()
        .map(this::text)
        .flatMap(item -> parseChannelsByText(item).stream())
        .distinct()
        .toList();
    }
    return parseChannelsByText(text(raw));
  }

  private List<String> parseChannelsByText(String raw) {
    String value = trim(raw);
    if (value == null) {
      return new ArrayList<>();
    }
    return Arrays
      .stream(value.split("[,;\\s]+"))
      .map(item -> defaultText(trim(item), "").toLowerCase(Locale.ROOT))
      .filter(CHANNELS::contains)
      .distinct()
      .collect(Collectors.toList());
  }

  private String normalizeJson(Object raw) {
    String value = trim(text(raw));
    if (value == null) {
      return "{}";
    }
    return value;
  }

  private List<Long> normalizeIds(List<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return List.of();
    }
    return ids.stream().filter(Objects::nonNull).filter(item -> item > 0).distinct().toList();
  }

  private String placeholders(int count) {
    return String.join(",", Collections.nCopies(Math.max(1, count), "?"));
  }

  private String required(Object raw, String message) {
    String value = trim(text(raw));
    if (value == null) {
      throw new TdzhBizEx(400, message);
    }
    return value;
  }

  private String firstNonEmpty(String... values) {
    if (values == null || values.length == 0) {
      return null;
    }
    for (String value : values) {
      String item = trim(value);
      if (item != null) {
        return item;
      }
    }
    return null;
  }

  private String text(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String text = value.trim();
    return text.isEmpty() ? null : text;
  }

  private String defaultText(String value, String fallback) {
    return trim(value) == null ? fallback : value;
  }

  private int toInt(Object value, int fallback) {
    try {
      return value == null ? fallback : Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private int intFlag(Object value) {
    return toInt(value, 0) == 1 ? 1 : 0;
  }

  private Long toLong(Object value, Long fallback) {
    try {
      return value == null ? fallback : Long.parseLong(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private Integer toInteger(Object value) {
    try {
      return value == null ? null : Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return null;
    }
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (Exception ignored) {
      return "[]";
    }
  }

  private List<Integer> parseIntList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }
    if (raw instanceof Collection<?> collection) {
      return collection
        .stream()
        .map(this::toInteger)
        .filter(Objects::nonNull)
        .filter((item) -> item > 0)
        .distinct()
        .toList();
    }
    String value = trim(text(raw));
    if (value == null) {
      return new ArrayList<>();
    }
    if (value.startsWith("[") && value.endsWith("]")) {
      try {
        List<Object> list = objectMapper.readValue(value, new TypeReference<List<Object>>() {});
        return list
          .stream()
          .map(this::toInteger)
          .filter(Objects::nonNull)
          .filter((item) -> item > 0)
          .distinct()
          .toList();
      } catch (Exception ignored) {
      }
    }
    return Arrays
      .stream(value.split("[,;\\s]+"))
      .map(this::toInteger)
      .filter(Objects::nonNull)
      .filter((item) -> item > 0)
      .distinct()
      .toList();
  }

  private Map<String, String> parsePayloadVars(Object rawPayload) {
    String payloadText = trim(text(rawPayload));
    if (payloadText == null) {
      return Collections.emptyMap();
    }
    try {
      Map<String, Object> parsed = objectMapper.readValue(payloadText, new TypeReference<Map<String, Object>>() {});
      if (parsed == null || parsed.isEmpty()) {
        return Collections.emptyMap();
      }
      Map<String, String> vars = new LinkedHashMap<>();
      for (Map.Entry<String, Object> entry : parsed.entrySet()) {
        String key = trim(entry.getKey());
        if (key == null) {
          continue;
        }
        vars.put(key, defaultText(text(entry.getValue()), ""));
      }
      return vars;
    } catch (Exception ignored) {
      return Collections.emptyMap();
    }
  }

  private String renderTemplate(String template, Map<String, Object> user, Map<String, String> payloadVars) {
    String output = defaultText(template, "");
    Map<String, String> vars = new LinkedHashMap<>();
    String time = LocalDateTime.now().format(DT);
    if (user != null) {
      String uid = defaultText(text(user.get("uid")), "");
      String userName = defaultText(text(user.get("user")), "");
      String name = defaultText(trim(text(user.get("name"))), userName);
      vars.put("uid", uid);
      vars.put("user", userName);
      vars.put("name", name);
    }
    vars.put("time", time);
    if (payloadVars != null && !payloadVars.isEmpty()) {
      vars.putAll(payloadVars);
    }
    for (Map.Entry<String, String> entry : vars.entrySet()) {
      output = output
        .replace("{{" + entry.getKey() + "}}", defaultText(entry.getValue(), ""))
        .replace("${" + entry.getKey() + "}", defaultText(entry.getValue(), ""));
    }
    return output;
  }

  private String normalizeDateTime(String raw) {
    String value = trim(raw);
    if (value == null) {
      return null;
    }
    if (value.contains("T")) {
      value = value.replace("T", " ");
    }
    if (value.length() == 16) {
      value = value + ":00";
    }
    return value;
  }

  private LocalDateTime parseDateTime(String value) {
    try {
      return LocalDateTime.parse(defaultText(value, LocalDateTime.now().format(DT)), DT);
    } catch (Exception ignored) {
      return LocalDateTime.now();
    }
  }

  private boolean cooldownOk(Object value) {
    String cooldown = trim(text(value));
    return cooldown == null || !parseDateTime(cooldown).isAfter(LocalDateTime.now());
  }

  private static final class SendRet {
    private final String status;
    private final String receiver;
    private final Long zhId;
    private final String msg;

    private SendRet(String status, String receiver, Long zhId, String msg) {
      this.status = status;
      this.receiver = receiver;
      this.zhId = zhId;
      this.msg = msg;
    }

    private static SendRet ok(String receiver, Long zhId, String msg) {
      return new SendRet("success", receiver, zhId, msg);
    }

    private static SendRet fail(String receiver, Long zhId, String msg) {
      return new SendRet("failed", receiver, zhId, msg);
    }

    private static SendRet skip(String msg) {
      return new SendRet("skipped", "", null, msg);
    }
  }
}
