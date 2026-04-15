package com.qingka.minimal.xtgl.sppz.yjdj.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.sppz.yjdj.exception.YjdjBizEx;
import com.qingka.minimal.xtgl.sppz.yjdj.support.YjdjHttpClient;
import com.qingka.minimal.xtgl.sppz.yjdj.service.YjdjSvc;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglSppzYjdjSvc")
public class YjdjSvcImpl implements YjdjSvc {
  private static final Logger log = LoggerFactory.getLogger(YjdjSvcImpl.class);
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final long REMOTE_CACHE_TTL_MS = 600_000L;
  private static final int TASK_KEEP_LIMIT = 80;
  private static final TypeReference<List<Object>> LIST_TYPE = new TypeReference<>() {};
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final Pattern MONEY_PATTERN = Pattern.compile("(-?\\d+(?:\\.\\d+)?)");
  private static final String[] BAITAN_BALANCE_ACTIONS = {
    "getMoney",
    "getmoney",
    "money",
    "balance",
    "getBalance",
    "yue",
    "getYue"
  };

  private final JdbcTemplate jdbc;
  private final YjdjHttpClient gatewayHttpClient;
  private final ObjectMapper objectMapper;
  private final AdminRoleSupport adminRoleSupport;

  private final Map<String, CacheEntry<List<Map<String, Object>>>> remoteClassCache = new ConcurrentHashMap<>();
  private final Map<String, CacheEntry<List<Map<String, Object>>>> remoteCateCache = new ConcurrentHashMap<>();
  private final Map<String, AsyncTaskRecord> asyncTasks = new ConcurrentHashMap<>();
  private final Map<Integer, Deque<String>> userTaskRefs = new ConcurrentHashMap<>();
  private final ExecutorService asyncTaskExecutor = Executors.newFixedThreadPool(2);

  public YjdjSvcImpl(
    JdbcTemplate jdbcTemplate,
    YjdjHttpClient gatewayHttpClient,
    ObjectMapper objectMapper,
    AdminRoleSupport adminRoleSupport
  ) {
    this.jdbc = jdbcTemplate;
    this.gatewayHttpClient = gatewayHttpClient;
    this.objectMapper = objectMapper;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public List<Map<String, Object>> getHuoyuanList(Integer currentUid) {
    ensureAdmin(currentUid);
    List<Map<String, Object>> rows = queryHuoyuanRows();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      out.add(normalizeHuoyuanRow(row));
    }
    return out;
  }

  @Override
  public List<Map<String, Object>> getFenleiList(Integer currentUid) {
    ensureAdmin(currentUid);
    List<Map<String, Object>> rows = queryFenleiRows();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      String id = trimToEmpty(row.get("id"));
      if (id.isEmpty()) {
        continue;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", id);
      item.put("name", trimToEmpty(row.get("name")).isEmpty() ? id : text(row.get("name")));
      out.add(item);
    }
    return out;
  }

  @Override
  public Map<String, Object> getGoods(Integer currentUid, Integer hid, Integer interfaceType) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(interfaceType);

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);

    String classKey = keyRemoteClass(safeHid, safeInterfaceType);
    CacheEntry<List<Map<String, Object>>> classEntry = getCache(remoteClassCache, classKey);
    boolean fromCache = true;
    if (classEntry == null) {
      List<Map<String, Object>> remoteData = fetchRemoteClass(huoyuan, safeInterfaceType);
      classEntry = putCache(remoteClassCache, classKey, remoteData);
      fromCache = false;
    } else if (needPatchCategoryName(classEntry.value(), safeInterfaceType)) {
      // 历史 Benz 接口偶发未返回分类名称，命中时做一次本地补齐
      classEntry = putCache(remoteClassCache, classKey, patchCategoryName(classEntry.value(), safeInterfaceType));
    }

    List<Map<String, Object>> remoteCate = new ArrayList<>();
    if (safeInterfaceType == 3 || safeInterfaceType == 4) {
      String cateKey = keyRemoteCate(safeHid, safeInterfaceType);
      CacheEntry<List<Map<String, Object>>> cateEntry = getCache(remoteCateCache, cateKey);
      if (cateEntry == null) {
        remoteCate = fetchRemoteCate(huoyuan, safeInterfaceType);
        putCache(remoteCateCache, cateKey, remoteCate);
        fromCache = false;
      } else {
        remoteCate = deepCopyMapList(cateEntry.value());
      }
    }

    List<Map<String, Object>> data = enrichWithLocalDock(
      classEntry == null ? Collections.emptyList() : classEntry.value(),
      safeHid,
      safeInterfaceType
    );

    String lastCacheAt = "";
    if (classEntry != null && classEntry.cachedAt() > 0) {
      lastCacheAt = formatTime(classEntry.cachedAt());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("data", data);
    out.put("remoteCate", remoteCate);
    out.put("lastCacheAt", lastCacheAt);
    out.put("fromCache", fromCache ? 1 : 0);
    return out;
  }

  @Override
  public Map<String, Object> refreshRemote(Integer currentUid, Integer hid, Integer interfaceType) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(interfaceType);

    remoteClassCache.remove(keyRemoteClass(safeHid, safeInterfaceType));
    remoteCateCache.remove(keyRemoteCate(safeHid, safeInterfaceType));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "cache cleared");
    out.put("lastCacheAt", nowText());
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> createFenlei(Integer currentUid, String name) {
    ensureAdmin(currentUid);

    String safeName = trimToNull(name);
    if (safeName == null) {
      throw new YjdjBizEx(400, "name is required");
    }
    if (safeName.length() > 11) {
      throw new YjdjBizEx(400, "分类名称长度不能超过 11");
    }

    Integer duplicate = jdbc.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_fenlei WHERE name = ?",
      Integer.class,
      safeName
    );
    if (duplicate != null && duplicate > 0) {
      throw new YjdjBizEx(400, "name length cannot exceed 11");
    }

    int nextSort = queryMaxFenleiId() + 1;
    FenleiColumns columns = detectFenleiColumns();

    List<String> columnList = new ArrayList<>();
    List<Object> valueList = new ArrayList<>();

    columnList.add("sort");
    valueList.add(nextSort);
    columnList.add("name");
    valueList.add(safeName);
    columnList.add("status");
    valueList.add("1");
    columnList.add("tjxm");
    valueList.add(0);
    columnList.add("`time`");
    valueList.add(todayText());

    if (columns.hasTopSort) {
      columnList.add("top_sort");
      valueList.add(0);
    }
    if (columns.hasTjExpiresAt) {
      columnList.add("tj_expires_at");
      valueList.add(null);
    }
    if (columns.hasTagsJson) {
      columnList.add("tags_json");
      valueList.add("[]");
    }

    String placeholders = String.join(",", Collections.nCopies(columnList.size(), "?"));
    String sql =
      "INSERT INTO qingka_wangke_fenlei (" + String.join(",", columnList) + ") VALUES (" + placeholders + ")";

    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbc.update(
      connection -> {
        var ps = connection.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < valueList.size(); i++) {
          ps.setObject(i + 1, valueList.get(i));
        }
        return ps;
      },
      keyHolder
    );

    int id = 0;
    Number generated = keyHolder.getKey();
    if (generated != null) {
      id = generated.intValue();
    }
    if (id <= 0) {
      id = queryFenleiIdByName(safeName);
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", id);
    out.put("name", safeName);
    out.put("sort", nextSort);
    out.put("status", "1");
    out.put("topSort", 0);
    return out;
  }

  @Override
  public Map<String, Object> previewAddClass(
    Integer currentUid,
    Integer hid,
    Integer cateId,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType,
    List<String> cidList
  ) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    safePositiveInt(cateId, "missing required parameters");
    Set<String> needSet = normalizeCidSet(cidList);
    if (needSet.isEmpty()) {
      throw new YjdjBizEx(400, "please select undocked items");
    }
    int safeInterfaceType = normalizeInterfaceType(interfaceType);

    PricingPlan pricingPlan = buildPricingPlan(addMode, addCode, addPlus);
    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Map<String, Map<String, Object>> remoteByCid = mapRemoteByCid(remoteData);
    Set<String> localSet = loadLocalCidSet(safeHid);

    int existsCount = 0;
    int missingCount = 0;
    int willAddCount = 0;
    List<String> missing = new ArrayList<>();
    List<String> exists = new ArrayList<>();
    List<Map<String, Object>> previewRows = new ArrayList<>();

    for (String cid : needSet) {
      Map<String, Object> row = remoteByCid.get(cid);
      if (row == null) {
        missingCount++;
        if (missing.size() < 20) {
          missing.add(cid);
        }
        continue;
      }
      if (localSet.contains(cid)) {
        existsCount++;
        if (exists.size() < 20) {
          exists.add(cid);
        }
        continue;
      }
      willAddCount++;
      if (previewRows.size() < 30) {
        double remotePrice = toDouble(row.get("price"), 0D);
        double newPrice = calcPriceByPlan(remotePrice, pricingPlan);
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("cid", cid);
        one.put("name", text(row.get("name")));
        one.put("price", round2(remotePrice));
        one.put("newPrice", round2(newPrice));
        previewRows.add(one);
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("selectedCount", needSet.size());
    out.put("willAddCount", willAddCount);
    out.put("existsCount", existsCount);
    out.put("missingCount", missingCount);
    out.put("existsSample", exists);
    out.put("missingSample", missing);
    out.put("previewRows", previewRows);
    return out;
  }

  @Override
  public Map<String, Object> createTask(Integer currentUid, String action, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    String taskAction = trimToNull(action);
    if (taskAction == null) {
      throw new YjdjBizEx(400, "missing task action");
    }
    Map<String, Object> safePayload = payload == null ? new LinkedHashMap<>() : new LinkedHashMap<>(payload);

    if (
      !"addClass".equals(taskAction) &&
      !"updatePrice".equals(taskAction) &&
      !"updateContent".equals(taskAction)
    ) {
      throw new YjdjBizEx(400, "unsupported task action");
    }

    String taskId = UUID.randomUUID().toString().replace("-", "");
    AsyncTaskRecord record = new AsyncTaskRecord(taskId, currentUid, taskAction, safePayload);
    asyncTasks.put(taskId, record);
    appendTaskRef(currentUid, taskId);

    asyncTaskExecutor.submit(() -> executeTask(record));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("taskId", taskId);
    out.put("status", "pending");
    out.put("action", taskAction);
    out.put("createdAt", record.createdAt);
    return out;
  }

  @Override
  public List<Map<String, Object>> listTasks(Integer currentUid, Integer limit) {
    ensureAdmin(currentUid);
    int max = limit == null || limit <= 0 ? 12 : Math.min(limit, 50);
    Deque<String> refs = userTaskRefs.getOrDefault(currentUid, new ArrayDeque<>());
    List<Map<String, Object>> out = new ArrayList<>();
    int count = 0;
    for (String taskId : refs) {
      AsyncTaskRecord record = asyncTasks.get(taskId);
      if (record == null) {
        continue;
      }
      out.add(record.snapshot());
      count++;
      if (count >= max) {
        break;
      }
    }
    return out;
  }

  @Override
  public Map<String, Object> getTask(Integer currentUid, String taskId) {
    ensureAdmin(currentUid);
    String safeTaskId = trimToNull(taskId);
    if (safeTaskId == null) {
      throw new YjdjBizEx(400, "缺少 taskId");
    }
    AsyncTaskRecord record = asyncTasks.get(safeTaskId);
    if (record == null || record.uid != currentUid) {
      throw new YjdjBizEx(404, "task not found");
    }
    return record.snapshot();
  }

  @Override
  public Map<String, Object> retryTask(Integer currentUid, String taskId) {
    ensureAdmin(currentUid);
    String safeTaskId = trimToNull(taskId);
    if (safeTaskId == null) {
      throw new YjdjBizEx(400, "缺少 taskId");
    }
    AsyncTaskRecord record = asyncTasks.get(safeTaskId);
    if (record == null || record.uid != currentUid) {
      throw new YjdjBizEx(404, "task not found");
    }
    if (record.retryPayload == null || record.retryPayload.isEmpty()) {
      throw new YjdjBizEx(400, "current task has no retry payload");
    }
    return createTask(currentUid, record.action, record.retryPayload);
  }

  @Override
  @Transactional
  public Map<String, Object> addClass(
    Integer currentUid,
    Integer hid,
    Integer cateId,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType,
    List<String> cidList
  ) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeCateId = safePositiveInt(cateId, "missing required parameters");
    Set<String> needSet = normalizeCidSet(cidList);
    if (needSet.isEmpty()) {
      throw new YjdjBizEx(400, "missing required parameters");
    }

    int safeInterfaceType = normalizeInterfaceType(interfaceType);
    PricingPlan pricingPlan = buildPricingPlan(addMode, addCode, addPlus);
    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);

    List<Map<String, Object>> target = new ArrayList<>();
    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (!cid.isEmpty() && needSet.contains(cid)) {
        target.add(item);
      }
    }
    if (target.isEmpty()) {
      throw new YjdjBizEx(400, "no matched remote goods");
    }

    int maxSort = queryMaxSort();
    String now = nowText();
    int okNum = 0;
    int errorNum = 0;
    int index = 0;
    String firstError = null;

    for (Map<String, Object> item : target) {
      index++;
      String remoteCid = trimToEmpty(item.get("cid"));
      if (remoteCid.isEmpty()) {
        errorNum++;
        continue;
      }

      String remoteName = trimToEmpty(item.get("name"));
      String remoteContent = text(item.get("content"));
      double remotePrice = toDouble(item.get("price"), 0D);
      double newPrice = calcPriceByPlan(remotePrice, pricingPlan);
      int nowSort = maxSort + index;

      try {
        insertClassRow(nowSort, remoteName, remoteCid, newPrice, safeHid, remoteContent, now, safeCateId);
        okNum++;
      } catch (Exception ex) {
        String reason = normalizeInsertError(ex);
        if (firstError == null) {
          firstError = reason;
        }
        log.warn("yjdj addClass insert failed: hid={}, cid={}, reason={}", safeHid, remoteCid, reason);
        errorNum++;
      }
    }

    if (okNum <= 0 && errorNum > 0) {
      throw new YjdjBizEx(500, firstError == null ? "write failed" : firstError);
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "add class done");
    out.put("okNum", okNum);
    out.put("errorNum", errorNum);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> updatePrice(
    Integer currentUid,
    Integer hid,
    String addMode,
    Double addCode,
    Double addPlus,
    Integer interfaceType
  ) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(interfaceType);
    PricingPlan pricingPlan = buildPricingPlan(addMode, addCode, addPlus);

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Set<String> localSet = loadLocalCidSet(safeHid);

    int okNum = 0;
    int errorNum = 0;
    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (cid.isEmpty() || !localSet.contains(cid)) {
        continue;
      }

      double oldPrice = toDouble(item.get("price"), 0D);
      double newPrice = calcPriceByPlan(oldPrice, pricingPlan);
      try {
        jdbc.update(
          "UPDATE qingka_wangke_class SET price=? WHERE docking=? AND noun=?",
          newPrice,
          String.valueOf(safeHid),
          cid
        );
        okNum++;
      } catch (Exception ignored) {
        errorNum++;
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "update price done");
    out.put("okNum", okNum);
    out.put("errorNum", errorNum);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> updateContent(Integer currentUid, Integer hid, Integer interfaceType) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(interfaceType);

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Set<String> localSet = loadLocalCidSet(safeHid);

    int updatedCount = 0;
    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (cid.isEmpty() || !localSet.contains(cid)) {
        continue;
      }
      String content = text(item.get("content"));
      try {
        jdbc.update(
          "UPDATE qingka_wangke_class SET content=? WHERE docking=? AND noun=?",
          content,
          String.valueOf(safeHid),
          cid
        );
        updatedCount++;
      } catch (Exception ignored) {
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "update content done");
    out.put("updatedCount", updatedCount);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> updateName(Integer currentUid, Integer hid, Integer interfaceType) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(interfaceType);

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Set<String> localSet = loadLocalCidSet(safeHid);

    int updatedCount = 0;
    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (cid.isEmpty() || !localSet.contains(cid)) {
        continue;
      }
      String name = text(item.get("name"));
      try {
        jdbc.update(
          "UPDATE qingka_wangke_class SET name=? WHERE docking=? AND noun=?",
          name,
          String.valueOf(safeHid),
          cid
        );
        updatedCount++;
      } catch (Exception ignored) {
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "update name done");
    out.put("updatedCount", updatedCount);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> checkBalance(Integer currentUid, Integer hid) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);

    String balanceText;
    if (isTaishanHuoyuan(huoyuan)) {
      balanceText = checkTaishanBalance(huoyuan);
    } else if (isBaitanHuoyuan(huoyuan)) {
      balanceText = checkBaitanBalance(huoyuan);
    } else {
      balanceText = checkLegacyBalance(huoyuan);
    }
    if (balanceText.isEmpty()) {
      throw new YjdjBizEx(500, "check balance failed");
    }

    String now = nowText();
    jdbc.update(
      "UPDATE qingka_wangke_huoyuan SET money=?, endtime=? WHERE hid=? LIMIT 1",
      balanceText,
      now,
      safeHid
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "check balance success");
    out.put("balance", balanceText);
    out.put("name", text(huoyuan.get("name")));
    return out;
  }

  private String checkLegacyBalance(Map<String, Object> huoyuan) {
    String url = joinUrl(huoyuan.get("url"), "/api.php?act=getmoney");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", text(huoyuan.get("user")));
    form.put("key", text(huoyuan.get("pass")));

    Map<String, Object> resp = gatewayHttpClient.postForm(url, form, null);
    Object balanceObj = resp.get("money");
    if (balanceObj == null) {
      Map<String, Object> dataObj = toMap(resp.get("data"));
      balanceObj = dataObj.get("money");
    }
    return normalizeMoneyCandidate(balanceObj);
  }

  private String checkTaishanBalance(Map<String, Object> huoyuan) {
    String baseUrl = trimToEmpty(huoyuan.get("url"));
    String admin = trimToEmpty(huoyuan.get("user"));
    String pass = trimToEmpty(huoyuan.get("pass"));
    if (admin.isEmpty()) {
      admin = pass;
    }
    String token = trimToEmpty(huoyuan.get("token"));
    if (token.isEmpty()) {
      token = pass;
    }

    String primaryUrl = joinUrl(normalizeTaishanBaseUrl(baseUrl), "get_userrow");
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("admin", admin);
    payload.put("token", token);

    Map<String, Object> resp = gatewayHttpClient.postJson(primaryUrl, payload, taishanAuthHeaders(token));
    String balance = extractTaishanBalance(resp);
    if (!balance.isEmpty()) {
      return balance;
    }

    String fallbackUrl = joinUrl(baseUrl, "/sxdk/api.php?act=get_userrow");
    resp = gatewayHttpClient.postForm(fallbackUrl, Map.of(), taishanAuthHeaders(token));
    balance = extractTaishanBalance(resp);
    if (!balance.isEmpty()) {
      return balance;
    }

    throw new YjdjBizEx(500, "check taishan balance failed: " + remoteErrorText(resp));
  }

  private String checkBaitanBalance(Map<String, Object> huoyuan) {
    String baseUrl = normalizeBaitanBaseUrl(trimToEmpty(huoyuan.get("url")));
    String token = firstNonEmpty(huoyuan.get("token"), huoyuan.get("pass"));
    Map<String, String> headers = taishanAuthHeaders(token);
    Map<String, Object> lastResp = null;

    for (String action : BAITAN_BALANCE_ACTIONS) {
      String url = joinUrl(baseUrl, action);
      Map<String, Object> resp = gatewayHttpClient.postJson(url, Map.of(), headers);
      lastResp = resp;
      String money = extractTaishanBalance(resp);
      if (!money.isEmpty()) {
        return money;
      }
    }

    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", firstNonEmpty(huoyuan.get("user"), huoyuan.get("uid")));
    form.put("key", firstNonEmpty(huoyuan.get("pass"), huoyuan.get("token")));

    Map<String, Object> respMoney = gatewayHttpClient.postForm(
      joinUrl(huoyuan.get("url"), "/api.php?act=money"),
      form,
      null
    );
    String money = extractTaishanBalance(respMoney);
    if (!money.isEmpty()) {
      return money;
    }

    Map<String, Object> respGetMoney = gatewayHttpClient.postForm(
      joinUrl(huoyuan.get("url"), "/api.php?act=getmoney"),
      form,
      null
    );
    money = extractTaishanBalance(respGetMoney);
    if (!money.isEmpty()) {
      return money;
    }

    if (lastResp == null || lastResp.isEmpty()) {
      lastResp = respGetMoney;
    }
    throw new YjdjBizEx(500, "check baitan balance failed: " + remoteErrorText(lastResp));
  }

  private boolean isTaishanHuoyuan(Map<String, Object> huoyuan) {
    String pt = trimToEmpty(huoyuan.get("pt")).toLowerCase(Locale.ROOT);
    return pt.contains("taishan");
  }

  private boolean isBaitanHuoyuan(Map<String, Object> huoyuan) {
    String pt = trimToEmpty(huoyuan.get("pt")).toLowerCase(Locale.ROOT);
    return pt.contains("baitan") || pt.contains("摆摊");
  }

  private Map<String, String> taishanAuthHeaders(String token) {
    Map<String, String> headers = new LinkedHashMap<>();
    String safeToken = trimToEmpty(token);
    if (safeToken.isEmpty()) {
      return headers;
    }
    headers.put("token", safeToken);
    headers.put("Token", safeToken);
    headers.put("Authorization", "Bearer " + safeToken);
    return headers;
  }

  private String normalizeTaishanBaseUrl(String rawUrl) {
    String out = trimToEmpty(rawUrl);
    if (out.isEmpty()) {
      return out;
    }
    String lower = out.toLowerCase(Locale.ROOT);
    if (lower.endsWith("/copilot")) {
      return out + "/";
    }
    if (lower.contains("/copilot/")) {
      return out.endsWith("/") ? out : out + "/";
    }
    return (out.endsWith("/") ? out : out + "/") + "copilot/";
  }

  private String normalizeBaitanBaseUrl(String rawUrl) {
    String out = trimToEmpty(rawUrl);
    if (out.isEmpty()) {
      return out;
    }
    String lower = out.toLowerCase(Locale.ROOT);
    if (lower.contains("/api/v2")) {
      return out.endsWith("/") ? out : out + "/";
    }
    return (out.endsWith("/") ? out : out + "/") + "prod-api/api/v2/";
  }

  private String extractTaishanBalance(Map<String, Object> resp) {
    if (resp == null || resp.isEmpty()) {
      return "";
    }
    String direct = extractBalanceFromMap(resp);
    if (!direct.isEmpty()) {
      return direct;
    }
    Map<String, Object> data = toMap(resp.get("data"));
    direct = extractBalanceFromMap(data);
    if (!direct.isEmpty()) {
      return direct;
    }
    Map<String, Object> nested = toMap(data.get("data"));
    direct = extractBalanceFromMap(nested);
    if (!direct.isEmpty()) {
      return direct;
    }

    String message = firstNonBlank(
      resp.get("msg"),
      resp.get("message"),
      data.get("msg"),
      data.get("message"),
      nested.get("msg"),
      nested.get("message"),
      resp.get("rawBody")
    );
    return extractMoneyFromMessage(message);
  }

  private String extractBalanceFromMap(Map<String, Object> source) {
    if (source == null || source.isEmpty()) {
      return "";
    }
    String[] keys = { "money", "balance", "yue", "amount" };
    for (String key : keys) {
      String out = normalizeMoneyCandidate(source.get(key));
      if (!out.isEmpty()) {
        return out;
      }
    }
    return "";
  }

  private String normalizeMoneyCandidate(Object source) {
    String text = trimToEmpty(source).replace(",", "");
    if (text.isEmpty()) {
      return "";
    }
    try {
      BigDecimal amount = new BigDecimal(text);
      return amount.stripTrailingZeros().toPlainString();
    } catch (Exception ignored) {
      return extractMoneyFromMessage(text);
    }
  }

  private String extractMoneyFromMessage(String message) {
    String text = trimToEmpty(message);
    if (text.isEmpty()) {
      return "";
    }

    String target = text;
    String lower = text.toLowerCase(Locale.ROOT);
    int idx = lower.indexOf("余额");
    if (idx < 0) idx = lower.indexOf("balance");
    if (idx < 0) idx = lower.indexOf("money");
    if (idx >= 0 && idx < text.length()) {
      target = text.substring(idx);
    }

    Matcher matcher = MONEY_PATTERN.matcher(target);
    if (!matcher.find()) {
      return "";
    }
    try {
      BigDecimal amount = new BigDecimal(matcher.group(1));
      return amount.stripTrailingZeros().toPlainString();
    } catch (Exception ignored) {
      return "";
    }
  }

  private String firstNonBlank(Object... values) {
    if (values == null || values.length == 0) {
      return "";
    }
    for (Object value : values) {
      String text = trimToEmpty(value);
      if (!text.isEmpty()) {
        return text;
      }
    }
    return "";
  }

  @Override
  @Transactional
  public Map<String, Object> replaceKeyword(Integer currentUid, Integer hid, String oldKeyword, String newKeyword) {
    ensureAdmin(currentUid);
    int safeHid = safePositiveInt(hid, "missing required parameters");
    String oldKw = trimToNull(oldKeyword);
    if (oldKw == null) {
      throw new YjdjBizEx(400, "old keyword is required");
    }
    String newKw = newKeyword == null ? "" : newKeyword;

    int updated = jdbc.update(
      "UPDATE qingka_wangke_class SET name = REPLACE(name, ?, ?) WHERE docking = ?",
      oldKw,
      newKw,
      String.valueOf(safeHid)
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "replace keyword success");
    out.put("updatedCount", updated);
    return out;
  }

  private void executeTask(AsyncTaskRecord task) {
    try {
      if ("addClass".equals(task.action)) {
        executeAddClassTask(task);
        return;
      }
      if ("updatePrice".equals(task.action)) {
        executeUpdatePriceTask(task);
        return;
      }
      if ("updateContent".equals(task.action)) {
        executeUpdateContentTask(task);
        return;
      }
      task.finishFailed("unsupported task action");
    } catch (Exception ex) {
      task.finishFailed(trimToNull(ex.getMessage()) == null ? "task execute failed" : ex.getMessage());
    }
  }

  private void executeAddClassTask(AsyncTaskRecord task) {
    Map<String, Object> payload = task.payload;
    int safeHid = safePositiveInt(toInt(payload.get("hid"), 0), "missing required parameters");
    int safeCateId = safePositiveInt(toInt(payload.get("cateId"), 0), "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(toInt(payload.get("interfaceType"), 1));
    Set<String> needSet = normalizeCidSet(toStringList(payload.get("list")));
    if (needSet.isEmpty()) {
      throw new YjdjBizEx(400, "please select undocked items");
    }

    PricingPlan pricingPlan =
      buildPricingPlan(
        trimToEmpty(payload.get("addMode")),
        toDouble(payload.get("addCode"), 0D),
        toDouble(payload.get("addPlus"), 0D)
      );

    task.start("running", needSet.size());

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Map<String, Map<String, Object>> remoteByCid = mapRemoteByCid(remoteData);
    Set<String> localSet = loadLocalCidSet(safeHid);
    int maxSort = queryMaxSort();
    String now = nowText();

    int index = 0;
    for (String cid : needSet) {
      index++;
      Map<String, Object> item = remoteByCid.get(cid);
      if (item == null) {
        task.stepFailure(cid, "娑撳﹥鐖堕弮鐘愁劃CID");
        continue;
      }
      if (localSet.contains(cid)) {
        task.stepFailure(cid, "already docked");
        continue;
      }

      String remoteName = trimToEmpty(item.get("name"));
      String remoteContent = text(item.get("content"));
      double remotePrice = toDouble(item.get("price"), 0D);
      double newPrice = calcPriceByPlan(remotePrice, pricingPlan);
      int nowSort = maxSort + index;

      try {
        insertClassRow(nowSort, remoteName, cid, newPrice, safeHid, remoteContent, now, safeCateId);
        task.stepSuccess();
      } catch (Exception ex) {
        String reason = normalizeInsertError(ex);
        log.warn("yjdj addClass task insert failed: taskId={}, hid={}, cid={}, reason={}", task.id, safeHid, cid, reason);
        task.stepFailure(cid, reason);
      }
    }

    if (task.failCount > 0) {
      Map<String, Object> retryPayload = new LinkedHashMap<>(payload);
      retryPayload.put("list", task.failedCidList());
      task.retryPayload = retryPayload;
      task.finishFailed("批量新增完成，成功 " + task.successCount + "，失败 " + task.failCount);
    } else {
      task.finishSuccess("批量新增完成，成功 " + task.successCount);
    }
  }
  private void executeUpdatePriceTask(AsyncTaskRecord task) {
    Map<String, Object> payload = task.payload;
    int safeHid = safePositiveInt(toInt(payload.get("hid"), 0), "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(toInt(payload.get("interfaceType"), 1));

    PricingPlan pricingPlan =
      buildPricingPlan(
        trimToEmpty(payload.get("addMode")),
        toDouble(payload.get("addCode"), 0D),
        toDouble(payload.get("addPlus"), 0D)
      );

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Map<String, Map<String, Object>> localMap = loadLocalDockMap(safeHid);
    Set<String> includeSet = normalizeCidSet(toStringList(payload.get("list")));
    boolean hasInclude = !includeSet.isEmpty();
    List<Map<String, Object>> targets = new ArrayList<>();

    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (!cid.isEmpty() && localMap.containsKey(cid) && (!hasInclude || includeSet.contains(cid))) {
        targets.add(item);
      }
    }

    task.start("running", targets.size());
    if (targets.isEmpty()) {
      task.finishSuccess("nothing to update price");
      return;
    }

    for (Map<String, Object> item : targets) {
      String cid = trimToEmpty(item.get("cid"));
      Map<String, Object> local = localMap.get(cid);
      double oldPrice = toDouble(item.get("price"), 0D);
      double newPrice = calcPriceByPlan(oldPrice, pricingPlan);
      double localPrice = toDouble(local == null ? null : local.get("price"), Double.NaN);
      if (Double.isFinite(localPrice) && Math.abs(localPrice - newPrice) < 0.0001D) {
        task.stepSuccess();
        continue;
      }
      try {
        jdbc.update(
          "UPDATE qingka_wangke_class SET price=? WHERE docking=? AND noun=?",
          newPrice,
          String.valueOf(safeHid),
          cid
        );
        task.stepSuccess();
      } catch (Exception ex) {
        task.stepFailure(cid, "write failed");
      }
    }

    if (task.failCount > 0) {
      Map<String, Object> retryPayload = new LinkedHashMap<>(payload);
      retryPayload.put("list", task.failedCidList());
      task.retryPayload = retryPayload;
      task.finishFailed("更新价格完成，成功 " + task.successCount + "，失败 " + task.failCount);
    } else {
      task.finishSuccess("更新价格完成，成功 " + task.successCount);
    }
  }

  private void executeUpdateContentTask(AsyncTaskRecord task) {
    Map<String, Object> payload = task.payload;
    int safeHid = safePositiveInt(toInt(payload.get("hid"), 0), "missing required parameters");
    int safeInterfaceType = normalizeInterfaceType(toInt(payload.get("interfaceType"), 1));

    Map<String, Object> huoyuan = getHuoyuanByHid(safeHid);
    List<Map<String, Object>> remoteData = getRemoteClassForWrite(huoyuan, safeHid, safeInterfaceType);
    Map<String, Map<String, Object>> localMap = loadLocalDockMap(safeHid);
    Set<String> includeSet = normalizeCidSet(toStringList(payload.get("list")));
    boolean hasInclude = !includeSet.isEmpty();
    List<Map<String, Object>> targets = new ArrayList<>();

    for (Map<String, Object> item : remoteData) {
      String cid = trimToEmpty(item.get("cid"));
      if (!cid.isEmpty() && localMap.containsKey(cid) && (!hasInclude || includeSet.contains(cid))) {
        targets.add(item);
      }
    }

    task.start("running", targets.size());
    if (targets.isEmpty()) {
      task.finishSuccess("nothing to update content");
      return;
    }

    for (Map<String, Object> item : targets) {
      String cid = trimToEmpty(item.get("cid"));
      String content = text(item.get("content"));
      Map<String, Object> local = localMap.get(cid);
      String localContent = text(local == null ? null : local.get("content"));
      if (localContent.equals(content)) {
        task.stepSuccess();
        continue;
      }
      try {
        jdbc.update(
          "UPDATE qingka_wangke_class SET content=? WHERE docking=? AND noun=?",
          content,
          String.valueOf(safeHid),
          cid
        );
        task.stepSuccess();
      } catch (Exception ex) {
        task.stepFailure(cid, "write failed");
      }
    }

    if (task.failCount > 0) {
      Map<String, Object> retryPayload = new LinkedHashMap<>(payload);
      retryPayload.put("list", task.failedCidList());
      task.retryPayload = retryPayload;
      task.finishFailed("更新内容完成，成功 " + task.successCount + "，失败 " + task.failCount);
    } else {
      task.finishSuccess("更新内容完成，成功 " + task.successCount);
    }
  }

  private PricingPlan buildPricingPlan(String addMode, Double addCode, Double addPlus) {
    String mode = trimToEmpty(addMode);
    if (!"1".equals(mode) && !"2".equals(mode) && !"3".equals(mode)) {
      mode = "2";
    }
    double code = addCode == null ? 0D : addCode;
    double plus = addPlus == null ? 0D : addPlus;
    return new PricingPlan(mode, code, plus);
  }

  private double calcPriceByPlan(double basePrice, PricingPlan plan) {
    if (plan == null) {
      return round2(basePrice);
    }
    return applyPriceRule(basePrice, plan.mode, plan.code, plan.plus);
  }

  private double applyPriceRule(double price, String mode, double code, double plus) {
    if ("1".equals(mode)) {
      return round2(price + code);
    }
    if ("3".equals(mode)) {
      return round2(price * code + plus);
    }
    return round2(price * code);
  }

  private Map<String, Map<String, Object>> mapRemoteByCid(List<Map<String, Object>> remoteData) {
    Map<String, Map<String, Object>> map = new LinkedHashMap<>();
    for (Map<String, Object> row : remoteData) {
      String cid = trimToEmpty(row.get("cid"));
      if (!cid.isEmpty()) {
        map.put(cid, row);
      }
    }
    return map;
  }

  private List<String> toStringList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }
    Set<String> unique = new LinkedHashSet<>();
    if (raw instanceof List<?> list) {
      for (Object item : list) {
        String value = trimToNull(item);
        if (value != null) {
          unique.add(value);
        }
      }
      return new ArrayList<>(unique);
    }
    String text = trimToNull(raw);
    if (text == null) {
      return new ArrayList<>();
    }
    for (String part : text.split("[,，\\s]+")) {
      String value = trimToNull(part);
      if (value != null) {
        unique.add(value);
      }
    }
    return new ArrayList<>(unique);
  }

  private void appendTaskRef(int uid, String taskId) {
    userTaskRefs.compute(
      uid,
      (key, deque) -> {
        Deque<String> ref = deque == null ? new ArrayDeque<>() : deque;
        ref.addFirst(taskId);
        while (ref.size() > TASK_KEEP_LIMIT) {
          String last = ref.removeLast();
          asyncTasks.remove(last);
        }
        return ref;
      }
    );
  }

  private List<Map<String, Object>> getRemoteClassForWrite(
    Map<String, Object> huoyuan,
    int hid,
    int interfaceType
  ) {
    String classKey = keyRemoteClass(hid, interfaceType);
    CacheEntry<List<Map<String, Object>>> classEntry = getCache(remoteClassCache, classKey);
    if (classEntry == null) {
      classEntry = putCache(remoteClassCache, classKey, fetchRemoteClass(huoyuan, interfaceType));
    } else if (needPatchCategoryName(classEntry.value(), interfaceType)) {
      classEntry = putCache(remoteClassCache, classKey, patchCategoryName(classEntry.value(), interfaceType));
    }
    return classEntry == null ? Collections.emptyList() : classEntry.value();
  }

  private List<Map<String, Object>> fetchRemoteClass(Map<String, Object> huoyuan, int interfaceType) {
    String url = joinUrl(huoyuan.get("url"), "/api.php?act=getclass");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", text(huoyuan.get("user")));
    form.put("key", text(huoyuan.get("pass")));
    form.put("interfaceType", interfaceType);

    Map<String, Object> resp = gatewayHttpClient.postForm(url, form, null);
    if (!isRemoteSuccess(resp.get("code"))) {
      throw new YjdjBizEx(500, "获取上游商品失败: " + remoteErrorText(resp));
    }

    Object dataObj = resp.get("data");
    if (!(dataObj instanceof List<?> || dataObj instanceof String)) {
      throw new YjdjBizEx(500, "remote class api data format invalid");
    }
    List<Map<String, Object>> rows = toMapList(dataObj);
    return patchCategoryName(rows, interfaceType);
  }

  private List<Map<String, Object>> fetchRemoteCate(Map<String, Object> huoyuan, int interfaceType) {
    if (interfaceType != 3 && interfaceType != 4) {
      return new ArrayList<>();
    }

    String url;
    Map<String, Object> form = new LinkedHashMap<>();
    if (interfaceType == 3) {
      url = joinUrl(huoyuan.get("url"), "/api.php?act=getcate");
      form.put("uid", text(huoyuan.get("user")));
      form.put("key", text(huoyuan.get("pass")));
    } else {
      url = joinUrl(huoyuan.get("url"), "/api/getcate");
      form.put("token", text(huoyuan.get("pass")));
    }

    Map<String, Object> resp = gatewayHttpClient.postForm(url, form, null);
    if (!isRemoteSuccess(resp.get("code"))) {
      return new ArrayList<>();
    }
    return toMapList(resp.get("data"));
  }

  private List<Map<String, Object>> enrichWithLocalDock(
    List<Map<String, Object>> remoteData,
    int hid,
    int interfaceType
  ) {
    Map<String, Map<String, Object>> localMap = loadLocalDockMap(hid);
    List<Map<String, Object>> out = new ArrayList<>();

    for (Map<String, Object> src : remoteData) {
      Map<String, Object> row = new LinkedHashMap<>(src);
      String cid = trimToEmpty(row.get("cid"));
      Map<String, Object> local = cid.isEmpty() ? null : localMap.get(cid);

      if (local != null) {
        row.put("has", true);
        row.put("localPrice", local.get("price"));
      } else {
        row.put("has", false);
        row.put("localPrice", null);
      }

      if ((interfaceType == 5 || interfaceType == 6) && trimToNull(row.get("fenleiname")) == null) {
        String categoryName = trimToNull(row.get("category_name"));
        if (categoryName != null) {
          row.put("fenleiname", categoryName);
        }
      }
      out.add(row);
    }
    return out;
  }

  private Map<String, Map<String, Object>> loadLocalDockMap(int hid) {
    List<Map<String, Object>> rows = jdbc.queryForList(
      "SELECT noun,price,name,content FROM qingka_wangke_class WHERE docking=?",
      String.valueOf(hid)
    );
    Map<String, Map<String, Object>> map = new LinkedHashMap<>();
    for (Map<String, Object> row : rows) {
      String noun = trimToEmpty(row.get("noun"));
      if (!noun.isEmpty()) {
        map.put(noun, row);
      }
    }
    return map;
  }

  private Set<String> loadLocalCidSet(int hid) {
    List<Map<String, Object>> rows = jdbc.queryForList(
      "SELECT noun FROM qingka_wangke_class WHERE docking=?",
      String.valueOf(hid)
    );
    Set<String> set = new LinkedHashSet<>();
    for (Map<String, Object> row : rows) {
      String noun = trimToEmpty(row.get("noun"));
      if (!noun.isEmpty()) {
        set.add(noun);
      }
    }
    return set;
  }

  private Map<String, Object> getHuoyuanByHid(int hid) {
    List<Map<String, Object>> rows = jdbc.queryForList(
      "SELECT * FROM qingka_wangke_huoyuan WHERE hid=? LIMIT 1",
      hid
    );
    if (rows.isEmpty()) {
      throw new YjdjBizEx(404, "huoyuan not found");
    }
    return normalizeHuoyuanRow(rows.get(0));
  }

  private List<Map<String, Object>> queryHuoyuanRows() {
    List<String> sqlList = List.of(
      "SELECT * FROM `qingka_wangke_huoyuan` ORDER BY `hid` ASC",
      "SELECT * FROM qingka_wangke_huoyuan ORDER BY hid ASC",
      "SELECT * FROM qingka_wangke_huoyuan"
    );
    for (String sql : sqlList) {
      try {
        return jdbc.queryForList(sql);
      } catch (Exception ignored) {
      }
    }
    throw new YjdjBizEx(500, "query huoyuan failed");
  }

  private List<Map<String, Object>> queryFenleiRows() {
    List<String> sqlList = List.of(
      "SELECT `id`,`name` FROM `qingka_wangke_fenlei` WHERE `status`='1' ORDER BY `sort` ASC",
      "SELECT id,name FROM qingka_wangke_fenlei WHERE status='1' ORDER BY sort ASC",
      "SELECT `id`,`name` FROM `qingka_wangke_fenlei` WHERE `status`='1' ORDER BY `id` ASC",
      "SELECT id,name FROM qingka_wangke_fenlei WHERE status='1' ORDER BY id ASC",
      "SELECT `id`,`name` FROM `qingka_wangke_fenlei` ORDER BY `sort` ASC",
      "SELECT id,name FROM qingka_wangke_fenlei ORDER BY sort ASC",
      "SELECT `id`,`name` FROM `qingka_wangke_fenlei` ORDER BY `id` ASC",
      "SELECT id,name FROM qingka_wangke_fenlei ORDER BY id ASC"
    );
    for (String sql : sqlList) {
      try {
        return jdbc.queryForList(sql);
      } catch (Exception ignored) {
      }
    }
    throw new YjdjBizEx(500, "query fenlei failed");
  }

  private int queryMaxFenleiId() {
    try {
      Object raw = jdbc.queryForObject("SELECT MAX(id) FROM qingka_wangke_fenlei", Object.class);
      return toInt(raw, 0);
    } catch (Exception ignored) {
      return 0;
    }
  }

  private int queryFenleiIdByName(String name) {
    try {
      Object raw = jdbc.queryForObject(
        "SELECT id FROM qingka_wangke_fenlei WHERE name = ? ORDER BY id DESC LIMIT 1",
        Object.class,
        name
      );
      return toInt(raw, 0);
    } catch (Exception ignored) {
      return 0;
    }
  }

  private FenleiColumns detectFenleiColumns() {
    return new FenleiColumns(
      hasFenleiColumn("top_sort"),
      hasFenleiColumn("tj_expires_at"),
      hasFenleiColumn("tags_json")
    );
  }

  private boolean hasFenleiColumn(String columnName) {
    try {
      Integer count = jdbc.queryForObject(
        "SELECT COUNT(*) FROM information_schema.COLUMNS "
          + "WHERE TABLE_SCHEMA = DATABASE() "
          + "AND TABLE_NAME = 'qingka_wangke_fenlei' "
          + "AND COLUMN_NAME = ?",
        Integer.class,
        columnName
      );
      return count != null && count > 0;
    } catch (Exception ignored) {
      return false;
    }
  }

  private Map<String, Object> normalizeHuoyuanRow(Map<String, Object> src) {
    Map<String, Object> row = src == null ? new LinkedHashMap<>() : new LinkedHashMap<>(src);
    String user = firstNonEmpty(row.get("user"), row.get("uid"), row.get("username"), row.get("account"));
    String pass = firstNonEmpty(row.get("pass"), row.get("key"), row.get("password"), row.get("token"));

    if (trimToNull(user) != null) {
      row.put("user", user);
    }
    if (trimToNull(pass) != null) {
      row.put("pass", pass);
    }
    return row;
  }

  private String firstNonEmpty(Object... values) {
    if (values == null || values.length == 0) {
      return null;
    }
    for (Object value : values) {
      String text = trimToNull(value);
      if (text != null) {
        return text;
      }
    }
    return null;
  }

  private int queryMaxSort() {
    try {
      Object raw = jdbc.queryForObject(
        "SELECT sort FROM qingka_wangke_class ORDER BY sort DESC LIMIT 1",
        Object.class
      );
      return toInt(raw, 0);
    } catch (EmptyResultDataAccessException ex) {
      return 0;
    } catch (Exception ex) {
      return 0;
    }
  }

  private List<Map<String, Object>> patchCategoryName(List<Map<String, Object>> rows, int interfaceType) {
    if (interfaceType != 5 && interfaceType != 6) {
      return deepCopyMapList(rows);
    }
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> src : rows) {
      Map<String, Object> row = new LinkedHashMap<>(src);
      if (trimToNull(row.get("fenleiname")) == null) {
        String categoryName = trimToNull(row.get("category_name"));
        if (categoryName != null) {
          row.put("fenleiname", categoryName);
        }
      }
      out.add(row);
    }
    return out;
  }

  private boolean needPatchCategoryName(List<Map<String, Object>> rows, int interfaceType) {
    if (interfaceType != 5 && interfaceType != 6) {
      return false;
    }
    for (Map<String, Object> row : rows) {
      if (trimToNull(row.get("fenleiname")) == null && trimToNull(row.get("category_name")) != null) {
        return true;
      }
    }
    return false;
  }

  private String keyRemoteClass(int hid, int interfaceType) {
    return "remote_class_" + hid + "_" + interfaceType;
  }

  private String keyRemoteCate(int hid, int interfaceType) {
    return "remote_cate_" + hid + "_" + interfaceType;
  }

  private <T> CacheEntry<T> getCache(Map<String, CacheEntry<T>> cache, String key) {
    CacheEntry<T> entry = cache.get(key);
    if (entry == null) {
      return null;
    }
    if (entry.expired()) {
      cache.remove(key);
      return null;
    }
    return entry;
  }

  private <T> CacheEntry<T> putCache(Map<String, CacheEntry<T>> cache, String key, T value) {
    long now = System.currentTimeMillis();
    CacheEntry<T> entry = new CacheEntry<>(value, now + REMOTE_CACHE_TTL_MS, now);
    cache.put(key, entry);
    return entry;
  }

  private String joinUrl(Object baseRaw, String path) {
    String base = trimToNull(baseRaw);
    if (base == null) {
      throw new YjdjBizEx(400, "huoyuan url is empty");
    }
    if (!base.toLowerCase(Locale.ROOT).startsWith("http://") && !base.toLowerCase(Locale.ROOT).startsWith("https://")) {
      base = "http://" + base;
    }
    if (path == null || path.isBlank()) {
      return base;
    }
    if (base.endsWith("/") && path.startsWith("/")) {
      return base + path.substring(1);
    }
    if (!base.endsWith("/") && !path.startsWith("/")) {
      return base + "/" + path;
    }
    return base + path;
  }

  private void insertClassRow(
    int sort,
    String name,
    String cid,
    double price,
    int hid,
    String content,
    String addtime,
    int cateId
  ) {
    List<String> columnList = new ArrayList<>();
    List<Object> valueList = new ArrayList<>();

    columnList.add("sort");
    valueList.add(sort);
    columnList.add("name");
    valueList.add(name);
    columnList.add("getnoun");
    valueList.add(cid);
    columnList.add("noun");
    valueList.add(cid);
    columnList.add("price");
    valueList.add(price);
    columnList.add("queryplat");
    valueList.add(String.valueOf(hid));
    columnList.add("docking");
    valueList.add(String.valueOf(hid));
    columnList.add("content");
    valueList.add(content);
    columnList.add("addtime");
    valueList.add(addtime);
    columnList.add("status");
    valueList.add("1");
    columnList.add("fenlei");
    valueList.add(String.valueOf(cateId));
    columnList.add("yunsuan");
    valueList.add("*");

    String placeholders = columnList.stream().map(col -> "?").collect(Collectors.joining(","));
    String sql =
      "INSERT INTO qingka_wangke_class (" + String.join(",", columnList) + ") VALUES (" + placeholders + ")";
    jdbc.update(sql, valueList.toArray());
  }

  private String normalizeInsertError(Exception ex) {
    String msg = trimToNull(ex == null ? null : ex.getMessage());
    if (msg == null) {
      return "write failed";
    }
    String lower = msg.toLowerCase(Locale.ROOT);
    if (lower.contains("data too long for column")) {
      return "write failed: data too long";
    }
    if (lower.contains("duplicate entry")) {
      return "write failed: duplicate entry";
    }
    return msg;
  }

  private double calcPrice(double remotePrice, String addMode, Double addCode) {
    double code = addCode == null ? 0D : addCode;
    if (code <= 0) {
      return round2(remotePrice);
    }
    if ("1".equals(trimToEmpty(addMode))) {
      return round2(remotePrice + code);
    }
    return round2(remotePrice * code);
  }

  private double round2(double value) {
    return Math.round(value * 100D) / 100D;
  }

  private String remoteErrorText(Map<String, Object> resp) {
    String msg = trimToNull(resp.get("msg"));
    if (msg == null) {
      msg = trimToNull(resp.get("error"));
    }
    if (msg == null) {
      msg = trimToNull(resp.get("error_message"));
    }
    if (msg == null) {
      msg = trimToNull(resp.get("rawBody"));
    }
    if (msg == null) {
      msg = "unknown";
    }
    return msg.length() > 300 ? msg.substring(0, 300) : msg;
  }

  private boolean isRemoteSuccess(Object codeRaw) {
    String code = trimToNull(codeRaw);
    if (code == null) {
      return false;
    }
    try {
      return Math.round(Double.parseDouble(code)) == 1;
    } catch (Exception ignored) {
      return "success".equalsIgnoreCase(code);
    }
  }

  private Set<String> normalizeCidSet(List<String> cidList) {
    if (cidList == null || cidList.isEmpty()) {
      return new LinkedHashSet<>();
    }
    Set<String> set = new LinkedHashSet<>();
    for (String cid : cidList) {
      String safe = trimToNull(cid);
      if (safe != null) {
        set.add(safe);
      }
    }
    return set;
  }

  private List<Map<String, Object>> deepCopyMapList(List<Map<String, Object>> src) {
    if (src == null || src.isEmpty()) {
      return new ArrayList<>();
    }
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : src) {
      out.add(new LinkedHashMap<>(row));
    }
    return out;
  }

  private List<Map<String, Object>> toMapList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }

    List<Object> sourceList;
    if (raw instanceof List<?> list) {
      sourceList = new ArrayList<>(list);
    } else {
      String text = trimToNull(raw);
      if (text == null) {
        return new ArrayList<>();
      }
      try {
        sourceList = objectMapper.readValue(text, LIST_TYPE);
      } catch (Exception ignored) {
        return new ArrayList<>();
      }
    }

    List<Map<String, Object>> out = new ArrayList<>();
    for (Object item : sourceList) {
      Map<String, Object> one = toMap(item);
      if (!one.isEmpty()) {
        out.add(one);
      }
    }
    return out;
  }

  private Map<String, Object> toMap(Object raw) {
    if (raw == null) {
      return new LinkedHashMap<>();
    }
    if (raw instanceof Map<?, ?> source) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : source.entrySet()) {
        if (entry.getKey() == null) {
          continue;
        }
        out.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      return out;
    }

    String text = trimToNull(raw);
    if (text == null) {
      return new LinkedHashMap<>();
    }
    try {
      return objectMapper.readValue(text, MAP_TYPE);
    } catch (Exception ignored) {
      return new LinkedHashMap<>();
    }
  }

  private int normalizeInterfaceType(Integer interfaceType) {
    if (interfaceType == null || interfaceType <= 0) {
      return 1;
    }
    return interfaceType;
  }

  private int safePositiveInt(Integer value, String errMsg) {
    if (value == null || value <= 0) {
      throw new YjdjBizEx(400, errMsg);
    }
    return value;
  }

  private int toInt(Object raw, int fallback) {
    String text = trimToNull(raw);
    if (text == null) {
      return fallback;
    }
    try {
      return (int) Math.round(Double.parseDouble(text));
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private double toDouble(Object raw, double fallback) {
    String text = trimToNull(raw);
    if (text == null) {
      return fallback;
    }
    try {
      return Double.parseDouble(text);
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private String trimToNull(Object raw) {
    if (raw == null) {
      return null;
    }
    String text = String.valueOf(raw).trim();
    return text.isEmpty() ? null : text;
  }

  private String trimToEmpty(Object raw) {
    String text = trimToNull(raw);
    return text == null ? "" : text;
  }

  private String text(Object raw) {
    return raw == null ? "" : String.valueOf(raw);
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private String todayText() {
    return LocalDate.now().toString();
  }

  private String formatTime(long millis) {
    return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(millis), ZoneId.systemDefault()).format(DATETIME);
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new YjdjBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!adminRoleSupport.isAdminOrSuper(uid)) {
      throw new YjdjBizEx(403, "No permission");
    }
  }

  @PreDestroy
  public void shutdownAsyncExecutor() {
    asyncTaskExecutor.shutdownNow();
  }

  private record CacheEntry<T>(T value, long expireAt, long cachedAt) {
    boolean expired() {
      return System.currentTimeMillis() > expireAt;
    }
  }

  private static class AsyncTaskRecord {
    final String id;
    final int uid;
    final String action;
    final Map<String, Object> payload;
    final String createdAt;
    volatile String status;
    volatile String message;
    volatile int total;
    volatile int processed;
    volatile int successCount;
    volatile int failCount;
    volatile String updatedAt;
    volatile String finishedAt;
    volatile Map<String, Object> retryPayload;
    final List<Map<String, Object>> failedItems = Collections.synchronizedList(new ArrayList<>());

    AsyncTaskRecord(String id, int uid, String action, Map<String, Object> payload) {
      this.id = id;
      this.uid = uid;
      this.action = action;
      this.payload = payload;
      this.createdAt = LocalDateTime.now().format(DATETIME);
      this.updatedAt = this.createdAt;
      this.finishedAt = "";
      this.status = "pending";
      this.message = "task created";
      this.total = 0;
      this.processed = 0;
      this.successCount = 0;
      this.failCount = 0;
      this.retryPayload = null;
    }

    synchronized void start(String msg, int total) {
      this.status = "running";
      this.message = msg;
      this.total = Math.max(total, 0);
      this.processed = 0;
      this.successCount = 0;
      this.failCount = 0;
      this.failedItems.clear();
      this.updatedAt = LocalDateTime.now().format(DATETIME);
    }

    synchronized void stepSuccess() {
      this.processed++;
      this.successCount++;
      this.updatedAt = LocalDateTime.now().format(DATETIME);
    }

    synchronized void stepFailure(String cid, String reason) {
      this.processed++;
      this.failCount++;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("cid", cid);
      row.put("reason", reason);
      this.failedItems.add(row);
      this.updatedAt = LocalDateTime.now().format(DATETIME);
    }

    synchronized List<String> failedCidList() {
      List<String> cids = new ArrayList<>();
      for (Map<String, Object> row : failedItems) {
        String cid = row.get("cid") == null ? "" : String.valueOf(row.get("cid")).trim();
        if (!cid.isEmpty()) {
          cids.add(cid);
        }
      }
      return cids;
    }

    synchronized void finishSuccess(String msg) {
      this.status = "success";
      this.message = msg;
      this.finishedAt = LocalDateTime.now().format(DATETIME);
      this.updatedAt = this.finishedAt;
      if (this.total == 0) {
        this.total = this.processed;
      }
    }

    synchronized void finishFailed(String msg) {
      this.status = "failed";
      this.message = msg;
      this.finishedAt = LocalDateTime.now().format(DATETIME);
      this.updatedAt = this.finishedAt;
      if (this.total == 0) {
        this.total = this.processed;
      }
    }

    synchronized Map<String, Object> snapshot() {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("id", id);
      out.put("action", action);
      out.put("status", status);
      out.put("message", message);
      out.put("total", total);
      out.put("processed", processed);
      out.put("successCount", successCount);
      out.put("failCount", failCount);
      out.put("createdAt", createdAt);
      out.put("updatedAt", updatedAt);
      out.put("finishedAt", finishedAt);
      out.put("failedItems", new ArrayList<>(failedItems));
      int percent = total <= 0 ? (("success".equals(status) || "failed".equals(status)) ? 100 : 0) : (int) Math.min(
        100,
        Math.round((processed * 100.0D) / total)
      );
      out.put("progress", percent);
      out.put("retryable", failCount > 0);
      return out;
    }
  }

  private record PricingPlan(String mode, double code, double plus) {}

  private record FenleiColumns(boolean hasTopSort, boolean hasTjExpiresAt, boolean hasTagsJson) {}
}

