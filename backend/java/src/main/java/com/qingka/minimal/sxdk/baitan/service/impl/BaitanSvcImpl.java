package com.qingka.minimal.sxdk.baitan.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.sxdk.baitan.exception.BaitanBizEx;
import com.qingka.minimal.sxdk.baitan.mapper.BaitanMap;
import com.qingka.minimal.sxdk.baitan.service.BaitanSvc;
import com.qingka.minimal.sxdk.baitan.support.BaitanGateway;
import com.qingka.minimal.sxdk.baitan.support.BaitanGateway.GatewayResp;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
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

@Service("sxdkBaitanSvc")
public class BaitanSvcImpl implements BaitanSvc {
  private static final String TABLE_ORDER = "qingka_baitan";
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";

  private static final Set<String> SEARCH_FIELDS = Set.of("userName", "nikeName", "type", "sid");
  private static final Pattern HH_MM = Pattern.compile("^([01]\\d|2[0-3]):([0-5]\\d)$");
  private static final Pattern LON_LAT = Pattern.compile("^-?\\d+(\\.\\d{1,8})?$");
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private static final Map<String, BigDecimal> PLATFORM_PRICE = buildPlatformPrice();

  private final BaitanMap baitanMap;
  private final BaitanGateway baitanGateway;
  private final WangkeLogSvc wangkeLogSvc;

  public BaitanSvcImpl(BaitanMap baitanMap, BaitanGateway baitanGateway, WangkeLogSvc wangkeLogSvc) {
    this.baitanMap = baitanMap;
    this.baitanGateway = baitanGateway;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  @Override
  public PageData<Map<String, Object>> list(Integer uid, int page, int size, String keyword, String searchField) {
    requireLogin(uid);
    ensureOrderTable();

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    String safeField = trim(searchField);
    if (!SEARCH_FIELDS.contains(safeField)) {
      safeField = "userName";
    }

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

    long total = baitanMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + where, args.toArray());

    List<Object> pageArgs = new ArrayList<>(args);
    pageArgs.add(offset);
    pageArgs.add(safeSize);

    List<Map<String, Object>> rows = baitanMap.queryForList(
      "SELECT id,type,userName,nikeName,sid,endDate,status,uid,passWord,createTime,week,report "
        + "FROM "
        + TABLE_ORDER
        + where
        + " ORDER BY id DESC LIMIT ?,?",
      pageArgs.toArray()
    );

    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      out.add(toOrderOut(row, false));
    }

    return PageData.of(out, total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> detail(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> row = findOrderForUser(uid, id);
    return toOrderOut(row, true);
  }

  @Override
  public Map<String, Object> balance(Integer uid) {
    requireLogin(uid);

    List<Map<String, Object>> rows = baitanMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1",
      uid
    );

    if (rows.isEmpty()) {
      throw new BaitanBizEx(404, "user not found");
    }

    Map<String, Object> row = rows.get(0);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("uid", toInt(row.get("uid")));
    out.put("money", decimal(row.get("money")));
    out.put("addprice", decimal(row.get("addprice")));

    UpstreamCfg cfg = loadUpstreamCfg();
    out.put("upstreamHid", cfg.hid());
    out.put("upstreamName", cfg.name());
    out.put("upstreamUrl", cfg.baseUrl());

    GatewayResp upstream = baitanGateway.getBalance(cfg.baseUrl(), cfg.token(), Map.of());
    if (upstream.ok()) {
      String moneyText = extractMoneyText(upstream.raw(), upstream.data());
      if (!moneyText.isEmpty()) {
        String now = LocalDateTime.now().format(DT_FMT);
        baitanMap.update("UPDATE " + TABLE_HUOYUAN + " SET money=?, endtime=? WHERE hid=? LIMIT 1", moneyText, now, cfg.hid());
      }
      out.put("upstreamOk", true);
      out.put("upstreamMoney", moneyText);
      out.put("upstreamMsg", upstream.msg());
    } else {
      out.put("upstreamOk", false);
      out.put("upstreamMoney", "");
      out.put("upstreamMsg", upstream.msg());
    }

    return out;
  }

  @Override
  public Map<String, Object> price(Integer uid, String type, Integer days) {
    requireLogin(uid);

    String safeType = trim(type);
    if (safeType.isEmpty()) {
      throw new BaitanBizEx(400, "type is required");
    }

    int safeDays = days == null || days <= 0 ? 1 : days;
    UserBalance user = loadUser(uid);

    BigDecimal platformPrice = resolvePlatformPrice(safeType);
    BigDecimal unitPrice = platformPrice.multiply(user.addprice()).setScale(2, RoundingMode.HALF_UP);
    BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(safeDays)).setScale(2, RoundingMode.HALF_UP);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("type", safeType);
    out.put("days", safeDays);
    out.put("platformPrice", platformPrice);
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
    validateForAddOrEdit(source, true);

    String type = trim(source.get("type"));
    String userName = trim(source.get("userName"));
    String passWord = trim(source.get("passWord"));
    String nikeName = trim(source.get("nikeName"));
    String sid = trim(source.get("sid"));

    LocalDateTime endDate = parseDateTime(source.get("endDate"), "endDate");
    int days = resolveDaysForAdd(source, endDate);

    int duplicate = baitanMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + " WHERE uid=? AND userName=? LIMIT 1", uid, userName);
    if (duplicate > 0) {
      throw new BaitanBizEx(400, "duplicate order for uid+userName");
    }

    UserBalance user = loadUserForUpdate(uid);
    BigDecimal fee = calcFee(days, resolvePlatformPrice(type), user.addprice());
    if (user.money().compareTo(fee) < 0) {
      throw new BaitanBizEx(400, "insufficient balance");
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp upstream = baitanGateway.add(cfg.baseUrl(), cfg.token(), source);
    if (!upstream.ok()) {
      logAction(uid, "baitan-add-fail", type + " " + userName + " " + upstream.msg(), "0");
      throw new BaitanBizEx(500, "upstream add failed: " + upstream.msg());
    }

    Number newId = baitanMap.insertAndReturnKey(
      "INSERT INTO "
        + TABLE_ORDER
        + "(uid,type,userName,nikeName,sid,endDate,status,passWord,createTime,week,report) "
        + "VALUES(?,?,?,?,?,?,?, ?,NOW(),?,?)",
      uid,
      type,
      userName,
      nikeName,
      sid,
      endDate.format(DT_FMT),
      "0",
      passWord,
      normalizeCsvField(source.get("weeks"), "weeks"),
      normalizeCsvField(source.get("report"), "report")
    );

    int deduct = baitanMap.update(
      "UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1",
      fee,
      uid
    );
    if (deduct != 1) {
      throw new BaitanBizEx(500, "deduct balance failed");
    }

    String feeText = fee.stripTrailingZeros().toPlainString();
    logAction(uid, "baitan-add-ok", type + " " + userName + " fee=" + feeText, "-" + feeText);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", newId == null ? null : newId.intValue());
    out.put("days", days);
    out.put("fee", fee);
    out.put("msg", "order added, fee " + feeText);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrderForUser(uid, id);
    Map<String, Object> source = copyMap(payload);

    source.put("type", trim(row.get("type")));
    source.put("userName", trim(row.get("userName")));
    source.putIfAbsent("passWord", trim(row.get("passWord")));
    source.putIfAbsent("weeks", splitCsvToIntList(row.get("week")));
    source.putIfAbsent("report", splitCsvToIntList(row.get("report")));

    validateForAddOrEdit(source, false);

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp upstream = baitanGateway.edit(cfg.baseUrl(), cfg.token(), source);
    if (!upstream.ok()) {
      logAction(uid, "baitan-edit-fail", trim(row.get("userName")) + " " + upstream.msg(), "0");
      throw new BaitanBizEx(500, "upstream edit failed: " + upstream.msg());
    }

    String passWord = trim(notNull(source.get("passWord"), row.get("passWord")));
    String nikeName = trim(notNull(source.get("nikeName"), row.get("nikeName")));
    String sid = trim(notNull(source.get("sid"), row.get("sid")));

    Object weekSource = notNull(source.get("weeks"), notNull(source.get("week"), row.get("week")));
    Object reportSource = notNull(source.get("report"), row.get("report"));

    String week = normalizeCsvField(weekSource, "weeks");
    String report = normalizeCsvField(reportSource, "report");

    LocalDateTime endDate = parseDateTime(notNull(source.get("endDate"), row.get("endDate")), "endDate");

    baitanMap.update(
      "UPDATE " + TABLE_ORDER + " SET passWord=?,nikeName=?,sid=?,endDate=?,week=?,report=? WHERE id=? LIMIT 1",
      passWord,
      nikeName,
      sid,
      endDate.format(DT_FMT),
      week,
      report,
      id
    );

    logAction(uid, "baitan-edit-ok", trim(row.get("type")) + " " + trim(row.get("userName")), "0");

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "order updated");
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> del(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrderForUser(uid, id);
    String userName = trim(row.get("userName"));
    String type = trim(row.get("type"));

    LocalDateTime endDate = parseDateTime(row.get("endDate"), "endDate");
    int refundDays = calcRefundDays(endDate);

    UserBalance user = loadUserForUpdate(uid);
    BigDecimal refund = calcFee(refundDays, resolvePlatformPrice(type), user.addprice());

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> upstreamPayload = new LinkedHashMap<>();
    upstreamPayload.put("userName", userName);
    upstreamPayload.put("type", type);

    GatewayResp upstream = baitanGateway.del(cfg.baseUrl(), cfg.token(), upstreamPayload);
    if (!upstream.ok()) {
      logAction(uid, "baitan-del-fail", type + " " + userName + " " + upstream.msg(), "0");
      throw new BaitanBizEx(500, "upstream delete failed: " + upstream.msg());
    }

    baitanMap.update("DELETE FROM " + TABLE_ORDER + " WHERE id=? LIMIT 1", id);

    if (refund.compareTo(BigDecimal.ZERO) > 0) {
      baitanMap.update(
        "UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) + ? WHERE uid=? LIMIT 1",
        refund,
        uid
      );
    }

    String refundText = refund.stripTrailingZeros().toPlainString();
    logAction(uid, "baitan-del-ok", type + " " + userName + " refund=" + refundText, refundText);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("refundDays", refundDays);
    out.put("refund", refund);
    out.put("msg", "order deleted, refund " + refundText);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> sendAddDay(Integer uid, Integer id, Integer days) {
    requireLogin(uid);
    ensureOrderTable();

    if (days == null || days <= 0) {
      throw new BaitanBizEx(400, "days must be positive");
    }

    Map<String, Object> row = findOrderForUser(uid, id);
    String userName = trim(row.get("userName"));
    String type = trim(row.get("type"));

    UserBalance user = loadUserForUpdate(uid);
    BigDecimal fee = calcFee(days, resolvePlatformPrice(type), user.addprice());
    if (user.money().compareTo(fee) < 0) {
      throw new BaitanBizEx(400, "insufficient balance");
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> upstreamPayload = new LinkedHashMap<>();
    upstreamPayload.put("userName", userName);
    upstreamPayload.put("remark", days);
    upstreamPayload.put("type", type);

    GatewayResp upstream = baitanGateway.sendAddDay(cfg.baseUrl(), cfg.token(), upstreamPayload);
    if (!upstream.ok()) {
      logAction(uid, "baitan-add-day-fail", type + " " + userName + " " + upstream.msg(), "0");
      throw new BaitanBizEx(500, "upstream add days failed: " + upstream.msg());
    }

    baitanMap.update("UPDATE " + TABLE_ORDER + " SET endDate = DATE_ADD(endDate, INTERVAL ? DAY) WHERE id=? LIMIT 1", days, id);
    baitanMap.update(
      "UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1",
      fee,
      uid
    );

    String feeText = fee.stripTrailingZeros().toPlainString();
    logAction(uid, "baitan-add-day-ok", type + " " + userName + " days=" + days, "-" + feeText);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("days", days);
    out.put("fee", fee);
    out.put("msg", "days added, fee " + feeText);
    return out;
  }

  @Override
  public Map<String, Object> getLog(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrderForUser(uid, id);
    String userName = trim(row.get("userName"));

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("userName", userName);

    GatewayResp upstream = baitanGateway.getLog(cfg.baseUrl(), cfg.token(), payload);
    if (!upstream.ok()) {
      throw new BaitanBizEx(500, "query log failed: " + upstream.msg());
    }

    List<Map<String, Object>> rows = extractRows(upstream.raw(), upstream.data());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("rows", rows);
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> getNotice(Integer uid) {
    requireLogin(uid);

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("type", "4");

    GatewayResp upstream = baitanGateway.getNotice(cfg.baseUrl(), cfg.token(), payload);
    if (!upstream.ok()) {
      throw new BaitanBizEx(500, "query notice failed: " + upstream.msg());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("notice", upstream.data());
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> querySourceOrder(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrderForUser(uid, id);
    UpstreamCfg cfg = loadUpstreamCfg();

    Map<String, Object> payload = toOrderOut(row, true);
    GatewayResp upstream = baitanGateway.querySourceOrder(cfg.baseUrl(), cfg.token(), payload);
    if (!upstream.ok()) {
      throw new BaitanBizEx(500, "query source order failed: " + upstream.msg());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", upstream.data());
    out.put("raw", upstream.raw());
    return out;
  }

  @Override
  public Map<String, Object> searchPhoneInfo(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);

    Map<String, Object> source = copyMap(payload);
    String type = trim(source.get("type"));
    String userName = trim(source.get("userName"));
    String passWord = trim(source.get("passWord"));

    if (type.isEmpty()) throw new BaitanBizEx(400, "type is required");
    if (userName.isEmpty()) throw new BaitanBizEx(400, "userName is required");
    if (passWord.isEmpty()) throw new BaitanBizEx(400, "passWord is required");

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp upstream = baitanGateway.searchPhoneInfo(cfg.baseUrl(), cfg.token(), source);
    if (!upstream.ok()) {
      throw new BaitanBizEx(500, "search phone info failed: " + upstream.msg());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", upstream.data());
    out.put("raw", upstream.raw());
    return out;
  }

  private void validateForAddOrEdit(Map<String, Object> payload, boolean forCreate) {
    String type = trim(payload.get("type"));
    String userName = trim(payload.get("userName"));
    String passWord = trim(payload.get("passWord"));

    if (type.isEmpty()) throw new BaitanBizEx(400, "type is required");
    if (userName.isEmpty()) throw new BaitanBizEx(400, "userName is required");
    if (passWord.isEmpty()) throw new BaitanBizEx(400, "passWord is required");

    if (forCreate && trim(payload.get("endDate")).isEmpty()) {
      throw new BaitanBizEx(400, "endDate is required");
    }

    Object weeksObj = notNull(payload.get("weeks"), payload.get("week"));
    Object reportObj = notNull(payload.get("report"), payload.get("reportValues"));
    validateWeekAndReport(weeksObj, reportObj, payload.get("weekNum"), payload.get("monthNum"), forCreate);

    validateLonLat(payload.get("lon"), payload.get("lat"), forCreate);
    validateTimeWindow(payload.get("startTime"), payload.get("endTime"), forCreate);
  }

  private void validateLonLat(Object lonObj, Object latObj, boolean required) {
    String lon = trim(lonObj);
    String lat = trim(latObj);

    if (required && (lon.isEmpty() || lat.isEmpty())) {
      throw new BaitanBizEx(400, "lon/lat is required");
    }

    if (!required && lon.isEmpty() && lat.isEmpty()) {
      return;
    }

    if (lon.isEmpty() || lat.isEmpty()) {
      throw new BaitanBizEx(400, "lon/lat must both be provided");
    }

    if (!LON_LAT.matcher(lon).matches() || !LON_LAT.matcher(lat).matches()) {
      throw new BaitanBizEx(400, "invalid lon/lat format, example: lon=108.01111 lat=34.01111");
    }

    BigDecimal lonNum = decimal(lon);
    BigDecimal latNum = decimal(lat);
    if (lonNum.compareTo(new BigDecimal("-180")) < 0 || lonNum.compareTo(new BigDecimal("180")) > 0) {
      throw new BaitanBizEx(400, "lon out of range [-180,180]");
    }
    if (latNum.compareTo(new BigDecimal("-90")) < 0 || latNum.compareTo(new BigDecimal("90")) > 0) {
      throw new BaitanBizEx(400, "lat out of range [-90,90]");
    }
  }

  private void validateTimeWindow(Object startObj, Object endObj, boolean required) {
    String start = trim(startObj);
    String end = trim(endObj);

    if (required && (start.isEmpty() || end.isEmpty())) {
      throw new BaitanBizEx(400, "startTime/endTime is required");
    }

    if (!required && start.isEmpty() && end.isEmpty()) {
      return;
    }

    if (start.isEmpty() || end.isEmpty()) {
      throw new BaitanBizEx(400, "startTime/endTime must both be provided");
    }

    if (!HH_MM.matcher(start).matches()) {
      throw new BaitanBizEx(400, "startTime format must be HH:mm");
    }
    if (!HH_MM.matcher(end).matches()) {
      throw new BaitanBizEx(400, "endTime format must be HH:mm");
    }

    LocalTime startTime = LocalTime.parse(start);
    LocalTime endTime = LocalTime.parse(end);
    if (!startTime.isBefore(endTime)) {
      throw new BaitanBizEx(400, "startTime must be earlier than endTime");
    }
  }

  private void validateWeekAndReport(Object weeks, Object report, Object weekNum, Object monthNum, boolean required) {
    List<Integer> weekList = toIntList(weeks);
    if (required && weekList.isEmpty()) {
      throw new BaitanBizEx(400, "weeks is required");
    }
    for (Integer day : weekList) {
      if (day == null || day < 1 || day > 7) {
        throw new BaitanBizEx(400, "weeks only allow 1..7");
      }
    }

    List<Integer> reportList = toIntList(report);
    if (required && reportList.isEmpty()) {
      throw new BaitanBizEx(400, "report is required");
    }
    for (Integer item : reportList) {
      if (item == null || item < 3 || item > 5) {
        throw new BaitanBizEx(400, "report only allow 3(daily),4(weekly),5(monthly)");
      }
    }

    Integer safeWeekNum = toInt(weekNum);
    if (safeWeekNum != null && (safeWeekNum < 1 || safeWeekNum > 7)) {
      throw new BaitanBizEx(400, "weekNum out of range 1..7");
    }

    Integer safeMonthNum = toInt(monthNum);
    if (safeMonthNum != null && (safeMonthNum < 1 || safeMonthNum > 28)) {
      throw new BaitanBizEx(400, "monthNum out of range 1..28");
    }
  }

  private int resolveDaysForAdd(Map<String, Object> payload, LocalDateTime endDate) {
    Integer sourceDays = toInt(payload.get("days"));
    if (sourceDays != null && sourceDays > 0) {
      return sourceDays;
    }

    long now = System.currentTimeMillis();
    long end = endDate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    int days = (int) Math.ceil((end - now) / 86400000D);
    if (days <= 0) {
      throw new BaitanBizEx(400, "endDate must be in the future");
    }
    return days;
  }

  private int calcRefundDays(LocalDateTime endDate) {
    long now = System.currentTimeMillis();
    long end = endDate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    int days = (int) Math.ceil((end - now) / 86400000D) - 1;
    return Math.max(days, 0);
  }

  private BigDecimal calcFee(int days, BigDecimal platformPrice, BigDecimal addprice) {
    return platformPrice.multiply(addprice).multiply(BigDecimal.valueOf(days)).setScale(2, RoundingMode.HALF_UP);
  }

  private UserBalance loadUser(Integer uid) {
    List<Map<String, Object>> rows = baitanMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1",
      uid
    );

    if (rows.isEmpty()) {
      throw new BaitanBizEx(404, "user not found");
    }

    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private UserBalance loadUserForUpdate(Integer uid) {
    List<Map<String, Object>> rows = baitanMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1 FOR UPDATE",
      uid
    );

    if (rows.isEmpty()) {
      throw new BaitanBizEx(404, "user not found");
    }

    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private BigDecimal resolvePlatformPrice(String platformType) {
    String key = trim(platformType);
    if (key.isEmpty()) {
      return BigDecimal.ONE;
    }
    return PLATFORM_PRICE.getOrDefault(key, PLATFORM_PRICE.getOrDefault("default", BigDecimal.ONE));
  }

  private UpstreamCfg loadUpstreamCfg() {
    List<Map<String, Object>> rows = baitanMap.queryForList(
      "SELECT hid,name,url,token,status,money FROM "
        + TABLE_HUOYUAN
        + " WHERE LOWER(TRIM(IFNULL(pt,'')))='baitan' "
        + " ORDER BY "
        + "CASE WHEN status='0' OR status=0 THEN 0 ELSE 1 END, "
        + "CASE WHEN TRIM(IFNULL(token,''))<>'' THEN 0 ELSE 1 END, "
        + "hid DESC LIMIT 1"
    );
    if (rows.isEmpty()) {
      throw new BaitanBizEx(500, "missing baitan upstream config: add pt=baitan with url/token in huoyuan");
    }

    Map<String, Object> row = rows.get(0);
    Integer hid = toInt(row.get("hid"));
    String baseUrl = normalizeBaseUrl(trim(row.get("url")));
    String token = trim(row.get("token"));
    String name = trim(row.get("name"));

    if (baseUrl.isEmpty()) {
      throw new BaitanBizEx(500, "baitan upstream url is empty, please configure huoyuan.url");
    }
    if (token.isEmpty()) {
      throw new BaitanBizEx(500, "baitan upstream token is empty, please configure huoyuan.token");
    }
    return new UpstreamCfg(hid == null ? 0 : hid, name, baseUrl, token);
  }

  private String normalizeBaseUrl(String baseUrl) {
    String out = trim(baseUrl);
    if (out.isEmpty()) {
      return "";
    }
    if (!out.startsWith("http://") && !out.startsWith("https://")) {
      out = "http://" + out;
    }

    String lower = out.toLowerCase(Locale.ROOT);
    if (!lower.contains("/api/v2")) {
      if (!out.endsWith("/")) {
        out = out + "/";
      }
      out = out + "prod-api/api/v2/";
      return out;
    }

    if (!out.endsWith("/")) {
      out = out + "/";
    }
    return out;
  }

  private Map<String, Object> findOrderForUser(Integer uid, Integer id) {
    if (id == null || id <= 0) {
      throw new BaitanBizEx(400, "invalid id");
    }

    List<Map<String, Object>> rows;
    if (isAdmin(uid)) {
      rows = baitanMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? LIMIT 1", id);
    } else {
      rows = baitanMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? AND uid=? LIMIT 1", id, uid);
    }

    if (rows.isEmpty()) {
      throw new BaitanBizEx(404, "order not found");
    }

    return rows.get(0);
  }

  private Map<String, Object> toOrderOut(Map<String, Object> row, boolean includeArrays) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", toInt(row.get("id")));
    out.put("type", trim(row.get("type")));
    out.put("userName", trim(row.get("userName")));
    out.put("nikeName", trim(row.get("nikeName")));
    out.put("sid", trim(row.get("sid")));
    out.put("endDate", formatDateTime(row.get("endDate")));
    out.put("status", trim(row.get("status")));
    out.put("uid", toInt(row.get("uid")));
    out.put("passWord", trim(row.get("passWord")));
    out.put("createTime", formatDateTime(row.get("createTime")));
    out.put("week", trim(row.get("week")));
    out.put("report", trim(row.get("report")));

    if (includeArrays) {
      out.put("weeks", splitCsvToIntList(out.get("week")));
      out.put("reportValues", splitCsvToIntList(out.get("report")));
    }

    return out;
  }

  private void logAction(Integer uid, String action, String content, String money) {
    try {
      wangkeLogSvc.wlog(uid, action, content, trim(money).isEmpty() ? "0" : money);
    } catch (Exception ignore) {
      // ignore logging failures
    }
  }

  private List<Map<String, Object>> extractRows(Map<String, Object> raw, Object data) {
    if (data instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) {
        if (item instanceof Map<?, ?> map) {
          out.add(castMap(map));
        }
      }
      return out;
    }

    if (data instanceof Map<?, ?> mapData) {
      Object rows = mapData.get("rows");
      if (rows instanceof List<?>) {
        return extractRows(raw, rows);
      }
    }

    Object rowsRaw = raw == null ? null : raw.get("rows");
    if (rowsRaw instanceof List<?>) {
      return extractRows(raw, rowsRaw);
    }

    return new ArrayList<>();
  }

  private String extractMoneyText(Map<String, Object> raw, Object data) {
    String money = trim(raw == null ? null : raw.get("money"));
    if (!money.isEmpty()) {
      return money;
    }

    if (data instanceof Number || data instanceof String) {
      String text = trim(data);
      if (!text.isEmpty()) {
        return text;
      }
    }

    if (data instanceof Map<?, ?> map) {
      String direct = trim(map.get("money"));
      if (!direct.isEmpty()) {
        return direct;
      }
      Object nested = map.get("data");
      if (nested instanceof Map<?, ?> nestedMap) {
        String nestedMoney = trim(nestedMap.get("money"));
        if (!nestedMoney.isEmpty()) {
          return nestedMoney;
        }
      }
    }
    return "";
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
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

    return Arrays.stream(text.split(",")).map(this::toInt).filter(v -> v != null).collect(Collectors.toList());
  }

  private List<Integer> splitCsvToIntList(Object source) {
    String text = trim(source);
    if (text.isEmpty()) return List.of();
    return Arrays.stream(text.split(",")).map(this::toInt).filter(v -> v != null).collect(Collectors.toList());
  }

  private String normalizeCsvField(Object source, String fieldName) {
    List<Integer> list = toIntList(source);
    if (list.isEmpty()) {
      return "";
    }

    Set<Integer> unique = new LinkedHashSet<>(list);

    if ("weeks".equals(fieldName)) {
      for (Integer n : unique) {
        if (n == null || n < 1 || n > 7) {
          throw new BaitanBizEx(400, "weeks only allow 1..7");
        }
      }
    }

    if ("report".equals(fieldName)) {
      for (Integer n : unique) {
        if (n == null || n < 3 || n > 5) {
          throw new BaitanBizEx(400, "report only allow 3,4,5");
        }
      }
    }

    return unique.stream().map(String::valueOf).collect(Collectors.joining(","));
  }

  private LocalDateTime parseDateTime(Object source, String field) {
    if (source instanceof LocalDateTime ldt) {
      return ldt;
    }
    if (source instanceof LocalDate ld) {
      return ld.atStartOfDay();
    }
    if (source instanceof java.sql.Timestamp ts) {
      return ts.toLocalDateTime();
    }

    String text = trim(source);
    if (text.isEmpty()) {
      throw new BaitanBizEx(400, field + " is required");
    }

    if (text.length() >= 19) {
      text = text.substring(0, 19).replace('T', ' ');
    }

    try {
      if (text.length() == 10) {
        return LocalDate.parse(text).atStartOfDay();
      }
      return LocalDateTime.parse(text, DT_FMT);
    } catch (DateTimeParseException ignore) {
      try {
        return LocalDate.parse(text).atTime(LocalTime.MAX.truncatedTo(ChronoUnit.SECONDS));
      } catch (Exception ex) {
        throw new BaitanBizEx(400, field + " format invalid, expected yyyy-MM-dd or yyyy-MM-dd HH:mm:ss");
      }
    }
  }

  private String formatDateTime(Object source) {
    String text = trim(source);
    if (text.isEmpty()) return "";
    try {
      return parseDateTime(text, "datetime").format(DT_FMT);
    } catch (Exception ignore) {
      return text;
    }
  }

  private Map<String, Object> copyMap(Map<String, Object> source) {
    return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
  }

  private Object notNull(Object current, Object fallback) {
    if (current == null) return fallback;
    String text = trim(current);
    return text.isEmpty() ? fallback : current;
  }

  private Integer toInt(Object source) {
    if (source == null) return null;
    try {
      return Integer.parseInt(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private BigDecimal decimal(Object source) {
    if (source == null) return BigDecimal.ZERO;
    try {
      return new BigDecimal(String.valueOf(source).trim());
    } catch (Exception ignore) {
      return BigDecimal.ZERO;
    }
  }

  private boolean isAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long matched =
        baitanMap.queryForObject(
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

  private void ensureOrderTable() {
    if (!baitanMap.hasTable(TABLE_ORDER)) {
      throw new BaitanBizEx(500, "missing table qingka_baitan");
    }
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BaitanBizEx(401, "Unauthorized");
    }
  }

  private String trim(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private static Map<String, BigDecimal> buildPlatformPrice() {
    Map<String, BigDecimal> out = new LinkedHashMap<>();
    out.put("default", BigDecimal.ONE);

    String[] keys = {
      "1",
      "2",
      "3",
      "4",
      "5",
      "6",
      "7",
      "8",
      "9",
      "10",
      "11",
      "12",
      "13",
      "14",
      "15",
      "16",
      "17",
      "20",
      "21",
      "22",
      "23",
      "24",
      "25",
      "26",
      "27",
      "28",
      "29",
      "30"
    };

    for (String key : keys) {
      out.put(key, BigDecimal.ONE);
    }
    return out;
  }

  private record UserBalance(BigDecimal money, BigDecimal addprice) {}

  private record UpstreamCfg(Integer hid, String name, String baseUrl, String token) {}
}
