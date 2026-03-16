package com.qingka.minimal.xtgl.sppz.hypz.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.sppz.hypz.exception.HypzBizEx;
import com.qingka.minimal.xtgl.sppz.hypz.mapper.HypzMap;
import com.qingka.minimal.xtgl.sppz.hypz.service.HypzSvc;
import com.qingka.minimal.xtgl.sppz.hypz.support.HypzHttpClient;
import com.qingka.minimal.xtgl.sppz.hypz.vo.HypzMetaVo;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglSppzHypzSvc")
public class HypzSvcImpl implements HypzSvc {
  private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String TABLE = "qingka_wangke_huoyuan";
  private static final List<String> MODULE_KEYS = List.of(
    "chake",
    "xiadan",
    "jindu",
    "bushua",
    "gaimi",
    "zanting",
    "rizhi",
    "fankui",
    "yue",
    "youxian",
    "qiehuanxiangmu"
  );
  private static final Set<String> FIXED_BALANCE_TYPES = Set.of("29", "xuemei", "liunian", "axx", "aixuexi", "hzw", "benz");

  private final HypzMap hypzMap;
  private final ObjectMapper objectMapper;
  private final HypzHttpClient httpClient;

  public HypzSvcImpl(HypzMap hypzMap, ObjectMapper objectMapper, HypzHttpClient httpClient) {
    this.hypzMap = hypzMap;
    this.objectMapper = objectMapper;
    this.httpClient = httpClient;
  }

  @Override
  public HypzMetaVo meta(Integer currentUid) {
    ensureAdmin(currentUid);
    Map<String, String> seed = new LinkedHashMap<>();
    seed.put("29", "29通用");
    seed.put("xuemei", "学妹");
    seed.put("liunian", "流年");
    seed.put("1122", "SpaceX");
    seed.put("axx", "爱学习");
    seed.put("xxtgf", "学习通官方");
    seed.put("zjygf", "职教云官方");
    seed.put("hzw", "海贼王");
    seed.put("Benz", "Benz");

    try {
      for (Map<String, Object> row : hypzMap.queryDistinctTypesFromHuoyuan()) {
        String value = trim(String.valueOf(row.get("value")));
        if (!value.isEmpty()) {
          seed.putIfAbsent(normPt(value), value);
        }
      }
    } catch (Exception ignored) {
    }

    try {
      for (Map<String, Object> row : hypzMap.queryDistinctTypesFromHuoyuanpz()) {
        String value = trim(String.valueOf(row.get("value")));
        if (!value.isEmpty()) {
          seed.putIfAbsent(normPt(value), value);
        }
      }
    } catch (Exception ignored) {
    }

    List<Map<String, String>> typeOptions = new ArrayList<>();
    for (Map.Entry<String, String> e : seed.entrySet()) {
      typeOptions.add(Map.of("value", e.getKey(), "label", e.getValue()));
    }

    Map<String, Integer> typeAuthModes = new LinkedHashMap<>();
    if (hasColumn("rzfs")) {
      try {
        for (Map<String, Object> row : hypzMap.queryTypeAuthModes()) {
          String pt = normPt(String.valueOf(row.get("pt"))).toLowerCase(Locale.ROOT);
          int rzfs = parseInt(row.get("rzfs"), 1);
          if (rzfs < 1 || rzfs > 4) rzfs = 1;
          if (!pt.isEmpty()) {
            typeAuthModes.put(pt, rzfs);
          }
        }
      } catch (Exception ignored) {
      }
    }

    return new HypzMetaVo(typeOptions, typeAuthModes);
  }

  @Override
  public PageData<Map<String, Object>> list(Integer currentUid, int page, int size, String keyword, String pt, String status) {
    ensureAdmin(currentUid);

    int current = Math.max(page, 1);
    int limit = Math.min(Math.max(size, 1), 200);
    int offset = (current - 1) * limit;

    List<Object> args = new ArrayList<>();
    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    String kw = trim(keyword);
    if (!kw.isEmpty()) {
      String like = "%" + kw + "%";
      where.append(" AND (CAST(hid AS CHAR) LIKE ? OR pt LIKE ? OR name LIKE ? OR user LIKE ? OR url LIKE ?)");
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
    }
    String safePt = normPt(pt);
    if (!safePt.isEmpty()) {
      if ("axx".equalsIgnoreCase(safePt)) {
        where.append(" AND (pt=? OR LOWER(pt)='aixuexi')");
      } else {
        where.append(" AND pt=?");
      }
      args.add(safePt);
    }
    String st = trim(status);
    if ("0".equals(st) || "1".equals(st)) {
      where.append(" AND status=?");
      args.add(st);
    }

    long total = hypzMap.countByFilter(where.toString(), args);
    String sql = "SELECT * FROM " + TABLE + where + " ORDER BY hid ASC LIMIT ?, ?";
    List<Object> pageArgs = new ArrayList<>(args);
    pageArgs.add(offset);
    pageArgs.add(limit);
    List<Map<String, Object>> rows = hypzMap.queryForList(sql, pageArgs);

    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      out.add(normalizeRow(row));
    }

    return PageData.of(out, total, current, limit);
  }

  @Override
  @Transactional
  public Integer create(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    Map<String, Object> source = payload == null ? Collections.emptyMap() : payload;

    String pt = normPt(String.valueOf(source.get("pt")));
    String name = trim(String.valueOf(source.get("name")));
    String url = trim(String.valueOf(source.get("url")));
    if (pt.isEmpty()) throw new HypzBizEx(400, "pt is required");
    if (name.isEmpty()) throw new HypzBizEx(400, "name is required");
    if (url.isEmpty()) throw new HypzBizEx(400, "url is required");

    List<String> cols = new ArrayList<>();
    List<Object> vals = new ArrayList<>();
    add(cols, vals, "pt", pt);
    add(cols, vals, "name", name);
    add(cols, vals, "url", url);

    add(cols, vals, "user", txt(source.get("user")));
    add(cols, vals, "pass", txt(source.get("pass")));
    add(cols, vals, "token", txt(source.get("token")));
    add(cols, vals, "ip", txt(source.get("ip")));
    add(cols, vals, "cookie", txt(source.get("cookie")));
    add(cols, vals, "money", txt(source.get("money")));
    add(cols, vals, "moneyyz", txt(source.get("moneyyz")));
    add(cols, vals, "status", normalizeStatus(source.get("status"), "0"));

    add(cols, vals, "rzfs", parseInt(source.get("rzfs"), 1));
    add(cols, vals, "gonggong_cs", asJsonObject(source.get("gonggong_cs"), "gonggong_cs"));
    add(cols, vals, "gonggong_tou", asJsonObject(source.get("gonggong_tou"), "gonggong_tou"));
    for (String key : MODULE_KEYS) {
      add(cols, vals, key + "_kg", parseFlag(source.get(key + "_kg"), key + "_kg"));
      add(cols, vals, key + "_pz", asJsonObject(source.get(key + "_pz"), key + "_pz"));
    }
    add(cols, vals, "zt", parseFlag(source.get("zt"), "zt"));
    add(cols, vals, "beizhu", txt(source.get("beizhu")));
    add(cols, vals, "addtime", now());
    add(cols, vals, "endtime", now());

    String placeholders = cols.stream().map(v -> "?").collect(Collectors.joining(","));
    String sql = "INSERT INTO " + TABLE + " (" + String.join(",", cols) + ") VALUES (" + placeholders + ")";
    Integer key = hypzMap.insertAndReturnKey(sql, vals);
    return key == null ? 0 : key;
  }

  @Override
  @Transactional
  public boolean update(Integer currentUid, Integer hid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    if (hid == null || hid <= 0) throw new HypzBizEx(400, "invalid hid");
    Map<String, Object> source = payload == null ? Collections.emptyMap() : payload;

    List<String> sets = new ArrayList<>();
    List<Object> vals = new ArrayList<>();
    put(sets, vals, source, "pt", v -> normPt(txt(v)));
    put(sets, vals, source, "name", this::txt);
    put(sets, vals, source, "url", this::txt);
    put(sets, vals, source, "user", this::txt);
    put(sets, vals, source, "pass", this::txt);
    put(sets, vals, source, "token", this::txt);
    put(sets, vals, source, "ip", this::txt);
    put(sets, vals, source, "cookie", this::txt);
    put(sets, vals, source, "money", this::txt);
    put(sets, vals, source, "moneyyz", this::txt);
    put(sets, vals, source, "status", v -> normalizeStatus(v, "0"));

    put(sets, vals, source, "rzfs", v -> parseInt(v, 1));
    put(sets, vals, source, "gonggong_cs", v -> asJsonObject(v, "gonggong_cs"));
    put(sets, vals, source, "gonggong_tou", v -> asJsonObject(v, "gonggong_tou"));
    for (String key : MODULE_KEYS) {
      put(sets, vals, source, key + "_kg", v -> parseFlag(v, key + "_kg"));
      put(sets, vals, source, key + "_pz", v -> asJsonObject(v, key + "_pz"));
    }
    put(sets, vals, source, "zt", v -> parseFlag(v, "zt"));
    put(sets, vals, source, "beizhu", this::txt);

    if (hasColumn("endtime")) {
      sets.add("endtime=?");
      vals.add(now());
    }
    if (sets.isEmpty()) throw new HypzBizEx(400, "no fields to update");

    vals.add(hid);
    String sql = "UPDATE " + TABLE + " SET " + String.join(",", sets) + " WHERE hid=? LIMIT 1";
    return hypzMap.update(sql, vals.toArray()) > 0;
  }

  @Override
  @Transactional
  public Map<String, Object> syncBalance(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);

    List<Integer> safeIds = dedupIds(ids);
    List<Map<String, Object>> rows = hypzMap.queryBalanceRows(safeIds, hasColumn("yue_kg"), hasColumn("yue_pz"));

    int success = 0;
    int failed = 0;
    int skipped = 0;
    List<Map<String, Object>> details = new ArrayList<>();
    String syncAt = now();

    for (Map<String, Object> row : rows) {
      String pt = txt(row.get("pt")).toLowerCase(Locale.ROOT);
      int hid = parseInt(row.get("hid"), 0);
      boolean fixedType = FIXED_BALANCE_TYPES.contains(pt);
      if (!fixedType && parseInt(row.get("yue_kg"), 0) != 1) {
        skipped++;
        continue;
      }

      try {
        String money = fixedType ? syncFixed(row) : syncCustom(row);
        if (trim(money).isEmpty()) {
          throw new HypzBizEx(500, "查询余额失败");
        }
        hypzMap.update("UPDATE " + TABLE + " SET money=?, endtime=? WHERE hid=? LIMIT 1", money, syncAt, hid);
        success++;
      } catch (Exception ex) {
        failed++;
        if (details.size() < 20) {
          details.add(Map.of("hid", hid, "name", txt(row.get("name")), "message", ex.getMessage() == null ? "同步失败" : ex.getMessage()));
        }
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", rows.size());
    out.put("success", success);
    out.put("failed", failed);
    out.put("skipped", skipped);
    out.put("updatedAt", syncAt);
    out.put("details", details);
    return out;
  }

  @Override
  @Transactional
  public boolean deleteBatch(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safe = dedupIds(ids);
    if (safe.isEmpty()) throw new HypzBizEx(400, "ids is required");
    return hypzMap.deleteByIds(safe) >= 0;
  }

  @Override
  @Transactional
  public boolean deleteOne(Integer currentUid, Integer hid) {
    ensureAdmin(currentUid);
    if (hid == null || hid <= 0) throw new HypzBizEx(400, "invalid hid");
    return hypzMap.deleteByHid(hid) >= 0;
  }

  private String syncFixed(Map<String, Object> row) {
    String pt = txt(row.get("pt")).toLowerCase(Locale.ROOT);
    Map<String, Object> resp;
    if ("axx".equals(pt) || "aixuexi".equals(pt)) {
      String url = joinUrl(txt(row.get("url")), "/api/getinfo");
      resp = httpClient.postForm(url, Map.of("token", resolveAxxToken(row)), null);
    } else {
      String url = joinUrl(txt(row.get("url")), "/api.php?act=getmoney");
      resp = httpClient.postForm(url, Map.of("uid", txt(row.get("user")), "key", txt(row.get("pass"))), null);
    }
    return moneyFromResponse(resp);
  }

  private String syncCustom(Map<String, Object> row) {
    JsonNode config;
    try {
      config = objectMapper.readTree(txt(row.get("yue_pz")).isBlank() ? "{}" : txt(row.get("yue_pz")));
    } catch (Exception ex) {
      throw new HypzBizEx(400, "余额接口配置错误");
    }

    String method = trim(config.path("method").asText(config.path("m").asText("POST_FORM"))).toUpperCase(Locale.ROOT);
    if ("POST".equals(method)) method = "POST_FORM";
    String path = trim(config.path("path").asText(config.path("u").asText("")));
    if (path.isEmpty()) throw new HypzBizEx(400, "余额接口路径未配置");

    String url = joinUrl(txt(row.get("url")), path);
    Map<String, Object> req = new LinkedHashMap<>();
    JsonNode reqMap = config.path("reqMap");
    if (reqMap.isArray()) {
      for (JsonNode item : reqMap) {
        String upstream = trim(item.path("upstream").asText(""));
        String local = trim(item.path("local").asText(""));
        if (!upstream.isEmpty() && !local.isEmpty()) {
          req.put(upstream, resolveLocal(local, row));
        }
      }
    }
    if (req.isEmpty()) {
      req.put("uid", txt(row.get("user")));
      req.put("key", txt(row.get("pass")));
    }

    Map<String, Object> resp = switch (method) {
      case "GET" -> httpClient.getJson(url + "?" + req.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(String.valueOf(e.getValue()), StandardCharsets.UTF_8)).collect(Collectors.joining("&")), null);
      case "POST_JSON" -> httpClient.postJson(url, req, null);
      default -> httpClient.postForm(url, req, null);
    };
    return moneyFromResponse(resp);
  }

  private String moneyFromResponse(Map<String, Object> resp) {
    if (resp == null || resp.isEmpty()) return "";
    String money = trim(txt(resp.get("money")));
    if (!money.isEmpty()) return money;
    Object data = resp.get("data");
    if (data instanceof Map<?, ?> map) {
      money = trim(String.valueOf(map.get("money")));
      if (!money.isEmpty()) return money;
    }
    Object result = resp.get("result");
    if (result instanceof Map<?, ?> map) {
      money = trim(String.valueOf(map.get("money")));
      if (!money.isEmpty()) return money;
    }
    return "";
  }

  private Object resolveLocal(String local, Map<String, Object> row) {
    String key = trim(local);
    if (key.startsWith("{") && key.endsWith("}")) key = key.substring(1, key.length() - 1);
    return switch (key) {
      case "uid", "user", "hy_user" -> txt(row.get("user"));
      case "key", "pass", "hy_pass" -> txt(row.get("pass"));
      case "token", "hy_token" -> txt(row.get("token"));
      case "cookie", "hy_cookie" -> txt(row.get("cookie"));
      default -> key;
    };
  }

  private String resolveAxxToken(Map<String, Object> row) {
    String token = trim(txt(row.get("token")));
    if (!token.isEmpty()) return token;
    String pass = trim(txt(row.get("pass")));
    if (!pass.isEmpty()) return pass;
    return txt(row.get("user"));
  }

  private Map<String, Object> normalizeRow(Map<String, Object> row) {
    Map<String, Object> out = new LinkedHashMap<>(row);
    out.put("pt", normPt(txt(row.get("pt"))));
    out.put("status", normalizeStatus(row.get("status"), "0"));
    out.put("rzfs", parseInt(row.get("rzfs"), 1));
    out.put("zt", parseInt(row.get("zt"), 1));
    for (String key : MODULE_KEYS) {
      out.put(key + "_kg", parseInt(row.get(key + "_kg"), 0));
      Object pz = row.get(key + "_pz");
      out.put(key + "_pz", pz == null ? "{}" : String.valueOf(pz));
    }
    out.putIfAbsent("gonggong_cs", "{}");
    out.putIfAbsent("gonggong_tou", "{}");
    return out;
  }

  private void add(List<String> cols, List<Object> vals, String col, Object val) {
    if (hasColumn(col)) {
      cols.add(col);
      vals.add(val);
    }
  }

  private void put(List<String> sets, List<Object> vals, Map<String, Object> source, String col, java.util.function.Function<Object, Object> cvt) {
    if (!hasColumn(col) || !source.containsKey(col)) return;
    sets.add(col + "=?");
    vals.add(cvt.apply(source.get(col)));
  }

  private boolean hasColumn(String col) {
    return hypzMap.hasColumn(TABLE, col);
  }

  private List<Integer> dedupIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) return new ArrayList<>();
    Set<Integer> set = new LinkedHashSet<>();
    for (Integer id : ids) {
      if (id != null && id > 0) set.add(id);
    }
    return new ArrayList<>(set);
  }

  private int parseInt(Object v, int dft) {
    if (v == null) return dft;
    if (v instanceof Number n) return n.intValue();
    try {
      return Integer.parseInt(trim(String.valueOf(v)));
    } catch (Exception ignored) {
      return dft;
    }
  }

  private int parseFlag(Object v, String field) {
    int n = parseInt(v, 0);
    if (n != 0 && n != 1) throw new HypzBizEx(400, field + " must be 0 or 1");
    return n;
  }

  private String asJsonObject(Object v, String field) {
    if (v == null) return "{}";
    try {
      JsonNode node = v instanceof String s ? objectMapper.readTree(s.isBlank() ? "{}" : s) : objectMapper.valueToTree(v);
      if (!node.isObject()) throw new HypzBizEx(400, field + " must be json object");
      return objectMapper.writeValueAsString(node);
    } catch (HypzBizEx ex) {
      throw ex;
    } catch (Exception ex) {
      throw new HypzBizEx(400, field + " is invalid json object");
    }
  }

  private String normalizeStatus(Object v, String dft) {
    String s = trim(String.valueOf(v));
    return ("0".equals(s) || "1".equals(s)) ? s : dft;
  }

  private String now() {
    return LocalDateTime.now().format(FMT);
  }

  private String normPt(String value) {
    String v = trim(value);
    if ("aixuexi".equalsIgnoreCase(v)) return "axx";
    if ("benz".equalsIgnoreCase(v)) return "Benz";
    return v;
  }

  private String joinUrl(String baseRaw, String pathRaw) {
    String base = trim(baseRaw);
    String path = trim(pathRaw);
    if (path.startsWith("http://") || path.startsWith("https://")) return path;
    if (!base.startsWith("http://") && !base.startsWith("https://")) base = "http://" + base;
    if (base.endsWith("/") && path.startsWith("/")) return base + path.substring(1);
    if (!base.endsWith("/") && !path.startsWith("/")) return base + "/" + path;
    return base + path;
  }

  private String txt(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String trim(String value) {
    return value == null ? "" : value.trim();
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) throw new HypzBizEx(401, "Unauthorized");
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!Integer.valueOf(1).equals(uid)) throw new HypzBizEx(403, "No permission");
  }
}
