package com.qingka.minimal.sxdk.appui.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.sxdk.appui.exception.AppuiBizEx;
import com.qingka.minimal.sxdk.appui.mapper.AppuiMap;
import com.qingka.minimal.sxdk.appui.service.AppuiSvc;
import com.qingka.minimal.sxdk.appui.support.AppuiGateway;
import com.qingka.minimal.sxdk.appui.support.AppuiGateway.GatewayResp;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("sxdkAppuiSvc")
public class AppuiSvcImpl implements AppuiSvc {
  private static final String TABLE_ORDER = "qingka_wangke_order";
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final int APPUI_HID = 9000;
  private static final BigDecimal PRICE_MULTIPLIER = new BigDecimal("5");
  private static final String DEFAULT_UPSTREAM_URL = "http://185.254.74.43:4312/";
  private static final String DEFAULT_UPSTREAM_KEY = "2osnNpyT42GR666r";
  private static final Pattern TIME_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");

  private final AppuiMap appuiMap;
  private final AppuiGateway appuiGateway;
  private final WangkeLogSvc wangkeLogSvc;

  public AppuiSvcImpl(AppuiMap appuiMap, AppuiGateway appuiGateway, WangkeLogSvc wangkeLogSvc) {
    this.appuiMap = appuiMap;
    this.appuiGateway = appuiGateway;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  @Override
  public PageData<Map<String, Object>> list(Integer uid, int page, int size, String cid, String user, String address) {
    requireLogin(uid);
    ensureOrderTable();

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    StringBuilder where = new StringBuilder(" WHERE hid=? ");
    List<Object> args = new ArrayList<>();
    args.add(APPUI_HID);

    if (!isAdmin(uid)) {
      where.append(" AND uid=? ");
      args.add(uid);
    }

    String safeCid = trim(cid);
    if (!safeCid.isEmpty() && !String.valueOf(APPUI_HID).equals(safeCid)) {
      where.append(" AND cid=? ");
      args.add(safeCid);
    }

    String safeUser = trim(user);
    if (!safeUser.isEmpty()) {
      where.append(" AND user LIKE ? ");
      args.add("%" + safeUser + "%");
    }

    String safeAddress = trim(address);
    if (!safeAddress.isEmpty()) {
      where.append(" AND kcname LIKE ? ");
      args.add("%" + safeAddress + "%");
    }

    long total = appuiMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + where, args.toArray());

    List<Object> pageArgs = new ArrayList<>(args);
    pageArgs.add(offset);
    pageArgs.add(safeSize);

    List<Map<String, Object>> rows = appuiMap.queryForList(
      "SELECT oid,uid,cid,hid,ptname,school,name,user,pass,kcid,kcname,fees,noun,addtime,dockstatus,status,process,yid "
        + "FROM "
        + TABLE_ORDER
        + where
        + " ORDER BY oid DESC LIMIT ?,?",
      pageArgs.toArray()
    );

    UpstreamCfg cfg = null;
    try {
      cfg = loadUpstreamCfg();
    } catch (Exception ignored) {
      // keep list available even if upstream not configured
    }

    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = toOrderOut(row);
      if (cfg != null) {
        try {
          enrichProgress(item, cfg);
        } catch (Exception ignored) {
          // single row sync failure should not break list
        }
      }
      out.add(item);
    }

    return PageData.of(out, total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> detail(Integer uid, Integer id) {
    requireLogin(uid);
    ensureOrderTable();
    return toOrderOut(findOrder(uid, id));
  }

  @Override
  public Map<String, Object> balance(Integer uid) {
    requireLogin(uid);
    UserBalance user = loadUser(uid);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("uid", uid);
    out.put("money", user.money());
    out.put("addprice", user.addprice());
    out.put("priceMultiplier", PRICE_MULTIPLIER);
    out.put("factor", user.addprice().multiply(PRICE_MULTIPLIER));

    try {
      UpstreamCfg cfg = loadUpstreamCfg();
      out.put("upstreamHid", cfg.hid());
      out.put("upstreamName", cfg.name());
      out.put("upstreamUrl", cfg.baseUrl());
    } catch (Exception ignored) {
      out.put("upstreamHid", null);
      out.put("upstreamName", "");
      out.put("upstreamUrl", "");
    }

    return out;
  }

  @Override
  public Map<String, Object> getClassList(Integer uid) {
    requireLogin(uid);
    UserBalance user = loadUser(uid);
    UpstreamCfg cfg = loadUpstreamCfg();

    GatewayResp resp = appuiGateway.getClassList(cfg.baseUrl());
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "failed to load class list: " + resp.msg());
    }

    List<Map<String, Object>> rows = toMapList(resp.data());
    if (rows.isEmpty() && resp.raw().get("rows") instanceof List<?>) {
      rows = toMapList(resp.raw().get("rows"));
    }

    BigDecimal factor = user.addprice().multiply(PRICE_MULTIPLIER);
    for (Map<String, Object> row : rows) {
      BigDecimal rawPrice = decimal(row.get("price"));
      row.put("price", rawPrice);
      row.put("unitPrice", rawPrice.multiply(factor).setScale(2, RoundingMode.HALF_UP));
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("list", rows);
    out.put("factor", factor);
    out.put("priceMultiplier", PRICE_MULTIPLIER);
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> getSchoolList(Integer uid, String pid) {
    requireLogin(uid);
    String safePid = trim(pid);
    if (safePid.isEmpty()) {
      throw new AppuiBizEx(400, "pid is required");
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = appuiGateway.getSchoolList(cfg.baseUrl(), safePid);

    Map<String, Object> out = new LinkedHashMap<>();
    if (!resp.ok()) {
      out.put("list", List.of());
      out.put("msg", "school list unavailable: " + resp.msg());
      return out;
    }

    List<String> schools = toSchoolList(resp.data());
    if (schools.isEmpty()) {
      schools = toSchoolList(resp.raw().get("rows"));
    }
    if (schools.isEmpty()) {
      schools = toSchoolList(resp.raw().get("data"));
    }

    out.put("list", schools);
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> queryAccount(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> source = copyMap(payload);

    String pid = trim(source.get("pid"));
    String user = trim(source.get("user"));
    String pass = trim(source.get("pass"));

    if (pid.isEmpty()) throw new AppuiBizEx(400, "pid is required");
    if (user.isEmpty()) throw new AppuiBizEx(400, "user is required");
    if (pass.isEmpty()) throw new AppuiBizEx(400, "pass is required");

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("pid", pid);
    req.put("school", trim(source.get("school")));
    req.put("user", user);
    req.put("pass", pass);

    GatewayResp resp = appuiGateway.getAccount(cfg.baseUrl(), cfg.token(), req);
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "failed to query account: " + resp.msg());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("raw", resp.raw());
    out.put("msg", resp.msg());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> add(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensureOrderTable();
    Map<String, Object> source = copyMap(payload);

    String pid = trim(source.get("pid"));
    String user = trim(source.get("user"));
    String pass = trim(source.get("pass"));
    String userName = trim(source.get("userName"));
    String address = trim(source.get("address"));
    String school = trim(source.get("school"));
    int days = toInt(source.get("days1"), 0);

    if (pid.isEmpty()) throw new AppuiBizEx(400, "pid is required");
    if (user.isEmpty()) throw new AppuiBizEx(400, "user is required");
    if (pass.isEmpty()) throw new AppuiBizEx(400, "pass is required");
    if (days <= 0) throw new AppuiBizEx(400, "days1 must be positive integer");

    UpstreamCfg cfg = loadUpstreamCfg();
    UserBalance balance = loadUserForUpdate(uid);

    List<Map<String, Object>> classes = loadClassRows(cfg);
    Map<String, Object> classItem = findClassByPid(classes, pid);
    if (classItem == null) {
      throw new AppuiBizEx(400, "project does not exist");
    }
    if (classRequiresSchool(classItem) && school.isEmpty()) {
      throw new AppuiBizEx(400, "school is required");
    }

    BigDecimal classPrice = decimal(classItem.get("price"));
    BigDecimal fee = classPrice
      .multiply(balance.addprice())
      .multiply(PRICE_MULTIPLIER)
      .multiply(BigDecimal.valueOf(days))
      .setScale(2, RoundingMode.HALF_UP);

    if (balance.money().compareTo(fee) < 0) {
      throw new AppuiBizEx(400, "insufficient balance");
    }

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("pid", pid);
    req.put("school", school);
    req.put("user", user);
    req.put("pass", pass);
    req.put("userName", userName);
    req.put("address", address);
    req.put("days1", days);
    req.put("is_holidays", boolString(source.get("is_holidays")));
    req.put("shangban_time", normalizeTimeOrThrow(source.get("shangban_time"), "shangban_time"));
    req.put("xiaban_time", normalizeTimeOrThrow(source.get("xiaban_time"), "xiaban_time"));
    req.put("week", joinCsvWithDefault(source.get("week"), "1,2,3,4,5,6,7"));
    req.put("report", joinCsvWithDefault(source.get("report"), "1,2,3"));

    GatewayResp resp = appuiGateway.add(cfg.baseUrl(), cfg.token(), req);
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "upstream add failed: " + resp.msg());
    }

    Integer yid = extractYid(resp);
    String ptname = trim(source.get("name"));
    if (ptname.isEmpty()) {
      ptname = trim(classItem.get("name"));
    }

    String cid = String.valueOf(APPUI_HID) + pid;
    Number oid = appuiMap.insertAndReturnKey(
      "INSERT INTO "
        + TABLE_ORDER
        + "(uid,cid,hid,ptname,school,name,user,pass,kcid,kcname,fees,noun,addtime,ip,dockstatus,yid,status,process) "
        + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
      "oid",
      uid,
      cid,
      APPUI_HID,
      ptname,
      school,
      userName,
      user,
      pass,
      days,
      address,
      fee,
      pid,
      now(),
      "0.0.0.0",
      "4",
      yid == null ? "" : String.valueOf(yid),
      "执行中",
      "0"
    );

    appuiMap.update(
      "UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1",
      fee,
      uid
    );

    logAction(uid, "添加任务", "appui打卡 " + ptname + " 账号" + user + " 新增" + days + "天 扣除" + fee, "-" + fee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("oid", oid == null ? null : oid.intValue());
    out.put("fee", fee);
    out.put("msg", "提交成功");
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> edit(Integer uid, Integer id, Map<String, Object> payload) {
    requireLogin(uid);
    ensureOrderTable();

    Map<String, Object> row = findOrder(uid, id);
    String yid = trim(row.get("yid"));
    if (yid.isEmpty()) {
      throw new AppuiBizEx(400, "missing upstream order id");
    }

    Map<String, Object> source = copyMap(payload);
    String pass = trim(notNull(source.get("pass"), row.get("pass")));
    String address = trim(notNull(source.get("kcname"), source.get("address")));
    if (address.isEmpty()) {
      address = trim(row.get("kcname"));
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("oid", yid);
    req.put("pass", pass);
    req.put("address", address);
    req.put("shangban_time", normalizeTimeOrThrow(source.get("shangban_time"), "shangban_time"));
    req.put("xiaban_time", normalizeTimeOrThrow(source.get("xiaban_time"), "xiaban_time"));
    req.put("week", joinCsvWithDefault(source.get("week"), "1,2,3,4,5,6,7"));
    req.put("report", joinCsvWithDefault(source.get("report"), "1,2,3"));
    req.put("is_holidays", boolString(source.get("is_holidays")));

    GatewayResp resp = appuiGateway.edit(cfg.baseUrl(), cfg.token(), req);
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "upstream edit failed: " + resp.msg());
    }

    appuiMap.update(
      "UPDATE " + TABLE_ORDER + " SET pass=?,kcname=? WHERE oid=? LIMIT 1",
      pass,
      address,
      id
    );

    logAction(uid, "打卡编辑", "appui打卡 " + trim(row.get("ptname")) + " 账号" + trim(row.get("user")) + " 修改订单信息", "0");

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "修改成功");
    return out;
  }

  @Override
  public Map<String, Object> getLog(Integer uid, Integer id, String yid) {
    requireLogin(uid);
    String sourceYid = trim(yid);

    if (sourceYid.isEmpty() && id != null && id > 0) {
      Map<String, Object> row = findOrder(uid, id);
      sourceYid = trim(row.get("yid"));
    }
    if (sourceYid.isEmpty()) {
      throw new AppuiBizEx(400, "yid is required");
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = appuiGateway.chaLog(cfg.baseUrl(), cfg.token(), Map.of("oid", sourceYid));
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "failed to load logs: " + resp.msg());
    }

    List<Map<String, Object>> rows = toMapList(resp.data());
    if (rows.isEmpty()) {
      rows = toMapList(resp.raw().get("data"));
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("rows", rows);
    out.put("msg", "ok");
    return out;
  }

  @Override
  public Map<String, Object> resetLog(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> source = copyMap(payload);
    String oid = trim(source.get("oid"));
    if (oid.isEmpty()) {
      oid = trim(source.get("id"));
    }
    if (oid.isEmpty()) {
      throw new AppuiBizEx(400, "oid is required");
    }
    UpstreamCfg cfg = loadUpstreamCfg();
    GatewayResp resp = appuiGateway.resetLog(cfg.baseUrl(), cfg.token(), Map.of("oid", oid));
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "reset failed: " + resp.msg());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", resp.data());
    out.put("msg", resp.msg());
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> addDays(Integer uid, Integer id, Integer days) {
    requireLogin(uid);
    ensureOrderTable();

    int safeDays = days == null ? 0 : days;
    if (safeDays <= 0) {
      throw new AppuiBizEx(400, "days must be positive integer");
    }

    Map<String, Object> row = findOrder(uid, id);
    String yid = trim(row.get("yid"));
    if (yid.isEmpty()) {
      throw new AppuiBizEx(400, "missing upstream order id");
    }

    UpstreamCfg cfg = loadUpstreamCfg();
    UserBalance balance = loadUserForUpdate(uid);

    String pid = trim(row.get("noun"));
    List<Map<String, Object>> classes = loadClassRows(cfg);
    Map<String, Object> classItem = findClassByPid(classes, pid);
    if (classItem == null) {
      throw new AppuiBizEx(400, "project does not exist");
    }

    BigDecimal classPrice = decimal(classItem.get("price"));
    BigDecimal fee = classPrice
      .multiply(balance.addprice())
      .multiply(PRICE_MULTIPLIER)
      .multiply(BigDecimal.valueOf(safeDays))
      .setScale(2, RoundingMode.HALF_UP);

    if (balance.money().compareTo(fee) < 0) {
      throw new AppuiBizEx(400, "insufficient balance");
    }

    GatewayResp resp = appuiGateway.addDays(cfg.baseUrl(), cfg.token(), Map.of("oid", yid, "days1", String.valueOf(safeDays)));
    if (!resp.ok()) {
      throw new AppuiBizEx(500, "upstream add-days failed: " + resp.msg());
    }

    appuiMap.update(
      "UPDATE "
        + TABLE_ORDER
        + " SET kcid = CAST(IFNULL(NULLIF(kcid,''),'0') AS DECIMAL(16,2)) + ?, "
        + "process = CAST(IFNULL(NULLIF(process,''),'0') AS DECIMAL(16,2)) + ? WHERE oid=? LIMIT 1",
      safeDays,
      safeDays,
      id
    );

    appuiMap.update(
      "UPDATE " + TABLE_USER + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? WHERE uid=? LIMIT 1",
      fee,
      uid
    );

    logAction(uid, "增加时长", "appui打卡 账号" + trim(row.get("user")) + " 续费" + safeDays + "天 扣除" + fee, "-" + fee);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("days", safeDays);
    out.put("fee", fee);
    out.put("msg", "加天数成功");
    return out;
  }

  private void enrichProgress(Map<String, Object> row, UpstreamCfg cfg) {
    String user = trim(row.get("user"));
    if (user.isEmpty()) return;

    GatewayResp resp = appuiGateway.chadan(cfg.baseUrl(), cfg.token(), Map.of("user", user));
    if (!resp.ok()) return;

    List<Map<String, Object>> records = toMapList(resp.data());
    if (records.isEmpty()) {
      records = toMapList(resp.raw().get("data"));
    }

    String kcid = trim(row.get("kcid"));
    Map<String, Object> hit = null;
    for (Map<String, Object> item : records) {
      if (!user.equals(trim(item.get("user")))) continue;
      if (!sameNumberText(trim(item.get("days1")), kcid)) continue;
      hit = item;
      break;
    }
    if (hit == null) return;

    String process = trim(hit.get("days2"));
    String status = trim(hit.get("status"));
    String yid = trim(hit.get("oid"));

    if (!process.isEmpty()) row.put("process", process);
    if (!status.isEmpty()) row.put("status", status);
    if (!yid.isEmpty()) row.put("yid", yid);

    List<Integer> weekList = parseIntList(hit.get("week"));
    if (!weekList.isEmpty()) {
      row.put("week", weekList.stream().map(String::valueOf).collect(Collectors.joining(",")));
      row.put("weekList", weekList);
    }

    List<Integer> reportList = parseIntList(hit.get("report"));
    if (!reportList.isEmpty()) {
      row.put("report", reportList.stream().map(String::valueOf).collect(Collectors.joining(",")));
      row.put("reportList", reportList);
    }

    row.put("shangban_time", trim(hit.get("shangban_time")));
    row.put("xiaban_time", trim(hit.get("xiaban_time")));
    row.put("is_holidays", toBoolean(hit.get("is_holidays")));

    Integer oid = toInt(row.get("oid"), 0);
    if (oid > 0) {
      appuiMap.update(
        "UPDATE " + TABLE_ORDER + " SET yid=?,status=?,process=? WHERE oid=? LIMIT 1",
        yid,
        status,
        process,
        oid
      );
    }
  }

  private List<Map<String, Object>> loadClassRows(UpstreamCfg cfg) {
    GatewayResp classResp = appuiGateway.getClassList(cfg.baseUrl());
    if (!classResp.ok()) {
      throw new AppuiBizEx(500, "failed to load class list: " + classResp.msg());
    }
    List<Map<String, Object>> rows = toMapList(classResp.data());
    if (rows.isEmpty()) {
      rows = toMapList(classResp.raw().get("rows"));
    }
    return rows;
  }

  private Map<String, Object> findClassByPid(List<Map<String, Object>> rows, String pid) {
    String safePid = trim(pid);
    for (Map<String, Object> row : rows) {
      if (safePid.equals(trim(row.get("pid")))) {
        return row;
      }
    }
    return null;
  }

  private Integer extractYid(GatewayResp resp) {
    Integer yid = toInt(resp.raw().get("oid"));
    if (yid != null && yid > 0) return yid;

    if (resp.data() instanceof Map<?, ?> map) {
      Integer nested = toInt(map.get("oid"));
      if (nested != null && nested > 0) return nested;
    }
    return null;
  }

  private UpstreamCfg loadUpstreamCfg() {
    String envUrl = appuiGateway.normalizeBaseUrl(trim(System.getenv("APPUI_API_URL")));
    String envKey = trim(System.getenv("APPUI_API_KEY"));
    if (envUrl.isEmpty()) {
      envUrl = appuiGateway.normalizeBaseUrl(DEFAULT_UPSTREAM_URL);
    }
    if (envKey.isEmpty()) {
      envKey = DEFAULT_UPSTREAM_KEY;
    }

    List<Map<String, Object>> rows = new ArrayList<>();
    try {
      rows =
        appuiMap.queryForList(
          "SELECT hid,name,url,token,status FROM "
            + TABLE_HUOYUAN
            + " WHERE "
            + "LOWER(TRIM(IFNULL(pt,''))) IN ('appui','ui','daka_appui') "
            + "OR LOWER(IFNULL(name,'')) LIKE '%appui%' "
            + "OR IFNULL(name,'') LIKE '%UI%' "
            + "ORDER BY "
            + "CASE WHEN status='0' OR status=0 THEN 0 ELSE 1 END, "
            + "CASE WHEN TRIM(IFNULL(token,''))<>'' THEN 0 ELSE 1 END, hid DESC LIMIT 1"
        );
    } catch (Exception ignore) {
      rows = new ArrayList<>();
    }

    if (rows.isEmpty()) {
      if (!envUrl.isEmpty() && !envKey.isEmpty()) {
        return new UpstreamCfg(APPUI_HID, "appui-env", envUrl, envKey);
      }
      throw new AppuiBizEx(500, "missing appui upstream config, please configure url/token");
    }

    Map<String, Object> row = rows.get(0);
    Integer hid = toInt(row.get("hid"));
    String baseUrl = appuiGateway.normalizeBaseUrl(trim(row.get("url")));
    String token = trim(row.get("token"));
    String name = trim(row.get("name"));

    if (baseUrl.isEmpty() && !envUrl.isEmpty()) {
      baseUrl = envUrl;
    }
    if (token.isEmpty() && !envKey.isEmpty()) {
      token = envKey;
    }

    if (baseUrl.isEmpty()) {
      throw new AppuiBizEx(500, "appui upstream url is empty");
    }
    if (token.isEmpty()) {
      throw new AppuiBizEx(500, "appui upstream token is empty");
    }

    return new UpstreamCfg(hid == null ? 0 : hid, name, baseUrl, token);
  }

  private Map<String, Object> findOrder(Integer uid, Integer id) {
    if (id == null || id <= 0) {
      throw new AppuiBizEx(400, "invalid oid");
    }

    List<Map<String, Object>> rows;
    if (isAdmin(uid)) {
      rows = appuiMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE oid=? LIMIT 1", id);
    } else {
      rows = appuiMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE oid=? AND uid=? LIMIT 1", id, uid);
    }

    if (rows.isEmpty()) {
      throw new AppuiBizEx(404, "order not found");
    }
    return rows.get(0);
  }

  private UserBalance loadUser(Integer uid) {
    List<Map<String, Object>> rows = appuiMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1",
      uid
    );

    if (rows.isEmpty()) {
      throw new AppuiBizEx(404, "user not found");
    }

    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private UserBalance loadUserForUpdate(Integer uid) {
    List<Map<String, Object>> rows = appuiMap.queryForList(
      "SELECT uid,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1 FOR UPDATE",
      uid
    );

    if (rows.isEmpty()) {
      throw new AppuiBizEx(404, "user not found");
    }

    Map<String, Object> row = rows.get(0);
    return new UserBalance(decimal(row.get("money")), decimal(row.get("addprice")));
  }

  private List<Map<String, Object>> toMapList(Object source) {
    List<Map<String, Object>> out = new ArrayList<>();
    if (source instanceof List<?> list) {
      for (Object item : list) {
        if (item instanceof Map<?, ?> map) {
          out.add(castMap(map));
        }
      }
      return out;
    }

    if (source instanceof Map<?, ?> map) {
      Map<String, Object> safe = castMap(map);
      if (safe.get("data") instanceof List<?>) {
        return toMapList(safe.get("data"));
      }
      if (!safe.isEmpty()) {
        out.add(safe);
      }
    }
    return out;
  }

  private Map<String, Object> toOrderOut(Map<String, Object> row) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("oid", toInt(row.get("oid"), 0));
    out.put("id", toInt(row.get("oid"), 0));
    out.put("uid", toInt(row.get("uid"), 0));
    out.put("cid", trim(row.get("cid")));
    out.put("hid", trim(row.get("hid")));
    out.put("ptname", trim(row.get("ptname")));
    out.put("school", trim(row.get("school")));
    out.put("name", trim(row.get("name")));
    out.put("user", trim(row.get("user")));
    out.put("pass", trim(row.get("pass")));
    out.put("kcid", trim(row.get("kcid")));
    out.put("kcname", trim(row.get("kcname")));
    out.put("fees", decimal(row.get("fees")).setScale(2, RoundingMode.HALF_UP));
    out.put("noun", trim(row.get("noun")));
    out.put("addtime", formatDateTime(row.get("addtime")));
    out.put("dockstatus", trim(row.get("dockstatus")));
    out.put("status", trim(row.get("status")));
    out.put("process", trim(row.get("process")));
    out.put("yid", trim(row.get("yid")));

    List<Integer> weekList = parseIntList(row.get("week"));
    List<Integer> reportList = parseIntList(row.get("report"));
    out.put("week", weekList.stream().map(String::valueOf).collect(Collectors.joining(",")));
    out.put("report", reportList.stream().map(String::valueOf).collect(Collectors.joining(",")));
    out.put("weekList", weekList);
    out.put("reportList", reportList);
    out.put("is_holidays", toBoolean(row.get("is_holidays")));
    out.put("shangban_time", trim(row.get("shangban_time")));
    out.put("xiaban_time", trim(row.get("xiaban_time")));

    return out;
  }

  private List<Integer> parseIntList(Object source) {
    if (source == null) return List.of();

    if (source instanceof List<?> list) {
      List<Integer> out = new ArrayList<>();
      for (Object item : list) {
        Integer n = toInt(item);
        if (n != null) out.add(n);
      }
      return new ArrayList<>(new LinkedHashSet<>(out));
    }

    String text = trim(source);
    if (text.isEmpty()) return List.of();

    String safe = text.replace("[", "").replace("]", "").replace("\"", "");
    String[] pieces = safe.split(",");
    Set<Integer> out = new LinkedHashSet<>();
    for (String piece : pieces) {
      Integer n = toInt(piece);
      if (n != null) out.add(n);
    }
    return new ArrayList<>(out);
  }

  private List<String> toSchoolList(Object source) {
    List<String> out = new ArrayList<>();
    if (source == null) {
      return out;
    }

    if (source instanceof List<?> list) {
      for (Object item : list) {
        String school = pickSchoolName(item);
        if (!school.isEmpty()) {
          out.add(school);
        }
      }
      return new ArrayList<>(new LinkedHashSet<>(out));
    }

    if (source instanceof Map<?, ?> map) {
      Map<String, Object> safe = castMap(map);
      if (safe.get("data") != null) {
        return toSchoolList(safe.get("data"));
      }
      String school = pickSchoolName(safe);
      if (!school.isEmpty()) {
        out.add(school);
      }
      return out;
    }

    String text = trim(source);
    if (!text.isEmpty()) {
      out.add(text);
    }
    return out;
  }

  private String pickSchoolName(Object item) {
    if (item == null) return "";
    if (item instanceof Map<?, ?> map) {
      Map<String, Object> row = castMap(map);
      String school = trim(row.get("school"));
      if (school.isEmpty()) school = trim(row.get("name"));
      if (school.isEmpty()) school = trim(row.get("title"));
      if (school.isEmpty()) school = trim(row.get("label"));
      if (school.isEmpty()) school = trim(row.get("value"));
      return school;
    }
    return trim(item);
  }

  private String joinCsv(Object source) {
    return parseIntList(source).stream().map(String::valueOf).collect(Collectors.joining(","));
  }

  private String joinCsvWithDefault(Object source, String defaultCsv) {
    String out = joinCsv(source);
    return out.isEmpty() ? defaultCsv : out;
  }

  private boolean classRequiresSchool(Map<String, Object> classItem) {
    if (classItem == null) return false;
    Integer yesSchool = toInt(classItem.get("yes_school"));
    if (yesSchool != null) {
      return yesSchool == 1;
    }
    return toBoolean(classItem.get("yes_school"));
  }

  private String normalizeTimeOrThrow(Object source, String fieldName) {
    String text = trim(source);
    if (text.isEmpty()) {
      throw new AppuiBizEx(400, fieldName + " is required");
    }
    if (!TIME_PATTERN.matcher(text).matches()) {
      throw new AppuiBizEx(400, fieldName + " must be HH:mm");
    }
    return text;
  }

  private boolean sameNumberText(String a, String b) {
    Integer na = toInt(a);
    Integer nb = toInt(b);
    if (na != null && nb != null) {
      return na.intValue() == nb.intValue();
    }
    return trim(a).equals(trim(b));
  }

  private boolean toBoolean(Object source) {
    String text = trim(source).toLowerCase(Locale.ROOT);
    return "1".equals(text) || "true".equals(text) || "yes".equals(text) || "y".equals(text) || "on".equals(text);
  }

  private String boolString(Object source) {
    return toBoolean(source) ? "true" : "false";
  }

  private String formatDateTime(Object source) {
    String text = trim(source);
    if (text.isEmpty()) return "";
    if (text.length() >= 19) {
      return text.substring(0, 19).replace('T', ' ');
    }
    return text;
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

  private String now() {
    return LocalDateTime.now().format(DT_FMT);
  }

  private boolean isAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long matched =
        appuiMap.queryForList(
          """
          SELECT COUNT(*) AS c
          FROM qingka_wangke_user_role ur
          INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
          WHERE ur.uid = ?
            AND r.status = 1
            AND r.enabled = 1
            AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
          """,
          uid
        ).stream().findFirst().map(row -> {
          Object value = row.get("c");
          if (value instanceof Number number) {
            return number.longValue();
          }
          try {
            return Long.parseLong(String.valueOf(value));
          } catch (Exception ignore) {
            return 0L;
          }
        }).orElse(0L);
      return matched > 0L;
    } catch (Exception ignore) {
      return false;
    }
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new AppuiBizEx(401, "Unauthorized");
    }
  }

  private void ensureOrderTable() {
    if (!appuiMap.hasTable(TABLE_ORDER)) {
      throw new AppuiBizEx(500, "missing table qingka_wangke_order");
    }
  }

  private Map<String, Object> castMap(Map<?, ?> source) {
    Map<String, Object> out = new LinkedHashMap<>();
    source.forEach((k, v) -> out.put(String.valueOf(k), v));
    return out;
  }

  private void logAction(Integer uid, String action, String text, String money) {
    try {
      wangkeLogSvc.wlog(uid, action, text, trim(money).isEmpty() ? "0" : money);
    } catch (Exception ignore) {
      // ignore
    }
  }

  private record UserBalance(BigDecimal money, BigDecimal addprice) {}

  private record UpstreamCfg(Integer hid, String name, String baseUrl, String token) {}
}

