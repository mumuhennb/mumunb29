package com.qingka.minimal.xtgl.sppz.hyjk.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.xtgl.sppz.hyjk.exception.HyjkBizEx;
import com.qingka.minimal.xtgl.sppz.hyjk.service.HyjkSvc;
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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglSppzHyjkSvc")
public class HyjkSvcImpl implements HyjkSvc {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final TypeReference<List<Object>> LIST_TYPE = new TypeReference<>() {};
  private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Set<String> SUPER_ROLE_KEYS = Set.of("R_SUPER", "SUPER");
  private static final Set<String> LOG_FIELDS = Set.of(
    "huoyuan_name",
    "fenlei_name",
    "platform_name",
    "action",
    "data_before",
    "data_after",
    "operator",
    "remark"
  );
  private static final Map<String, String> ACTION_TEXT_FIX_MAP = buildActionTextFixMap();
  private static final String SD_QR = "https://push.showdoc.com.cn/server/api/wechat/getQrcodeUrl";
  private static final String SD_SCAN = "https://push.showdoc.com.cn/server/api/wechat/checkOrcodeStatus";
  private static final String SD_TOKEN = "https://push.showdoc.com.cn/server/api/push/getToken";
  private static final Set<String> BASE_SECTION_FIELDS = Set.of(
    "tbms",
    "ltxgjg",
    "tskg",
    "sdurl",
    "zmsjkg",
    "tbjgkg",
    "tbsmkg",
    "tbsjmc",
    "tbztkg",
    "qzdqjg",
    "klsjkg",
    "qzkg",
    "tgkg",
    "flyskg",
    "price_mode",
    "auto_map_min_samples",
    "auto_map_min_ratio"
  );
  private static final Set<String> SOURCES_SECTION_FIELDS = Set.of(
    "hyid",
    "huoyuan_listen",
    "huoyuan_price_rate",
    "huoyuan_category_price",
    "huoyuan_price_add",
    "huoyuan_category_add",
    "huoyuan_klsj_map"
  );
  private static final Set<String> RULES_SECTION_FIELDS = Set.of(
    "skip_rule",
    "replace_rule",
    "huoyuan_category_bind",
    "add_prefix_enabled",
    "add_prefix_by_category",
    "add_prefix_rule"
  );

  private final JdbcTemplate jdbc;
  private final ObjectMapper om;
  private final HttpClient http;

  public HyjkSvcImpl(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbc = jdbcTemplate;
    this.om = objectMapper;
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
  }

  @Override
  public List<Map<String, Object>> getAllFenlei(Integer currentUid) {
    ensureAdmin(currentUid);
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,name FROM qingka_wangke_fenlei ORDER BY id ASC");
    List<Map<String, Object>> ret = new ArrayList<>();
    for (Map<String, Object> r : rows) {
      String id = fid(r.get("id"));
      if (id.isEmpty()) {
        continue;
      }
      String name = nz(trim(text(r.get("name"))), id);
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", id);
      item.put("name", name);
      ret.add(item);
    }
    return ret;
  }

  @Override
  public Map<String, Object> getHuoyuanWithFenlei(Integer currentUid) {
    ensureAdmin(currentUid);
    List<Map<String, Object>> huoyuan = jdbc.queryForList("SELECT * FROM qingka_wangke_huoyuan ORDER BY hid ASC");
    List<Map<String, Object>> fenlei = loadFenleiForHuoyuan();
    Map<String, Object> cfg = latestCfg();

    Map<String, Object> rate = asMap(cfg == null ? null : cfg.get("huoyuan_price_rate"));
    Map<String, Object> cateRate = asMap(cfg == null ? null : cfg.get("huoyuan_category_price"));
    Map<String, Object> add = asMap(cfg == null ? null : cfg.get("huoyuan_price_add"));
    Map<String, Object> cateAdd = asMap(cfg == null ? null : cfg.get("huoyuan_category_add"));
    Map<String, Object> skip = asMap(cfg == null ? null : cfg.get("skip_rule"));
    Map<String, Object> replace = asMap(cfg == null ? null : cfg.get("replace_rule"));
    Map<String, Object> klsjMap = asMap(cfg == null ? null : cfg.get("huoyuan_klsj_map"));
    Set<String> hyidSet = parseCsvSet(text(cfg == null ? null : cfg.get("hyid")));

    int klsjkg = toInt(cfg == null ? null : cfg.get("klsjkg"), 0);
    int qzkg = toInt(cfg == null ? null : cfg.get("qzkg"), 1);
    int tgkg = toInt(cfg == null ? null : cfg.get("tgkg"), 1);
    int flyskg = toInt(cfg == null ? null : cfg.get("flyskg"), 0);
    int priceMode = toInt(cfg == null ? null : cfg.get("price_mode"), 0);

    List<Map<String, Object>> data = new ArrayList<>();
    for (Map<String, Object> src : huoyuan) {
      Map<String, Object> row = new LinkedHashMap<>(src);
      String hid = fid(row.get("hid"));
      row.put("fenlei_list", fenlei);
      row.put("huoyuan_listen", hyidSet.contains(hid) ? 1 : 0);
      row.put("price_rate", toDouble(mapGet(rate, hid), 5D));
      row.put("category_price", asMap(mapGet(cateRate, hid)));
      row.put("price_add", toDouble(mapGet(add, hid), 0D));
      row.put("category_add", asMap(mapGet(cateAdd, hid)));
      row.put("skip_rule", normSkip(mapGet(skip, hid)));
      row.put("replace_rule", normReplaceList(mapGet(replace, hid)));
      row.put("klsj_on", toInt(mapGet(klsjMap, hid), klsjkg));
      data.add(row);
    }

    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("data", data);
    ret.put("all_fenlei", fenlei);
    ret.put("klsjkg", klsjkg);
    ret.put("qzkg", qzkg);
    ret.put("tgkg", tgkg);
    ret.put("flyskg", flyskg);
    ret.put("price_mode", priceMode);
    return ret;
  }

  @Override
  public Map<String, Object> getConfig(Integer currentUid) {
    ensureAdmin(currentUid);
    Map<String, Object> row = latestCfg();
    if (row == null) {
      return defaultCfg();
    }
    Map<String, Object> out = new LinkedHashMap<>(row);
    int enabled = toInt(out.get("add_prefix_enabled"), 0);
    Map<String, Object> byCat = asMap(out.get("add_prefix_by_category"));
    if (enabled == 0 && byCat.isEmpty()) {
      Map<String, Object> old = asMap(out.get("add_prefix_rule"));
      enabled = toInt(old.get("enabled"), 0);
      byCat = asMap(old.get("by_category"));
    }
    out.put("add_prefix_enabled", enabled);
    out.put("add_prefix_by_category", toJson(byCat));
    out.put("auto_map_min_samples", toInt(out.get("auto_map_min_samples"), 8));
    out.put("auto_map_min_ratio", toDouble(out.get("auto_map_min_ratio"), 0.60));
    out.put("huoyuan_klsj_map", toJson(asMap(out.get("huoyuan_klsj_map"))));
    out.put("price_mode", toInt(out.get("price_mode"), 0));
    if (trim(text(out.get("huoyuan_price_add"))) == null) {
      out.put("huoyuan_price_add", "{}");
    }
    if (trim(text(out.get("huoyuan_category_add"))) == null) {
      out.put("huoyuan_category_add", "{}");
    }
    out.put("config_version", nz(trim(text(row.get("updated_at"))), ""));
    out.remove("id");
    out.remove("created_at");
    out.remove("updated_at");
    out.remove("remark");
    return out;
  }

  @Override
  @Transactional
  public void saveConfig(Integer currentUid, Map<String, Object> payload) {
    saveConfigBySection(currentUid, payload, null);
  }

  @Override
  @Transactional
  public void saveBaseConfig(Integer currentUid, Map<String, Object> payload) {
    saveConfigBySection(currentUid, payload, BASE_SECTION_FIELDS);
  }

  @Override
  @Transactional
  public void saveSourcesConfig(Integer currentUid, Map<String, Object> payload) {
    saveConfigBySection(currentUid, payload, SOURCES_SECTION_FIELDS);
  }

  @Override
  @Transactional
  public void saveRulesConfig(Integer currentUid, Map<String, Object> payload) {
    saveConfigBySection(currentUid, payload, RULES_SECTION_FIELDS);
  }

  @Override
  @Transactional
  public void clearAllConfig(Integer currentUid) {
    ensureAdmin(currentUid);
    jdbc.update("DELETE FROM qingka_wangke_class_config WHERE 1=1");
  }

  @Override
  public Map<String, Object> getLogs(Integer currentUid, int page, int pageSize, String field, String kw) {
    ensureAdmin(currentUid);
    int p = Math.max(page, 1);
    int s = Math.max(1, Math.min(pageSize, 200));
    int offset = (p - 1) * s;

    String f = trim(field);
    String q = trim(kw);
    StringBuilder where = new StringBuilder("1=1");
    List<Object> args = new ArrayList<>();
    if (q != null) {
      String like = "%" + q + "%";
      if (f != null && LOG_FIELDS.contains(f)) {
        where = new StringBuilder(f + " LIKE ?");
        args.add(like);
      } else {
        where = new StringBuilder("(");
        int i = 0;
        for (String col : LOG_FIELDS) {
          if (i++ > 0) {
            where.append(" OR ");
          }
          where.append(col).append(" LIKE ?");
          args.add(like);
        }
        where.append(')');
      }
    }

    Long total = jdbc.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_class_log WHERE " + where,
      Long.class,
      args.toArray()
    );

    List<Object> queryArgs = new ArrayList<>(args);
    queryArgs.add(offset);
    queryArgs.add(s);
    List<Map<String, Object>> list = jdbc.queryForList(
      "SELECT id,product_id,huoyuan_id,huoyuan_name,platform_name,fenlei_id,fenlei_name,"
        + " action,data_before,data_after,operator,op_time,remark,push_status"
        + " FROM qingka_wangke_class_log"
        + " WHERE " + where
        + " ORDER BY id DESC LIMIT ?, ?",
      queryArgs.toArray()
    );
    for (Map<String, Object> row : list) {
      String action = trim(text(row.get("action")));
      if (action != null) {
        row.put("action", normalizeActionText(action));
      }
    }

    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("data", list);
    ret.put("total", total == null ? 0L : total);
    ret.put("page", p);
    ret.put("page_size", s);
    return ret;
  }

  @Override
  public Map<String, Object> testShowdocPush(Integer currentUid, String url) {
    ensureAdmin(currentUid);
    String raw = trim(url);
    if (raw == null) {
      throw new HyjkBizEx(400, "未填写Showdoc推送地址");
    }
    String full = raw.startsWith("http") ? raw : "https://push.showdoc.com.cn/server/api/push/" + raw;
    Map<String, Object> ret = new LinkedHashMap<>();
    try {
      String body = postForm(
        full,
        Map.of(
          "title",
          "[Push Test] Notification channel test",
          "content",
          "This message is used to test ShowDoc push from hyjk."
        ),
        Duration.ofSeconds(7)
      );
      Map<String, Object> obj = asMap(body);
      boolean ok = toInt(obj.get("error_code"), -1) == 0 || toInt(obj.get("code"), -1) == 0;
      ret.put("success", ok);
      ret.put("msg", ok ? "push success" : nz(trim(text(obj.get("error_message"))), nz(trim(text(obj.get("msg"))), "push failed")));
      ret.put("raw", body);
      return ret;
    } catch (Exception ex) {
      ret.put("success", false);
      ret.put("msg", "推送接口请求失败: " + ex.getMessage());
      return ret;
    }
  }

  @Override
  public Map<String, Object> getShowdocQrcode(Integer currentUid) {
    ensureAdmin(currentUid);
    try {
      Map<String, Object> root = asMap(get(SD_QR, Duration.ofSeconds(12)));
      Map<String, Object> data = asMap(root.get("data"));
      String url = trim(text(data.get("url")));
      String scene = trim(text(data.get("qrscene")));
      if (url == null || scene == null) {
        throw new HyjkBizEx(500, nz(trim(text(root.get("msg"))), "failed to get qrcode"));
      }
      Map<String, Object> ret = new LinkedHashMap<>();
      ret.put("url", url);
      ret.put("qrscene", scene);
      return ret;
    } catch (HyjkBizEx ex) {
      throw ex;
    } catch (Exception ex) {
      throw new HyjkBizEx(500, "failed to get qrcode: " + ex.getMessage());
    }
  }

  @Override
  @Transactional
  public Map<String, Object> getShowdocScanStatus(Integer currentUid, String qrscene) {
    ensureAdmin(currentUid);
    String scene = trim(qrscene);
    if (scene == null) {
      throw new HyjkBizEx(400, "缺少参数 qrscene");
    }
    try {
      Map<String, Object> root = asMap(postForm(SD_SCAN, Map.of("qrscene", scene), Duration.ofSeconds(12)));
      Map<String, Object> data = asMap(root.get("data"));
      if (toInt(root.get("error_code"), -1) != 0) {
        return waitResult("waiting", "等待扫码", data);
      }
      if (toInt(data.get("status"), 0) != 1) {
        return waitResult("pending", "not scanned", data);
      }

      String userToken = trim(text(asMap(data.get("user_info")).get("user_token")));
      if (userToken == null) {
        return waitResult("pending", "未获取到 user_token", data);
      }

      Map<String, Object> tokenRoot = asMap(
        postForm(
          SD_TOKEN,
          Map.of("redirect_login", "false", "user_token", userToken),
          Duration.ofSeconds(12)
        )
      );
      String token = trim(text(asMap(tokenRoot.get("data")).get("token")));
      if (token == null) {
        return waitResult("pending", "未获取到 token", data);
      }

      String fullUrl = "https://push.showdoc.com.cn/server/api/push/" + token;
      Integer id = jdbc.queryForObject("SELECT id FROM qingka_wangke_class_config ORDER BY id DESC LIMIT 1", Integer.class);
      if (id != null && id > 0) {
        jdbc.update("UPDATE qingka_wangke_class_config SET sdurl=? WHERE id=?", fullUrl, id);
      }

      Map<String, Object> ret = new LinkedHashMap<>();
      ret.put("status", "success");
      ret.put("token", token);
      ret.put("url", fullUrl);
      ret.put("msg", "ShowDoc绑定成功");
      return ret;
    } catch (Exception ex) {
      Map<String, Object> ret = new LinkedHashMap<>();
      ret.put("status", "error");
      ret.put("msg", "轮询失败: " + ex.getMessage());
      return ret;
    }
  }

  @Override
  @Transactional
  public Map<String, Object> executePrefixReplace(Integer currentUid) {
    ensureAdmin(currentUid);
    Map<String, Object> cfg = latestCfg();
    if (cfg == null) {
      throw new HyjkBizEx(400, "无全局配置");
    }

    Set<Integer> hyids = parseCsvIntSet(text(cfg.get("hyid")));
    if (hyids.isEmpty()) {
      return resultCounts(0, 0, 0, Collections.emptyList(), "no monitored huoyuan configured");
    }
    if (toInt(cfg.get("qzkg"), 1) != 1) {
      return resultCounts(0, 0, 0, Collections.emptyList(), "前缀替换开关未启用");
    }

    Map<String, Object> replace = asMap(cfg.get("replace_rule"));
    Map<String, Object> skipMap = asMap(cfg.get("skip_rule"));
    Map<String, String> fenleiNameMap = loadFenleiNameMap();
    Map<String, String> huoyuanNameMap = loadHuoyuanNameMap();

    int all = 0;
    int succ = 0;
    int fail = 0;
    List<Map<String, Object>> logs = new ArrayList<>();

    for (Integer hidInt : hyids) {
      String hid = String.valueOf(hidInt);
      List<Map<String, Object>> rules = normReplaceList(mapGet(replace, hid));
      if (rules.isEmpty()) {
        continue;
      }

      Map<String, Object> skip = asMap(mapGet(skipMap, hid));
      Set<String> skipCid = toStringSet(skip.get("cidList"));
      Set<String> skipFenlei = toStringSet(skip.get("fenleiList"));
      long[] range = parseRange(skip.get("cidRange"));
      boolean hasRange = range[0] <= range[1];

      List<Map<String, Object>> classes = jdbc.queryForList(
        "SELECT cid,docking,fenlei,noun,name FROM qingka_wangke_class WHERE docking=?",
        hid
      );
      for (Map<String, Object> row : classes) {
        String noun = text(row.get("noun")).trim();
        String fenleiId = fid(row.get("fenlei"));
        if (skipCid.contains(noun)) {
          continue;
        }
        if (hasRange) {
          long n = toLong(noun, Long.MIN_VALUE);
          if (n != Long.MIN_VALUE && n >= range[0] && n <= range[1]) {
            continue;
          }
        }
        if (skipFenlei.contains(fenleiId)) {
          continue;
        }

        String oldName = text(row.get("name"));
        String newName = oldName;
        for (Map<String, Object> rule : rules) {
          String from = trim(text(rule.get("from")));
          String to = text(rule.get("to")).trim();
          if (from != null && newName.startsWith(from)) {
            newName = to + newName.substring(from.length());
          }
        }

        if (!Objects.equals(oldName, newName)) {
          all++;
          Integer cid = toInteger(row.get("cid"));
          int changed = cid == null ? 0 : jdbc.update("UPDATE qingka_wangke_class SET name=? WHERE cid=?", newName, cid);
          if (changed > 0) {
            succ++;
          } else {
            fail++;
          }

          String fenleiName = fenleiNameMap.getOrDefault(fenleiId, fenleiId.isEmpty() ? "Uncategorized" : fenleiId);
          String huoyuanName = huoyuanNameMap.getOrDefault(hid, "HID:" + hid);
          writePrefixLog(row, oldName, newName, fenleiName, huoyuanName);

          Map<String, Object> item = new LinkedHashMap<>();
          item.put("cid", row.get("cid"));
          item.put("old", oldName);
          item.put("new", newName);
          item.put("fenlei", fenleiName);
          item.put("huoyuan", huoyuanName);
          logs.add(item);
        }
      }
    }

    return resultCounts(all, succ, fail, logs, "prefix replace finished, success=" + succ + ", fail=" + fail);
  }

  @Override
  public Map<String, Object> previewPrefixReplaceImpact(Integer currentUid) {
    ensureAdmin(currentUid);
    Map<String, Object> cfg = latestCfg();
    if (cfg == null) {
      return resultCounts(0, 0, 0, Collections.emptyList(), "no config found");
    }
    if (toInt(cfg.get("qzkg"), 1) != 1) {
      return resultCounts(0, 0, 0, Collections.emptyList(), "prefix replace is disabled");
    }
    int all = countPrefixReplaceImpact(cfg);
    String msg = all > 0 ? ("estimated affected products: " + all) : "no product would be changed";
    return resultCounts(all, 0, 0, Collections.emptyList(), msg);
  }

  @Override
  public Map<String, Object> applyAddPrefixPreview(Integer currentUid, String name, String fenleiId) {
    ensureAdmin(currentUid);
    String safeName = trim(name);
    String safeFid = fid(fenleiId);
    if (safeName == null) {
      throw new HyjkBizEx(400, "缺少 name");
    }
    if (safeFid.isEmpty()) {
      throw new HyjkBizEx(400, "缺少 fenlei_id");
    }

    Map<String, Object> cfg = latestCfg();
    Map<String, Object> rule = new LinkedHashMap<>();
    rule.put("enabled", toInt(cfg == null ? null : cfg.get("add_prefix_enabled"), 0));
    Map<String, Object> byCat = asMap(cfg == null ? null : cfg.get("add_prefix_by_category"));
    if (toInt(rule.get("enabled"), 0) == 0 && byCat.isEmpty()) {
      Map<String, Object> old = asMap(cfg == null ? null : cfg.get("add_prefix_rule"));
      rule.put("enabled", toInt(old.get("enabled"), 0));
      byCat = asMap(old.get("by_category"));
    }
    rule.put("by_category", byCat);

    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("before", safeName);
    ret.put("after", applyAddPrefixToName(safeName, safeFid, rule));
    ret.put("rule", rule);
    return ret;
  }

  private void saveConfigBySection(Integer currentUid, Map<String, Object> payload, Set<String> allowedFields) {
    ensureAdmin(currentUid);
    Map<String, Object> incoming = payload == null ? new LinkedHashMap<>() : payload;
    Map<String, Object> latest = latestCfg();
    ensureConfigVersionMatch(incoming, latest);
    Map<String, Object> merged = mergeConfig(latest, incoming, allowedFields);
    upsertConfig(latest, merged);
  }

  private void ensureConfigVersionMatch(Map<String, Object> incoming, Map<String, Object> latest) {
    String expected = trim(text(incoming.get("config_version")));
    if (expected == null) {
      return;
    }
    String actual = latest == null ? "" : nz(trim(text(latest.get("updated_at"))), "");
    if (!Objects.equals(expected, actual)) {
      throw new HyjkBizEx(409, "配置已被其他管理员更新，请刷新后重试");
    }
  }

  private Map<String, Object> mergeConfig(
    Map<String, Object> latest,
    Map<String, Object> incoming,
    Set<String> allowedFields
  ) {
    Map<String, Object> merged = defaultCfg();
    if (latest != null) {
      merged.putAll(latest);
    }
    for (Map.Entry<String, Object> entry : incoming.entrySet()) {
      String key = entry.getKey();
      if (key == null || "config_version".equals(key)) {
        continue;
      }
      if (allowedFields != null && !allowedFields.contains(key)) {
        continue;
      }
      merged.put(key, entry.getValue());
    }

    boolean canWritePrefix = allowedFields == null || allowedFields.contains("add_prefix_rule");
    boolean canWritePrefixNew = allowedFields == null ||
      allowedFields.contains("add_prefix_enabled") ||
      allowedFields.contains("add_prefix_by_category");
    if (
      canWritePrefix &&
      canWritePrefixNew &&
      !incoming.containsKey("add_prefix_enabled") &&
      !incoming.containsKey("add_prefix_by_category") &&
      incoming.containsKey("add_prefix_rule")
    ) {
      Map<String, Object> old = asMap(incoming.get("add_prefix_rule"));
      merged.put("add_prefix_enabled", toInt(old.get("enabled"), 0));
      merged.put("add_prefix_by_category", old.get("by_category"));
    }

    boolean canWriteHyid = allowedFields == null || allowedFields.contains("hyid");
    boolean hasListen = incoming.containsKey("huoyuan_listen");
    if (canWriteHyid && hasListen && trim(text(merged.get("hyid"))) == null) {
      Map<String, Object> listen = asMap(incoming.get("huoyuan_listen"));
      List<String> ids = new ArrayList<>();
      for (Map.Entry<String, Object> e : listen.entrySet()) {
        if (toInt(e.getValue(), 0) == 1) {
          ids.add(e.getKey());
        }
      }
      merged.put("hyid", String.join(",", ids));
    }
    return merged;
  }

  private void upsertConfig(Map<String, Object> latest, Map<String, Object> merged) {
    String[] fields = {
      "hyid",
      "huoyuan_price_rate",
      "huoyuan_category_price",
      "huoyuan_category_bind",
      "huoyuan_price_add",
      "huoyuan_category_add",
      "skip_rule",
      "replace_rule",
      "klsjkg",
      "qzkg",
      "tgkg",
      "flyskg",
      "price_mode",
      "tbms",
      "ltxgjg",
      "tskg",
      "sdurl",
      "zmsjkg",
      "tbjgkg",
      "tbsmkg",
      "tbsjmc",
      "tbztkg",
      "qzdqjg"
    };

    Map<String, String> v = new HashMap<>();
    for (String f : fields) {
      v.put(f, payloadText(merged.get(f)));
    }

    if (trim(v.get("hyid")) == null) {
      Map<String, Object> listen = asMap(merged.get("huoyuan_listen"));
      List<String> ids = new ArrayList<>();
      for (Map.Entry<String, Object> e : listen.entrySet()) {
        if (toInt(e.getValue(), 0) == 1) {
          ids.add(e.getKey());
        }
      }
      v.put("hyid", String.join(",", ids));
    }

    int addPrefixEnabled = toInt(merged.get("add_prefix_enabled"), 0);
    Map<String, Object> byCat = asMap(merged.get("add_prefix_by_category"));
    int autoMinSamples = toInt(merged.get("auto_map_min_samples"), 8);
    double autoMinRatio = toDouble(merged.get("auto_map_min_ratio"), 0.60);
    Map<String, Object> klsjMap = asMap(merged.get("huoyuan_klsj_map"));

    Integer id = latest == null ? null : toInteger(latest.get("id"));
    if (id == null) {
      id = jdbc.queryForObject("SELECT id FROM qingka_wangke_class_config ORDER BY id DESC LIMIT 1", Integer.class);
    }

    if (id != null && id > 0) {
      jdbc.update(
        """
        UPDATE qingka_wangke_class_config
        SET hyid=?,huoyuan_price_rate=?,huoyuan_category_price=?,huoyuan_category_bind=?,
            huoyuan_price_add=?,huoyuan_category_add=?,skip_rule=?,replace_rule=?,
            klsjkg=?,qzkg=?,tgkg=?,flyskg=?,price_mode=?,
            add_prefix_enabled=?,add_prefix_by_category=?,
            auto_map_min_samples=?,auto_map_min_ratio=?,huoyuan_klsj_map=?,
            tbms=?,ltxgjg=?,tskg=?,sdurl=?,zmsjkg=?,
            tbjgkg=?,tbsmkg=?,tbsjmc=?,tbztkg=?,qzdqjg=?,remark=?
        WHERE id=?
        """,
        v.get("hyid"),
        v.get("huoyuan_price_rate"),
        v.get("huoyuan_category_price"),
        v.get("huoyuan_category_bind"),
        v.get("huoyuan_price_add"),
        v.get("huoyuan_category_add"),
        v.get("skip_rule"),
        v.get("replace_rule"),
        v.get("klsjkg"),
        v.get("qzkg"),
        v.get("tgkg"),
        v.get("flyskg"),
        v.get("price_mode"),
        String.valueOf(addPrefixEnabled),
        toJson(byCat),
        autoMinSamples,
        String.valueOf(autoMinRatio),
        toJson(klsjMap),
        v.get("tbms"),
        v.get("ltxgjg"),
        v.get("tskg"),
        v.get("sdurl"),
        v.get("zmsjkg"),
        v.get("tbjgkg"),
        v.get("tbsmkg"),
        v.get("tbsjmc"),
        v.get("tbztkg"),
        v.get("qzdqjg"),
        "",
        id
      );
      return;
    }

    jdbc.update(
      """
      INSERT INTO qingka_wangke_class_config
      (hyid,huoyuan_price_rate,huoyuan_category_price,huoyuan_category_bind,
       huoyuan_price_add,huoyuan_category_add,
       skip_rule,replace_rule,
       klsjkg,qzkg,tgkg,flyskg,price_mode,
       add_prefix_enabled,add_prefix_by_category,
       auto_map_min_samples,auto_map_min_ratio,huoyuan_klsj_map,
       tbms,ltxgjg,tskg,sdurl,zmsjkg,
       tbjgkg,tbsmkg,tbsjmc,tbztkg,qzdqjg,remark)
      VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
      """,
      v.get("hyid"),
      v.get("huoyuan_price_rate"),
      v.get("huoyuan_category_price"),
      v.get("huoyuan_category_bind"),
      v.get("huoyuan_price_add"),
      v.get("huoyuan_category_add"),
      v.get("skip_rule"),
      v.get("replace_rule"),
      v.get("klsjkg"),
      v.get("qzkg"),
      v.get("tgkg"),
      v.get("flyskg"),
      v.get("price_mode"),
      String.valueOf(addPrefixEnabled),
      toJson(byCat),
      autoMinSamples,
      String.valueOf(autoMinRatio),
      toJson(klsjMap),
      v.get("tbms"),
      v.get("ltxgjg"),
      v.get("tskg"),
      v.get("sdurl"),
      v.get("zmsjkg"),
      v.get("tbjgkg"),
      v.get("tbsmkg"),
      v.get("tbsjmc"),
      v.get("tbztkg"),
      v.get("qzdqjg"),
      ""
    );
  }

  private int countPrefixReplaceImpact(Map<String, Object> cfg) {
    Set<Integer> hyids = parseCsvIntSet(text(cfg.get("hyid")));
    if (hyids.isEmpty()) {
      return 0;
    }
    Map<String, Object> replace = asMap(cfg.get("replace_rule"));
    Map<String, Object> skipMap = asMap(cfg.get("skip_rule"));
    int all = 0;
    for (Integer hidInt : hyids) {
      String hid = String.valueOf(hidInt);
      List<Map<String, Object>> rules = normReplaceList(mapGet(replace, hid));
      if (rules.isEmpty()) {
        continue;
      }
      Map<String, Object> skip = asMap(mapGet(skipMap, hid));
      Set<String> skipCid = toStringSet(skip.get("cidList"));
      Set<String> skipFenlei = toStringSet(skip.get("fenleiList"));
      long[] range = parseRange(skip.get("cidRange"));
      boolean hasRange = range[0] <= range[1];
      List<Map<String, Object>> classes = jdbc.queryForList(
        "SELECT fenlei,noun,name FROM qingka_wangke_class WHERE docking=?",
        hid
      );
      for (Map<String, Object> row : classes) {
        String noun = text(row.get("noun")).trim();
        String fenleiId = fid(row.get("fenlei"));
        if (skipCid.contains(noun)) {
          continue;
        }
        if (hasRange) {
          long n = toLong(noun, Long.MIN_VALUE);
          if (n != Long.MIN_VALUE && n >= range[0] && n <= range[1]) {
            continue;
          }
        }
        if (skipFenlei.contains(fenleiId)) {
          continue;
        }
        String oldName = text(row.get("name"));
        String newName = oldName;
        for (Map<String, Object> rule : rules) {
          String from = trim(text(rule.get("from")));
          String to = text(rule.get("to")).trim();
          if (from != null && newName.startsWith(from)) {
            newName = to + newName.substring(from.length());
          }
        }
        if (!Objects.equals(oldName, newName)) {
          all++;
        }
      }
    }
    return all;
  }

  private Map<String, Object> waitResult(String status, String msg, Map<String, Object> raw) {
    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("status", status);
    ret.put("msg", msg);
    ret.put("raw", raw);
    return ret;
  }

  private Map<String, Object> resultCounts(int all, int succ, int fail, List<Map<String, Object>> logs, String msg) {
    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("all", all);
    ret.put("succ", succ);
    ret.put("fail", fail);
    ret.put("logs", logs);
    ret.put("msg", msg);
    return ret;
  }

  private void writePrefixLog(Map<String, Object> row, String before, String after, String fenleiName, String huoyuanName) {
    String now = LocalDateTime.now().format(DT);
    String hid = fid(row.get("docking"));
    String fenleiId = fid(row.get("fenlei"));
    String remark = "type: replace prefix / hid=" + hid + " / time: " + now;
    jdbc.update(
      """
      INSERT INTO qingka_wangke_class_log
      (product_id,huoyuan_id,huoyuan_name,platform_name,fenlei_id,fenlei_name,action,
       data_before,data_after,operator,op_time,remark,push_status)
      VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
      """,
      toInteger(row.get("cid")),
      toInt(hid, 0),
      huoyuanName,
      text(row.get("name")),
      fenleiId,
      fenleiName,
      "替换前缀",
      before,
      after,
      "手动前缀替换",
      now,
      remark,
      3
    );
  }

  private Map<String, Object> latestCfg() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT * FROM qingka_wangke_class_config ORDER BY id DESC LIMIT 1");
    return rows.isEmpty() ? null : rows.get(0);
  }

  private List<Map<String, Object>> loadFenleiForHuoyuan() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,name FROM qingka_wangke_fenlei ORDER BY id ASC");
    List<Map<String, Object>> ret = new ArrayList<>();
    for (Map<String, Object> r : rows) {
      String id = fid(r.get("id"));
      if (id.isEmpty()) {
        continue;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("fenlei_id", id);
      item.put("fenlei_name", nz(trim(text(r.get("name"))), id));
      ret.add(item);
    }
    return ret;
  }

  private Map<String, String> loadFenleiNameMap() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT id,name FROM qingka_wangke_fenlei ORDER BY id ASC");
    Map<String, String> map = new LinkedHashMap<>();
    for (Map<String, Object> r : rows) {
      String id = fid(r.get("id"));
      if (!id.isEmpty()) {
        map.put(id, nz(trim(text(r.get("name"))), id));
      }
    }
    return map;
  }

  private Map<String, String> loadHuoyuanNameMap() {
    List<Map<String, Object>> rows = jdbc.queryForList("SELECT hid,name FROM qingka_wangke_huoyuan ORDER BY hid ASC");
    Map<String, String> map = new LinkedHashMap<>();
    for (Map<String, Object> r : rows) {
      String hid = fid(r.get("hid"));
      if (!hid.isEmpty()) {
        map.put(hid, nz(trim(text(r.get("name"))), "HID:" + hid));
      }
    }
    return map;
  }

  private Map<String, Object> defaultCfg() {
    Map<String, Object> d = new LinkedHashMap<>();
    d.put("hyid", "");
    d.put("huoyuan_listen", "{}");
    d.put("huoyuan_price_rate", "{}");
    d.put("huoyuan_category_price", "{}");
    d.put("huoyuan_category_bind", "{}");
    d.put("huoyuan_price_add", "{}");
    d.put("huoyuan_category_add", "{}");
    d.put("skip_rule", "{}");
    d.put("replace_rule", "{}");
    d.put("klsjkg", 0);
    d.put("qzkg", 1);
    d.put("tgkg", 1);
    d.put("flyskg", 0);
    d.put("price_mode", 0);
    d.put("add_prefix_enabled", 0);
    d.put("add_prefix_by_category", "{}");
    d.put("auto_map_min_samples", 8);
    d.put("auto_map_min_ratio", 0.60D);
    d.put("huoyuan_klsj_map", "{}");
    d.put("tbms", "full");
    d.put("tskg", 1);
    d.put("sdurl", "");
    d.put("zmsjkg", 0);
    d.put("tbjgkg", 1);
    d.put("tbsmkg", 1);
    d.put("tbsjmc", 0);
    d.put("tbztkg", 1);
    d.put("qzdqjg", 0);
    d.put("ltxgjg", 300);
    d.put("config_version", "");
    return d;
  }

  private Map<String, Object> normSkip(Object raw) {
    Map<String, Object> src = asMap(raw);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("cidList", toList(src.get("cidList")));
    List<Object> range = toList(src.get("cidRange"));
    out.put("cidRange", range.size() >= 2 ? List.of(range.get(0), range.get(1)) : new ArrayList<>());
    out.put("fenleiList", toList(src.get("fenleiList")));
    return out;
  }

  private List<Map<String, Object>> normReplaceList(Object raw) {
    List<Object> list = toList(raw);
    List<Map<String, Object>> out = new ArrayList<>();
    for (Object one : list) {
      Map<String, Object> row = asMap(one);
      String from = text(row.get("from")).trim();
      String to = text(row.get("to")).trim();
      if (from.isEmpty() && to.isEmpty()) {
        continue;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("from", from);
      item.put("to", to);
      out.add(item);
    }
    return out;
  }

  private Object mapGet(Map<String, Object> map, String key) {
    if (map == null || map.isEmpty()) {
      return null;
    }
    if (map.containsKey(key)) {
      return map.get(key);
    }
    for (Map.Entry<String, Object> e : map.entrySet()) {
      if (key.equals(fid(e.getKey()))) {
        return e.getValue();
      }
    }
    return null;
  }

  private long[] parseRange(Object raw) {
    List<Object> list = toList(raw);
    if (list.size() < 2) {
      return new long[] { 1L, 0L };
    }
    long s = toLong(list.get(0), Long.MIN_VALUE);
    long e = toLong(list.get(1), Long.MIN_VALUE);
    if (s == Long.MIN_VALUE || e == Long.MIN_VALUE || s > e) {
      return new long[] { 1L, 0L };
    }
    return new long[] { s, e };
  }

  private Set<String> parseCsvSet(String raw) {
    String v = trim(raw);
    if (v == null) {
      return new LinkedHashSet<>();
    }
    return List.of(v.split(","))
      .stream()
      .map(this::trim)
      .filter(Objects::nonNull)
      .collect(Collectors.toCollection(LinkedHashSet::new));
  }

  private Set<Integer> parseCsvIntSet(String raw) {
    Set<Integer> ret = new LinkedHashSet<>();
    for (String s : parseCsvSet(raw)) {
      int n = toInt(s, 0);
      if (n > 0) {
        ret.add(n);
      }
    }
    return ret;
  }

  private Set<String> toStringSet(Object raw) {
    Set<String> ret = new LinkedHashSet<>();
    for (Object o : toList(raw)) {
      String s = trim(text(o));
      if (s != null) {
        ret.add(s);
      }
    }
    return ret;
  }

  private String applyAddPrefixToName(String name, String fenleiId, Map<String, Object> rule) {
    String n = text(name).trim();
    if (n.isEmpty() || toInt(rule.get("enabled"), 0) != 1) {
      return n;
    }
    Map<String, Object> byCat = asMap(rule.get("by_category"));
    Map<String, Object> item = asMap(mapGet(byCat, fid(fenleiId)));
    if (toInt(item.get("enabled"), 0) != 1) {
      return n;
    }
    String p = trim(text(item.get("text")));
    if (p == null || n.startsWith(p)) {
      return n;
    }
    return p + n;
  }

  private String get(String url, Duration timeout) throws Exception {
    HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).timeout(timeout).GET().build();
    return http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
  }

  private String postForm(String url, Map<String, String> form, Duration timeout) throws Exception {
    String body = encodeForm(form);
    HttpRequest req = HttpRequest.newBuilder()
      .uri(URI.create(url))
      .timeout(timeout)
      .header("Content-Type", "application/x-www-form-urlencoded")
      .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
      .build();
    return http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).body();
  }

  private String encodeForm(Map<String, String> form) {
    if (form == null || form.isEmpty()) {
      return "";
    }
    List<String> parts = new ArrayList<>();
    for (Map.Entry<String, String> e : form.entrySet()) {
      parts.add(
        URLEncoder.encode(text(e.getKey()).trim(), StandardCharsets.UTF_8) +
        "=" +
        URLEncoder.encode(text(e.getValue()).trim(), StandardCharsets.UTF_8)
      );
    }
    return String.join("&", parts);
  }

  private Map<String, Object> asMap(Object raw) {
    if (raw == null) {
      return new LinkedHashMap<>();
    }
    if (raw instanceof Map<?, ?> src) {
      Map<String, Object> m = new LinkedHashMap<>();
      for (Map.Entry<?, ?> e : src.entrySet()) {
        if (e.getKey() != null) {
          m.put(String.valueOf(e.getKey()), e.getValue());
        }
      }
      return m;
    }
    String t = trim(text(raw));
    if (t == null) {
      return new LinkedHashMap<>();
    }
    try {
      return om.readValue(t, MAP_TYPE);
    } catch (Exception ignored) {
      return new LinkedHashMap<>();
    }
  }

  private List<Object> toList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }
    if (raw instanceof List<?> list) {
      return new ArrayList<>(list);
    }
    String t = trim(text(raw));
    if (t == null) {
      return new ArrayList<>();
    }
    try {
      return om.readValue(t, LIST_TYPE);
    } catch (Exception ignored) {
      return new ArrayList<>();
    }
  }

  private String toJson(Object raw) {
    try {
      return om.writeValueAsString(raw == null ? new LinkedHashMap<>() : raw);
    } catch (Exception ignored) {
      return "{}";
    }
  }

  private String payloadText(Object raw) {
    if (raw == null) {
      return "";
    }
    if (raw instanceof Boolean b) {
      return b ? "1" : "0";
    }
    if (raw instanceof String s) {
      return s;
    }
    if (raw instanceof Map<?, ?> || raw instanceof List<?>) {
      return toJson(raw);
    }
    return String.valueOf(raw);
  }

  private int toInt(Object raw, int fallback) {
    if (raw instanceof Boolean b) {
      return b ? 1 : 0;
    }
    String t = trim(text(raw));
    if (t == null) {
      return fallback;
    }
    if ("true".equalsIgnoreCase(t)) {
      return 1;
    }
    if ("false".equalsIgnoreCase(t)) {
      return 0;
    }
    try {
      return (int) Math.round(Double.parseDouble(t));
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private long toLong(Object raw, long fallback) {
    String t = trim(text(raw));
    if (t == null) {
      return fallback;
    }
    try {
      return Math.round(Double.parseDouble(t));
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private double toDouble(Object raw, double fallback) {
    String t = trim(text(raw));
    if (t == null) {
      return fallback;
    }
    try {
      return Double.parseDouble(t);
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private Integer toInteger(Object raw) {
    String t = trim(text(raw));
    if (t == null) {
      return null;
    }
    try {
      return Integer.valueOf(t);
    } catch (Exception ignored) {
      return null;
    }
  }

  private String fid(Object raw) {
    String t = trim(text(raw));
    return t == null ? "" : t;
  }

  private String text(Object raw) {
    return raw == null ? "" : String.valueOf(raw);
  }

  private String trim(String raw) {
    if (raw == null) {
      return null;
    }
    String t = raw.trim();
    return t.isEmpty() ? null : t;
  }

  private String nz(String v, String dft) {
    return v == null ? dft : v;
  }

  private String normalizeActionText(String action) {
    String fixed = ACTION_TEXT_FIX_MAP.get(action);
    return fixed == null ? action : fixed;
  }

  private static Map<String, String> buildActionTextFixMap() {
    Map<String, String> map = new HashMap<>();
    map.put("\u93c7\u5b58\u67ca\u6d60\u950b\u7278", "\u66F4\u65B0\u4EF7\u683C");
    map.put("\u93c7\u5b58\u67ca\u7487\u5b58\u69d1", "\u66F4\u65B0\u8BF4\u660E");
    map.put("\u93c7\u5b58\u67ca\u935a\u5d87\u041e", "\u66F4\u65B0\u540D\u79F0");
    map.put("\u6d93\u5b2b\u7066", "\u4E0B\u67B6");
    map.put("\u6d93\u5a43\u7066", "\u4E0A\u67B6");
    map.put("\u934f\u5b2e\u6b95\u6d93\u5a43\u7066", "\u514B\u9686\u4E0A\u67B6");
    map.put("\u9352\u72bb\u6ace", "\u5220\u9664");
    map.put("\u74ba\u5ba0\u7e43", "\u8DF3\u8FC7");
    map.put("\u66ff\u6362\u524d\u7f00", "\u66FF\u6362\u524D\u7F00");
    map.put("\u514b\u9686\u4e0a\u67b6", "\u514B\u9686\u4E0A\u67B6");
    map.put("\u66f4\u65b0\u4ef7\u683c", "\u66F4\u65B0\u4EF7\u683C");
    map.put("\u66f4\u65b0\u8bf4\u660e", "\u66F4\u65B0\u8BF4\u660E");
    map.put("\u66f4\u65b0\u540d\u79f0", "\u66F4\u65B0\u540D\u79F0");
    map.put("\u4e0b\u67b6", "\u4E0B\u67B6");
    map.put("\u4e0a\u67b6", "\u4E0A\u67B6");
    map.put("\u5220\u9664", "\u5220\u9664");
    map.put("\u8df3\u8fc7", "\u8DF3\u8FC7");
    return map;
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new HyjkBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    String placeholders = SUPER_ROLE_KEYS.stream().map(key -> "?").collect(Collectors.joining(","));
    String sql =
      "SELECT COUNT(1) FROM qingka_wangke_user_role ur "
        + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
        + "WHERE ur.uid = ? AND r.status = 1 AND r.enabled = 1 "
        + "AND UPPER(IFNULL(r.role_key, '')) IN (" + placeholders + ")";
    List<Object> args = new ArrayList<>();
    args.add(uid);
    args.addAll(SUPER_ROLE_KEYS);
    Long count = jdbc.queryForObject(sql, Long.class, args.toArray());
    if (count == null || count <= 0) {
      throw new HyjkBizEx(403, "No permission, super admin role required");
    }
  }
}


