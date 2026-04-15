
package com.qingka.minimal.sxdk.taishan.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.sxdk.taishan.exception.TaishanBizEx;
import com.qingka.minimal.sxdk.taishan.mapper.TaishanMap;
import com.qingka.minimal.sxdk.taishan.service.TaishanSvc;
import com.qingka.minimal.sxdk.taishan.support.TaishanGateway;
import com.qingka.minimal.sxdk.taishan.support.TaishanGateway.GatewayResp;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("sxdkTaishanSvc")
public class TaishanSvcImpl implements TaishanSvc {
  private static final String TABLE_ORDER = "qingka_wangke_sxdk";
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final Set<String> SEARCH_FIELDS = Set.of("phone", "password", "uid", "platform", "name", "address");
  private static final Set<String> CHEAP_PLATFORMS = Set.of("zxjy", "qzt", "xyb", "gxy", "xxy", "xxt", "hzj", "gxzy", "jxzhjy");
  private static final Pattern SHOWDOC_URL = Pattern.compile("^https://push\\.showdoc\\.com\\.cn/server/api/push/.+$");

  private final TaishanMap taishanMap;
  private final TaishanGateway taishanGateway;
  private final WangkeLogSvc wangkeLogSvc;
  private final ObjectMapper objectMapper;

  public TaishanSvcImpl(TaishanMap taishanMap, TaishanGateway taishanGateway, WangkeLogSvc wangkeLogSvc, ObjectMapper objectMapper) {
    this.taishanMap = taishanMap;
    this.taishanGateway = taishanGateway;
    this.wangkeLogSvc = wangkeLogSvc;
    this.objectMapper = objectMapper;
  }

  @Override
  public PageData<Map<String, Object>> list(Integer uid, int page, int size, String keyword, String searchField) {
    requireLogin(uid);
    ensureOrderTable();
    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    String safeField = trim(searchField).toLowerCase(Locale.ROOT);
    if (!SEARCH_FIELDS.contains(safeField)) safeField = "phone";

    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    List<Object> args = new ArrayList<>();
    if (!isAdmin(uid)) {
      where.append(" AND uid=? ");
      args.add(uid);
    }
    if (!trim(keyword).isEmpty()) {
      where.append(" AND ").append(safeField).append(" LIKE ? ");
      args.add("%" + trim(keyword) + "%");
    }

    long total = taishanMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + where, args.toArray());
    List<Object> pageArgs = new ArrayList<>(args);
    pageArgs.add(offset);
    pageArgs.add(safeSize);
    List<Map<String, Object>> rows = taishanMap.queryForList("SELECT * FROM " + TABLE_ORDER + where + " ORDER BY id DESC LIMIT ?,?", pageArgs.toArray());
    return PageData.of(rows.stream().map(this::toOrderOut).collect(Collectors.toList()), total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> detail(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    return toOrderOut(findOrder(uid, id, true));
  }

  @Override
  public Map<String, Object> balance(Integer uid) {
    requireLogin(uid);
    UserBalance user = loadUser(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("uid", uid);
    out.put("money", user.money());
    out.put("addprice", user.addprice());
    out.put("upstreamHid", cfg.hid());
    out.put("upstreamName", cfg.name());
    out.put("upstreamUrl", cfg.baseUrl());
    out.put("upstreamAdmin", cfg.admin());
    return out;
  }

  @Override
  public Map<String, Object> price(Integer uid, String platform, Integer days, Integer runType) {
    requireLogin(uid);
    String safePlatform = trim(platform).toLowerCase(Locale.ROOT);
    if (safePlatform.isEmpty()) throw new TaishanBizEx(400, "platform is required");

    UserBalance user = loadUser(uid);
    int safeDays = days == null || days <= 0 ? 1 : days;
    int safeRunType = runType == null || runType <= 0 ? 1 : runType;
    int bei = resolveBei(safePlatform, safeRunType);
    BigDecimal base = platformBasePrice(safePlatform);
    BigDecimal unitPrice = base.multiply(user.addprice()).multiply(BigDecimal.valueOf(bei)).setScale(2, RoundingMode.HALF_UP);
    BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(safeDays)).setScale(2, RoundingMode.HALF_UP);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("platform", safePlatform);
    out.put("days", safeDays);
    out.put("runType", safeRunType);
    out.put("bei", bei);
    out.put("platformPrice", base);
    out.put("addprice", user.addprice());
    out.put("unitPrice", unitPrice);
    out.put("totalPrice", totalPrice);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> add(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> source = copyMap(payload);

    String platform = trim(source.get("platform")).toLowerCase(Locale.ROOT);
    String phone = trim(source.get("phone"));
    String password = trim(source.get("password"));
    String checkWeek = normalizeCheckWeek(source.get("check_week"), true);
    LocalDate endDate = parseDate(source.get("end_time"), "end_time");
    int runType = toInt(source.get("runType"), 1);

    if (platform.isEmpty()) throw new TaishanBizEx(400, "platform is required");
    if (phone.isEmpty()) throw new TaishanBizEx(400, "phone is required");
    if (password.isEmpty()) throw new TaishanBizEx(400, "password is required");
    if (!isEndDateAfterNow(endDate)) throw new TaishanBizEx(400, "结束时间必须晚于当前时间");

    int duplicate = taishanMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + " WHERE uid=? AND phone=? AND platform=? LIMIT 1", uid, phone, platform);
    if (duplicate > 0) throw new TaishanBizEx(400, "订单已存在");

    int day = calcChargeDays(LocalDate.now(), endDate, parseCheckWeekSet(checkWeek));
    UserBalance user = loadUserForUpdate(uid);
    BigDecimal fee = calcFee(platformBasePrice(platform), user.addprice(), day, resolveBei(platform, runType));
    if (user.money().compareTo(fee) < 0) throw new TaishanBizEx(400, "余额不足");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp addResp = taishanGateway.addOrder(cfg.baseUrl(), cfg.admin(), cfg.token(), buildGatewayPayload(source, false));
    if (!addResp.ok()) {
      logAction(uid, "Taishan-add-fail", platform + " " + phone + " " + addResp.msg(), "0");
      throw new TaishanBizEx(500, "上游下单失败: " + addResp.msg());
    }

    Integer sxdkId = extractOrderId(addResp.raw(), addResp.data());
    if (sxdkId == null || sxdkId <= 0) {
      Map<String, Object> q = new LinkedHashMap<>();
      q.put("platform", platform);
      q.put("phone", phone);
      q.put("password", password);
      GatewayResp sel = taishanGateway.selectOrderById(cfg.baseUrl(), cfg.admin(), cfg.token(), q);
      if (sel.ok()) sxdkId = extractOrderId(sel.raw(), sel.data());
    }
    if (sxdkId == null || sxdkId <= 0) throw new TaishanBizEx(500, "上游下单成功但未返回订单ID");

    String upCheckTime = trim(source.get("up_check_time"));
    if (upCheckTime.isEmpty()) upCheckTime = trim(source.get("check_time"));
    taishanMap.insertAndReturnKey(
      "INSERT INTO " + TABLE_ORDER + "(sxdkId,uid,platform,phone,password,code,wxpush,name,address,up_check_time,down_check_time,check_week,end_time,day_paper,week_paper,month_paper,createTime,updateTime) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
      sxdkId, uid, platform, phone, password, 1,
      buildWxpushJson(trim(source.get("wxpush")), runType, null),
      trim(source.get("name")), trim(source.get("address")), upCheckTime,
      trim(source.get("down_check_time")), checkWeek, endDate.toString(),
      paperFlag(source.get("day_paper")), paperFlag(source.get("week_paper")), paperFlag(source.get("month_paper")),
      now(), now()
    );
    taishanMap.update("UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1", fee, uid);
    logAction(uid, "Taishan-add-ok", platform + " " + phone + " fee=" + fee.stripTrailingZeros().toPlainString(), "-" + fee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("sxdkId", sxdkId);
    out.put("days", day);
    out.put("fee", fee);
    out.put("msg", "订单添加成功");
    return out;
  }
  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, false);
    Map<String, Object> source = copyMap(payload);

    String platform = trim(row.get("platform"));
    String phone = trim(row.get("phone"));
    String password = trim(notNull(source.get("password"), row.get("password")));
    String checkWeek = normalizeCheckWeek(notNull(source.get("check_week"), row.get("check_week")), true);
    LocalDate oldEndDate = parseDate(row.get("end_time"), "old_end_time");
    LocalDate newEndDate = parseDate(notNull(source.get("end_time"), row.get("end_time")), "end_time");
    int runType = toInt(source.get("runType"), extractRunType(row));

    int day = calcEditChargeDays(oldEndDate, trim(row.get("check_week")), newEndDate, checkWeek);
    UserBalance user = loadUserForUpdate(uid);
    BigDecimal fee = calcFee(platformBasePrice(platform), user.addprice(), day, resolveBei(platform, runType));
    if (user.money().compareTo(fee) < 0) throw new TaishanBizEx(400, "余额不足");

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = buildGatewayPayload(source, true);
    req.put("id", toInt(row.get("sxdkId"), 0));
    req.put("platform", platform);
    req.put("phone", phone);
    req.put("password", password);
    GatewayResp editResp = taishanGateway.editOrder(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!editResp.ok()) throw new TaishanBizEx(500, "上游编辑失败: " + editResp.msg());

    String upCheckTime = trim(notNull(source.get("up_check_time"), row.get("up_check_time")));
    if (upCheckTime.isEmpty()) upCheckTime = trim(notNull(source.get("check_time"), row.get("check_time")));

    taishanMap.update(
      "UPDATE " + TABLE_ORDER + " SET password=?,name=?,address=?,up_check_time=?,down_check_time=?,check_week=?,end_time=?,wxpush=?,day_paper=?,week_paper=?,month_paper=?,updateTime=? WHERE id=? LIMIT 1",
      password,
      trim(notNull(source.get("name"), row.get("name"))),
      trim(notNull(source.get("address"), row.get("address"))),
      upCheckTime,
      trim(notNull(source.get("down_check_time"), row.get("down_check_time"))),
      checkWeek,
      newEndDate.toString(),
      buildWxpushJson(trim(source.get("wxpush")), runType, trim(row.get("wxpush"))),
      paperFlag(notNull(source.get("day_paper"), row.get("day_paper"))),
      paperFlag(notNull(source.get("week_paper"), row.get("week_paper"))),
      paperFlag(notNull(source.get("month_paper"), row.get("month_paper"))),
      now(),
      id
    );
    taishanMap.update("UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1", fee, uid);
    logAction(uid, "Taishan-edit-ok", platform + " " + phone + " fee=" + fee.stripTrailingZeros().toPlainString(), "-" + fee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("days", day);
    out.put("fee", fee);
    out.put("msg", "订单修改成功");
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> del(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrder(uid, id, true);
    Integer orderUid = toInt(row.get("uid"), uid);
    String platform = trim(row.get("platform"));
    String phone = trim(row.get("phone"));
    LocalDate endDate = parseDate(row.get("end_time"), "end_time");
    String checkWeek = trim(row.get("check_week"));

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("id", toInt(row.get("sxdkId"), 0));
    req.put("platform", platform);
    req.put("check_week", checkWeek);
    req.put("end_time", endDate.toString());
    GatewayResp delResp = taishanGateway.deleteOrder(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!delResp.ok()) throw new TaishanBizEx(500, "上游删除失败: " + delResp.msg());

    BigDecimal refund = BigDecimal.ZERO;
    if (isEndDateAfterNow(endDate)) {
      int day = calcChargeDays(LocalDate.now(), endDate, parseCheckWeekSet(checkWeek));
      UserBalance owner = loadUserForUpdate(orderUid);
      refund = calcFee(platformBasePrice(platform), owner.addprice(), day, resolveBei(platform, extractRunType(row)));
      if (refund.compareTo(BigDecimal.ZERO) > 0) {
        taishanMap.update("UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) + ? WHERE uid=? LIMIT 1", refund, orderUid);
      }
    }

    taishanMap.update("DELETE FROM " + TABLE_ORDER + " WHERE id=? LIMIT 1", id);
    logAction(uid, "Taishan-del-ok", platform + " " + phone + " refund=" + refund.stripTrailingZeros().toPlainString(), "" + refund);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("refund", refund);
    out.put("msg", refund.compareTo(BigDecimal.ZERO) > 0 ? "删除成功，已退款" : "删除成功");
    return out;
  }

  @Override
  public Map<String, Object> getLog(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    UpstreamCfg cfg = loadUpstreamCfg();

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("phone", trim(row.get("phone")));
    req.put("platform", trim(row.get("platform")));
    GatewayResp resp = taishanGateway.getLog(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "日志查询失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("rows", extractRows(resp.data(), resp.raw()));
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> getNotice(Integer uid) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.getNotice(cfg.baseUrl(), cfg.admin(), cfg.token(), Map.of());
    if (!resp.ok()) throw new TaishanBizEx(500, "公告查询失败: " + resp.msg());
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    return out;
  }

  @Override
  public Map<String, Object> querySourceOrder(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    UpstreamCfg cfg = loadUpstreamCfg();

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("id", toInt(row.get("sxdkId"), 0));
    req.put("platform", trim(row.get("platform")));
    GatewayResp resp = taishanGateway.selectOrderById(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "源台查询失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", firstRow(resp.data()));
    out.put("raw", resp.raw());
    return out;
  }

  @Override
  public Map<String, Object> searchPhoneInfo(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> source = copyMap(payload);
    if (trim(source.get("platform")).isEmpty()) throw new TaishanBizEx(400, "platform is required");
    if (trim(source.get("phone")).isEmpty()) throw new TaishanBizEx(400, "phone is required");
    if (trim(source.get("password")).isEmpty()) throw new TaishanBizEx(400, "password is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.searchPhoneInfo(cfg.baseUrl(), cfg.admin(), cfg.token(), source);
    if (!resp.ok()) throw new TaishanBizEx(500, "查询失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> nowCheck(Integer uid, Integer id, String platform) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, false);

    String safePlatform = trim(platform).isEmpty() ? trim(row.get("platform")) : trim(platform);
    UserBalance user = loadUserForUpdate(uid);
    BigDecimal fee = calcFee(platformBasePrice(safePlatform), user.addprice(), 1, 1);
    if (user.money().compareTo(fee) < 0) throw new TaishanBizEx(400, "余额不足");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.nowCheck(cfg.baseUrl(), cfg.admin(), cfg.token(), Map.of("id", toInt(row.get("sxdkId"), 0), "platform", safePlatform));
    if (!resp.ok()) throw new TaishanBizEx(500, "立即打卡失败: " + resp.msg());

    taishanMap.update("UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1", fee, uid);
    logAction(uid, "Taishan-nowCheck-ok", safePlatform + " " + trim(row.get("phone")), "-" + fee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("fee", fee);
    out.put("data", resp.data());
    out.put("msg", resp.msg());
    return out;
  }
  @Override
  public Map<String, Object> buPapers(Integer uid, Integer id, String startTime, String endTime, String levelName) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);

    if (trim(startTime).isEmpty()) throw new TaishanBizEx(400, "startTime is required");
    if (trim(endTime).isEmpty()) throw new TaishanBizEx(400, "endTime is required");
    if (trim(levelName).isEmpty()) throw new TaishanBizEx(400, "levelName is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("id", toInt(row.get("sxdkId"), 0));
    req.put("platform", trim(row.get("platform")));
    req.put("startTime", trim(startTime));
    req.put("endTime", trim(endTime));
    req.put("type", trim(levelName));
    GatewayResp resp = taishanGateway.buPapers(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "补报告失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("msg", resp.msg());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> changeCheckCode(Integer uid, Integer id, Integer code) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    if (code == null) throw new TaishanBizEx(400, "code is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.setCheckCode(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("id", toInt(row.get("sxdkId"), 0), "platform", trim(row.get("platform")), "code", code)
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "修改状态失败: " + resp.msg());

    taishanMap.update("UPDATE " + TABLE_ORDER + " SET code=?, updateTime=? WHERE id=? LIMIT 1", code, now(), id);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "状态更新成功");
    out.put("data", resp.data());
    return out;
  }

  @Override
  public Map<String, Object> changeHolidayCode(Integer uid, Integer id, Integer code) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    if (code == null) throw new TaishanBizEx(400, "code is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.setHolidayCode(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("id", toInt(row.get("sxdkId"), 0), "platform", trim(row.get("platform")), "code", code)
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "修改法定假日开关失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "法定假日开关已更新");
    out.put("data", resp.data());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> useShowDoc(Integer uid, Integer id, String showDocUrl) {
    requireLogin(uid);
    ensureOrderTable();
    String safeUrl = trim(showDocUrl);
    if (!SHOWDOC_URL.matcher(safeUrl).matches()) throw new TaishanBizEx(400, "ShowDoc 地址格式不正确");

    Map<String, Object> row = findOrder(uid, id, true);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.wxpush(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("id", toInt(row.get("sxdkId"), 0), "platform", trim(row.get("platform")), "wxpushUid", safeUrl, "wxpush", safeUrl)
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "绑定 ShowDoc 失败: " + resp.msg());

    taishanMap.update(
      "UPDATE " + TABLE_ORDER + " SET wxpush=?, updateTime=? WHERE id=? LIMIT 1",
      buildWxpushJson(safeUrl, extractRunType(row), trim(row.get("wxpush"))),
      now(),
      id
    );
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "绑定成功");
    out.put("data", resp.data());
    return out;
  }

  @Override
  public Map<String, Object> getCommentList(Integer uid, Integer id) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    if (id != null && id > 0) {
      ensureOrderTable();
      Map<String, Object> row = findOrder(uid, id, true);
      req.put("id", toInt(row.get("sxdkId"), 0));
      req.put("platform", trim(row.get("platform")));
      req.put("uid", toInt(row.get("uid"), uid));
    } else {
      req.put("uid", uid);
    }

    GatewayResp resp = taishanGateway.getCommentList(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "评论查询失败: " + resp.msg());
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> addComment(Integer uid, Integer id, String question) {
    requireLogin(uid);
    String q = trim(question);
    if (q.isEmpty()) throw new TaishanBizEx(400, "question is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    if (id != null && id > 0) {
      ensureOrderTable();
      Map<String, Object> row = findOrder(uid, id, true);
      req.put("id", toInt(row.get("sxdkId"), 0));
      req.put("platform", trim(row.get("platform")));
      req.put("uid", toInt(row.get("uid"), uid));
    } else {
      req.put("uid", uid);
    }
    req.put("question", q);

    GatewayResp resp = taishanGateway.addComment(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "评论提交失败: " + resp.msg());
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("msg", resp.msg());
    return out;
  }

  @Override
  public Map<String, Object> getAsyncTask(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    UpstreamCfg cfg = loadUpstreamCfg();

    GatewayResp resp = taishanGateway.getAsyncTask(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("phone", trim(row.get("phone")), "platform", trim(row.get("platform")))
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "异步任务查询失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", extractRows(resp.data(), resp.raw()));
    out.put("msg", resp.msg());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> xybBindWx(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, false);
    String platform = trim(row.get("platform")).toLowerCase(Locale.ROOT);
    if (!"xyb".equals(platform)) throw new TaishanBizEx(400, "仅校友帮支持升级绑微");

    LocalDate endDate = parseDate(row.get("end_time"), "end_time");
    String checkWeek = normalizeCheckWeek(row.get("check_week"), true);
    int remainDays = isEndDateAfterNow(endDate) ? calcChargeDays(LocalDate.now(), endDate, parseCheckWeekSet(checkWeek)) : 0;

    UserBalance user = loadUserForUpdate(uid);
    BigDecimal unitPrice = platformBasePrice(platform).multiply(user.addprice()).setScale(2, RoundingMode.HALF_UP);
    BigDecimal bindFee = unitPrice.multiply(new BigDecimal("1000")).setScale(2, RoundingMode.HALF_UP);
    BigDecimal supplementFee = unitPrice.multiply(BigDecimal.valueOf(remainDays)).multiply(new BigDecimal("4")).setScale(2, RoundingMode.HALF_UP);
    BigDecimal totalFee = bindFee.add(supplementFee).setScale(2, RoundingMode.HALF_UP);
    if (user.money().compareTo(totalFee) < 0) throw new TaishanBizEx(400, "余额不足");

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("id", toInt(row.get("sxdkId"), 0));
    req.put("platform", platform);
    req.put("check_week", checkWeek);
    req.put("end_time", endDate.toString());
    req.put("v", 1);
    GatewayResp resp = taishanGateway.xybBindWx(cfg.baseUrl(), cfg.admin(), cfg.token(), req);
    if (!resp.ok()) throw new TaishanBizEx(500, "升级绑微失败: " + resp.msg());

    taishanMap.update("UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1", totalFee, uid);
    taishanMap.update(
      "UPDATE " + TABLE_ORDER + " SET wxpush=?, updateTime=? WHERE id=? LIMIT 1",
      buildWxpushJson(trim(parseWxpush(trim(row.get("wxpush"))).get("wxpush")), 3, trim(row.get("wxpush"))),
      now(),
      id
    );
    logAction(uid, "Taishan-xybBindWx-ok", "id=" + id + " remainDays=" + remainDays + " totalFee=" + totalFee.stripTrailingZeros().toPlainString(), "-" + totalFee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("days", remainDays);
    out.put("bindFee", bindFee);
    out.put("supplementFee", supplementFee);
    out.put("fee", totalFee);
    out.put("msg", "升级绑微成功");
    out.put("data", resp.data());
    return out;
  }

  @Override
  public Map<String, Object> getWxPush(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrder(uid, id, true);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.getWxPush(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("phone", trim(row.get("phone")), "platform", trim(row.get("platform")))
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "获取推送二维码失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> xxyGetSchoolList(Integer uid) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.xxyGetSchoolList(cfg.baseUrl(), cfg.admin(), cfg.token(), Map.of());
    if (!resp.ok()) throw new TaishanBizEx(500, "习讯云学校列表获取失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> xxtGetSchoolList(Integer uid, String filter) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.xxtGetSchoolList(
      cfg.baseUrl(),
      cfg.admin(),
      cfg.token(),
      Map.of("filter", trim(filter))
    );
    if (!resp.ok()) throw new TaishanBizEx(500, "学习通学校搜索失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> hzjGetSchoolList(Integer uid) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.hzjGetSchoolList(cfg.baseUrl(), cfg.admin(), cfg.token(), Map.of());
    if (!resp.ok()) throw new TaishanBizEx(500, "慧职教学校列表获取失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> xxyAddressSearchPoi(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> source = copyMap(payload);
    String text = trim(source.get("text"));
    if (text.isEmpty()) throw new TaishanBizEx(400, "text is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.xxyAddressSearchPoi(cfg.baseUrl(), cfg.admin(), cfg.token(), source);
    if (!resp.ok()) throw new TaishanBizEx(500, "习讯云地址搜索失败: " + resp.msg());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", "ok");
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> syncOrders(Integer uid) {
    requireLogin(uid);
    if (!isAdmin(uid)) throw new TaishanBizEx(403, "权限不足");

    ensureOrderTable();
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = taishanGateway.yunOrder(cfg.baseUrl(), cfg.admin(), cfg.token(), Map.of());
    if (!resp.ok()) throw new TaishanBizEx(500, "同步失败: " + resp.msg());

    List<Map<String, Object>> rows = extractRows(resp.data(), resp.raw());
    int updated = 0;
    int fixed = 0;

    for (Map<String, Object> one : rows) {
      int sid = toInt(one.get("id"), 0);
      String platform = trim(one.get("platform")).toLowerCase(Locale.ROOT);
      String phone = trim(one.get("phone"));
      String password = trim(one.get("password"));
      if (sid <= 0 || platform.isEmpty()) continue;

      String endTime = normalizeEndTimeForStore(one.get("end_time"));
      String wxpush = normalizeWxpushRaw(one.get("wxpush"));
      Integer code = toInt(one.get("code"));

      List<Map<String, Object>> hit = taishanMap.queryForList("SELECT id FROM " + TABLE_ORDER + " WHERE sxdkId=? AND platform=? LIMIT 1", sid, platform);
      if (!hit.isEmpty()) {
        Integer localId = toInt(hit.get(0).get("id"));
        if (localId != null && localId > 0) {
          taishanMap.update("UPDATE " + TABLE_ORDER + " SET code=?,wxpush=?,end_time=?,updateTime=? WHERE id=? LIMIT 1", code == null ? 0 : code, wxpush, endTime, now(), localId);
          updated++;
        }
      }

      if (phone.isEmpty() || password.isEmpty()) continue;
      List<Map<String, Object>> fix = taishanMap.queryForList(
        "SELECT id FROM " + TABLE_ORDER + " WHERE phone=? AND password=? AND platform=? AND (sxdkId=0 OR sxdkId IS NULL) LIMIT 1",
        phone,
        password,
        platform
      );
      if (!fix.isEmpty()) {
        Integer localId = toInt(fix.get(0).get("id"));
        if (localId != null && localId > 0) {
          taishanMap.update("UPDATE " + TABLE_ORDER + " SET sxdkId=?,code=?,wxpush=?,end_time=?,updateTime=? WHERE id=? LIMIT 1", sid, code == null ? 0 : code, wxpush, endTime, now(), localId);
          fixed++;
        }
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("count", rows.size());
    out.put("updated", updated);
    out.put("fixed", fixed);
    out.put("data", rows);
    out.put("msg", "同步完成");
    return out;
  }
  private UserBalance loadUser(Integer uid) {
    List<Map<String, Object>> rows = taishanMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice FROM " + TABLE_USER + " WHERE uid=? LIMIT 1",
      uid
    );
    if (rows.isEmpty()) throw new TaishanBizEx(404, "user not found");
    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private UserBalance loadUserForUpdate(Integer uid) {
    List<Map<String, Object>> rows = taishanMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice FROM " + TABLE_USER + " WHERE uid=? LIMIT 1 FOR UPDATE",
      uid
    );
    if (rows.isEmpty()) throw new TaishanBizEx(404, "user not found");
    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private UpstreamCfg loadUpstreamCfg() {
    List<Map<String, Object>> rows = taishanMap.queryForList(
      "SELECT hid,name,url,`user`,`pass`,token,status,money FROM " + TABLE_HUOYUAN
        + " WHERE LOWER(TRIM(IFNULL(pt,'')))='taishan' OR LOWER(TRIM(IFNULL(pt,''))) LIKE '%taishan%'"
        + " ORDER BY CASE WHEN status='0' OR status=0 THEN 0 ELSE 1 END,"
        + " CASE WHEN TRIM(IFNULL(token,''))<>'' THEN 0 ELSE 1 END,"
        + " CASE WHEN TRIM(IFNULL(`user`,''))<>'' THEN 0 ELSE 1 END, hid DESC LIMIT 1"
    );
    if (rows.isEmpty()) throw new TaishanBizEx(500, "缺少 taishan 源配置：请在货源配置新增 pt=taishan 且配置 url/user/token");

    Map<String, Object> row = rows.get(0);
    Integer hid = toInt(row.get("hid"));
    String baseUrl = normalizeBaseUrl(trim(row.get("url")));
    String admin = trim(row.get("user"));
    if (admin.isEmpty()) admin = trim(row.get("pass"));
    String token = trim(row.get("token"));
    String name = trim(row.get("name"));

    if (baseUrl.isEmpty()) throw new TaishanBizEx(500, "taishan 源地址为空，请配置 huoyuan.url");
    if (admin.isEmpty()) throw new TaishanBizEx(500, "taishan 上游账号为空，请配置 huoyuan.user");
    if (token.isEmpty()) throw new TaishanBizEx(500, "taishan token 为空，请配置 huoyuan.token");

    return new UpstreamCfg(hid == null ? 0 : hid, name, baseUrl, admin, token);
  }

  private String normalizeBaseUrl(String rawUrl) {
    String out = trim(rawUrl);
    if (out.isEmpty()) return "";
    if (!out.startsWith("http://") && !out.startsWith("https://")) out = "http://" + out;

    String lower = out.toLowerCase(Locale.ROOT);
    if (lower.endsWith("/copilot")) return out + "/";
    if (lower.contains("/copilot/")) return out.endsWith("/") ? out : out + "/";
    return (out.endsWith("/") ? out : (out + "/")) + "copilot/";
  }

  private Map<String, Object> findOrder(Integer uid, Integer id, boolean allowAdminView) {
    if (id == null || id <= 0) throw new TaishanBizEx(400, "invalid id");
    List<Map<String, Object>> rows;
    if (allowAdminView && isAdmin(uid)) {
      rows = taishanMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? LIMIT 1", id);
    } else {
      rows = taishanMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? AND uid=? LIMIT 1", id, uid);
    }
    if (rows.isEmpty()) throw new TaishanBizEx(404, "order not found");
    return rows.get(0);
  }

  private BigDecimal platformBasePrice(String platform) {
    return CHEAP_PLATFORMS.contains(trim(platform).toLowerCase(Locale.ROOT)) ? new BigDecimal("0.6") : new BigDecimal("10");
  }

  private int resolveBei(String platform, int runType) {
    return "xyb".equals(trim(platform).toLowerCase(Locale.ROOT)) && runType == 3 ? 5 : 1;
  }

  private BigDecimal calcFee(BigDecimal basePrice, BigDecimal addprice, int days, int bei) {
    return basePrice.multiply(addprice).multiply(BigDecimal.valueOf(Math.max(days, 0))).multiply(BigDecimal.valueOf(Math.max(bei, 1))).setScale(2, RoundingMode.HALF_UP);
  }

  private int calcEditChargeDays(LocalDate oldEndDate, String oldCheckWeek, LocalDate newEndDate, String newCheckWeek) {
    LocalDate today = LocalDate.now();
    int oldDays = calcChargeDays(today, oldEndDate, parseCheckWeekSet(oldCheckWeek));
    int newDays = calcChargeDays(today, newEndDate, parseCheckWeekSet(newCheckWeek));
    if (!isEndDateAfterNow(oldEndDate) && isEndDateAfterNow(newEndDate)) return newDays;
    if (!newEndDate.isAfter(oldEndDate) && normalizeCheckWeek(oldCheckWeek, false).equals(normalizeCheckWeek(newCheckWeek, false))) return 0;
    return Math.max(newDays - oldDays, 0);
  }

  private int calcChargeDays(LocalDate nowDate, LocalDate endDate, Set<Integer> checkWeek) {
    if (checkWeek.isEmpty() || endDate.isBefore(nowDate)) return 0;
    int days = 0;
    LocalDate cursor = nowDate;
    while (!cursor.isAfter(endDate)) {
      int dow = switch (cursor.getDayOfWeek()) {
        case MONDAY -> 0;
        case TUESDAY -> 1;
        case WEDNESDAY -> 2;
        case THURSDAY -> 3;
        case FRIDAY -> 4;
        case SATURDAY -> 5;
        case SUNDAY -> 6;
      };
      if (checkWeek.contains(dow)) days++;
      cursor = cursor.plusDays(1);
    }
    return days;
  }

  private String normalizeCheckWeek(Object source, boolean required) {
    List<Integer> list = toIntList(source);
    if (list.isEmpty()) {
      if (required) throw new TaishanBizEx(400, "check_week is required");
      return "";
    }

    boolean allOneToSeven = list.stream().allMatch(i -> i != null && i >= 1 && i <= 7);
    Set<Integer> out = new LinkedHashSet<>();
    for (Integer n : list) {
      if (n == null) continue;
      if (allOneToSeven) out.add(n - 1);
      else if (n >= 0 && n <= 6) out.add(n);
      else if (n == 7) out.add(6);
      else throw new TaishanBizEx(400, "check_week only allow 0..6 or 1..7");
    }
    if (required && out.isEmpty()) throw new TaishanBizEx(400, "check_week is required");
    return out.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
  }

  private Set<Integer> parseCheckWeekSet(Object source) {
    String normalized = normalizeCheckWeek(source, false);
    if (normalized.isEmpty()) return Set.of();
    return Arrays.stream(normalized.split(",")).map(this::toInt).filter(v -> v != null && v >= 0 && v <= 6).collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private int paperFlag(Object source) {
    String text = trim(source).toLowerCase(Locale.ROOT);
    if ("1".equals(text) || "true".equals(text) || "yes".equals(text) || "y".equals(text) || "on".equals(text)) return 1;
    if ("2".equals(text) || "false".equals(text) || "no".equals(text) || "off".equals(text)) return 2;
    Integer num = toInt(source);
    if (num != null && num == 1) return 1;
    if (source instanceof Boolean b) return b ? 1 : 2;
    return 2;
  }

  private int toggleFlag(Object source) {
    String text = trim(source).toLowerCase(Locale.ROOT);
    return ("1".equals(text) || "true".equals(text) || "yes".equals(text) || "y".equals(text) || "on".equals(text)) ? 1 : 2;
  }

  private boolean isEndDateAfterNow(LocalDate endDate) {
    return !endDate.isBefore(LocalDate.now());
  }

  private void logAction(Integer uid, String action, String content, String money) {
    try {
      wangkeLogSvc.wlog(uid, action, content, trim(money).isEmpty() ? "0" : money);
    } catch (Exception ignore) {}
  }

  private void ensureOrderTable() {
    if (!taishanMap.hasTable(TABLE_ORDER)) throw new TaishanBizEx(500, "missing table qingka_wangke_sxdk");
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) throw new TaishanBizEx(401, "Unauthorized");
  }

  private boolean isAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long matched =
        taishanMap.queryForObject(
          """
          SELECT COUNT(*)
          FROM qingka_wangke_user_role ur
          INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
          WHERE ur.uid = ?
            AND r.status = 1
            AND r.enabled = 1
            AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
          """,
          Long.class,
          uid
        );
      return matched != null && matched > 0L;
    } catch (Exception ignore) {
      return false;
    }
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }
  private Map<String, Object> toOrderOut(Map<String, Object> row) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", toInt(row.get("id")));
    out.put("sxdkId", toInt(row.get("sxdkId")));
    out.put("uid", toInt(row.get("uid")));
    out.put("platform", trim(row.get("platform")));
    out.put("phone", trim(row.get("phone")));
    out.put("password", trim(row.get("password")));
    out.put("code", toInt(row.get("code"), 0));
    out.put("name", trim(row.get("name")));
    out.put("address", trim(row.get("address")));
    out.put("up_check_time", trim(row.get("up_check_time")));
    out.put("down_check_time", trim(row.get("down_check_time")));
    out.put("check_week", normalizeCheckWeek(row.get("check_week"), false));
    out.put("checkWeekList", parseCheckWeekSet(row.get("check_week")).stream().toList());
    out.put("end_time", trim(row.get("end_time")));
    out.put("day_paper", paperFlag(row.get("day_paper")));
    out.put("week_paper", paperFlag(row.get("week_paper")));
    out.put("month_paper", paperFlag(row.get("month_paper")));
    out.put("createTime", formatDateTime(row.get("createTime")));
    out.put("updateTime", formatDateTime(row.get("updateTime")));

    String wxpushRaw = trim(row.get("wxpush"));
    Map<String, Object> wxpushObj = parseWxpush(wxpushRaw);
    out.put("wxpush", trim(wxpushObj.get("wxpush")));
    out.put("runType", toInt(wxpushObj.get("runType"), 1));
    out.put("wxpushRaw", wxpushRaw);
    return out;
  }

  private Map<String, Object> buildGatewayPayload(Map<String, Object> source, boolean forEdit) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> {
      if (v instanceof Number || v instanceof Boolean) {
        out.put(k, v);
      } else {
        String t = trim(v);
        if (!t.isEmpty()) out.put(k, t);
      }
    });

    out.put("platform", trim(source.get("platform")).toLowerCase(Locale.ROOT));
    out.put("phone", trim(source.get("phone")));
    out.put("password", trim(source.get("password")));

    if (source.containsKey("check_week")) out.put("check_week", normalizeCheckWeek(source.get("check_week"), !forEdit));
    if (source.containsKey("day_paper")) out.put("day_paper", paperFlag(source.get("day_paper")));
    if (source.containsKey("week_paper")) out.put("week_paper", paperFlag(source.get("week_paper")));
    if (source.containsKey("month_paper")) out.put("month_paper", paperFlag(source.get("month_paper")));
    if (source.containsKey("holiday")) out.put("holiday", toggleFlag(source.get("holiday")));
    if (source.containsKey("randomLocation")) out.put("randomLocation", toggleFlag(source.get("randomLocation")));
    if (source.containsKey("paperNumSetting")) out.put("paperNumSetting", toJsonText(source.get("paperNumSetting")));
    if (source.containsKey("runType")) out.put("runType", toInt(source.get("runType"), 1));
    if (!out.containsKey("up_check_time") && out.containsKey("check_time")) out.put("up_check_time", trim(out.get("check_time")));

    return out;
  }

  private Integer extractOrderId(Map<String, Object> raw, Object data) {
    Integer direct = toInt(raw == null ? null : raw.get("id"));
    if (direct != null && direct > 0) return direct;
    if (raw != null && raw.get("selectOrderById") instanceof Map<?, ?> m) {
      Integer nested = toInt(firstRow(castMap(m)).get("id"));
      if (nested != null && nested > 0) return nested;
    }
    Integer fromData = toInt(firstRow(data).get("id"));
    return (fromData != null && fromData > 0) ? fromData : null;
  }

  private Map<String, Object> firstRow(Object source) {
    if (source instanceof Map<?, ?> m) {
      Map<String, Object> casted = castMap(m);
      Object nested = casted.get("data");
      if (nested instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> n) return castMap(n);
      return casted;
    }
    if (source instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> m) return castMap(m);
    return new LinkedHashMap<>();
  }

  private List<Map<String, Object>> extractRows(Object data, Map<String, Object> raw) {
    if (data instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) {
        if (item instanceof Map<?, ?> m) out.add(castMap(m));
      }
      return out;
    }
    if (data instanceof Map<?, ?> mapData) {
      Map<String, Object> m = castMap(mapData);
      if (m.get("rows") instanceof List<?> rows) return extractRows(rows, raw);
      if (m.get("data") instanceof List<?> rows) return extractRows(rows, raw);
    }
    Object rowsRaw = raw == null ? null : raw.get("rows");
    if (rowsRaw instanceof List<?>) return extractRows(rowsRaw, raw);
    return new ArrayList<>();
  }

  private String buildWxpushJson(String showDocUrl, int runType, String oldWxpush) {
    Map<String, Object> out = parseWxpush(oldWxpush);
    out.put("runType", runType <= 0 ? 1 : runType);
    String safeUrl = trim(showDocUrl);
    if (!safeUrl.isEmpty()) out.put("wxpush", safeUrl);
    else if (!out.containsKey("wxpush")) out.put("wxpush", "");
    return toJsonText(out);
  }

  private int extractRunType(Map<String, Object> row) {
    return toInt(parseWxpush(trim(row.get("wxpush"))).get("runType"), 1);
  }

  private Map<String, Object> parseWxpush(String wxpushRaw) {
    String source = trim(wxpushRaw);
    if (source.isEmpty()) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("wxpush", "");
      return out;
    }
    try {
      Map<String, Object> decoded = objectMapper.readValue(source, MAP_TYPE);
      if (decoded != null) return decoded;
    } catch (Exception ignore) {}

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("wxpush", source);
    return out;
  }

  private String normalizeWxpushRaw(Object source) {
    if (source == null) return "";
    if (source instanceof Map<?, ?> m) return toJsonText(castMap(m));
    if (source instanceof List<?>) return toJsonText(source);
    return trim(source);
  }

  private String normalizeEndTimeForStore(Object source) {
    String text = trim(source);
    if (text.isEmpty()) return "";
    try {
      return parseDate(text, "end_time").toString();
    } catch (Exception ignore) {
      return text.length() >= 10 ? text.substring(0, 10) : text;
    }
  }

  private List<Integer> toIntList(Object source) {
    if (source == null) return List.of();
    if (source instanceof List<?> list) {
      List<Integer> out = new ArrayList<>();
      for (Object item : list) {
        Integer n = toInt(item);
        if (n != null) out.add(n);
      }
      return out;
    }

    String text = trim(source);
    if (text.isEmpty()) return List.of();
    return Arrays.stream(text.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(this::toInt).filter(v -> v != null).collect(Collectors.toList());
  }

  private Map<String, Object> copyMap(Map<String, Object> source) {
    return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
  }

  private Object notNull(Object current, Object fallback) {
    if (current == null) return fallback;
    return trim(current).isEmpty() ? fallback : current;
  }

  private Integer toInt(Object source) {
    if (source == null) return null;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private int toInt(Object source, int dft) {
    Integer n = toInt(source);
    return n == null ? dft : n;
  }

  private BigDecimal decimal(Object source) {
    if (source == null) return BigDecimal.ZERO;
    try {
      return new BigDecimal(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return BigDecimal.ZERO;
    }
  }

  private String trim(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private LocalDate parseDate(Object source, String field) {
    if (source instanceof LocalDate ld) return ld;
    if (source instanceof LocalDateTime ldt) return ldt.toLocalDate();
    if (source instanceof Timestamp ts) return ts.toLocalDateTime().toLocalDate();

    String text = trim(source);
    if (text.isEmpty()) throw new TaishanBizEx(400, field + " is required");

    if (text.length() >= 19) {
      text = text.substring(0, 19).replace('T', ' ');
      try {
        return LocalDateTime.parse(text, DT_FMT).toLocalDate();
      } catch (DateTimeParseException ignore) {}
    }

    if (text.length() > 10) text = text.substring(0, 10);
    try {
      return LocalDate.parse(text);
    } catch (DateTimeParseException ex) {
      throw new TaishanBizEx(400, field + " format invalid, expected yyyy-MM-dd");
    }
  }

  private String formatDateTime(Object source) {
    if (source == null) return "";
    if (source instanceof LocalDateTime ldt) return ldt.format(DT_FMT);
    if (source instanceof Timestamp ts) return ts.toLocalDateTime().format(DT_FMT);
    if (source instanceof LocalDate ld) return ld.atTime(LocalTime.MAX.withNano(0)).format(DT_FMT);
    String text = trim(source);
    if (text.isEmpty()) return "";
    try {
      if (text.length() == 10) return LocalDate.parse(text).atTime(LocalTime.MAX.withNano(0)).format(DT_FMT);
      if (text.length() >= 19) return LocalDateTime.parse(text.substring(0, 19).replace('T', ' '), DT_FMT).format(DT_FMT);
      return text;
    } catch (Exception ignore) {
      return text;
    }
  }

  private String now() {
    return LocalDateTime.now().format(DT_FMT);
  }

  private String toJsonText(Object source) {
    try {
      return objectMapper.writeValueAsString(source == null ? Map.of() : source);
    } catch (Exception ex) {
      return "{}";
    }
  }

  private record UserBalance(BigDecimal money, BigDecimal addprice) {}

  private record UpstreamCfg(Integer hid, String name, String baseUrl, String admin, String token) {}
}
