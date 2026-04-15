package com.qingka.minimal.xtgl.jcpz.dsrw.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.common.exception.BizException;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwHuoyuanSyncService;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DsrwHuoyuanSyncServiceImpl implements DsrwHuoyuanSyncService {
  private static final Logger log = LoggerFactory.getLogger(DsrwHuoyuanSyncServiceImpl.class);
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final TypeReference<List<Object>> LIST_TYPE = new TypeReference<>() {};
  private static final Duration UPSTREAM_CONNECT_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration UPSTREAM_REQUEST_TIMEOUT = Duration.ofSeconds(20);

  private static final String ACT_REPLACE_PREFIX = "\u66FF\u6362\u524D\u7F00";
  private static final String ACT_CLONE_UP = "\u514B\u9686\u4E0A\u67B6";
  private static final String ACT_UPDATE_PRICE = "\u66F4\u65B0\u4EF7\u683C";
  private static final String ACT_UPDATE_CONTENT = "\u66F4\u65B0\u8BF4\u660E";
  private static final String ACT_UPDATE_NAME = "\u66F4\u65B0\u540D\u79F0";
  private static final String ACT_DOWN = "\u4E0B\u67B6";
  private static final String ACT_UP = "\u4E0A\u67B6";
  private static final String ACT_DELETE = "\u5220\u9664";
  private static final String ACT_DELETE_6M = "\u5220\u96646\u6708\u672A\u4E0A\u67B6";
  private static final String ACT_SKIP = "\u8DF3\u8FC7";

  private static final List<String> PUSH_CATS = List.of(
    ACT_REPLACE_PREFIX,
    ACT_CLONE_UP,
    ACT_UPDATE_PRICE,
    ACT_UPDATE_CONTENT,
    ACT_UPDATE_NAME,
    ACT_DOWN,
    ACT_UP,
    ACT_DELETE,
    ACT_DELETE_6M
  );

  private final JdbcTemplate jdbc;
  private final ObjectMapper om;
  private final HttpClient http;
  private final AdminRoleSupport adminRoleSupport;

  public DsrwHuoyuanSyncServiceImpl(JdbcTemplate jdbc, ObjectMapper om, AdminRoleSupport adminRoleSupport) {
    this.jdbc = jdbc;
    this.om = om;
    this.http = HttpClient.newBuilder().connectTimeout(UPSTREAM_CONNECT_TIMEOUT).build();
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public Map<String, Object> syncByConfig(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    return doSyncByConfig(ids);
  }

  @Override
  public Map<String, Object> syncByConfigAsSystem(List<Integer> ids) {
    return doSyncByConfig(ids);
  }

  private Map<String, Object> doSyncByConfig(List<Integer> ids) {
    String batchStart = nowText();

    Map<String, Object> cfg = latestCfg();
    if (cfg == null) return result(0, 0, 1, 0, 0, 0, "缺少分类配置");

    Set<Integer> targetHids = resolveTargetHids(ids, text(cfg.get("hyid")));
    if (targetHids.isEmpty()) return result(0, 0, 1, 0, 0, 0, "没有可同步的货源ID");

    Map<String, Object> hyRateMap = asMap(cfg.get("huoyuan_price_rate"));
    Map<String, Object> hyCatRateMap = asMap(cfg.get("huoyuan_category_price"));
    Map<String, Object> hyAddMap = asMap(cfg.get("huoyuan_price_add"));
    Map<String, Object> hyCatAddMap = asMap(cfg.get("huoyuan_category_add"));
    Map<String, Object> skipRuleMap = asMap(cfg.get("skip_rule"));
    Map<String, Object> replaceRuleMap = asMap(cfg.get("replace_rule"));
    Map<String, Object> addPrefixRule = buildAddPrefixRule(cfg);

    boolean tbjgkg = toInt(cfg.get("tbjgkg"), 1) == 1;
    boolean tbsmkg = toInt(cfg.get("tbsmkg"), 1) == 1;
    boolean tbsjmc = toInt(cfg.get("tbsjmc"), 0) == 1;
    boolean tbztkg = toInt(cfg.get("tbztkg"), 1) == 1;
    boolean qzkg = toInt(cfg.get("qzkg"), 1) == 1;
    boolean tgkg = toInt(cfg.get("tgkg"), 1) == 1;

    // qzdqjg 与前端“加价模式”一致：1=只涨不降，其他=强制对齐（可升可降）
    boolean onlyRaisePrice = toInt(cfg.get("qzdqjg"), 0) == 1;
    int priceMode = normalizePriceMode(toInt(cfg.get("price_mode"), 0));

    boolean pushEnabled = toInt(cfg.get("tskg"), 1) == 1;
    String showdocPushUrl = normalizeShowdocPushUrl(text(cfg.get("sdurl")));
    boolean needPush = pushEnabled && !showdocPushUrl.isBlank();
    int defaultPushStatus = needPush ? 0 : 1;
    String modeDesc = onlyRaisePrice ? "\u53ea\u6da8\u4e0d\u964d" : "\u5f3a\u5236\u5bf9\u9f50\uff08\u53ef\u5347\u53ef\u964d\uff09";

    Map<String, String> huoyuanNameMap = loadHuoyuanNameMap();
    Map<String, String> fenleiNameMap = loadFenleiNameMap();
    Map<String, Map<String, Object>> huoyuanMap = loadHuoyuanMap(targetHids);
    Map<String, List<Map<String, Object>>> upstreamMap = fetchUpstreamBatch(huoyuanMap, targetHids);

    Map<String, Integer> actionCounts = initActionCounts();
    Map<String, List<Map<String, Object>>> allLogs = initAllLogs();
    List<LogRow> dbLogs = new ArrayList<>();

    int huoyuanSuccess = 0;
    int huoyuanFailed = 0;
    int skipCount = 0;

    for (Integer hidInt : targetHids) {
      String hid = String.valueOf(hidInt);
      Map<String, Object> source = huoyuanMap.get(hid);
      if (source == null) {
        huoyuanFailed++;
        continue;
      }
      String hyName = huoyuanNameMap.getOrDefault(hid, "HID:" + hid);

      List<Map<String, Object>> upstream = upstreamMap.get(hid);
      if (upstream == null) {
        huoyuanFailed++;
        continue;
      }
      huoyuanSuccess++;

      Map<String, Map<String, Object>> upMap = new LinkedHashMap<>();
      for (Map<String, Object> item : upstream) {
        String cid = trim(text(item.get("cid")));
        if (cid != null) upMap.put(cid, item);
      }

      Map<String, Object> skipRule = asMap(mapGet(skipRuleMap, hid));
      Set<String> skipCid = toStringSet(skipRule.get("cidList"));
      long[] skipRange = parseRange(skipRule.get("cidRange"));
      Set<String> skipFenlei = toStringSet(skipRule.get("fenleiList"));
      List<Map<String, Object>> replaceArr = qzkg ? toReplaceList(mapGet(replaceRuleMap, hid)) : Collections.emptyList();

      List<Map<String, Object>> localRows = jdbc.queryForList("SELECT * FROM qingka_wangke_class WHERE docking=?", hid);
      for (Map<String, Object> row : localRows) {
        int localCid = toInt(row.get("cid"), 0);
        String localFenlei = fid(row.get("fenlei"));
        String localNoun = trim(text(row.get("noun")));
        if (localNoun == null) continue;

        if (tgkg && hitSkipRule(localNoun, localFenlei, skipCid, skipRange, skipFenlei)) {
          skipCount++;
          inc(actionCounts, ACT_SKIP);
          continue;
        }

        Map<String, Object> up = upMap.get(localNoun);
        if (up == null) {
          if (tbztkg && toInt(row.get("status"), 1) != 0) {
            String now = nowText();
            jdbc.update("UPDATE qingka_wangke_class SET status=0,addtime=? WHERE cid=?", now, localCid);
            addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_DOWN, text(row.get("status")), "0", modeDesc, fenleiNameMap, defaultPushStatus);
          }
          continue;
        }

        BigDecimal oldPrice = toBigDecimal(row.get("price"), BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newPrice = calcPriceWithMode(
          toBigDecimal(up.get("price"), BigDecimal.ZERO),
          hid,
          localFenlei,
          priceMode,
          hyRateMap,
          hyCatRateMap,
          hyAddMap,
          hyCatAddMap
        );

        if (tbjgkg) {
          boolean needPriceUpdate = onlyRaisePrice
            ? (newPrice.compareTo(oldPrice) > 0)
            : (newPrice.compareTo(oldPrice) != 0);
          if (needPriceUpdate) {
            String oldP = oldPrice.toPlainString();
            String newP = newPrice.toPlainString();
            jdbc.update("UPDATE qingka_wangke_class SET price=? WHERE cid=?", newP, localCid);
            addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_UPDATE_PRICE, oldP, newP, modeDesc, fenleiNameMap, defaultPushStatus);
          }
        }

        String upContent = text(up.get("content"));
        if (tbsmkg && !Objects.equals(text(row.get("content")), upContent)) {
          jdbc.update("UPDATE qingka_wangke_class SET content=? WHERE cid=?", upContent, localCid);
          addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_UPDATE_CONTENT, text(row.get("content")), upContent, modeDesc, fenleiNameMap, defaultPushStatus);
        }

        String oldName = text(row.get("name"));
        String targetName = normalizeNameForLocal(text(up.get("name")), localFenlei, replaceArr, qzkg, addPrefixRule);
        if (tbsjmc && !Objects.equals(oldName, targetName)) {
          jdbc.update("UPDATE qingka_wangke_class SET name=? WHERE cid=?", targetName, localCid);
          addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_UPDATE_NAME, oldName, targetName, modeDesc, fenleiNameMap, defaultPushStatus);
        }

        if (tbztkg) {
          int oldStatus = toInt(row.get("status"), 1);
          int upStatus = toInt(up.get("status"), 1);
          if (upStatus == 0 && oldStatus != 0) {
            String now = nowText();
            jdbc.update("UPDATE qingka_wangke_class SET status=0,addtime=? WHERE cid=?", now, localCid);
            addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_DOWN, String.valueOf(oldStatus), "0", modeDesc, fenleiNameMap, defaultPushStatus);
          } else if (upStatus == 1 && oldStatus == 0) {
            String now = nowText();
            jdbc.update("UPDATE qingka_wangke_class SET status=1,addtime=? WHERE cid=?", now, localCid);
            addLog(dbLogs, allLogs, actionCounts, row, hid, hyName, ACT_UP, String.valueOf(oldStatus), "1", modeDesc, fenleiNameMap, defaultPushStatus);
          }
        }
      }
    }

    if (!dbLogs.isEmpty()) batchInsertLogs(dbLogs);

    if (needPush) {
      for (String cat : PUSH_CATS) {
        List<Map<String, Object>> rows = allLogs.getOrDefault(cat, Collections.emptyList());
        if (rows.isEmpty()) continue;
        String title = actionAliasForTitle(cat);
        String body = "\u3010" + title + "\u53d8\u66f4\u901a\u77e5\u3011\n"
          + "\u65f6\u95f4\uff1a" + nowText() + "\n"
          + "\u6a21\u5f0f\uff1a" + modeDesc + "\n"
          + "\u6570\u91cf\uff1a" + rows.size() + "\n\n"
          + renderPlainBlocksForCat(cat, rows, modeDesc, fenleiNameMap, huoyuanNameMap, 30);
        boolean pushOk = pushShowdoc(showdocPushUrl, title, body);
        int finalStatus = pushOk ? 1 : 0;
        jdbc.update("UPDATE qingka_wangke_class_log SET push_status=? WHERE action=? AND op_time>=? AND push_status=0", finalStatus, cat, batchStart);
      }
    }

    int changed = 0;
    for (Map.Entry<String, Integer> e : actionCounts.entrySet()) {
      if (!ACT_SKIP.equals(e.getKey())) changed += e.getValue();
    }
    String msg = "\u540c\u6b65\u5b8c\u6210\uff1a\u8d27\u6e90" + targetHids.size()
      + "\u4e2a\uff0c\u6210\u529f" + huoyuanSuccess
      + "\u4e2a\uff0c\u5931\u8d25" + huoyuanFailed
      + "\u4e2a\uff0c\u53d8\u66f4" + changed
      + "\u6761\uff0c\u65e5\u5fd7" + dbLogs.size()
      + "\u6761\uff0c\u8df3\u8fc7" + skipCount
      + "\u6761\uff0c\u6a21\u5f0f=" + modeDesc
      + "\uff0c\u4ef7\u683c\u7b97\u6cd5=" + priceMode
      + "\uff0c\u9700\u63a8\u9001=" + needPush;

    Map<String, Object> out = result(targetHids.size(), huoyuanSuccess, huoyuanFailed, skipCount, changed, dbLogs.size(), msg);
    out.put("counts", actionCounts);
    return out;
  }
  private void addLog(
    List<LogRow> dbLogs,
    Map<String, List<Map<String, Object>>> allLogs,
    Map<String, Integer> actionCounts,
    Map<String, Object> row,
    String hid,
    String huoyuanName,
    String action,
    String before,
    String after,
    String modeDesc,
    Map<String, String> fenleiNameMap,
    int pushStatus
  ) {
    inc(actionCounts, action);
    Map<String, Object> pushRow = new LinkedHashMap<>();
    pushRow.put("cid", row.get("cid"));
    pushRow.put("docking", hid);
    pushRow.put("fenlei", row.get("fenlei"));
    pushRow.put("name", text(row.get("name")));
    pushRow.put("price", text(row.get("price")));
    pushRow.put("content", text(row.get("content")));
    pushRow.put("before", before);
    pushRow.put("after", after);
    allLogs.computeIfAbsent(action, k -> new ArrayList<>()).add(pushRow);

    String now = nowText();
    String fenleiId = fid(row.get("fenlei"));
    String remark = "动作=" + action + " / 货源=" + hid + " / 模式=" + modeDesc + " / 时间=" + now;
    dbLogs.add(new LogRow(
      toInt(row.get("cid"), 0),
      toInt(hid, 0),
      huoyuanName,
      text(row.get("name")),
      toInt(fenleiId, 0),
      fenleiNameMap.getOrDefault(fenleiId, ""),
      action,
      before == null ? "" : before,
      after == null ? "" : after,
      "系统任务",
      now,
      remark,
      pushStatus
    ));
  }

  private Set<Integer> resolveTargetHids(List<Integer> ids, String hyidCsv) {
    Set<Integer> out = new LinkedHashSet<>();
    if (ids != null) {
      for (Integer id : ids) if (id != null && id > 0) out.add(id);
    }
    if (out.isEmpty()) out.addAll(parseCsvIntSet(hyidCsv));
    return out;
  }

  private Map<String, Object> latestCfg() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM qingka_wangke_class_config ORDER BY id DESC LIMIT 1");
    return rows.isEmpty() ? null : rows.get(0);
  }

  private Map<String, String> loadHuoyuanNameMap() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT hid,name FROM qingka_wangke_huoyuan ORDER BY hid ASC");
    Map<String, String> out = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      String hid = fid(row.get("hid"));
      if (!hid.isEmpty()) out.put(hid, nz(trim(text(row.get("name"))), "HID:" + hid));
    }
    return out;
  }

  private Map<String, String> loadFenleiNameMap() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,name FROM qingka_wangke_fenlei ORDER BY id ASC");
    Map<String, String> out = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      String id = fid(row.get("id"));
      if (!id.isEmpty()) out.put(id, nz(trim(text(row.get("name"))), id));
    }
    return out;
  }

  private Map<String, Map<String, Object>> loadHuoyuanMap(Set<Integer> hids) {
    if (hids == null || hids.isEmpty()) return Collections.emptyMap();
    String placeholders = hids.stream().map(v -> "?").collect(Collectors.joining(","));
    List<Object> args = new ArrayList<>(hids);
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT hid,name,url,`user`,`pass` FROM qingka_wangke_huoyuan WHERE hid IN (" + placeholders + ")", args.toArray());
    Map<String, Map<String, Object>> out = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) out.put(fid(row.get("hid")), row);
    return out;
  }

  private Map<String, List<Map<String, Object>>> fetchUpstreamBatch(Map<String, Map<String, Object>> huoyuanMap, Set<Integer> hids) {
    Map<String, CompletableFuture<List<Map<String, Object>>>> futures = new LinkedHashMap<>();
    for (Integer hidInt : hids) {
      String hid = String.valueOf(hidInt);
      Map<String, Object> source = huoyuanMap.get(hid);
      if (source == null) continue;
      futures.put(hid, fetchUpstreamAsync(source));
    }

    if (!futures.isEmpty()) {
      CompletableFuture<?>[] arr = futures.values().toArray(new CompletableFuture[0]);
      CompletableFuture.allOf(arr).join();
    }

    Map<String, List<Map<String, Object>>> out = new LinkedHashMap<>();
    for (Map.Entry<String, CompletableFuture<List<Map<String, Object>>>> e : futures.entrySet()) {
      List<Map<String, Object>> rows = null;
      try {
        rows = e.getValue().getNow(null);
      } catch (Exception ignore) {
      }
      out.put(e.getKey(), rows);
    }
    return out;
  }

  private CompletableFuture<List<Map<String, Object>>> fetchUpstreamAsync(Map<String, Object> source) {
    String rawUrl = trim(text(source.get("url")));
    String hid = fid(source.get("hid"));
    if (rawUrl == null) return CompletableFuture.completedFuture(null);

    String url = rawUrl.toLowerCase(Locale.ROOT).startsWith("http") ? rawUrl : ("http://" + rawUrl);
    String apiUrl = trimRight(url, "/") + "/api.php?act=getclass";
    try {
      String body = encodeForm(Map.of("uid", text(source.get("user")), "key", text(source.get("pass"))));
      HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create(apiUrl))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .timeout(UPSTREAM_REQUEST_TIMEOUT)
        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
        .build();
      return http.sendAsync(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        .thenApply(resp -> parseUpstreamBody(hid, resp.body()))
        .exceptionally(ex -> {
          log.warn("货源同步 拉取上游失败，hid={}，原因={}", hid, ex.getMessage());
          return null;
        });
    } catch (Exception ex) {
      log.warn("货源同步 构建请求失败，hid={}，原因={}", hid, ex.getMessage());
      return CompletableFuture.completedFuture(null);
    }
  }

  private List<Map<String, Object>> fetchUpstream(Map<String, Object> source) {
    String rawUrl = trim(text(source.get("url")));
    if (rawUrl == null) return null;
    String url = rawUrl.toLowerCase(Locale.ROOT).startsWith("http") ? rawUrl : ("http://" + rawUrl);
    String apiUrl = trimRight(url, "/") + "/api.php?act=getclass";
    try {
      String body = encodeForm(Map.of("uid", text(source.get("user")), "key", text(source.get("pass"))));
      HttpRequest req = HttpRequest.newBuilder().uri(URI.create(apiUrl)).header("Content-Type", "application/x-www-form-urlencoded").timeout(UPSTREAM_REQUEST_TIMEOUT).POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
      String resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
      return parseUpstreamBody(fid(source.get("hid")), resp);
    } catch (Exception ex) {
      log.warn("货源同步 拉取上游失败，hid={}，原因={}", fid(source.get("hid")), ex.getMessage());
      return null;
    }
  }

  private List<Map<String, Object>> parseUpstreamBody(String hid, String body) {
    Map<String, Object> root = asMap(body);
    if (toInt(root.get("code"), 0) != 1) {
      log.warn("货源同步 上游响应无效，hid={}，响应={}", hid, shortText(body, 300));
      return null;
    }
    List<Map<String, Object>> out = new ArrayList<>();
    for (Object one : toList(root.get("data"))) {
      Map<String, Object> row = asMap(one);
      if (!row.isEmpty()) out.add(row);
    }
    return out;
  }

  private boolean hitSkipRule(String noun, String fenlei, Set<String> skipCid, long[] skipRange, Set<String> skipFenlei) {
    if (skipCid.contains(noun)) return true;
    if (skipRange[0] <= skipRange[1]) {
      long n = toLong(noun, Long.MIN_VALUE);
      if (n != Long.MIN_VALUE && n >= skipRange[0] && n <= skipRange[1]) return true;
    }
    return skipFenlei.contains(fenlei);
  }

  private BigDecimal calcPriceWithMode(BigDecimal upPrice, String hid, String fenleiId, int priceMode, Map<String, Object> hyRateMap, Map<String, Object> hyCatRateMap, Map<String, Object> hyAddMap, Map<String, Object> hyCatAddMap) {
    BigDecimal rate = BigDecimal.ONE;
    BigDecimal add = BigDecimal.ZERO;
    Object hyRate = mapGet(hyRateMap, hid);
    if (hyRate != null) rate = toBigDecimal(hyRate, BigDecimal.ONE);
    Map<String, Object> catRateMap = asMap(mapGet(hyCatRateMap, hid));
    Object catRate = mapGet(catRateMap, fenleiId);
    if (catRate != null) rate = toBigDecimal(catRate, rate);
    Object hyAdd = mapGet(hyAddMap, hid);
    if (hyAdd != null) add = toBigDecimal(hyAdd, BigDecimal.ZERO);
    Map<String, Object> catAddMap = asMap(mapGet(hyCatAddMap, hid));
    Object catAdd = mapGet(catAddMap, fenleiId);
    if (catAdd != null) add = toBigDecimal(catAdd, add); else if (catAddMap.containsKey("__add__")) add = toBigDecimal(catAddMap.get("__add__"), add);
    BigDecimal out = priceMode == 1 ? upPrice.add(add) : (priceMode == 2 ? upPrice.multiply(rate).add(add) : upPrice.multiply(rate));
    return out.setScale(2, RoundingMode.HALF_UP);
  }

  private String normalizeNameForLocal(String upNameRaw, String localFenlei, List<Map<String, Object>> replaceArr, boolean enableReplace, Map<String, Object> addPrefixRule) {
    String name = text(upNameRaw);
    if (enableReplace) {
      for (Map<String, Object> rule : replaceArr) {
        String from = trim(text(rule.get("from")));
        String to = text(rule.get("to"));
        if (from != null && name.startsWith(from)) name = to + name.substring(from.length());
      }
    }
    return applyAddPrefixToName(name, localFenlei, addPrefixRule);
  }

  private Map<String, Object> buildAddPrefixRule(Map<String, Object> cfg) {
    int enabled = toInt(cfg.get("add_prefix_enabled"), 0);
    Map<String, Object> byCat = asMap(cfg.get("add_prefix_by_category"));
    if (enabled == 0 && byCat.isEmpty()) {
      Map<String, Object> old = asMap(cfg.get("add_prefix_rule"));
      enabled = toInt(old.get("enabled"), 0);
      byCat = asMap(old.get("by_category"));
    }
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("enabled", enabled);
    out.put("by_category", byCat);
    return out;
  }

  private String applyAddPrefixToName(String name, String fenleiId, Map<String, Object> rule) {
    String n = text(name);
    if (toInt(rule.get("enabled"), 0) != 1) return n;
    Map<String, Object> byCat = asMap(rule.get("by_category"));
    Map<String, Object> item = asMap(mapGet(byCat, fenleiId));
    if (toInt(item.get("enabled"), 0) != 1) return n;
    String prefix = trim(text(item.get("text")));
    if (prefix == null || n.startsWith(prefix)) return n;
    return prefix + n;
  }

  private void batchInsertLogs(List<LogRow> rows) {
    String sql = "INSERT INTO qingka_wangke_class_log (product_id,huoyuan_id,huoyuan_name,platform_name,fenlei_id,fenlei_name,action,data_before,data_after,operator,op_time,remark,push_status) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
    jdbc.batchUpdate(sql, rows, 200, (ps, row) -> {
      ps.setInt(1, row.productId); ps.setInt(2, row.huoyuanId); ps.setString(3, row.huoyuanName); ps.setString(4, row.platformName);
      ps.setInt(5, row.fenleiId); ps.setString(6, row.fenleiName); ps.setString(7, row.action); ps.setString(8, row.dataBefore);
      ps.setString(9, row.dataAfter); ps.setString(10, row.operator); ps.setString(11, row.opTime); ps.setString(12, row.remark); ps.setInt(13, row.pushStatus);
    });
  }

  private boolean pushShowdoc(String url, String title, String content) {
    if (url == null || url.isBlank()) return false;
    try {
      String body = encodeForm(Map.of("title", title, "content", content));
      HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/x-www-form-urlencoded").timeout(Duration.ofSeconds(8)).POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
      String resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
      Map<String, Object> ret = asMap(resp);

      if (ret.containsKey("error_code")) return toInt(ret.get("error_code"), -1) == 0;
      if (ret.containsKey("errorCode")) return toInt(ret.get("errorCode"), -1) == 0;
      if (ret.containsKey("code")) {
        int code = toInt(ret.get("code"), -1);
        if (code == 0 || code == 200) return true;
      }
      if (ret.containsKey("status")) {
        String status = text(ret.get("status")).trim().toLowerCase(Locale.ROOT);
        if ("success".equals(status) || "ok".equals(status) || "1".equals(status)) return true;
      }

      String lowerResp = text(resp).toLowerCase(Locale.ROOT);
      if (lowerResp.contains("\"error_code\":0") || lowerResp.contains("\"errorcode\":0")) return true;
      if (lowerResp.contains("\"code\":0") || lowerResp.contains("\"code\":200")) return true;

      log.warn("ShowDoc 推送失败，title={}，url={}，resp={}", title, url, shortText(resp, 300));
      return false;
    } catch (Exception ex) {
      log.warn("ShowDoc 推送异常，title={}，url={}，err={}", title, url, ex.getMessage());
      return false;
    }
  }

  private String renderPlainBlocksForCat(String cat, List<Map<String, Object>> rows, String modeDesc, Map<String, String> fenleiNameMap, Map<String, String> huoyuanNameMap, int maxLines) {
    StringBuilder out = new StringBuilder();
    int count = 0;
    for (Map<String, Object> row : rows) {
      out.append("\u8d27\u6e90\uff1a[").append(huoyuanNameMap.getOrDefault(fid(row.get("docking")), "HID:" + fid(row.get("docking")))).append("]\n");
      out.append("\u6a21\u5f0f\uff1a").append(modeDesc).append("\n");
      out.append("\u64cd\u4f5c\uff1a").append(actionAliasForTitle(cat)).append("\n");
      String fn = fenleiNameMap.getOrDefault(fid(row.get("fenlei")), "");
      if (!fn.isBlank()) out.append("\u5206\u7c7b\uff1a").append(fn).append("\n");
      out.append("\u5546\u54c1\uff1a").append(text(row.get("name"))).append("\n");
      if (ACT_UPDATE_PRICE.equals(cat)) {
        if (!text(row.get("before")).isBlank()) out.append("\u65e7\u4ef7\u683c\uff1a").append(text(row.get("before"))).append("\n");
        if (!text(row.get("after")).isBlank()) out.append("\u65b0\u4ef7\u683c\uff1a").append(text(row.get("after"))).append("\n");
      } else if (ACT_UPDATE_CONTENT.equals(cat)) {
        if (!text(row.get("before")).isBlank()) out.append("\u65e7\u8bf4\u660e\uff1a").append(shortText(text(row.get("before")), 120)).append("\n");
        if (!text(row.get("after")).isBlank()) out.append("\u65b0\u8bf4\u660e\uff1a").append(shortText(text(row.get("after")), 120)).append("\n");
      } else if (ACT_UPDATE_NAME.equals(cat) || ACT_REPLACE_PREFIX.equals(cat)) {
        if (!text(row.get("before")).isBlank()) out.append("\u65e7\u540d\u79f0\uff1a").append(shortText(text(row.get("before")), 100)).append("\n");
        if (!text(row.get("after")).isBlank()) out.append("\u65b0\u540d\u79f0\uff1a").append(shortText(text(row.get("after")), 100)).append("\n");
      } else {
        if (!text(row.get("before")).isBlank()) out.append("\u53d8\u66f4\u524d\uff1a").append(shortText(text(row.get("before")), 120)).append("\n");
        if (!text(row.get("after")).isBlank()) out.append("\u53d8\u66f4\u540e\uff1a").append(shortText(text(row.get("after")), 120)).append("\n");
      }
      out.append("\n");
      count++; if (count >= maxLines) break;
    }
    if (rows.size() > maxLines) {
      out.append("\u2026\u2026\u4ec5\u5c55\u793a\u524d").append(maxLines).append("\u6761\uff0c\u5176\u4f59\u8bf7\u5728\u7cfb\u7edf\u65e5\u5fd7\u4e2d\u67e5\u770b\u3002\n");
    }
    return out.toString();
  }

  private String actionAliasForTitle(String cat) {
    return ACT_CLONE_UP.equals(cat) ? "\u65b0\u589e\u4e0a\u67b6" : cat;
  }

  private String normalizeShowdocPushUrl(String raw) {
    String v = trim(raw);
    if (v == null) return "";
    if (v.startsWith("http")) return v;
    return "https://push.showdoc.com.cn/server/api/push/" + v;
  }

  private String shortText(String txt, int limit) {
    String s = text(txt);
    if (s.length() <= limit) return s;
    return s.substring(0, Math.max(limit, 1)) + "...";
  }

  private String encodeForm(Map<String, String> form) {
    List<String> parts = new ArrayList<>();
    for (Map.Entry<String, String> e : form.entrySet()) {
      String key = URLEncoder.encode(text(e.getKey()), StandardCharsets.UTF_8);
      String val = URLEncoder.encode(text(e.getValue()), StandardCharsets.UTF_8);
      parts.add(key + "=" + val);
    }
    return String.join("&", parts);
  }

  private String trimRight(String text, String suffix) { String out = text; while (out.endsWith(suffix)) out = out.substring(0, out.length() - suffix.length()); return out; }

  private Map<String, Object> result(int total, int success, int failed, int skipped, int changed, int logs, String msg) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", total); out.put("success", success); out.put("failed", failed); out.put("skipped", skipped); out.put("changed", changed); out.put("logs", logs); out.put("msg", msg);
    return out;
  }

  private Map<String, Integer> initActionCounts() {
    Map<String, Integer> map = new LinkedHashMap<>();
    map.put(ACT_REPLACE_PREFIX, 0); map.put(ACT_CLONE_UP, 0); map.put(ACT_UPDATE_PRICE, 0); map.put(ACT_UPDATE_CONTENT, 0);
    map.put(ACT_UPDATE_NAME, 0); map.put(ACT_DOWN, 0); map.put(ACT_UP, 0); map.put(ACT_DELETE, 0); map.put(ACT_DELETE_6M, 0); map.put(ACT_SKIP, 0);
    return map;
  }

  private Map<String, List<Map<String, Object>>> initAllLogs() { Map<String, List<Map<String, Object>>> out = new LinkedHashMap<>(); for (String key : initActionCounts().keySet()) out.put(key, new ArrayList<>()); return out; }
  private void inc(Map<String, Integer> counts, String key) { counts.put(key, counts.getOrDefault(key, 0) + 1); }

  private Map<String, Object> asMap(Object raw) {
    if (raw == null) return new LinkedHashMap<>();
    if (raw instanceof Map<?, ?> src) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> e : src.entrySet()) if (e.getKey() != null) out.put(String.valueOf(e.getKey()), e.getValue());
      return out;
    }
    String t = trim(text(raw));
    if (t == null) return new LinkedHashMap<>();
    try { return om.readValue(t, MAP_TYPE); } catch (Exception ignore) { return new LinkedHashMap<>(); }
  }

  private List<Object> toList(Object raw) {
    if (raw == null) return new ArrayList<>();
    if (raw instanceof List<?> src) return new ArrayList<>(src);
    String t = trim(text(raw));
    if (t == null) return new ArrayList<>();
    try { return om.readValue(t, LIST_TYPE); } catch (Exception ignore) { return new ArrayList<>(); }
  }

  private List<Map<String, Object>> toReplaceList(Object raw) {
    List<Map<String, Object>> out = new ArrayList<>();
    for (Object one : toList(raw)) {
      Map<String, Object> row = asMap(one);
      String from = trim(text(row.get("from"))); String to = text(row.get("to"));
      if (from == null && to.isBlank()) continue;
      Map<String, Object> item = new LinkedHashMap<>(); item.put("from", from == null ? "" : from); item.put("to", to); out.add(item);
    }
    return out;
  }

  private Set<String> toStringSet(Object raw) { Set<String> out = new LinkedHashSet<>(); for (Object one : toList(raw)) { String s = trim(text(one)); if (s != null) out.add(s);} return out; }
  private Set<Integer> parseCsvIntSet(String raw) { Set<Integer> out = new LinkedHashSet<>(); String t = trim(raw); if (t == null) return out; for (String part : t.split("[,\\uFF0C;\\uFF1B\\s]+")) { String p = trim(part); if (p != null) { int n = toInt(p, 0); if (n > 0) out.add(n);} } return out; }
  private long[] parseRange(Object raw) { List<Object> list = toList(raw); if (list.size() < 2) return new long[] {1L,0L}; long s = toLong(list.get(0), Long.MIN_VALUE); long e = toLong(list.get(1), Long.MIN_VALUE); if (s == Long.MIN_VALUE || e == Long.MIN_VALUE || s > e) return new long[] {1L,0L}; return new long[] {s,e}; }
  private Object mapGet(Map<String, Object> map, String key) { if (map == null || map.isEmpty()) return null; if (map.containsKey(key)) return map.get(key); for (Map.Entry<String, Object> e : map.entrySet()) if (key.equals(fid(e.getKey()))) return e.getValue(); return null; }
  private int normalizePriceMode(int mode) { return (mode == 1 || mode == 2) ? mode : 0; }
  private int toInt(Object raw, int fallback) { if (raw instanceof Boolean b) return b ? 1 : 0; String t = trim(text(raw)); if (t == null) return fallback; if ("true".equalsIgnoreCase(t)) return 1; if ("false".equalsIgnoreCase(t)) return 0; try { return (int)Math.round(Double.parseDouble(t)); } catch (Exception ignore) { return fallback; } }
  private long toLong(Object raw, long fallback) { String t = trim(text(raw)); if (t == null) return fallback; try { return Math.round(Double.parseDouble(t)); } catch (Exception ignore) { return fallback; } }
  private double toDouble(Object raw, double fallback) { String t = trim(text(raw)); if (t == null) return fallback; try { return Double.parseDouble(t); } catch (Exception ignore) { return fallback; } }
  private BigDecimal toBigDecimal(Object raw, BigDecimal fallback) { String t = trim(text(raw)); if (t == null) return fallback; try { return new BigDecimal(t).setScale(2, RoundingMode.HALF_UP);} catch (Exception ignore) { return fallback; } }
  private String nowText() { return LocalDateTime.now().format(DT); }
  private String fid(Object raw) { String t = trim(text(raw)); return t == null ? "" : t; }
  private String text(Object raw) { return raw == null ? "" : String.valueOf(raw); }
  private String trim(String raw) { if (raw == null) return null; String t = raw.trim(); return t.isEmpty() ? null : t; }
  private String nz(String v, String d) { return v == null ? d : v; }

  private void ensureAdmin(Integer uid) {
    if (!adminRoleSupport.isAdminOrSuper(uid)) throw new BizException(403, "无权限");
  }

  private static final class LogRow {
    private final int productId; private final int huoyuanId; private final String huoyuanName; private final String platformName;
    private final int fenleiId; private final String fenleiName; private final String action; private final String dataBefore;
    private final String dataAfter; private final String operator; private final String opTime; private final String remark; private final int pushStatus;
    private LogRow(int productId, int huoyuanId, String huoyuanName, String platformName, int fenleiId, String fenleiName, String action, String dataBefore, String dataAfter, String operator, String opTime, String remark, int pushStatus) {
      this.productId = productId; this.huoyuanId = huoyuanId; this.huoyuanName = huoyuanName; this.platformName = platformName;
      this.fenleiId = fenleiId; this.fenleiName = fenleiName; this.action = action; this.dataBefore = dataBefore; this.dataAfter = dataAfter;
      this.operator = operator; this.opTime = opTime; this.remark = remark; this.pushStatus = pushStatus;
    }
  }
}

