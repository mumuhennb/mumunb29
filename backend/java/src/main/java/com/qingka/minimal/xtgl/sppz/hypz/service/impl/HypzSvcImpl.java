package com.qingka.minimal.xtgl.sppz.hypz.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.lwxd.yylw.support.YylwGateway;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.sppz.hypz.exception.HypzBizEx;
import com.qingka.minimal.xtgl.sppz.hypz.mapper.HypzMap;
import com.qingka.minimal.xtgl.sppz.hypz.service.HypzSvc;
import com.qingka.minimal.xtgl.sppz.hypz.support.HypzHttpClient;
import com.qingka.minimal.xtgl.sppz.hypz.vo.HypzMetaVo;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
  private static final Set<String> FIXED_BALANCE_TYPES = Set.of(
    "29",
    "xuemei",
    "liunian",
    "axx",
    "aixuexi",
    "hzw",
    "benz",
    "yylw",
    "youyou",
    "zwlw",
    "zhiwen"
  );
  private static final String BIZ_CATEGORY_DEFAULT = "wangke";
  private static final Set<String> BIZ_CATEGORY_VALUES = Set.of(
    "wangke",
    "lunwen",
    "daka",
    "yundong",
    "gaizhangbingli",
    "qiangguo"
  );
  private static final List<Map<String, String>> BIZ_CATEGORY_OPTIONS = List.of(
    Map.of("value", "wangke", "label", "\u7f51\u8bfe"),
    Map.of("value", "lunwen", "label", "\u8bba\u6587"),
    Map.of("value", "daka", "label", "\u6253\u5361"),
    Map.of("value", "yundong", "label", "\u8fd0\u52a8"),
    Map.of("value", "gaizhangbingli", "label", "\u76d6\u7ae0\u75c5\u5386"),
    Map.of("value", "qiangguo", "label", "\u5f3a\u56fd")
  );

  private static final List<YylwServicePreset> YYLW_SERVICE_PRESETS = List.of(
    new YylwServicePreset("paper", "\u8bba\u6587\u751f\u6210", new BigDecimal("5.00")),
    new YylwServicePreset("rewrite_text", "\u6587\u672c\u6539\u5199", new BigDecimal("16.25")),
    new YylwServicePreset("rewrite_document", "\u6587\u6863\u6539\u5199", new BigDecimal("16.25")),
    new YylwServicePreset("polish_text", "\u6587\u672c\u6da6\u8272", new BigDecimal("16.25")),
    new YylwServicePreset("polish_document", "\u6587\u6863\u6da6\u8272", new BigDecimal("16.25")),
    new YylwServicePreset("taskbook", "\u4efb\u52a1\u4e66", new BigDecimal("16.25")),
    new YylwServicePreset("proposal", "\u5f00\u9898\u62a5\u544a", new BigDecimal("13.25")),
    new YylwServicePreset("reduce_aigc", "AIGC\u964d\u75d5", new BigDecimal("25.00")),
    new YylwServicePreset("internship_log", "\u5b9e\u4e60\u65e5\u5fd7", new BigDecimal("1.00")),
    new YylwServicePreset("internship_weekly", "\u5b9e\u4e60\u5468\u8bb0", new BigDecimal("1.00")),
    new YylwServicePreset("internship_report", "\u5b9e\u4e60\u62a5\u544a", new BigDecimal("1.00")),
    new YylwServicePreset("format", "\u683c\u5f0f\u8c03\u6574", new BigDecimal("3.00")),
    new YylwServicePreset("literature_review", "\u6587\u732e\u7efc\u8ff0", new BigDecimal("1.20")),
    new YylwServicePreset("ppt", "PPT", new BigDecimal("5.00"))
  );
  private static final Map<String, YylwServicePreset> YYLW_SERVICE_PRESET_MAP = YYLW_SERVICE_PRESETS
    .stream()
    .collect(Collectors.toMap(YylwServicePreset::serviceKey, item -> item, (a, b) -> a, LinkedHashMap::new));
  private static final List<YylwServicePreset> ZWLW_SERVICE_PRESETS = List.of(
    new YylwServicePreset("zhiwen6000", "\u8bba\u65876000\u5b57", new BigDecimal("20.00")),
    new YylwServicePreset("zhiwen8000", "\u8bba\u65878000\u5b57", new BigDecimal("26.00")),
    new YylwServicePreset("zhiwen10000", "\u8bba\u658710000\u5b57", new BigDecimal("32.00")),
    new YylwServicePreset("zhiwen12000", "\u8bba\u658712000\u5b57", new BigDecimal("38.00")),
    new YylwServicePreset("zhiwen15000", "\u8bba\u658715000\u5b57", new BigDecimal("46.00")),
    new YylwServicePreset("zhiwenktbg", "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u5f00\u9898\u62a5\u544a", new BigDecimal("2.00")),
    new YylwServicePreset("zhiwenrws", "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u4efb\u52a1\u4e66", new BigDecimal("2.00")),
    new YylwServicePreset(
      "zhiwenjiangchong",
      "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u964d\u4f4eAIGC\u75d5\u8ff9",
      new BigDecimal("5.00")
    ),
    new YylwServicePreset(
      "zhiwenjdaigcl",
      "\u8bba\u6587\u670d\u52a1-\u67e5\u91cd/AIGC\u964d\u91cd(\u5343\u5b57)",
      new BigDecimal("5.00")
    ),
    new YylwServicePreset(
      "zhiwenxgdl",
      "\u8bba\u6587\u670d\u52a1-\u6bb5\u843d\u6539\u5199(\u5343\u5b57)",
      new BigDecimal("5.00")
    )
  );
  private static final Map<String, YylwServicePreset> ZWLW_SERVICE_PRESET_MAP = ZWLW_SERVICE_PRESETS
    .stream()
    .collect(Collectors.toMap(YylwServicePreset::serviceKey, item -> item, (a, b) -> a, LinkedHashMap::new));
  private static final String HUOYUAN_GOODS_PZ_COL = "goods_pz";
  private static final String YYLW_CONFIG_JSON_KEY = "yylw_service_config";
  private static final String YYLW_CONFIG_JSON_KEY_ALT1 = "yylwPriceConfig";
  private static final String YYLW_CONFIG_JSON_KEY_ALT2 = "yylw_price_config";
  private static final String ZWLW_CONFIG_JSON_KEY = "zwlw_service_config";
  private static final String ZWLW_CONFIG_JSON_KEY_ALT1 = "zwlwPriceConfig";
  private static final String ZWLW_CONFIG_JSON_KEY_ALT2 = "zwlw_price_config";
  private static final String ADZS_CONFIG_JSON_KEY = "adzs_service_config";
  private static final String ADZS_CONFIG_JSON_KEY_ALT1 = "adzsPriceConfig";
  private static final String ADZS_CONFIG_JSON_KEY_ALT2 = "adzs_price_config";
  private static final List<YylwServicePreset> ADZS_SERVICE_PRESETS = List.of(
    new YylwServicePreset("adlw", "\u9ad8\u7ea7\u8bba\u6587", new BigDecimal("20.00")),
    new YylwServicePreset("adlwkt", "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u5f00\u9898\u62a5\u544a", new BigDecimal("0.50")),
    new YylwServicePreset("adlwrws", "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u4efb\u52a1\u4e66", new BigDecimal("0.50")),
    new YylwServicePreset("adlwaigc", "\u8bba\u6587\u589e\u503c\u670d\u52a1-AIGC\u964d\u91cd", new BigDecimal("0.50")),
    new YylwServicePreset("adkaiti", "\u5f00\u9898\u62a5\u544a", new BigDecimal("2.00")),
    new YylwServicePreset("adrws", "\u4efb\u52a1\u4e66", new BigDecimal("2.00")),
    new YylwServicePreset("adshixi", "\u5b9e\u4e60\u62a5\u544a", new BigDecimal("2.00")),
    new YylwServicePreset("adshizirizhi", "\u5b9e\u4e60\u65e5\u5fd7", new BigDecimal("2.00")),
    new YylwServicePreset("adreduceaigc", "AIGC\u964d\u91cd", new BigDecimal("0.80")),
    new YylwServicePreset("adwenxain", "\u6587\u732e\u83b7\u53d6", new BigDecimal("0.00")),
    new YylwServicePreset("adrewrite", "\u6bb5\u843d\u6539\u5199", new BigDecimal("0.00")),
    new YylwServicePreset("adillustration", "\u6bb5\u843d\u914d\u56fe", new BigDecimal("0.00")),
    new YylwServicePreset("adcreatechart", "\u56fe\u8868\u751f\u6210", new BigDecimal("0.00")),
    new YylwServicePreset("adcreatetitle", "\u9898\u76ee\u751f\u6210", new BigDecimal("0.00")),
    new YylwServicePreset("adcreateoutline", "\u5927\u7eb2\u751f\u6210", new BigDecimal("0.00")),
    new YylwServicePreset("adaigc", "AIGC\u91d1\u989d\u4f30\u7b97", new BigDecimal("0.00")),
    new YylwServicePreset("adppt", "PPT\u751f\u6210", new BigDecimal("5.00"))
  );
  private static final Map<String, YylwServicePreset> ADZS_SERVICE_PRESET_MAP = ADZS_SERVICE_PRESETS
    .stream()
    .collect(Collectors.toMap(YylwServicePreset::serviceKey, item -> item, (a, b) -> a, LinkedHashMap::new));


  private final HypzMap hypzMap;
  private final ObjectMapper objectMapper;
  private final HypzHttpClient httpClient;
  private final AdminRoleSupport adminRoleSupport;
  private final YylwGateway yylwGateway;

  public HypzSvcImpl(
    HypzMap hypzMap,
    ObjectMapper objectMapper,
    HypzHttpClient httpClient,
    AdminRoleSupport adminRoleSupport,
    YylwGateway yylwGateway
  ) {
    this.hypzMap = hypzMap;
    this.objectMapper = objectMapper;
    this.httpClient = httpClient;
    this.adminRoleSupport = adminRoleSupport;
    this.yylwGateway = yylwGateway;
  }

  @Override
  public HypzMetaVo meta(Integer currentUid) {
    ensureAdmin(currentUid);
    Map<String, String> seed = new LinkedHashMap<>();
    seed.put("29", "29\u901a\u7528");
    seed.put("xuemei", "\u5b66\u59b9");
    seed.put("liunian", "\u6d41\u5e74");
    seed.put("1122", "SpaceX");
    seed.put("axx", "\u7231\u5b66\u4e60");
    seed.put("xxtgf", "\u5b66\u4e60\u901a\u5b98\u65b9");
    seed.put("zjygf", "\u804c\u6559\u4e91\u5b98\u65b9");
    seed.put("hzw", "\u6d77\u8d3c\u738b");
    seed.put("Benz", "Benz");
    seed.put("yylw", "\u4f18\u4f18\u8bba\u6587");
    seed.put("zwlw", "\u667a\u6587\u8bba\u6587");
    seed.put("adzs", "\u7231\u70b9\u52a9\u624b");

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

    Map<String, Integer> bizCategoryStats = queryBizCategoryStats();
    return new HypzMetaVo(typeOptions, BIZ_CATEGORY_OPTIONS, bizCategoryStats, typeAuthModes);
  }

  @Override
  public PageData<Map<String, Object>> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String pt,
    String bizCategory,
    String status
  ) {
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
      boolean needArg = true;
      if ("axx".equalsIgnoreCase(safePt)) {
        where.append(" AND (pt=? OR LOWER(pt)='aixuexi')");
      } else if ("yylw".equalsIgnoreCase(safePt)) {
        where.append(" AND (LOWER(pt)='yylw' OR LOWER(pt)='youyou')");
        needArg = false;
      } else if ("zwlw".equalsIgnoreCase(safePt)) {
        where.append(" AND (LOWER(pt)='zwlw' OR LOWER(pt)='zhiwen')");
        needArg = false;
      } else if ("adzs".equalsIgnoreCase(safePt)) {
        where.append(" AND (LOWER(pt)='adzs' OR LOWER(pt)='adlw' OR LOWER(pt)='aidian')");
        needArg = false;
      } else {
        where.append(" AND pt=?");
      }
      if (needArg) {
        args.add(safePt);
      }
    }
    String safeBizCategory = normalizeBizCategoryFilter(bizCategory);
    if (!safeBizCategory.isEmpty()) {
      where.append(" AND ").append(buildBizCategorySqlExpr()).append("=?");
      args.add(safeBizCategory);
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
    String bizCategory = normalizeBizCategory(source.get("biz_category"), pt);
    String name = trim(String.valueOf(source.get("name")));
    String url = trim(String.valueOf(source.get("url")));
    if (pt.isEmpty()) throw new HypzBizEx(400, "pt is required");
    if (name.isEmpty()) throw new HypzBizEx(400, "name is required");
    if (url.isEmpty()) throw new HypzBizEx(400, "url is required");

    List<String> cols = new ArrayList<>();
    List<Object> vals = new ArrayList<>();
    add(cols, vals, "pt", pt);
    add(cols, vals, "biz_category", bizCategory);
    add(cols, vals, "name", name);
    add(cols, vals, "url", url);

    add(cols, vals, "user", txt(source.get("user")));
    add(cols, vals, "pass", txt(source.get("pass")));
    add(cols, vals, "token", txt(source.get("token")));
    add(cols, vals, "ip", txt(source.get("ip")));
    add(cols, vals, "cookie", txt(source.get("cookie")));
    add(cols, vals, "money", txt(source.get("money")));
    add(cols, vals, "moneyyz", txt(source.get("moneyyz")));
    add(cols, vals, "order_sync_kg", parseFlag(source.containsKey("order_sync_kg") ? source.get("order_sync_kg") : 1, "order_sync_kg"));
    add(cols, vals, "status", normalizeStatus(source.get("status"), "0"));

    add(cols, vals, "rzfs", parseInt(source.get("rzfs"), 1));
    add(cols, vals, "gonggong_cs", asJsonObject(source.get("gonggong_cs"), "gonggong_cs"));
    add(cols, vals, "gonggong_tou", asJsonObject(source.get("gonggong_tou"), "gonggong_tou"));
    addGoodsColumnsForCreate(cols, vals, source, bizCategory);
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
    put(sets, vals, source, "biz_category", v -> normalizeBizCategory(v, null));
    put(sets, vals, source, "name", this::txt);
    put(sets, vals, source, "url", this::txt);
    put(sets, vals, source, "user", this::txt);
    put(sets, vals, source, "pass", this::txt);
    put(sets, vals, source, "token", this::txt);
    put(sets, vals, source, "ip", this::txt);
    put(sets, vals, source, "cookie", this::txt);
    put(sets, vals, source, "money", this::txt);
    put(sets, vals, source, "moneyyz", this::txt);
    put(sets, vals, source, "order_sync_kg", v -> parseFlag(v, "order_sync_kg"));
    put(sets, vals, source, "status", v -> normalizeStatus(v, "0"));

    put(sets, vals, source, "rzfs", v -> parseInt(v, 1));
    put(sets, vals, source, "gonggong_cs", v -> asJsonObject(v, "gonggong_cs"));
    put(sets, vals, source, "gonggong_tou", v -> asJsonObject(v, "gonggong_tou"));
    String bizCategoryForGoods = resolveBizCategoryForGoodsUpdate(hid, source);
    addGoodsColumnsForUpdate(sets, vals, source, bizCategoryForGoods);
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
          throw new HypzBizEx(500, "\u67e5\u8be2\u4f59\u989d\u5931\u8d25");
        }
        hypzMap.update("UPDATE " + TABLE + " SET money=?, endtime=? WHERE hid=? LIMIT 1", money, syncAt, hid);
        success++;
      } catch (Exception ex) {
        failed++;
        if (details.size() < 20) {
          details.add(Map.of("hid", hid, "name", txt(row.get("name")), "message", ex.getMessage() == null ? "\u540c\u6b65\u4f59\u989d\u5931\u8d25" : ex.getMessage()));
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

  @Override
  public List<Map<String, Object>> listYylwServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureYylwHuoyuanConfigReady();

    Map<String, Map<String, Object>> rowMap = loadYylwServiceConfigMap();

    List<Map<String, Object>> out = new ArrayList<>();
    for (YylwServicePreset preset : YYLW_SERVICE_PRESETS) {
      Map<String, Object> row = rowMap.get(preset.serviceKey());
      BigDecimal price = row == null
        ? preset.price()
        : parseDecimal(firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")), preset.price());
      int status = row == null ? 1 : parseAdzsStatusValue(firstObj(row.get("status"), row.get("enabled"), 1));
      String serviceName = row == null
        ? preset.serviceName()
        : trim(txt(firstObj(row.get("serviceName"), row.get("service_name"), row.get("title"), row.get("name"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", 0);
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status == 0 ? 0 : 1);
      out.add(item);
      rowMap.remove(preset.serviceKey());
    }

    for (Map.Entry<String, Map<String, Object>> entry : rowMap.entrySet()) {
      String key = entry.getKey();
      Map<String, Object> row = entry.getValue();
      BigDecimal price = parseDecimal(
        firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")),
        BigDecimal.ZERO
      );
      int status = parseAdzsStatusValue(firstObj(row.get("status"), row.get("enabled"), 1));
      String serviceName = trim(txt(firstObj(row.get("serviceName"), row.get("service_name"), row.get("title"))));
      if (serviceName.isEmpty()) {
        serviceName = key;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", 0);
      item.put("serviceKey", key);
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status == 0 ? 0 : 1);
      out.add(item);
    }
    return out;
  }

  @Override
  @Transactional
  public boolean saveYylwServiceConfig(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    ensureYylwHuoyuanConfigReady();
    Map<String, Object> source = payload == null ? Collections.emptyMap() : payload;

    String serviceKey = normalizeYylwServiceKey(
      source.containsKey("serviceKey") ? source.get("serviceKey") : source.get("service_type")
    );
    if (serviceKey.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidYylwServiceKey(serviceKey)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }
    YylwServicePreset preset = YYLW_SERVICE_PRESET_MAP.get(serviceKey);

    String serviceName = trim(txt(source.containsKey("serviceName") ? source.get("serviceName") : source.get("service_name")));
    if (serviceName.isEmpty()) {
      serviceName = preset == null ? serviceKey : preset.serviceName();
    }
    BigDecimal fallbackPrice = preset == null ? BigDecimal.ZERO : preset.price();
    BigDecimal price = parseDecimal(source.containsKey("price") ? source.get("price") : source.get("base_price"), fallbackPrice);
    if (price.compareTo(BigDecimal.ZERO) < 0) {
      throw new HypzBizEx(400, "price must be >= 0");
    }
    int status = parseFlag(source.containsKey("status") ? source.get("status") : 1, "status");

    Map<String, Map<String, Object>> configMap = loadYylwServiceConfigMap();
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("serviceKey", serviceKey);
    item.put("serviceName", serviceName);
    item.put("price", price.setScale(2, RoundingMode.HALF_UP));
    item.put("status", status == 0 ? 0 : 1);
    configMap.put(serviceKey, item);
    saveYylwServiceConfigMap(configMap);
    return true;
  }

  @Override
  @Transactional
  public boolean deleteYylwServiceConfig(Integer currentUid, String serviceKey) {
    ensureAdmin(currentUid);
    ensureYylwHuoyuanConfigReady();

    String key = normalizeYylwServiceKey(serviceKey);
    if (key.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidYylwServiceKey(key)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }

    Map<String, Map<String, Object>> configMap = loadYylwServiceConfigMap();
    configMap.remove(key);
    saveYylwServiceConfigMap(configMap);
    return true;
  }

  private boolean isValidYylwServiceKey(String key) {
    return key.matches("^[a-z0-9][a-z0-9_-]{0,63}$");
  }

  @Override
  @Transactional
  public Map<String, Object> initYylwServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureYylwHuoyuanConfigReady();

    Map<String, Map<String, Object>> configMap = new LinkedHashMap<>();
    for (YylwServicePreset preset : YYLW_SERVICE_PRESETS) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", preset.serviceName());
      item.put("price", preset.price().setScale(2, RoundingMode.HALF_UP));
      item.put("status", 1);
      configMap.put(preset.serviceKey(), item);
    }
    saveYylwServiceConfigMap(configMap);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", YYLW_SERVICE_PRESETS.size());
    out.put("success", YYLW_SERVICE_PRESETS.size());
    out.put("updatedAt", now());
    return out;
  }

  @Override
  public List<Map<String, Object>> listZwlwServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureZwlwHuoyuanConfigReady();

    Map<String, Map<String, Object>> rowMap = loadZwlwServiceConfigMap();

    List<Map<String, Object>> out = new ArrayList<>();
    for (YylwServicePreset preset : ZWLW_SERVICE_PRESETS) {
      Map<String, Object> row = rowMap.get(preset.serviceKey());
      BigDecimal price = row == null
        ? preset.price()
        : parseDecimal(firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")), preset.price());
      int status = row == null ? 1 : parseAdzsStatusValue(firstObj(row.get("status"), row.get("enabled"), 1));
      String serviceName = row == null
        ? preset.serviceName()
        : trim(txt(firstObj(row.get("serviceName"), row.get("service_name"), row.get("title"), row.get("name"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", 0);
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status == 0 ? 0 : 1);
      out.add(item);
    }
    return out;
  }

  @Override
  @Transactional
  public boolean saveZwlwServiceConfig(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    ensureZwlwHuoyuanConfigReady();
    Map<String, Object> source = payload == null ? Collections.emptyMap() : payload;

    String serviceKey = normalizeZwlwServiceKey(
      source.containsKey("serviceKey") ? source.get("serviceKey") : source.get("service_type")
    );
    if (serviceKey.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidZwlwServiceKey(serviceKey)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }
    YylwServicePreset preset = ZWLW_SERVICE_PRESET_MAP.get(serviceKey);
    if (preset == null) {
      throw new HypzBizEx(400, "zwlw serviceKey is not allowed");
    }

    String serviceName = trim(txt(source.containsKey("serviceName") ? source.get("serviceName") : source.get("service_name")));
    if (serviceName.isEmpty()) {
      serviceName = preset == null ? serviceKey : preset.serviceName();
    }
    BigDecimal fallbackPrice = preset == null ? BigDecimal.ZERO : preset.price();
    BigDecimal price = parseDecimal(source.containsKey("price") ? source.get("price") : source.get("base_price"), fallbackPrice);
    if (price.compareTo(BigDecimal.ZERO) < 0) {
      throw new HypzBizEx(400, "price must be >= 0");
    }
    int status = parseFlag(source.containsKey("status") ? source.get("status") : 1, "status");

    Map<String, Map<String, Object>> configMap = loadZwlwServiceConfigMap();
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("serviceKey", serviceKey);
    item.put("serviceName", serviceName);
    item.put("price", price.setScale(2, RoundingMode.HALF_UP));
    item.put("status", status == 0 ? 0 : 1);
    configMap.put(serviceKey, item);
    saveZwlwServiceConfigMap(configMap);
    return true;
  }

  @Override
  @Transactional
  public boolean deleteZwlwServiceConfig(Integer currentUid, String serviceKey) {
    ensureAdmin(currentUid);
    ensureZwlwHuoyuanConfigReady();

    String key = normalizeZwlwServiceKey(serviceKey);
    if (key.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidZwlwServiceKey(key)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }

    Map<String, Map<String, Object>> configMap = loadZwlwServiceConfigMap();
    configMap.remove(key);
    saveZwlwServiceConfigMap(configMap);
    return true;
  }

  private boolean isValidZwlwServiceKey(String key) {
    return ZWLW_SERVICE_PRESET_MAP.containsKey(key);
  }

  @Override
  @Transactional
  public Map<String, Object> initZwlwServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureZwlwHuoyuanConfigReady();

    Map<String, Map<String, Object>> configMap = new LinkedHashMap<>();
    for (YylwServicePreset preset : ZWLW_SERVICE_PRESETS) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", preset.serviceName());
      item.put("price", preset.price().setScale(2, RoundingMode.HALF_UP));
      item.put("status", 1);
      configMap.put(preset.serviceKey(), item);
    }
    saveZwlwServiceConfigMap(configMap);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", ZWLW_SERVICE_PRESETS.size());
    out.put("success", ZWLW_SERVICE_PRESETS.size());
    out.put("updatedAt", now());
    return out;
  }

  @Override
  public List<Map<String, Object>> listAdzsServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureAdzsHuoyuanConfigReady();

    Map<String, Map<String, Object>> rowMap = loadAdzsServiceConfigMap();

    List<Map<String, Object>> out = new ArrayList<>();
    for (YylwServicePreset preset : ADZS_SERVICE_PRESETS) {
      Map<String, Object> row = rowMap.get(preset.serviceKey());
      BigDecimal price = row == null
        ? preset.price()
        : parseDecimal(firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")), preset.price());
      int status = row == null ? 1 : parseAdzsStatusValue(firstObj(row.get("status"), row.get("enabled"), 1));
      String serviceName = row == null
        ? preset.serviceName()
        : trim(txt(firstObj(row.get("serviceName"), row.get("service_name"), row.get("title"), row.get("name"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", 0);
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status == 0 ? 0 : 1);
      out.add(item);
    }
    return out;
  }

  @Override
  @Transactional
  public boolean saveAdzsServiceConfig(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    ensureAdzsHuoyuanConfigReady();
    Map<String, Object> source = payload == null ? Collections.emptyMap() : payload;

    String serviceKey = normalizeAdzsServiceKey(
      source.containsKey("serviceKey") ? source.get("serviceKey") : source.get("service_type")
    );
    if (serviceKey.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidAdzsServiceKey(serviceKey)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }
    YylwServicePreset preset = ADZS_SERVICE_PRESET_MAP.get(serviceKey);
    if (preset == null) {
      throw new HypzBizEx(400, "adzs serviceKey is not allowed");
    }

    String serviceName = trim(txt(source.containsKey("serviceName") ? source.get("serviceName") : source.get("service_name")));
    if (serviceName.isEmpty()) {
      serviceName = preset.serviceName();
    }
    BigDecimal price = parseDecimal(
      source.containsKey("price") ? source.get("price") : source.get("base_price"),
      preset.price()
    );
    if (price.compareTo(BigDecimal.ZERO) < 0) {
      throw new HypzBizEx(400, "price must be >= 0");
    }
    int status = parseFlag(source.containsKey("status") ? source.get("status") : 1, "status");

    Map<String, Map<String, Object>> configMap = loadAdzsServiceConfigMap();
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("serviceKey", serviceKey);
    item.put("serviceName", serviceName);
    item.put("price", price.setScale(2, RoundingMode.HALF_UP));
    item.put("status", status == 0 ? 0 : 1);
    configMap.put(serviceKey, item);
    saveAdzsServiceConfigMap(configMap);
    return true;
  }

  @Override
  @Transactional
  public boolean deleteAdzsServiceConfig(Integer currentUid, String serviceKey) {
    ensureAdmin(currentUid);
    ensureAdzsHuoyuanConfigReady();

    String key = normalizeAdzsServiceKey(serviceKey);
    if (key.isEmpty()) {
      throw new HypzBizEx(400, "serviceKey is required");
    }
    if (!isValidAdzsServiceKey(key)) {
      throw new HypzBizEx(400, "serviceKey format is invalid");
    }

    Map<String, Map<String, Object>> configMap = loadAdzsServiceConfigMap();
    configMap.remove(key);
    saveAdzsServiceConfigMap(configMap);
    return true;
  }

  private boolean isValidAdzsServiceKey(String key) {
    return ADZS_SERVICE_PRESET_MAP.containsKey(key);
  }

  @Override
  @Transactional
  public Map<String, Object> initAdzsServiceConfigs(Integer currentUid) {
    ensureAdmin(currentUid);
    ensureAdzsHuoyuanConfigReady();

    Map<String, Map<String, Object>> configMap = new LinkedHashMap<>();
    for (YylwServicePreset preset : ADZS_SERVICE_PRESETS) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceKey", preset.serviceKey());
      item.put("serviceName", preset.serviceName());
      item.put("price", preset.price().setScale(2, RoundingMode.HALF_UP));
      item.put("status", 1);
      configMap.put(preset.serviceKey(), item);
    }
    saveAdzsServiceConfigMap(configMap);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", ADZS_SERVICE_PRESETS.size());
    out.put("success", ADZS_SERVICE_PRESETS.size());
    out.put("updatedAt", now());
    return out;
  }

  private String syncFixed(Map<String, Object> row) {
    String pt = txt(row.get("pt")).toLowerCase(Locale.ROOT);
    if ("yylw".equals(pt) || "youyou".equals(pt)) {
      return syncYylwBalance(row);
    }
    if ("zwlw".equals(pt) || "zhiwen".equals(pt)) {
      return syncZwlwBalance(row);
    }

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

  private String syncYylwBalance(Map<String, Object> row) {
    YylwGateway.GatewayCfg cfg = new YylwGateway.GatewayCfg(
      txt(row.get("url")),
      txt(row.get("token")),
      txt(row.get("user")),
      txt(row.get("pass"))
    );

    YylwGateway.GatewayResp balanceResp = yylwGateway.getJson(cfg, "/api/user/balance");
    String balance = moneyFromGatewayResp(balanceResp);
    if (!balance.isEmpty()) {
      return balance;
    }

    YylwGateway.GatewayResp infoResp = yylwGateway.getJson(cfg, "/api/user/info");
    balance = moneyFromGatewayResp(infoResp);
    if (!balance.isEmpty()) {
      return balance;
    }

    String reason = trim(balanceResp == null ? "" : balanceResp.msg());
    if (reason.isEmpty()) {
      reason = trim(infoResp == null ? "" : infoResp.msg());
    }
    if (reason.isEmpty()) {
      reason = "upstream_no_balance_field";
    }
    throw new HypzBizEx(500, "\u67e5\u8be2\u4f59\u989d\u5931\u8d25: " + reason);
  }

  private String syncZwlwBalance(Map<String, Object> row) {
    String baseUrl = txt(row.get("url"));
    String username = txt(row.get("user"));
    String password = txt(row.get("pass"));
    if (baseUrl.isEmpty()) {
      throw new HypzBizEx(400, "\u667a\u6587\u4f59\u989d\u67e5\u8be2\u5931\u8d25: url\u672a\u914d\u7f6e");
    }

    String token = txt(row.get("token"));
    if (token.isEmpty()) {
      if (username.isEmpty() || password.isEmpty()) {
        throw new HypzBizEx(400, "\u667a\u6587\u4f59\u989d\u67e5\u8be2\u5931\u8d25: \u8d26\u53f7\u6216\u5bc6\u7801\u672a\u914d\u7f6e");
      }
      Map<String, Object> loginPayload = new LinkedHashMap<>();
      loginPayload.put("username", username);
      loginPayload.put("password", password);
      Map<String, Object> loginResp = httpClient.postJson(joinUrl(baseUrl, "/prod-api/login"), loginPayload, null);
      token = extractZwlwToken(loginResp);
      if (token.isEmpty()) {
        String reason = extractUpstreamMessage(loginResp);
        if (reason.isEmpty()) {
          reason = "login_failed";
        }
        throw new HypzBizEx(500, "\u667a\u6587\u4f59\u989d\u67e5\u8be2\u767b\u5f55\u5931\u8d25: " + reason);
      }
    }

    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("Authorization", "Bearer " + token);
    headers.put("token", token);
    headers.put("Token", token);

    List<Map<String, Object>> attempts = new ArrayList<>();
    attempts.add(httpClient.getJson(joinUrl(baseUrl, "/prod-api/getInfo"), headers));
    attempts.add(httpClient.getJson(joinUrl(baseUrl, "/prod-api/system/user/profile"), headers));
    attempts.add(httpClient.getJson(joinUrl(baseUrl, "/prod-api/wk/userPrice/getShopPrice?ShopCode=ktbg"), headers));
    attempts.add(httpClient.getJson(joinUrl(baseUrl, "/prod-api/wk/userPrice/getShopPrice?ShopCode=6000"), headers));
    attempts.add(httpClient.getJson(joinUrl(baseUrl, "/prod-api/wk/userPrice/getShopPrice?ShopCode=zhiwen6000"), headers));

    for (Map<String, Object> resp : attempts) {
      String balance = moneyFromResponse(resp);
      if (!balance.isEmpty()) {
        return balance;
      }
    }

    String reason = "";
    for (Map<String, Object> resp : attempts) {
      String msg = extractUpstreamMessage(resp);
      if (!msg.isEmpty()) {
        reason = msg;
        break;
      }
    }
    if (reason.isEmpty()) {
      reason = "upstream_no_balance_field";
    }
    throw new HypzBizEx(500, "\u67e5\u8be2\u667a\u6587\u4f59\u989d\u5931\u8d25: " + reason);
  }

  private String extractZwlwToken(Map<String, Object> resp) {
    if (resp == null || resp.isEmpty()) {
      return "";
    }
    String[] keys = { "token", "access_token", "accessToken", "auth_token" };
    for (String key : keys) {
      String token = trim(txt(resp.get(key)));
      if (!token.isEmpty()) {
        return token;
      }
    }
    Object data = resp.get("data");
    if (data instanceof Map<?, ?> dataMap) {
      for (String key : keys) {
        String token = trim(txt(dataMap.get(key)));
        if (!token.isEmpty()) {
          return token;
        }
      }
    }
    return "";
  }

  private String extractUpstreamMessage(Object source) {
    if (!(source instanceof Map<?, ?> map) || map.isEmpty()) {
      return "";
    }
    String[] keys = { "msg", "message", "error", "errMsg", "errmsg", "detail" };
    for (String key : keys) {
      String message = trim(txt(map.get(key)));
      if (!message.isEmpty()) {
        return message;
      }
    }
    Object data = map.get("data");
    if (data instanceof Map<?, ?>) {
      String nested = extractUpstreamMessage(data);
      if (!nested.isEmpty()) {
        return nested;
      }
    }
    Object result = map.get("result");
    if (result instanceof Map<?, ?>) {
      String nested = extractUpstreamMessage(result);
      if (!nested.isEmpty()) {
        return nested;
      }
    }
    return "";
  }

  private String syncCustom(Map<String, Object> row) {
    JsonNode config;
    try {
      config = objectMapper.readTree(txt(row.get("yue_pz")).isBlank() ? "{}" : txt(row.get("yue_pz")));
    } catch (Exception ex) {
      throw new HypzBizEx(400, "\u4f59\u989d\u914d\u7f6eJSON\u89e3\u6790\u5931\u8d25");
    }

    String method = trim(config.path("method").asText(config.path("m").asText("POST_FORM"))).toUpperCase(Locale.ROOT);
    if ("POST".equals(method)) method = "POST_FORM";
    String path = trim(config.path("path").asText(config.path("u").asText("")));
    if (path.isEmpty()) throw new HypzBizEx(400, "\u4f59\u989d\u63a5\u53e3\u8def\u5f84\u672a\u914d\u7f6e");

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
    return balanceFromAny(resp);
  }

  private String moneyFromGatewayResp(YylwGateway.GatewayResp resp) {
    if (resp == null) {
      return "";
    }
    String money = balanceFromAny(resp.raw());
    if (!money.isEmpty()) {
      return money;
    }
    return balanceFromAny(resp.data());
  }

  private String balanceFromAny(Object source) {
    if (!(source instanceof Map<?, ?> map) || map.isEmpty()) {
      return "";
    }
    String direct = balanceFromMap(map);
    if (!direct.isEmpty()) {
      return direct;
    }

    String data = balanceFromAny(map.get("data"));
    if (!data.isEmpty()) {
      return data;
    }
    String result = balanceFromAny(map.get("result"));
    if (!result.isEmpty()) {
      return result;
    }
    return balanceFromAny(map.get("payload"));
  }

  private String balanceFromMap(Map<?, ?> source) {
    if (source == null || source.isEmpty()) {
      return "";
    }
    String[] keys = { "money", "balance", "yue", "amount", "remain", "remaining", "credits", "credit" };
    for (String key : keys) {
      String parsed = moneyNumber(source.get(key));
      if (!parsed.isEmpty()) {
        return parsed;
      }
    }
    return "";
  }

  private String moneyNumber(Object value) {
    String text = trim(txt(value));
    if (text.isEmpty()) {
      return "";
    }
    text = text.replace(",", "").replace("\uFFE5", "").replace("\u00A5", "");
    try {
      return new BigDecimal(text).stripTrailingZeros().toPlainString();
    } catch (Exception ignored) {
      return "";
    }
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
    String pt = normPt(txt(row.get("pt")));
    out.put("pt", pt);
    out.put("biz_category", normalizeBizCategory(row.get("biz_category"), pt));
    out.put("status", normalizeStatus(row.get("status"), "0"));
    out.put("order_sync_kg", parseInt(row.get("order_sync_kg"), 1));
    out.put("rzfs", parseInt(row.get("rzfs"), 1));
    out.put("zt", parseInt(row.get("zt"), 1));
    for (String key : MODULE_KEYS) {
      out.put(key + "_kg", parseInt(row.get(key + "_kg"), 0));
      Object pz = row.get(key + "_pz");
      out.put(key + "_pz", pz == null ? "{}" : String.valueOf(pz));
    }
    String goodsJson = normalizeGoodsJsonForOutput(row.get(HUOYUAN_GOODS_PZ_COL));
    out.put("goods_pz", goodsJson);
    out.putIfAbsent("gonggong_cs", "{}");
    out.putIfAbsent("gonggong_tou", "{}");
    return out;
  }

  private void addGoodsColumnsForCreate(
    List<String> cols,
    List<Object> vals,
    Map<String, Object> source,
    String bizCategory
  ) {
    Object rawGoods = resolveGoodsPayload(source);
    String defaultJson = "daka".equalsIgnoreCase(trim(bizCategory)) ? "[]" : "{}";
    String goodsJson = asJsonValue(rawGoods, "goods_pz", defaultJson);
    if (hasColumn(HUOYUAN_GOODS_PZ_COL)) {
      add(cols, vals, HUOYUAN_GOODS_PZ_COL, goodsJson);
    }
  }

  private void addGoodsColumnsForUpdate(
    List<String> sets,
    List<Object> vals,
    Map<String, Object> source,
    String bizCategory
  ) {
    boolean hasGoodsPayload = source != null && source.containsKey("goods_pz");
    if (!hasGoodsPayload) {
      return;
    }
    Object rawGoods = resolveGoodsPayload(source);
    // Guardrail: older clients may submit [] while editing non-daka rows, which would wipe paper configs.
    if (!"daka".equalsIgnoreCase(trim(bizCategory)) && isEmptyJsonArrayPayload(rawGoods)) {
      return;
    }
    if (hasColumn(HUOYUAN_GOODS_PZ_COL)) {
      sets.add(HUOYUAN_GOODS_PZ_COL + "=?");
      vals.add(asJsonValue(rawGoods, "goods_pz", "{}"));
    }
  }

  private Object resolveGoodsPayload(Map<String, Object> source) {
    if (source == null || source.isEmpty()) {
      return null;
    }
    if (source.containsKey("goods_pz")) {
      return source.get("goods_pz");
    }
    return null;
  }

  private String resolveBizCategoryForGoodsUpdate(Integer hid, Map<String, Object> source) {
    String pt = source != null && source.containsKey("pt") ? normPt(txt(source.get("pt"))) : "";
    if (source != null && source.containsKey("biz_category")) {
      return normalizeBizCategory(source.get("biz_category"), pt);
    }
    Map<String, Object> row = hypzMap.queryOne("SELECT pt,biz_category FROM " + TABLE + " WHERE hid=? LIMIT 1", hid);
    if (row == null) {
      return "";
    }
    if (pt.isEmpty()) {
      pt = normPt(txt(row.get("pt")));
    }
    return normalizeBizCategory(row.get("biz_category"), pt);
  }

  private boolean isEmptyJsonArrayPayload(Object rawGoods) {
    if (rawGoods == null) {
      return false;
    }
    if (rawGoods instanceof List<?> list) {
      return list.isEmpty();
    }
    String text = trim(txt(rawGoods));
    if (text.isEmpty()) {
      return false;
    }
    if ("[]".equals(text)) {
      return true;
    }
    try {
      JsonNode node = objectMapper.readTree(text);
      return node != null && node.isArray() && node.size() == 0;
    } catch (Exception ignored) {
      return false;
    }
  }

  private String normalizeGoodsJsonForOutput(Object source) {
    String text = trim(txt(source));
    if (text.isEmpty()) {
      return "[]";
    }
    try {
      JsonNode node = objectMapper.readTree(text);
      if (node == null || node.isNull()) {
        return "[]";
      }
      if (node.isObject() || node.isArray()) {
        return objectMapper.writeValueAsString(node);
      }
      return "[]";
    } catch (Exception ignored) {
      return "[]";
    }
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

  private void ensureYylwHuoyuanConfigReady() {
    if (!hasColumn(HUOYUAN_GOODS_PZ_COL)) {
      throw new HypzBizEx(500, "missing column qingka_wangke_huoyuan.goods_pz");
    }
    if (pickYylwConfigTargetRow() == null) {
      throw new HypzBizEx(400, "missing yylw huoyuan row, please create pt=yylw/youyou first");
    }
  }

  private String normalizeYylwServiceKey(Object value) {
    String key = trim(txt(value)).toLowerCase(Locale.ROOT);
    if ("task_book".equals(key)) {
      return "taskbook";
    }
    if ("reduceaigc".equals(key) || "reduce-aigc".equals(key)) {
      return "reduce_aigc";
    }
    return key;
  }

  private Map<String, Object> pickYylwConfigTargetRow() {
    List<Map<String, Object>> rows = hypzMap.queryForList(
      "SELECT hid, pt, status, biz_category, goods_pz, xiadan_pz "
        + "FROM qingka_wangke_huoyuan "
        + "WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('yylw','youyou') "
        + "ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='yylw' THEN 0 ELSE 1 END, hid DESC"
    );
    if (rows == null || rows.isEmpty()) {
      return null;
    }
    for (Map<String, Object> row : rows) {
      String status = trim(txt(row.get("status")));
      String biz = trim(txt(row.get("biz_category"))).toLowerCase(Locale.ROOT);
      if ("0".equals(status) && ("lunwen".equals(biz) || biz.isEmpty())) {
        return row;
      }
    }
    for (Map<String, Object> row : rows) {
      if ("0".equals(trim(txt(row.get("status"))))) {
        return row;
      }
    }
    return rows.get(0);
  }

  private Map<String, Map<String, Object>> loadYylwServiceConfigMap() {
    Map<String, Object> target = pickYylwConfigTargetRow();
    if (target == null) {
      return new LinkedHashMap<>();
    }
    Map<String, Map<String, Object>> fromGoods = parseYylwServiceConfigRaw(target.get(HUOYUAN_GOODS_PZ_COL));
    if (!fromGoods.isEmpty()) {
      return fromGoods;
    }
    return new LinkedHashMap<>();
  }

  private Map<String, Map<String, Object>> parseYylwServiceConfigRaw(Object source) {
    Map<String, Map<String, Object>> out = new LinkedHashMap<>();
    Map<String, Object> root = parseJsonMapQuietly(source);
    if (root.isEmpty()) {
      return out;
    }
    Object rawConfig = firstObj(
      root.get(YYLW_CONFIG_JSON_KEY),
      root.get(YYLW_CONFIG_JSON_KEY_ALT1),
      root.get(YYLW_CONFIG_JSON_KEY_ALT2)
    );
    if (rawConfig == null) {
      return out;
    }
    if (rawConfig instanceof Map<?, ?> configMap) {
      for (Map.Entry<?, ?> entry : configMap.entrySet()) {
        String key = normalizeYylwServiceKey(entry.getKey());
        if (key.isEmpty()) {
          continue;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        if (entry.getValue() instanceof Map<?, ?> row) {
          item.putAll(copyMap(row));
        } else {
          item.put("price", entry.getValue());
        }
        item.put("serviceKey", key);
        out.put(key, item);
      }
      return out;
    }
    if (rawConfig instanceof List<?> list) {
      for (Object obj : list) {
        Map<String, Object> row = copyMap(obj);
        if (row.isEmpty()) {
          continue;
        }
        String key = normalizeYylwServiceKey(
          firstObj(row.get("serviceKey"), row.get("service_type"), row.get("serviceType"))
        );
        if (key.isEmpty()) {
          continue;
        }
        row.put("serviceKey", key);
        out.put(key, row);
      }
    }
    return out;
  }

  private void saveYylwServiceConfigMap(Map<String, Map<String, Object>> configMap) {
    Map<String, Object> target = pickYylwConfigTargetRow();
    if (target == null) {
      throw new HypzBizEx(400, "missing yylw huoyuan row");
    }
    int hid = parseInt(target.get("hid"), 0);
    if (hid <= 0) {
      throw new HypzBizEx(400, "invalid huoyuan hid");
    }

    Map<String, Object> root = parseJsonMapQuietly(target.get(HUOYUAN_GOODS_PZ_COL));
    if (root.isEmpty()) {
      root = new LinkedHashMap<>();
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    Set<String> usedKeys = new LinkedHashSet<>();
    for (YylwServicePreset preset : YYLW_SERVICE_PRESETS) {
      String key = preset.serviceKey();
      Map<String, Object> source = configMap.get(key);
      String serviceName = source == null
        ? preset.serviceName()
        : trim(txt(firstObj(source.get("serviceName"), source.get("service_name"), source.get("title"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      BigDecimal price = source == null
        ? preset.price()
        : parseDecimal(firstObj(source.get("price"), source.get("basePrice"), source.get("base_price")), preset.price());
      int status = source == null ? 1 : parseAdzsStatusValue(firstObj(source.get("status"), source.get("enabled"), 1));

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status);
      normalized.put(key, item);
      usedKeys.add(key);
    }

    for (Map.Entry<String, Map<String, Object>> entry : configMap.entrySet()) {
      String key = normalizeYylwServiceKey(entry.getKey());
      if (key.isEmpty() || usedKeys.contains(key)) {
        continue;
      }
      Map<String, Object> source = entry.getValue() == null ? new LinkedHashMap<>() : entry.getValue();
      String serviceName = trim(txt(firstObj(source.get("serviceName"), source.get("service_name"), source.get("title"))));
      if (serviceName.isEmpty()) {
        serviceName = key;
      }
      BigDecimal price = parseDecimal(
        firstObj(source.get("price"), source.get("basePrice"), source.get("base_price")),
        BigDecimal.ZERO
      );
      int status = parseAdzsStatusValue(firstObj(source.get("status"), source.get("enabled"), 1));

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status);
      normalized.put(key, item);
    }

    root.remove(YYLW_CONFIG_JSON_KEY_ALT1);
    root.remove(YYLW_CONFIG_JSON_KEY_ALT2);
    root.put(YYLW_CONFIG_JSON_KEY, normalized);

    hypzMap.update(
      "UPDATE qingka_wangke_huoyuan SET goods_pz=? WHERE hid=? LIMIT 1",
      writeJsonQuietly(root),
      hid
    );
  }

  private void ensureAdzsHuoyuanConfigReady() {
    if (!hasColumn(HUOYUAN_GOODS_PZ_COL)) {
      throw new HypzBizEx(500, "missing column qingka_wangke_huoyuan.goods_pz");
    }
    Map<String, Object> target = pickAdzsConfigTargetRow();
    if (target == null) {
      throw new HypzBizEx(400, "missing adzs huoyuan row, please create pt=adzs/adlw/aidian first");
    }
  }

  private String normalizeAdzsServiceKey(Object value) {
    String key = trim(txt(value)).toLowerCase(Locale.ROOT);
    if ("adzs".equals(key) || "aidian".equals(key)) {
      return "adlw";
    }
    if ("adlw-aigc".equals(key) || "adlw_aigc".equals(key)) {
      return "adlwaigc";
    }
    if ("adreduce".equals(key)) {
      return "adreduceaigc";
    }
    return key;
  }

  private int parseAdzsStatusValue(Object value) {
    int status = parseInt(value, 1);
    return status == 0 ? 0 : 1;
  }

  private Map<String, Object> pickAdzsConfigTargetRow() {
    List<Map<String, Object>> rows = hypzMap.queryForList(
      "SELECT hid, pt, status, biz_category, goods_pz, xiadan_pz "
        + "FROM qingka_wangke_huoyuan "
        + "WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('adzs','adlw','aidian') "
        + "ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='adzs' THEN 0 "
        + "WHEN LOWER(TRIM(IFNULL(pt,'')))='adlw' THEN 1 ELSE 2 END, hid DESC"
    );
    if (rows == null || rows.isEmpty()) {
      return null;
    }

    for (Map<String, Object> row : rows) {
      String status = trim(txt(row.get("status")));
      String biz = trim(txt(row.get("biz_category"))).toLowerCase(Locale.ROOT);
      if ("0".equals(status) && ("lunwen".equals(biz) || biz.isEmpty())) {
        return row;
      }
    }
    for (Map<String, Object> row : rows) {
      String status = trim(txt(row.get("status")));
      if ("0".equals(status)) {
        return row;
      }
    }
    return rows.get(0);
  }

  private Map<String, Map<String, Object>> loadAdzsServiceConfigMap() {
    Map<String, Object> target = pickAdzsConfigTargetRow();
    if (target == null) {
      return new LinkedHashMap<>();
    }

    Map<String, Map<String, Object>> fromGoods = parseAdzsServiceConfigRaw(target.get(HUOYUAN_GOODS_PZ_COL));
    if (!fromGoods.isEmpty()) {
      return fromGoods;
    }
    return new LinkedHashMap<>();
  }

  private Map<String, Map<String, Object>> parseAdzsServiceConfigRaw(Object source) {
    Map<String, Map<String, Object>> out = new LinkedHashMap<>();
    Map<String, Object> root = parseJsonMapQuietly(source);
    if (root.isEmpty()) {
      return out;
    }
    Object rawConfig = firstObj(
      root.get(ADZS_CONFIG_JSON_KEY),
      root.get(ADZS_CONFIG_JSON_KEY_ALT1),
      root.get(ADZS_CONFIG_JSON_KEY_ALT2)
    );
    if (rawConfig == null) {
      return out;
    }
    if (rawConfig instanceof Map<?, ?> configMap) {
      for (Map.Entry<?, ?> entry : configMap.entrySet()) {
        String key = normalizeAdzsServiceKey(entry.getKey());
        if (key.isEmpty() || !ADZS_SERVICE_PRESET_MAP.containsKey(key)) {
          continue;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        if (entry.getValue() instanceof Map<?, ?> row) {
          item.putAll(copyMap(row));
        } else {
          item.put("price", entry.getValue());
        }
        item.put("serviceKey", key);
        out.put(key, item);
      }
      return out;
    }
    if (rawConfig instanceof List<?> list) {
      for (Object obj : list) {
        Map<String, Object> row = copyMap(obj);
        if (row.isEmpty()) {
          continue;
        }
        String key = normalizeAdzsServiceKey(firstObj(row.get("serviceKey"), row.get("service_type"), row.get("shopcode")));
        if (key.isEmpty() || !ADZS_SERVICE_PRESET_MAP.containsKey(key)) {
          continue;
        }
        row.put("serviceKey", key);
        out.put(key, row);
      }
    }
    return out;
  }

  private void saveAdzsServiceConfigMap(Map<String, Map<String, Object>> configMap) {
    Map<String, Object> target = pickAdzsConfigTargetRow();
    if (target == null) {
      throw new HypzBizEx(400, "missing adzs huoyuan row");
    }
    int hid = parseInt(target.get("hid"), 0);
    if (hid <= 0) {
      throw new HypzBizEx(400, "invalid huoyuan hid");
    }

    Map<String, Object> root = parseJsonMapQuietly(target.get(HUOYUAN_GOODS_PZ_COL));
    if (root.isEmpty()) {
      root = new LinkedHashMap<>();
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    for (YylwServicePreset preset : ADZS_SERVICE_PRESETS) {
      String key = preset.serviceKey();
      Map<String, Object> source = configMap.get(key);
      String serviceName = source == null
        ? preset.serviceName()
        : trim(txt(firstObj(source.get("serviceName"), source.get("service_name"), source.get("title"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      BigDecimal price = source == null
        ? preset.price()
        : parseDecimal(firstObj(source.get("price"), source.get("basePrice"), source.get("base_price")), preset.price());
      int status = source == null ? 1 : parseAdzsStatusValue(firstObj(source.get("status"), source.get("enabled"), 1));

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status);
      normalized.put(key, item);
    }

    root.remove(ADZS_CONFIG_JSON_KEY_ALT1);
    root.remove(ADZS_CONFIG_JSON_KEY_ALT2);
    root.put(ADZS_CONFIG_JSON_KEY, normalized);

    hypzMap.update(
      "UPDATE qingka_wangke_huoyuan SET goods_pz=? WHERE hid=? LIMIT 1",
      writeJsonQuietly(root),
      hid
    );
  }

  private Map<String, Object> parseJsonMapQuietly(Object source) {
    if (source instanceof Map<?, ?> map) {
      return copyMap(map);
    }
    String text = trim(txt(source));
    if (text.isEmpty()) {
      return new LinkedHashMap<>();
    }
    try {
      JsonNode node = objectMapper.readTree(text);
      if (!node.isObject()) {
        return new LinkedHashMap<>();
      }
      return objectMapper.convertValue(node, Map.class);
    } catch (Exception ignored) {
      return new LinkedHashMap<>();
    }
  }

  private String writeJsonQuietly(Map<String, Object> source) {
    try {
      return objectMapper.writeValueAsString(source == null ? new LinkedHashMap<>() : source);
    } catch (Exception ex) {
      throw new HypzBizEx(500, "failed to write service config json");
    }
  }

  private void ensureZwlwHuoyuanConfigReady() {
    if (!hasColumn(HUOYUAN_GOODS_PZ_COL)) {
      throw new HypzBizEx(500, "missing column qingka_wangke_huoyuan.goods_pz");
    }
    if (pickZwlwConfigTargetRow() == null) {
      throw new HypzBizEx(400, "missing zwlw huoyuan row, please create pt=zwlw/zhiwen first");
    }
  }

  private Map<String, Object> pickZwlwConfigTargetRow() {
    List<Map<String, Object>> rows = hypzMap.queryForList(
      "SELECT hid, pt, status, biz_category, goods_pz, xiadan_pz "
        + "FROM qingka_wangke_huoyuan "
        + "WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('zwlw','zhiwen') "
        + "ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='zwlw' THEN 0 ELSE 1 END, hid DESC"
    );
    if (rows == null || rows.isEmpty()) {
      return null;
    }
    for (Map<String, Object> row : rows) {
      String status = trim(txt(row.get("status")));
      String biz = trim(txt(row.get("biz_category"))).toLowerCase(Locale.ROOT);
      if ("0".equals(status) && ("lunwen".equals(biz) || biz.isEmpty())) {
        return row;
      }
    }
    for (Map<String, Object> row : rows) {
      if ("0".equals(trim(txt(row.get("status"))))) {
        return row;
      }
    }
    return rows.get(0);
  }

  private String normalizeZwlwServiceKey(Object value) {
    return trim(txt(value)).toLowerCase(Locale.ROOT);
  }

  private Map<String, Map<String, Object>> loadZwlwServiceConfigMap() {
    Map<String, Object> target = pickZwlwConfigTargetRow();
    if (target == null) {
      return new LinkedHashMap<>();
    }

    Map<String, Map<String, Object>> fromGoods = parseZwlwServiceConfigRaw(target.get(HUOYUAN_GOODS_PZ_COL));
    if (!fromGoods.isEmpty()) {
      return fromGoods;
    }
    return new LinkedHashMap<>();
  }

  private Map<String, Map<String, Object>> parseZwlwServiceConfigRaw(Object source) {
    Map<String, Map<String, Object>> out = new LinkedHashMap<>();
    Map<String, Object> root = parseJsonMapQuietly(source);
    if (root.isEmpty()) {
      return out;
    }
    Object rawConfig = firstObj(
      root.get(ZWLW_CONFIG_JSON_KEY),
      root.get(ZWLW_CONFIG_JSON_KEY_ALT1),
      root.get(ZWLW_CONFIG_JSON_KEY_ALT2)
    );
    if (rawConfig == null) {
      return out;
    }
    if (rawConfig instanceof Map<?, ?> configMap) {
      for (Map.Entry<?, ?> entry : configMap.entrySet()) {
        String key = normalizeZwlwServiceKey(entry.getKey());
        if (key.isEmpty() || !ZWLW_SERVICE_PRESET_MAP.containsKey(key)) {
          continue;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        if (entry.getValue() instanceof Map<?, ?> row) {
          item.putAll(copyMap(row));
        } else {
          item.put("price", entry.getValue());
        }
        item.put("serviceKey", key);
        out.put(key, item);
      }
      return out;
    }
    if (rawConfig instanceof List<?> list) {
      for (Object obj : list) {
        Map<String, Object> row = copyMap(obj);
        if (row.isEmpty()) {
          continue;
        }
        String key = normalizeZwlwServiceKey(firstObj(row.get("serviceKey"), row.get("service_type"), row.get("shopcode")));
        if (key.isEmpty() || !ZWLW_SERVICE_PRESET_MAP.containsKey(key)) {
          continue;
        }
        row.put("serviceKey", key);
        out.put(key, row);
      }
    }
    return out;
  }

  private void saveZwlwServiceConfigMap(Map<String, Map<String, Object>> configMap) {
    Map<String, Object> target = pickZwlwConfigTargetRow();
    if (target == null) {
      throw new HypzBizEx(400, "missing zwlw huoyuan row");
    }
    int hid = parseInt(target.get("hid"), 0);
    if (hid <= 0) {
      throw new HypzBizEx(400, "invalid huoyuan hid");
    }

    Map<String, Object> root = parseJsonMapQuietly(target.get(HUOYUAN_GOODS_PZ_COL));
    if (root.isEmpty()) {
      root = new LinkedHashMap<>();
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    for (YylwServicePreset preset : ZWLW_SERVICE_PRESETS) {
      String key = preset.serviceKey();
      Map<String, Object> source = configMap.get(key);
      String serviceName = source == null
        ? preset.serviceName()
        : trim(txt(firstObj(source.get("serviceName"), source.get("service_name"), source.get("title"))));
      if (serviceName.isEmpty()) {
        serviceName = preset.serviceName();
      }
      BigDecimal price = source == null
        ? preset.price()
        : parseDecimal(firstObj(source.get("price"), source.get("basePrice"), source.get("base_price")), preset.price());
      int status = source == null ? 1 : parseAdzsStatusValue(firstObj(source.get("status"), source.get("enabled"), 1));

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", serviceName);
      item.put("price", price.setScale(2, RoundingMode.HALF_UP));
      item.put("status", status);
      normalized.put(key, item);
    }

    root.remove(ZWLW_CONFIG_JSON_KEY_ALT1);
    root.remove(ZWLW_CONFIG_JSON_KEY_ALT2);
    root.put(ZWLW_CONFIG_JSON_KEY, normalized);

    hypzMap.update(
      "UPDATE qingka_wangke_huoyuan SET goods_pz=? WHERE hid=? LIMIT 1",
      writeJsonQuietly(root),
      hid
    );
  }

  private BigDecimal parseDecimal(Object value, BigDecimal dft) {
    if (value == null) {
      return dft;
    }
    try {
      return new BigDecimal(trim(String.valueOf(value)));
    } catch (Exception ignored) {
      return dft;
    }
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

  private String asJsonArray(Object v, String field) {
    if (v == null) return "[]";
    try {
      JsonNode node = v instanceof String s ? objectMapper.readTree(s.isBlank() ? "[]" : s) : objectMapper.valueToTree(v);
      if (!node.isArray()) throw new HypzBizEx(400, field + " must be json array");
      return objectMapper.writeValueAsString(node);
    } catch (HypzBizEx ex) {
      throw ex;
    } catch (Exception ex) {
      throw new HypzBizEx(400, field + " is invalid json array");
    }
  }

  private String asJsonValue(Object v, String field, String dft) {
    String fallback = trim(dft).isEmpty() ? "{}" : dft.trim();
    if (v == null) {
      return fallback;
    }
    try {
      JsonNode node = v instanceof String s
        ? objectMapper.readTree(s.isBlank() ? fallback : s)
        : objectMapper.valueToTree(v);
      if (!(node.isObject() || node.isArray())) {
        throw new HypzBizEx(400, field + " must be json object or array");
      }
      return objectMapper.writeValueAsString(node);
    } catch (HypzBizEx ex) {
      throw ex;
    } catch (Exception ex) {
      throw new HypzBizEx(400, field + " is invalid json");
    }
  }

  private String normalizeStatus(Object v, String dft) {
    String s = trim(String.valueOf(v));
    return ("0".equals(s) || "1".equals(s)) ? s : dft;
  }

  private String normalizeBizCategoryFilter(Object value) {
    String raw = trim(txt(value)).toLowerCase(Locale.ROOT);
    if (raw.isEmpty()) {
      return "";
    }
    return normalizeBizCategory(raw, null);
  }

  private String normalizeBizCategory(Object value, String ptValue) {
    String raw = trim(txt(value)).toLowerCase(Locale.ROOT);
    if (raw.isEmpty()) {
      return inferBizCategoryByPt(ptValue);
    }
    if ("wk".equals(raw) || "wangke".equals(raw) || "\u7f51\u8bfe".equals(raw)) return "wangke";
    if ("lw".equals(raw) || "lunwen".equals(raw) || "\u8bba\u6587".equals(raw)) return "lunwen";
    if (
      "dk".equals(raw) ||
      "daka".equals(raw) ||
      "\u6253\u5361".equals(raw) ||
      "baitan".equals(raw) ||
      "taishan".equals(raw)
    ) return "daka";
    if ("yd".equals(raw) || "yundong".equals(raw) || "\u8fd0\u52a8".equals(raw)) return "yundong";
    if (
      "gzb".equals(raw) ||
      "gaizhang".equals(raw) ||
      "gaizhangbingli".equals(raw) ||
      "bingli".equals(raw) ||
      "\u76d6\u7ae0\u75c5\u5386".equals(raw) ||
      "\u75c5\u5386".equals(raw)
    ) return "gaizhangbingli";
    if ("qg".equals(raw) || "qiangguo".equals(raw) || "\u5f3a\u56fd".equals(raw)) return "qiangguo";
    if (BIZ_CATEGORY_VALUES.contains(raw)) {
      return raw;
    }
    return inferBizCategoryByPt(ptValue);
  }

  private String inferBizCategoryByPt(String ptValue) {
    String pt = trim(ptValue).toLowerCase(Locale.ROOT);
    if (pt.isEmpty()) return BIZ_CATEGORY_DEFAULT;
    if (
      "yylw".equals(pt) ||
      "youyou".equals(pt) ||
      "zwlw".equals(pt) ||
      "zhiwen".equals(pt) ||
      "adzs".equals(pt) ||
      "adlw".equals(pt) ||
      "aidian".equals(pt)
    ) return "lunwen";
    if (pt.contains("lunwen") || pt.contains("lw") || pt.contains("\u8bba\u6587")) return "lunwen";
    if (pt.contains("daka") || pt.contains("baitan") || pt.contains("taishan") || pt.contains("\u6253\u5361")) return "daka";
    if (pt.contains("yundong") || pt.contains("\u8fd0\u52a8") || pt.contains("\u8dd1\u6b65")) return "yundong";
    if (pt.contains("gaizhang") || pt.contains("bingli") || pt.contains("\u76d6\u7ae0") || pt.contains("\u75c5\u5386")) return "gaizhangbingli";
    if (pt.contains("qiangguo") || pt.contains("xuexiqiangguo") || pt.contains("\u5f3a\u56fd")) return "qiangguo";
    return BIZ_CATEGORY_DEFAULT;
  }

  private String buildBizCategorySqlExpr() {
    if (hasColumn("biz_category")) {
      return "COALESCE(NULLIF(TRIM(biz_category), ''), '" + BIZ_CATEGORY_DEFAULT + "')";
    }
    return "CASE "
      + "WHEN LOWER(COALESCE(pt,'')) IN ('yylw','youyou','zwlw','zhiwen','adzs','adlw','aidian') OR LOWER(COALESCE(pt,'')) LIKE '%lunwen%' OR COALESCE(pt,'') LIKE '%\u8bba\u6587%' THEN 'lunwen' "
      + "WHEN LOWER(COALESCE(pt,'')) LIKE '%daka%' OR LOWER(COALESCE(pt,'')) LIKE '%baitan%' OR LOWER(COALESCE(pt,'')) LIKE '%taishan%' OR COALESCE(pt,'') LIKE '%\u6253\u5361%' THEN 'daka' "
      + "WHEN LOWER(COALESCE(pt,'')) LIKE '%yundong%' OR COALESCE(pt,'') LIKE '%\u8fd0\u52a8%' THEN 'yundong' "
      + "WHEN LOWER(COALESCE(pt,'')) LIKE '%gaizhang%' OR LOWER(COALESCE(pt,'')) LIKE '%bingli%' OR COALESCE(pt,'') LIKE '%\u76d6\u7ae0%' OR COALESCE(pt,'') LIKE '%\u75c5\u5386%' THEN 'gaizhangbingli' "
      + "WHEN LOWER(COALESCE(pt,'')) LIKE '%qiangguo%' OR COALESCE(pt,'') LIKE '%\u5f3a\u56fd%' THEN 'qiangguo' "
      + "ELSE 'wangke' END";
  }

  private Map<String, Integer> queryBizCategoryStats() {
    Map<String, Integer> stats = new LinkedHashMap<>();
    for (Map<String, String> option : BIZ_CATEGORY_OPTIONS) {
      String value = normalizeBizCategory(option.get("value"), null);
      if (!value.isEmpty()) {
        stats.put(value, 0);
      }
    }

    try {
      String expr = buildBizCategorySqlExpr();
      String sql = "SELECT " + expr + " AS biz_category, COUNT(*) AS total FROM " + TABLE + " GROUP BY " + expr;
      for (Map<String, Object> row : hypzMap.queryForList(sql)) {
        String key = normalizeBizCategory(row.get("biz_category"), null);
        if (key.isEmpty()) {
          continue;
        }
        stats.put(key, parseInt(row.get("total"), 0));
      }
    } catch (Exception ignored) {
    }
    return stats;
  }

  private String now() {
    return LocalDateTime.now().format(FMT);
  }

  private String normPt(String value) {
    String v = trim(value);
    if ("aixuexi".equalsIgnoreCase(v)) return "axx";
    if ("benz".equalsIgnoreCase(v)) return "Benz";
    if ("youyou".equalsIgnoreCase(v)) return "yylw";
    if ("zhiwen".equalsIgnoreCase(v)) return "zwlw";
    if ("adzs".equalsIgnoreCase(v)) return "adzs";
    if ("adlw".equalsIgnoreCase(v) || "aidian".equalsIgnoreCase(v)) return "adzs";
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

  private Object firstObj(Object... values) {
    if (values == null) return null;
    for (Object value : values) {
      if (value == null) continue;
      if (value instanceof String s) {
        if (!s.isBlank()) return s;
        continue;
      }
      return value;
    }
    return null;
  }

  private Map<String, Object> copyMap(Object source) {
    if (!(source instanceof Map<?, ?> map)) {
      return new LinkedHashMap<>();
    }
    Map<String, Object> out = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      if (entry.getKey() == null) continue;
      out.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    return out;
  }

  private String trim(String value) {
    return value == null ? "" : value.trim();
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) throw new HypzBizEx(401, "Unauthorized");
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!adminRoleSupport.isAdminOrSuper(uid)) throw new HypzBizEx(403, "No permission");
  }

  private record YylwServicePreset(String serviceKey, String serviceName, BigDecimal price) {}
}

