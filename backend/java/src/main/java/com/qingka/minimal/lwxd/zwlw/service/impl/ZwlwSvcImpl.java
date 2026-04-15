
package com.qingka.minimal.lwxd.zwlw.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.lwxd.zwlw.exception.ZwlwBizEx;
import com.qingka.minimal.lwxd.zwlw.mapper.ZwlwMap;
import com.qingka.minimal.lwxd.zwlw.service.ZwlwSvc;
import com.qingka.minimal.lwxd.zwlw.support.ZwlwGateway;
import com.qingka.minimal.lwxd.zwlw.support.ZwlwGateway.StreamResp;
import com.qingka.minimal.lwxd.zwlw.support.ZwlwGateway.UpstreamCfg;
import com.qingka.minimal.lwxd.zwlw.support.ZwlwGateway.UpstreamResp;
import com.qingka.minimal.service.WangkeLogSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service("lwxdZwlwSvc")
public class ZwlwSvcImpl implements ZwlwSvc {
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";
  private static final String HUOYUAN_GOODS_COL = "goods_pz";
  private static final String ZWLW_CFG_JSON_KEY = "zwlw_service_config";
  private static final String ZWLW_CFG_JSON_KEY_ALT1 = "zwlwPriceConfig";
  private static final String ZWLW_CFG_JSON_KEY_ALT2 = "zwlw_price_config";
  private static final String SERVICE_KEY_ADDON_AIGC = "zhiwenjiangchong";
  private static final String SERVICE_KEY_DEDUP = "zhiwenjdaigcl";
  private static final String SERVICE_KEY_PARA_EDIT = "zhiwenxgdl";

  private static final List<ServicePreset> SERVICE_PRESETS = List.of(
    new ServicePreset("zhiwen6000", "\u8bba\u65876000\u5b57", new BigDecimal("20.00")),
    new ServicePreset("zhiwen8000", "\u8bba\u65878000\u5b57", new BigDecimal("26.00")),
    new ServicePreset("zhiwen10000", "\u8bba\u658710000\u5b57", new BigDecimal("32.00")),
    new ServicePreset("zhiwen12000", "\u8bba\u658712000\u5b57", new BigDecimal("38.00")),
    new ServicePreset("zhiwen15000", "\u8bba\u658715000\u5b57", new BigDecimal("46.00")),
    new ServicePreset(
      "zhiwenktbg",
      "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u5f00\u9898\u62a5\u544a",
      new BigDecimal("2.00")
    ),
    new ServicePreset(
      "zhiwenrws",
      "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u4efb\u52a1\u4e66",
      new BigDecimal("2.00")
    ),
    new ServicePreset(
      "zhiwenjiangchong",
      "\u8bba\u6587\u589e\u503c\u670d\u52a1-\u964d\u4f4eAIGC\u75d5\u8ff9",
      new BigDecimal("5.00")
    ),
    new ServicePreset(
      SERVICE_KEY_DEDUP,
      "\u8bba\u6587\u670d\u52a1-\u67e5\u91cd/AIGC\u964d\u91cd(\u5343\u5b57)",
      new BigDecimal("5.00")
    ),
    new ServicePreset(
      SERVICE_KEY_PARA_EDIT,
      "\u8bba\u6587\u670d\u52a1-\u6bb5\u843d\u6539\u5199(\u5343\u5b57)",
      new BigDecimal("5.00")
    )
  );

  private static final Set<String> MAIN_SERVICE_KEYS = Set.of(
    "zhiwen6000",
    "zhiwen8000",
    "zhiwen10000",
    "zhiwen12000",
    "zhiwen15000"
  );

  private static final Map<String, ServicePreset> SERVICE_PRESET_MAP = SERVICE_PRESETS
    .stream()
    .collect(
      java.util.stream.Collectors.toMap(
        ServicePreset::serviceKey,
        it -> it,
        (a, b) -> a,
        LinkedHashMap::new
      )
    );

  private final ZwlwMap zwlwMap;
  private final ZwlwGateway zwlwGateway;
  private final WangkeLogSvc wangkeLogSvc;
  private final ObjectMapper objectMapper;

  public ZwlwSvcImpl(
    ZwlwMap zwlwMap,
    ZwlwGateway zwlwGateway,
    WangkeLogSvc wangkeLogSvc,
    ObjectMapper objectMapper
  ) {
    this.zwlwMap = zwlwMap;
    this.zwlwGateway = zwlwGateway;
    this.wangkeLogSvc = wangkeLogSvc;
    this.objectMapper = objectMapper;
  }

  @Override
  public Map<String, Object> health(Integer uid) {
    requireLogin(uid);
    CfgPick pick = loadCfgPick();
    UpstreamCfg cfg = pick == null ? null : pick.cfg();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("userTable", zwlwMap.hasTable(TABLE_USER));
    out.put("upstreamConfigured", cfg != null);
    out.put("upstreamBaseUrl", cfg == null ? "" : cfg.baseUrl());
    out.put("upstreamSource", pick == null ? Map.of() : pick.source());
    out.put("now", LocalDateTime.now().format(DT_FMT));
    return out;
  }

  @Override
  public Map<String, Object> priceInfo(Integer uid) {
    requireLogin(uid);

    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> servicePriceMap = loadServicePrices();
    List<Map<String, Object>> priceConfig = new ArrayList<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      ServicePrice item = servicePriceMap.get(preset.serviceKey());
      if (item == null) continue;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("serviceKey", item.serviceKey());
      row.put("serviceName", item.serviceName());
      row.put("price", round2(item.basePrice()));
      row.put("agentPrice", agentPrice(item.basePrice(), user.rate()));
      row.put("status", item.status());
      priceConfig.add(row);
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("priceConfig", priceConfig);
    return out;
  }

  @Override
  public Map<String, Object> generateTitles(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();

    Map<String, Object> p = copy(payload);
    String direction = first(p.get("direction"), p.get("major"));
    if (direction.isEmpty()) throw new ZwlwBizEx(400, "direction_required");
    int count = parseInt(p.get("count"), 5);
    count = Math.max(1, Math.min(20, count));

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("direction", direction);
    req.put("major", direction);
    req.put("count", count);

    UpstreamResp resp = zwlwGateway.postJson(cfg, "/prod-api/system/lunwen/generate-titles", req);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  @Override
  public Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = copy(payload);
    if (first(req.get("title")).isEmpty()) throw new ZwlwBizEx(400, "title_required");
    UpstreamResp resp = zwlwGateway.postJson(cfg, "/prod-api/system/lunwen/generate-outline", req);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  @Override
  public Map<String, Object> outlineStatus(Integer uid, String orderId) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    String oid = text(orderId);
    if (oid.isEmpty()) throw new ZwlwBizEx(400, "order_id_required");
    UpstreamResp resp = zwlwGateway.getJson(
      cfg,
      "/prod-api/system/lunwen/outline-status/" + enc(oid),
      Map.of()
    );
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);

    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"));
    if (title.isEmpty()) throw new ZwlwBizEx(400, "title_required");
    String serviceKey = normalizeMainServiceKey(first(p.get("serviceKey"), p.get("shopcode")));
    if (serviceKey.isEmpty() || !MAIN_SERVICE_KEYS.contains(serviceKey)) {
      throw new ZwlwBizEx(400, "shopcode_invalid");
    }

    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> prices = loadServicePrices();
    ServicePrice main = requireEnabled(prices, serviceKey);

    boolean needTaskbook = asFlag(p.get("rws"));
    boolean needProposal = asFlag(p.get("ktbg"));
    boolean needAigc = asFlag(p.get("jiangchong"));

    BigDecimal totalPrice = agentPrice(main.basePrice(), user.rate());
    if (needTaskbook) totalPrice = totalPrice.add(agentPrice(requireEnabled(prices, "zhiwenrws").basePrice(), user.rate()));
    if (needProposal) totalPrice = totalPrice.add(agentPrice(requireEnabled(prices, "zhiwenktbg").basePrice(), user.rate()));
    if (needAigc) totalPrice = totalPrice.add(agentPrice(requireEnabled(prices, SERVICE_KEY_ADDON_AIGC).basePrice(), user.rate()));
    totalPrice = round2(totalPrice);

    if (user.money().compareTo(totalPrice) < 0) {
      throw new ZwlwBizEx(400, "balance_insufficient");
    }

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("shopcode", toUpstreamShopCode(serviceKey));
    req.put("title", title);
    putIfNotEmpty(req, "studentName", p.get("studentName"));
    putIfNotEmpty(req, "major", p.get("major"));
    putIfNotEmpty(req, "requires", p.get("requires"));
    req.put("rws", needTaskbook ? 1 : 0);
    req.put("ktbg", needProposal ? 1 : 0);
    req.put("jiangchong", needAigc ? 1 : 0);

    Object tigang = p.get("tigang");
    if (tigang != null) {
      if (tigang instanceof String s) {
        if (!s.isBlank()) req.put("tigang", s);
      } else {
        req.put("tigang", toJson(tigang));
      }
    }
    if (p.containsKey("format")) req.put("format", p.get("format"));

    UpstreamResp resp = zwlwGateway.postJson(cfg, "/prod-api/system/lunwen/xiadan", req);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    String orderId = extractOrderId(resp);
    if (orderId.isEmpty()) {
      orderId = queryLatestOrderId(cfg, title, main.serviceName());
    }

    deduct(uid, totalPrice, "zwlw_paper", "paper order " + title);

    Map<String, Object> out = normalizeUpstream(resp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("shopcode", toUpstreamShopCode(serviceKey));
    return out;
  }
  @Override
  public Map<String, Object> countWords(Integer uid, MultipartFile file) {
    requireLogin(uid);
    validateDocFile(file);
    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = zwlwGateway.postMultipart(
      cfg,
      "/prod-api/system/lunwen/countWords",
      file,
      "file",
      Map.of()
    );
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    int wordCount = parseWordCount(resp.data());
    if (wordCount <= 0) wordCount = parseWordCount(resp.raw());
    if (wordCount <= 0) wordCount = Math.max(100, parseInt(file.getSize() / 4, 1000));

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("wordCount", wordCount);
    out.put("filename", text(file.getOriginalFilename()));
    out.put("msg", first(normalizeUpstream(resp).get("msg"), "ok"));
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitFileDedup(Integer uid, MultipartFile file, Map<String, Object> payload) {
    requireLogin(uid);
    validateDocFile(file);

    Map<String, Object> p = copy(payload);
    boolean rewrite = asFlag(p.get("jiangchong"));
    boolean aigc = asFlag(p.get("aigc"));
    if (!rewrite && !aigc) {
      throw new ZwlwBizEx(400, "aigc_or_jiangchong_required");
    }

    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> prices = loadServicePrices();
    ServicePrice unit = requireEnabled(prices, SERVICE_KEY_DEDUP);

    int wordCount = parseInt(p.get("wordCount"), parseInt(p.get("word_count"), 0));
    if (wordCount <= 0) {
      Map<String, Object> count = countWords(uid, file);
      wordCount = parseInt(count.get("wordCount"), 0);
    }
    wordCount = Math.max(100, wordCount);

    int units = (int) Math.ceil(wordCount / 1000D);
    int selected = (rewrite ? 1 : 0) + (aigc ? 1 : 0);
    BigDecimal totalPrice = agentPrice(unit.basePrice(), user.rate())
      .multiply(BigDecimal.valueOf(units))
      .multiply(BigDecimal.valueOf(selected));
    totalPrice = round2(totalPrice);
    if (user.money().compareTo(totalPrice) < 0) throw new ZwlwBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("wordCount", wordCount);
    form.put("aigc", aigc ? 1 : 0);
    form.put("jiangchong", rewrite ? 1 : 0);
    UpstreamResp resp = zwlwGateway.postMultipart(
      cfg,
      "/prod-api/system/lunwen/jiangchong",
      file,
      "file",
      form
    );
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    String title = first(p.get("title"), file.getOriginalFilename(), "");
    String orderId = extractOrderId(resp);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, title, "");

    deduct(uid, totalPrice, "zwlw_file_dedup", "file dedup " + title);

    Map<String, Object> out = normalizeUpstream(resp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("wordCount", wordCount);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitTextRewrite(Integer uid, Map<String, Object> payload, boolean aigcMode) {
    requireLogin(uid);
    Map<String, Object> p = copy(payload);
    String content = first(p.get("content"), p.get("text"));
    if (content.isEmpty()) throw new ZwlwBizEx(400, "content_required");

    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> prices = loadServicePrices();
    ServicePrice unit = requireEnabled(prices, SERVICE_KEY_DEDUP);

    int wordCount = Math.max(100, content.codePointCount(0, content.length()));
    int units = (int) Math.ceil(wordCount / 1000D);
    BigDecimal totalPrice = round2(agentPrice(unit.basePrice(), user.rate()).multiply(BigDecimal.valueOf(units)));
    if (user.money().compareTo(totalPrice) < 0) throw new ZwlwBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    String path = aigcMode
      ? "/prod-api/system/lunwen/rewrite-aigc/stream"
      : "/prod-api/system/lunwen/rewrite/stream";
    StreamResp resp = zwlwGateway.streamJson(cfg, path, Map.of("content", content));
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    String title = aigcMode ? "AIGC" : "";
    String orderId = extractOrderId(resp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, title, "");

    deduct(uid, totalPrice, "zwlw_text_dedup", title);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("content", resp.content());
    out.put("status", first(resp.status(), "completed"));
    out.put("events", resp.events());
    out.put("price", totalPrice);
    out.put("wordCount", wordCount);
    out.put("orderId", orderId);
    out.put("msg", "ok");
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitParaEdit(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = copy(payload);
    String content = first(p.get("content"));
    if (content.isEmpty()) throw new ZwlwBizEx(400, "content_required");

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), SERVICE_KEY_PARA_EDIT);
    int wordCount = Math.max(100, content.codePointCount(0, content.length()));
    int units = (int) Math.ceil(wordCount / 1000D);
    BigDecimal totalPrice = round2(agentPrice(unit.basePrice(), user.rate()).multiply(BigDecimal.valueOf(units)));
    if (user.money().compareTo(totalPrice) < 0) throw new ZwlwBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("content", content);
    putIfNotEmpty(req, "yijian", p.get("yijian"));
    if (p.containsKey("delay")) req.put("delay", parseInt(p.get("delay"), 50));

    StreamResp resp = zwlwGateway.streamJson(cfg, "/prod-api/system/lunwen/xiugai/stream", req);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    String title = "";
    String orderId = extractOrderId(resp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, title, "");

    deduct(uid, totalPrice, "zwlw_para_edit", title);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("content", resp.content());
    out.put("status", first(resp.status(), "completed"));
    out.put("events", resp.events());
    out.put("price", totalPrice);
    out.put("wordCount", wordCount);
    out.put("orderId", orderId);
    out.put("msg", "ok");
    return out;
  }

  @Override
  public PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String title,
    String shopname,
    String studentName,
    String state
  ) {
    requireLogin(uid);
    int current = Math.max(1, page);
    int limit = Math.min(Math.max(1, size), 200);
    CfgPick pick = loadCfgPick();
    if (pick == null || pick.cfg() == null) {
      return PageData.of(new ArrayList<>(), 0, current, limit);
    }

    Map<String, Object> query = new LinkedHashMap<>();
    query.put("pageNum", 1);
    query.put("pageSize", 1200);
    putIfNotEmpty(query, "title", title);
    putIfNotEmpty(query, "shopname", shopname);
    putIfNotEmpty(query, "studentName", studentName);
    putIfNotEmpty(query, "state", state);

    UpstreamResp resp = zwlwGateway.getJson(pick.cfg(), "/prod-api/system/lunwen/list", query);
    if (!resp.ok()) {
      return PageData.of(new ArrayList<>(), 0, current, limit);
    }

    List<Map<String, Object>> upstreamRows = extractRows(resp.data());
    if (upstreamRows.isEmpty()) upstreamRows = extractRows(resp.raw());
    Map<String, ServicePrice> prices = loadServicePrices();
    List<Map<String, Object>> filtered = new ArrayList<>();
    String sTitle = text(title).toLowerCase(Locale.ROOT);
    String sShopname = text(shopname).toLowerCase(Locale.ROOT);
    String sStudent = text(studentName).toLowerCase(Locale.ROOT);
    String sState = text(state);
    for (Map<String, Object> up : upstreamRows) {
      String oid = first(up.get("id"), up.get("orderId"), up.get("order_id"), up.get("url"));
      if (oid.isEmpty()) continue;

      String rawShopCode = first(
        up.get("shopcode"),
        up.get("shopCode"),
        up.get("goodsCode"),
        up.get("serviceKey")
      );
      String normalizedShopCode = normalizeMainServiceKey(rawShopCode);
      String shopCode = normalizeListShopCode(rawShopCode, normalizedShopCode);
      String stateValue = normalizeListState(
        first(
          up.get("state"),
          up.get("status"),
          up.get("order_status"),
          up.get("status_code"),
          up.get("statusCode")
        )
      );

      Map<String, Object> row = new LinkedHashMap<>(up);
      row.put("id", oid);
      row.put("order_id", oid);
      row.put("shopcode", shopCode);
      row.put("shopname", first(up.get("shopname"), up.get("shopName"), resolveShopName(shopCode, prices)));
      row.put("title", first(up.get("title"), up.get("paper_title"), up.get("name")));
      row.put("studentName", first(up.get("studentName"), up.get("student_name"), up.get("student")));
      row.put("major", first(up.get("major")));
      row.put("state", stateValue);
      row.put(
        "createTime",
        first(up.get("createTime"), up.get("create_time"), up.get("created_at"), up.get("addtime"))
      );
      row.put(
        "price",
        round2(parseDecimal(firstObj(up.get("agent_amount"), up.get("order_amount"), up.get("price")), BigDecimal.ZERO))
      );

      if (!sTitle.isEmpty() && !text(row.get("title")).toLowerCase(Locale.ROOT).contains(sTitle)) continue;
      if (!sShopname.isEmpty() && !text(row.get("shopname")).toLowerCase(Locale.ROOT).contains(sShopname)) continue;
      if (!sStudent.isEmpty() && !text(row.get("studentName")).toLowerCase(Locale.ROOT).contains(sStudent)) continue;
      if (!sState.isEmpty() && !sState.equals(text(row.get("state")))) continue;
      filtered.add(row);
    }

    filtered.sort((a, b) -> Integer.compare(parseInt(b.get("id"), 0), parseInt(a.get("id"), 0)));

    int total = filtered.size();
    int from = (current - 1) * limit;
    int to = Math.min(total, from + limit);
    List<Map<String, Object>> pageRows = from >= total ? List.of() : new ArrayList<>(filtered.subList(from, to));
    return PageData.of(pageRows, total, current, limit);
  }

  @Override
  public Map<String, Object> download(Integer uid, String orderId, String fileName) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    String oid = text(orderId);
    if (oid.isEmpty()) throw new ZwlwBizEx(400, "order_id_required");

    String displayName = text(fileName);
    if (displayName.isEmpty()) displayName = "";
    UpstreamResp resp = zwlwGateway.getJson(
      cfg,
      "/prod-api/system/lunwen/download/" + enc(oid),
      Map.of("fileName", displayName)
    );
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    String url = extractDownloadUrl(resp);
    out.put("url", url);
    out.put("orderId", oid);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> generateTaskbook(Integer uid, String orderId) {
    return generateAddon(uid, orderId, "/prod-api/system/lunwen/generate-task", "zhiwenrws", "");
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> generateProposal(Integer uid, String orderId) {
    return generateAddon(uid, orderId, "/prod-api/system/lunwen/generate-proposal", "zhiwenktbg", "");
  }

  @Override
  public Map<String, Object> templateList(
    Integer uid,
    int pageNum,
    int pageSize,
    String name,
    Integer isPublic
  ) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();

    int page = Math.max(1, pageNum);
    int size = Math.min(Math.max(1, pageSize), 200);
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("pageNum", page);
    query.put("pageSize", size);
    putIfNotEmpty(query, "name", name);
    if (isPublic != null) query.put("isPublic", isPublic);

    UpstreamResp resp = zwlwGateway.getJson(cfg, "/prod-api/system/template/list", query);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    List<Map<String, Object>> rows = extractRows(resp.data());
    if (rows.isEmpty()) rows = extractRows(resp.raw());
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", resolveTotal(resp.data(), resp.raw(), rows.size()));
    out.put("pageNum", page);
    out.put("pageSize", size);
    return out;
  }

  @Override
  public Map<String, Object> templateUploadCover(Integer uid, MultipartFile file) {
    requireLogin(uid);
    if (file == null || file.isEmpty()) throw new ZwlwBizEx(400, "file_required");
    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = zwlwGateway.postMultipart(
      cfg,
      "/prod-api/system/template/uploadCover",
      file,
      "file",
      Map.of()
    );
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  @Override
  public Map<String, Object> templateSave(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();

    Map<String, Object> p = copy(payload);
    String name = first(p.get("name"));
    if (name.isEmpty()) throw new ZwlwBizEx(400, "name_required");

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("name", name);
    putIfNotEmpty(req, "coverUrl", p.get("coverUrl"));
    putIfNotEmpty(req, "imgString", p.get("imgString"));
    if (p.containsKey("formatSettings")) req.put("formatSettings", p.get("formatSettings"));
    if (p.containsKey("isPublic")) req.put("isPublic", parseInt(p.get("isPublic"), 0));
    if (p.containsKey("tempId")) req.put("tempId", p.get("tempId"));

    UpstreamResp resp = zwlwGateway.postJson(cfg, "/prod-api/system/template", req);
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  private Map<String, Object> generateAddon(
    Integer uid,
    String orderId,
    String path,
    String serviceKey,
    String title
  ) {
    requireLogin(uid);
    String oid = text(orderId);
    if (oid.isEmpty()) throw new ZwlwBizEx(400, "order_id_required");

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), serviceKey);
    BigDecimal totalPrice = agentPrice(unit.basePrice(), user.rate());
    if (user.money().compareTo(totalPrice) < 0) throw new ZwlwBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = zwlwGateway.postJson(cfg, path, Map.of("id", oid));
    if (!resp.ok()) throw new ZwlwBizEx(502, resp.msg());

    deduct(uid, totalPrice, "zwlw_addon", title + " id=" + oid);

    Map<String, Object> out = normalizeUpstream(resp);
    out.put("orderId", oid);
    out.put("price", totalPrice);
    return out;
  }

  private void deduct(Integer uid, BigDecimal amount, String logType, String text) {
    BigDecimal safe = round2(amount);
    if (safe.compareTo(BigDecimal.ZERO) <= 0) return;
    int changed = zwlwMap.update(
      "UPDATE "
        + TABLE_USER
        + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? "
        + "WHERE uid=? AND CAST(IFNULL(money,0) AS DECIMAL(16,3)) >= ? LIMIT 1",
      safe,
      uid,
      safe
    );
    if (changed != 1) throw new ZwlwBizEx(400, "balance_insufficient");
    wangkeLogSvc.wlog(uid, logType, text, "-" + safe.stripTrailingZeros().toPlainString());
  }

  private UserBalance loadUser(Integer uid) {
    requireLogin(uid);
    Map<String, Object> row = zwlwMap.queryOne(
      "SELECT uid,CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice,CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1",
      uid
    );
    if (row == null || row.isEmpty()) throw new ZwlwBizEx(404, "user_not_found");
    BigDecimal rate = parseDecimal(row.get("addprice"), BigDecimal.ONE);
    if (rate.compareTo(BigDecimal.ZERO) <= 0) rate = BigDecimal.ONE;
    BigDecimal money = parseDecimal(row.get("money"), BigDecimal.ZERO);
    return new UserBalance(rate, money);
  }

  private Map<String, ServicePrice> loadServicePrices() {
    Map<String, ServicePrice> out = defaultServicePriceMap();
    CfgPick pick = ensureSeedServicePrices();
    Map<String, Object> source = pick == null ? null : pick.source();
    Map<String, ServicePrice> huoyuanCfg = parseHuoyuanServicePrices(source == null ? null : source.get(HUOYUAN_GOODS_COL));
    if (!huoyuanCfg.isEmpty()) {
      out.putAll(huoyuanCfg);
    }
    return out;
  }

  private Map<String, ServicePrice> defaultServicePriceMap() {
    Map<String, ServicePrice> out = new LinkedHashMap<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      out.put(
        preset.serviceKey(),
        new ServicePrice(preset.serviceKey(), preset.serviceName(), round2(preset.price()), 1)
      );
    }
    return out;
  }

  private CfgPick ensureSeedServicePrices() {
    CfgPick pick = loadCfgPick();
    if (pick == null || pick.source() == null) {
      return pick;
    }
    if (!zwlwMap.hasColumn(TABLE_HUOYUAN, HUOYUAN_GOODS_COL)) {
      return pick;
    }

    Map<String, ServicePrice> current = parseHuoyuanServicePrices(pick.source().get(HUOYUAN_GOODS_COL));
    boolean missing = false;
    for (ServicePreset preset : SERVICE_PRESETS) {
      if (!current.containsKey(preset.serviceKey())) {
        missing = true;
        break;
      }
    }
    if (!missing) {
      return pick;
    }

    int hid = parseInt(pick.source().get("id"), 0);
    if (hid <= 0) {
      return pick;
    }

    Map<String, ServicePrice> merged = defaultServicePriceMap();
    if (!current.isEmpty()) {
      merged.putAll(current);
    }

    String mergedJson = mergeHuoyuanConfigJson(pick.source().get(HUOYUAN_GOODS_COL), merged);
    zwlwMap.update(
      "UPDATE " + TABLE_HUOYUAN + " SET " + HUOYUAN_GOODS_COL + "=? WHERE " + resolveHuoyuanIdColumn() + "=? LIMIT 1",
      mergedJson,
      hid
    );
    return loadCfgPick();
  }

  private String mergeHuoyuanConfigJson(Object source, Map<String, ServicePrice> prices) {
    Map<String, Object> root = parseJsonObjectQuietly(source);
    if (root.isEmpty()) {
      root = new LinkedHashMap<>();
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      String key = preset.serviceKey();
      ServicePrice cfg = prices.getOrDefault(
        key,
        new ServicePrice(key, preset.serviceName(), round2(preset.price()), 1)
      );
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", first(cfg.serviceName(), preset.serviceName()));
      item.put("price", round2(cfg.basePrice()));
      item.put("status", cfg.status() == 0 ? 0 : 1);
      normalized.put(key, item);
    }

    root.remove(ZWLW_CFG_JSON_KEY_ALT1);
    root.remove(ZWLW_CFG_JSON_KEY_ALT2);
    root.put(ZWLW_CFG_JSON_KEY, normalized);
    try {
      return objectMapper.writeValueAsString(root);
    } catch (Exception ignore) {
      return "{}";
    }
  }

  private String resolveHuoyuanIdColumn() {
    return zwlwMap.hasColumn(TABLE_HUOYUAN, "hid") ? "hid" : "id";
  }

  private Map<String, ServicePrice> parseHuoyuanServicePrices(Object goodsConfig) {
    Map<String, Object> root = parseJsonObjectQuietly(goodsConfig);
    if (root.isEmpty()) return Map.of();

    Object rawConfig = firstObj(
      root.get(ZWLW_CFG_JSON_KEY),
      root.get(ZWLW_CFG_JSON_KEY_ALT1),
      root.get(ZWLW_CFG_JSON_KEY_ALT2)
    );
    if (rawConfig == null) return Map.of();

    Map<String, ServicePrice> out = new LinkedHashMap<>();
    if (rawConfig instanceof Map<?, ?> cfgMap) {
      for (Map.Entry<?, ?> entry : cfgMap.entrySet()) {
        String key = text(entry.getKey()).toLowerCase(Locale.ROOT);
        if (key.isEmpty() || !SERVICE_PRESET_MAP.containsKey(key)) continue;
        Map<String, Object> row = asMap(entry.getValue());
        String serviceName = first(row.get("serviceName"), row.get("service_name"), row.get("title"));
        if (serviceName.isEmpty()) serviceName = SERVICE_PRESET_MAP.get(key).serviceName();
        BigDecimal price = parseDecimal(
          firstObj(row.get("price"), row.get("basePrice"), row.get("base_price"), entry.getValue()),
          SERVICE_PRESET_MAP.get(key).price()
        );
        int status = parseInt(firstObj(row.get("status"), row.get("enabled"), 1), 1) == 0 ? 0 : 1;
        out.put(key, new ServicePrice(key, serviceName, price, status));
      }
      return out;
    }

    if (rawConfig instanceof List<?> list) {
      for (Object item : list) {
        Map<String, Object> row = asMap(item);
        if (row.isEmpty()) continue;
        String key = text(firstObj(row.get("serviceKey"), row.get("service_type"), row.get("shopcode")))
          .toLowerCase(Locale.ROOT);
        if (key.isEmpty() || !SERVICE_PRESET_MAP.containsKey(key)) continue;
        String serviceName = first(row.get("serviceName"), row.get("service_name"), row.get("title"));
        if (serviceName.isEmpty()) serviceName = SERVICE_PRESET_MAP.get(key).serviceName();
        BigDecimal price = parseDecimal(
          firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")),
          SERVICE_PRESET_MAP.get(key).price()
        );
        int status = parseInt(firstObj(row.get("status"), row.get("enabled"), 1), 1) == 0 ? 0 : 1;
        out.put(key, new ServicePrice(key, serviceName, price, status));
      }
    }
    return out;
  }

  private ServicePrice requireEnabled(Map<String, ServicePrice> prices, String key) {
    ServicePrice price = prices.get(text(key).toLowerCase(Locale.ROOT));
    if (price == null) throw new ZwlwBizEx(400, "service_not_found: " + key);
    if (price.status() != 1) throw new ZwlwBizEx(400, "service_disabled: " + key);
    return price;
  }

  private CfgPick loadCfgPick() {
    try {
      if (!zwlwMap.hasTable(TABLE_HUOYUAN)) return null;
      boolean hasStatusCol = zwlwMap.hasColumn(TABLE_HUOYUAN, "status");
      boolean hasBizCol = zwlwMap.hasColumn(TABLE_HUOYUAN, "biz_category");
      String orderCol = zwlwMap.hasColumn(TABLE_HUOYUAN, "hid") ? "hid" : "id";

      StringBuilder sql = new StringBuilder(
        "SELECT * FROM "
          + TABLE_HUOYUAN
          + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('zwlw','zhiwen')"
      );
      if (hasStatusCol) sql.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
      if (hasBizCol) sql.append(" AND LOWER(TRIM(IFNULL(biz_category,'')))='lunwen'");
      sql.append(" ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='zwlw' THEN 0 ELSE 1 END, ");
      sql.append(orderCol).append(" DESC LIMIT 30");

      List<Map<String, Object>> rows = zwlwMap.queryForList(sql.toString());
      if (rows.isEmpty() && hasBizCol) {
        StringBuilder fallback = new StringBuilder(
          "SELECT * FROM "
            + TABLE_HUOYUAN
            + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('zwlw','zhiwen')"
        );
        if (hasStatusCol) fallback.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
        fallback.append(" ORDER BY ").append(orderCol).append(" DESC LIMIT 30");
        rows = zwlwMap.queryForList(fallback.toString());
      }

      for (Map<String, Object> row : rows) {
        String url = first(row.get("url"), row.get("api_url"), row.get("base_url"), row.get("host"));
        if (url.isEmpty()) continue;
        String token = first(row.get("token"), row.get("api_token"), row.get("auth_token"));
        String user = first(row.get("user"), row.get("username"), row.get("account"), row.get("login_username"));
        String pass = first(row.get("pass"), row.get("password"), row.get("pwd"), row.get("login_password"));

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("id", first(row.get("hid"), row.get("id")));
        source.put("name", first(row.get("name"), row.get("mc"), row.get("title")));
        source.put("pt", first(row.get("pt")));
        source.put("url", url);
        source.put("status", first(row.get("status")));
        source.put("biz_category", first(row.get("biz_category")));
        source.put(HUOYUAN_GOODS_COL, row.get(HUOYUAN_GOODS_COL));
        return new CfgPick(new UpstreamCfg(url, token, user, pass), source);
      }
      return null;
    } catch (Exception ignore) {
      return null;
    }
  }

  private UpstreamCfg requireCfg() {
    CfgPick pick = loadCfgPick();
    if (pick == null || pick.cfg() == null) {
      throw new ZwlwBizEx(500, "zwlw_upstream_not_configured");
    }
    return pick.cfg();
  }

  private String extractOrderId(UpstreamResp resp) {
    if (resp == null) return "";
    String fromData = extractOrderId(resp.data(), 0);
    if (!fromData.isEmpty()) return fromData;
    return extractOrderId(resp.raw(), 0);
  }

  private String extractOrderId(Object source, int depth) {
    if (source == null || depth > 5) return "";
    if (source instanceof Map<?, ?> map) {
      String id = first(map.get("orderId"), map.get("order_id"), map.get("id"), map.get("url"), map.get("yid"));
      if (!id.isEmpty()) return id;
      id = extractOrderId(map.get("data"), depth + 1);
      if (!id.isEmpty()) return id;
      id = extractOrderId(map.get("result"), depth + 1);
      if (!id.isEmpty()) return id;
      return extractOrderId(map.get("rows"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        String id = extractOrderId(item, depth + 1);
        if (!id.isEmpty()) return id;
      }
    }
    return "";
  }

  private String queryLatestOrderId(UpstreamCfg cfg, String title, String shopname) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("pageNum", 1);
    query.put("pageSize", 50);
    putIfNotEmpty(query, "title", title);
    putIfNotEmpty(query, "shopname", shopname);
    UpstreamResp resp = zwlwGateway.getJson(cfg, "/prod-api/system/lunwen/list", query);
    if (!resp.ok()) return "";

    List<Map<String, Object>> rows = extractRows(resp.data());
    if (rows.isEmpty()) rows = extractRows(resp.raw());
    for (Map<String, Object> row : rows) {
      String id = first(row.get("id"), row.get("orderId"), row.get("order_id"), row.get("url"));
      if (!id.isEmpty()) return id;
    }
    return "";
  }

  private String extractDownloadUrl(UpstreamResp resp) {
    if (resp == null) return "";
    Map<String, Object> map = normalizeUpstream(resp);
    String url = first(map.get("url"), map.get("downloadUrl"), map.get("download_url"), map.get("msg"));
    if (!url.isEmpty() && (url.startsWith("http://") || url.startsWith("https://"))) {
      return url;
    }
    if (resp.data() instanceof String text) {
      if (text.startsWith("http://") || text.startsWith("https://")) return text;
    }
    if (resp.raw() != null) {
      String rawMsg = first(resp.raw().get("msg"), resp.raw().get("data"));
      if (rawMsg.startsWith("http://") || rawMsg.startsWith("https://")) return rawMsg;
    }
    return url;
  }

  private List<Map<String, Object>> extractRows(Object source) {
    if (source instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) out.add(asMap(item));
      return out;
    }
    if (source instanceof Map<?, ?> map) {
      Object rows = map.get("rows");
      if (!(rows instanceof List<?>)) rows = map.get("list");
      if (!(rows instanceof List<?>)) rows = map.get("data");
      if (rows instanceof List<?> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) out.add(asMap(item));
        return out;
      }
      if (rows instanceof Map<?, ?> nested) {
        return extractRows(nested);
      }
    }
    return List.of();
  }

  private int resolveTotal(Object... sources) {
    if (sources == null) return 0;
    for (Object source : sources) {
      if (source == null) continue;
      if (source instanceof Number n) {
        int value = n.intValue();
        if (value >= 0) return value;
      }
      if (source instanceof Map<?, ?> map) {
        int value = parseInt(first(map.get("total"), map.get("count"), map.get("totalCount")), -1);
        if (value >= 0) return value;
        value = resolveTotal(map.get("data"));
        if (value >= 0) return value;
      } else if (source instanceof List<?> list) {
        return list.size();
      }
    }
    return 0;
  }

  private Map<String, Object> normalizeUpstream(UpstreamResp resp) {
    Map<String, Object> out = asMap(resp == null ? null : resp.data());
    if (out.isEmpty() && resp != null && resp.data() != null) {
      out.put("data", resp.data());
    }
    if (resp != null) {
      out.putIfAbsent("msg", resp.msg());
      out.put("ok", resp.ok());
    }
    return out;
  }

  private Map<String, Object> asMap(Object source) {
    if (source instanceof Map<?, ?> map) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> e : map.entrySet()) {
        if (e.getKey() == null) continue;
        out.put(String.valueOf(e.getKey()), e.getValue());
      }
      return out;
    }
    return new LinkedHashMap<>();
  }

  private Map<String, Object> parseJsonObjectQuietly(Object source) {
    if (source instanceof Map<?, ?>) {
      return asMap(source);
    }
    String text = first(source);
    if (text.isEmpty()) return new LinkedHashMap<>();
    try {
      Object parsed = objectMapper.readValue(text, Map.class);
      return asMap(parsed);
    } catch (Exception ignore) {
      return new LinkedHashMap<>();
    }
  }

  private void validateDocFile(MultipartFile file) {
    if (file == null || file.isEmpty()) throw new ZwlwBizEx(400, "file_required");
    String lower = text(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
    if (!(lower.endsWith(".doc") || lower.endsWith(".docx"))) {
      throw new ZwlwBizEx(400, "only_doc_docx_supported");
    }
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) throw new ZwlwBizEx(401, "unauthorized");
  }

  private BigDecimal agentPrice(BigDecimal base, BigDecimal rate) {
    BigDecimal safeBase = base == null ? BigDecimal.ZERO : base;
    BigDecimal safeRate = rate == null ? BigDecimal.ONE : rate;
    if (safeRate.compareTo(BigDecimal.ZERO) <= 0) safeRate = BigDecimal.ONE;
    return round2(safeBase.multiply(safeRate));
  }

  private BigDecimal round2(BigDecimal value) {
    return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
  }

  private int parseWordCount(Object source) {
    if (source instanceof Number n) return Math.max(0, n.intValue());
    if (source instanceof Map<?, ?> map) {
      int v = parseInt(first(map.get("wordCount"), map.get("word_count"), map.get("data"), map.get("msg")), 0);
      if (v > 0) return v;
      v = parseWordCount(map.get("data"));
      if (v > 0) return v;
      return parseWordCount(map.get("result"));
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        int v = parseWordCount(item);
        if (v > 0) return v;
      }
    }
    return parseInt(source, 0);
  }

  private String normalizeMainServiceKey(String raw) {
    String key = text(raw).toLowerCase(Locale.ROOT);
    if (key.isEmpty()) return "";
    if (key.startsWith("zhiwen")) return key;
    if (key.matches("^\\d{4,6}$")) return "zhiwen" + key;
    return key;
  }

  private String normalizeListShopCode(String rawShopCode, String normalizedShopCode) {
    String raw = text(rawShopCode).toLowerCase(Locale.ROOT);
    if (raw.matches("^\\d{4,6}$")) return raw;
    if (!text(normalizedShopCode).isEmpty()) return normalizedShopCode;
    return raw;
  }

  private String normalizeListState(String rawState) {
    String raw = text(rawState).trim();
    if (raw.isEmpty()) return "0";
    if ("0".equals(raw) || "1".equals(raw) || "2".equals(raw) || "3".equals(raw)) return raw;
    String lower = raw.toLowerCase(Locale.ROOT);
    if (
      lower.contains("已完成") ||
      lower.contains("完成") ||
      lower.contains("success") ||
      lower.contains("done") ||
      lower.contains("finish")
    ) return "2";
    if (
      lower.contains("失败") ||
      lower.contains("驳回") ||
      lower.contains("error") ||
      lower.contains("fail")
    ) return "3";
    if (
      lower.contains("处理中") ||
      lower.contains("进行中") ||
      lower.contains("processing") ||
      lower.contains("running") ||
      lower.contains("审核")
    ) return "1";
    return "0";
  }

  private String toUpstreamShopCode(String serviceKey) {
    String key = text(serviceKey).toLowerCase(Locale.ROOT);
    if (key.startsWith("zhiwen")) {
      String suffix = key.substring("zhiwen".length());
      if (suffix.matches("^\\d{4,6}$")) return suffix;
    }
    return key;
  }

  private String resolveShopName(String shopCode, Map<String, ServicePrice> prices) {
    String code = text(shopCode).toLowerCase(Locale.ROOT);
    if (prices.containsKey(code)) return prices.get(code).serviceName();
    if (code.matches("^\\d{4,6}$")) {
      String key = "zhiwen" + code;
      if (prices.containsKey(key)) return prices.get(key).serviceName();
    }
    return first(shopCode, "");
  }

  private String toJson(Object source) {
    try {
      return objectMapper.writeValueAsString(source);
    } catch (Exception ex) {
      return "{}";
    }
  }

  private String enc(String value) {
    return URLEncoder.encode(text(value), StandardCharsets.UTF_8);
  }

  private void putIfNotEmpty(Map<String, Object> out, String key, Object value) {
    String text = first(value);
    if (!text.isEmpty()) out.put(key, text);
  }

  private Map<String, Object> copy(Map<String, Object> source) {
    if (source == null) return new LinkedHashMap<>();
    return new LinkedHashMap<>(source);
  }

  private String first(Object... values) {
    if (values == null) return "";
    for (Object v : values) {
      String out = text(v);
      if (!out.isEmpty()) return out;
    }
    return "";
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

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private boolean asFlag(Object value) {
    String text = text(value).toLowerCase(Locale.ROOT);
    return "1".equals(text) || "true".equals(text) || "yes".equals(text) || "on".equals(text);
  }

  private int parseInt(Object value, int dft) {
    if (value == null) return dft;
    if (value instanceof Number n) return n.intValue();
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private BigDecimal parseDecimal(Object value, BigDecimal dft) {
    if (value == null) return dft;
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private record ServicePreset(String serviceKey, String serviceName, BigDecimal price) {}

  private record ServicePrice(String serviceKey, String serviceName, BigDecimal basePrice, int status) {}

  private record UserBalance(BigDecimal rate, BigDecimal money) {}

  private record CfgPick(UpstreamCfg cfg, Map<String, Object> source) {}
}

