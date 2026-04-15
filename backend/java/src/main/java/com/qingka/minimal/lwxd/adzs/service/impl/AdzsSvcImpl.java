package com.qingka.minimal.lwxd.adzs.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.lwxd.adzs.exception.AdzsBizEx;
import com.qingka.minimal.lwxd.adzs.mapper.AdzsMap;
import com.qingka.minimal.lwxd.adzs.service.AdzsSvc;
import com.qingka.minimal.lwxd.adzs.support.AdzsGateway;
import com.qingka.minimal.lwxd.adzs.support.AdzsGateway.UpstreamCfg;
import com.qingka.minimal.lwxd.adzs.support.AdzsGateway.UpstreamResp;
import com.qingka.minimal.service.WangkeLogSvc;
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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service("lwxdAdzsSvc")
public class AdzsSvcImpl implements AdzsSvc {
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String TABLE_LUNWEN = "qingka_wangke_lunwen";
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";
  private static final String HUOYUAN_ID_COL = "hid";
  private static final String HUOYUAN_GOODS_COL = "goods_pz";
  private static final String ADZS_CFG_JSON_KEY = "adzs_service_config";
  private static final String ADZS_CFG_JSON_KEY_ALT1 = "adzsPriceConfig";
  private static final String ADZS_CFG_JSON_KEY_ALT2 = "adzs_price_config";
  private static final String ADZS_CFG_ORDER_ID_PREFIX = "__HYPZ_ADZS_CFG__:";

  private static final String SCENE_ALL = "all";
  private static final String SCENE_PAPER = "paper";
  private static final String SCENE_KAITI = "kaiti";
  private static final String SCENE_RWS = "rws";
  private static final String SCENE_SX = "sx";
  private static final String SCENE_SXRZ = "sxrz";
  private static final String SCENE_AIGC = "aigc";
  private static final String SCENE_PPT = "ppt";
  private static final String SCENE_ACTION = "action";
  private static final String SCENE_CHECK = "check";

  private static final String KEY_PAPER_MAIN = "adlw";
  private static final String KEY_PAPER_KAITI = "adlwkt";
  private static final String KEY_PAPER_RWS = "adlwrws";
  private static final String KEY_PAPER_AIGC = "adlwaigc";
  private static final String KEY_KAITI = "adkaiti";
  private static final String KEY_RWS = "adrws";
  private static final String KEY_SX = "adshixi";
  private static final String KEY_SXRZ = "adshizirizhi";
  private static final String KEY_AIGC = "adreduceaigc";
  private static final String KEY_TOOL_LITERATURE = "adwenxain";
  private static final String KEY_TOOL_REWRITE = "adrewrite";
  private static final String KEY_TOOL_ILLUSTRATION = "adillustration";
  private static final String KEY_TOOL_CHART = "adcreatechart";
  private static final String KEY_TOOL_TITLE = "adcreatetitle";
  private static final String KEY_TOOL_OUTLINE = "adcreateoutline";
  private static final String KEY_TOOL_AIGC_MONEY = "adaigc";
  private static final String KEY_PPT = "adppt";

  private static final List<ServicePreset> SERVICE_PRESETS = List.of(
    new ServicePreset(KEY_PAPER_MAIN, "高级论文", new BigDecimal("20.00")),
    new ServicePreset(KEY_PAPER_KAITI, "论文增值服务-开题报告", new BigDecimal("0.50")),
    new ServicePreset(KEY_PAPER_RWS, "论文增值服务-任务书", new BigDecimal("0.50")),
    new ServicePreset(KEY_PAPER_AIGC, "论文增值服务-AIGC降重", new BigDecimal("0.50")),
    new ServicePreset(KEY_KAITI, "开题报告", new BigDecimal("2.00")),
    new ServicePreset(KEY_RWS, "任务书", new BigDecimal("2.00")),
    new ServicePreset(KEY_SX, "实习报告", new BigDecimal("2.00")),
    new ServicePreset(KEY_SXRZ, "实习日志", new BigDecimal("2.00")),
    new ServicePreset(KEY_AIGC, "AIGC降重", new BigDecimal("0.80")),
    new ServicePreset(KEY_TOOL_LITERATURE, "文献获取", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_REWRITE, "段落改写", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_ILLUSTRATION, "段落配图", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_CHART, "图表生成", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_TITLE, "题目生成", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_OUTLINE, "大纲生成", new BigDecimal("0.00")),
    new ServicePreset(KEY_TOOL_AIGC_MONEY, "AIGC金额估算", new BigDecimal("0.00")),
    new ServicePreset(KEY_PPT, "PPT生成", new BigDecimal("5.00"))
  );

  private static final Set<String> ORDER_SERVICE_KEYS = Set.of(
    KEY_PAPER_MAIN,
    KEY_PAPER_KAITI,
    KEY_PAPER_RWS,
    KEY_PAPER_AIGC,
    KEY_KAITI,
    KEY_RWS,
    KEY_SX,
    KEY_SXRZ,
    KEY_AIGC,
    KEY_PPT
  );

  private static final Map<String, Integer> PAPER_ADDON_IDS = Map.of(
    KEY_PAPER_KAITI,
    1,
    KEY_PAPER_RWS,
    2,
    KEY_PAPER_AIGC,
    3
  );

  private final AdzsMap adzsMap;
  private final AdzsGateway adzsGateway;
  private final WangkeLogSvc wangkeLogSvc;
  private final ObjectMapper objectMapper;

  public AdzsSvcImpl(
    AdzsMap adzsMap,
    AdzsGateway adzsGateway,
    WangkeLogSvc wangkeLogSvc,
    ObjectMapper objectMapper
  ) {
    this.adzsMap = adzsMap;
    this.adzsGateway = adzsGateway;
    this.wangkeLogSvc = wangkeLogSvc;
    this.objectMapper = objectMapper;
  }

  @Override
  public Map<String, Object> health(Integer uid) {
    requireLogin(uid);
    CfgPick pick = loadCfgPick();
    UpstreamCfg cfg = pick == null ? null : pick.cfg();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("lunwenTable", adzsMap.hasTable(TABLE_LUNWEN));
    out.put("userTable", adzsMap.hasTable(TABLE_USER));
    out.put("upstreamConfigured", cfg != null);
    out.put("upstreamBaseUrl", cfg == null ? "" : cfg.baseUrl());
    out.put("upstreamSource", pick == null ? Map.of() : pick.source());
    out.put("now", LocalDateTime.now().format(DT_FMT));
    return out;
  }

  @Override
  public Map<String, Object> priceInfo(Integer uid) {
    requireLogin(uid);
    ensureSeedConfigs();
    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> serviceMap = loadServicePrices();
    List<Map<String, Object>> priceConfig = new ArrayList<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      ServicePrice item = serviceMap.get(preset.serviceKey());
      if (item == null) continue;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("serviceKey", item.serviceKey());
      row.put("serviceName", item.serviceName());
      row.put("price", round2(item.basePrice()));
      row.put("agentPrice", agentPrice(item.basePrice(), user.rate()));
      row.put("status", item.status());
      row.put("scene", inferSceneByServiceKey(item.serviceKey()));
      priceConfig.add(row);
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("balance", user.money());
    out.put("userRate", user.rate());
    out.put("priceConfig", priceConfig);
    return out;
  }

  @Override
  public Map<String, Object> generateTitles(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensureSeedConfigs();
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> p = copy(payload);
    String major = first(
      p.get("major"),
      p.get("direction"),
      p.get("keyword"),
      p.get("title"),
      p.get("researchText")
    );
    if (major.isEmpty()) throw new AdzsBizEx(400, "major_required");
    int count = parseInt(p.get("count"), 5);
    count = Math.max(1, Math.min(20, count));
    String titleType = first(p.get("titleType"), p.get("title_type"), p.get("type"));

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("major", major);
    req.put("direction", major);
    req.put("keyword", major);
    req.put("researchText", major);
    req.put("count", count);
    if (!titleType.isEmpty()) {
      req.put("titleType", titleType);
      req.put("title_type", titleType);
    }
    UpstreamResp resp = adzsGateway.postJson(cfg, "/tokenapi/tools/createtitle", req);
    List<Map<String, Object>> titleItems;
    Map<String, Object> out;
    if (!resp.ok()) {
      titleItems = buildFallbackTitleItems(major, titleType, count);
      out = new LinkedHashMap<>();
      out.put("ok", false);
      out.put("fallback", true);
      out.put("msg", resp.msg());
      out.put("httpStatus", resp.httpStatus());
      out.put("raw", resp.raw());
      out.put("titles", titleItems);
      return out;
    }

    out = normalizeUpstream(resp);
    titleItems = extractTitleItems(resp.data(), 0);
    if (titleItems.isEmpty()) titleItems = extractTitleItems(resp.raw(), 0);
    if (titleItems.isEmpty()) titleItems = buildFallbackTitleItems(major, titleType, count);
    // PHP 版 createtitle 与工具计费一致：成功调用后按 adcreatetitle 扣费。
    UserBalance user = loadUser(uid);
    ServicePrice cfgPrice = requireEnabled(loadServicePrices(), KEY_TOOL_TITLE);
    BigDecimal totalPrice = agentPrice(cfgPrice.basePrice(), user.rate());
    if (totalPrice.compareTo(BigDecimal.ZERO) > 0) {
      if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");
      deduct(uid, totalPrice, "adzs_title", "爱点助手-题目生成 " + major);
    }
    out.put("serviceKey", KEY_TOOL_TITLE);
    out.put("price", totalPrice);
    out.put("titles", titleItems);
    return out;
  }

  @Override
  public Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = buildPaperOutlinePayload(payload);
    UpstreamResp resp = adzsGateway.postJson(cfg, "/tokenapi/paper/outline", req);
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    long recordId = extractRecordId(resp.data(), 0);
    if (recordId <= 0) recordId = extractRecordId(resp.raw(), 0);
    if (recordId > 0) {
      out.put("recordId", recordId);
      out.put("record_id", recordId);
    }
    Object outline = extractOutline(resp.data(), 0);
    if (outline == null) outline = extractOutline(resp.raw(), 0);
    if (outline != null) {
      out.put("outline", outline);
      out.put("outlines", outline);
    }
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload) {
    return submitPaperInternal(uid, payload);
  }

  @Override
  public Map<String, Object> paperFormFields(Integer uid) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = getByFallback(
      cfg,
      List.of("/tokenapi/paper/formFields", "/tokenapi/paper/formConfig"),
      Map.of()
    );
    if (!resp.ok()) {
      List<Map<String, Object>> fallbackRows = defaultPaperFormFields();
      Map<String, Object> fallback = new LinkedHashMap<>();
      fallback.put("ok", false);
      fallback.put("fallback", true);
      fallback.put("msg", resp.msg());
      fallback.put("httpStatus", resp.httpStatus());
      fallback.put("raw", resp.raw());
      fallback.put("forms", fallbackRows);
      fallback.put("rows", fallbackRows);
      fallback.put("list", fallbackRows);
      fallback.put("total", fallbackRows.size());
      return fallback;
    }

    Map<String, Object> out = normalizeUpstream(resp);
    Object forms = firstObj(findValue(resp.data(), "forms"), findValue(resp.raw(), "forms"));
    List<Map<String, Object>> rows;
    if (forms instanceof List<?>) {
      rows = extractRows(forms, 0);
    } else {
      rows = extractRows(resp.data(), 0);
      if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    }
    if (rows.isEmpty()) rows = defaultPaperFormFields();
    out.put("forms", forms instanceof List<?> ? forms : rows);
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", rows.size());
    return out;
  }

  @Override
  public Map<String, Object> paperTemplates(Integer uid, int page, String name, String type) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    int safePage = Math.max(1, page);
    String safeType = "private".equalsIgnoreCase(text(type)) ? "private" : "public";
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("type", safeType);
    query.put("page", safePage);
    if (!text(name).isEmpty()) {
      query.put("name", text(name));
      query.put("keyword", text(name));
    }

    UpstreamResp resp = getByFallback(cfg, List.of("/tokenapi/paper/templates"), query);
    if (!resp.ok()) {
      Map<String, Object> fallback = new LinkedHashMap<>();
      fallback.put("ok", false);
      fallback.put("fallback", true);
      fallback.put("msg", resp.msg());
      fallback.put("httpStatus", resp.httpStatus());
      fallback.put("raw", resp.raw());
      fallback.put("rows", List.of());
      fallback.put("list", List.of());
      fallback.put("total", 0);
      fallback.put("page", safePage);
      fallback.put("type", safeType);
      return fallback;
    }

    Map<String, Object> out = normalizeUpstream(resp);
    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    rows = normalizeTemplateRows(rows, cfg);
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", extractTotal(resp.data(), resp.raw(), rows.size()));
    out.put("page", safePage);
    out.put("type", safeType);
    return out;
  }

  @Override
  public Map<String, Object> kaitiTemplates(Integer uid, int page, String name) {
    return queryWriteTemplates(uid, page, name, "/tokenapi/write_type/kaitiTemplates");
  }

  @Override
  public Map<String, Object> kaitiOutline(Integer uid, Map<String, Object> payload) {
    return generateWriteOutline(uid, payload, "/tokenapi/write/kaitiOutline");
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitKaiti(Integer uid, Map<String, Object> payload) {
    return submitWriteOrder(uid, payload, SCENE_KAITI, KEY_KAITI, "/tokenapi/write/kaitiOrder");
  }

  @Override
  public Map<String, Object> rwsTemplates(Integer uid, int page, String name) {
    return queryWriteTemplates(uid, page, name, "/tokenapi/write_type/rwsTemplates");
  }

  @Override
  public Map<String, Object> rwsOutline(Integer uid, Map<String, Object> payload) {
    return generateWriteOutline(uid, payload, "/tokenapi/write/rwsOutline");
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitRws(Integer uid, Map<String, Object> payload) {
    return submitWriteOrder(uid, payload, SCENE_RWS, KEY_RWS, "/tokenapi/write/rwsOrder");
  }

  @Override
  public Map<String, Object> sxTemplates(Integer uid, int page, String name) {
    return queryWriteTemplates(uid, page, name, "/tokenapi/write_type/sxTemplates");
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitSx(Integer uid, Map<String, Object> payload) {
    return submitWriteOrder(uid, payload, SCENE_SX, KEY_SX, "/tokenapi/write/sxOrder");
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitSxrz(Integer uid, Map<String, Object> payload) {
    return submitSxrzInternal(uid, payload);
  }

  @Override
  public Map<String, Object> pptTemplates(Integer uid, int page, String name) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    int safePage = Math.max(1, page);
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("page", safePage);
    query.put("page_no", safePage);
    if (!text(name).isEmpty()) {
      query.put("name", text(name));
      query.put("keyword", text(name));
    }

    UpstreamResp resp = getByFallback(
      cfg,
      List.of(
        "/tokenapi/ppt/templates",
        "/tokenapi/ppt/templateList",
        "/tokenapi/ppt/list",
        "/tokenapi/ppt/local-templates"
      ),
      query
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", extractTotal(resp.data(), resp.raw(), rows.size()));
    out.put("page", safePage);
    return out;
  }

  @Override
  public Map<String, Object> pptOutline(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();

    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"), p.get("topic"), p.get("pp_ttitle"), p.get("name"));
    if (title.isEmpty()) throw new AdzsBizEx(400, "title_required");
    int chapterCount = Math.max(3, Math.min(12, parseInt(firstObj(p.get("chapter_count"), p.get("chapterCount")), 6)));
    String sectionRange = first(p.get("section_range"), p.get("sectionRange"));
    if (sectionRange.isEmpty()) sectionRange = "3-6";

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("title", title);
    req.put("topic", title);
    req.put("chapter_count", chapterCount);
    req.put("section_range", sectionRange);

    UpstreamResp resp = postByFallback(
      cfg,
      List.of("/tokenapi/ppt/generateOutline", "/tokenapi/ppt/outline"),
      req
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    Object outline = firstObj(findValue(resp.data(), "outline"), findValue(resp.raw(), "outline"));
    if (outline == null) outline = extractOutline(resp.data(), 0);
    if (outline == null) outline = extractOutline(resp.raw(), 0);
    if (outline != null) {
      out.put("outline", outline);
      out.put("outline_content", outline);
    }
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPpt(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensurePriceTableReady();
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"), p.get("topic"), p.get("name"));
    if (title.isEmpty()) title = "PPT智能制作";

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), KEY_PPT);
    BigDecimal totalPrice = agentPrice(unit.basePrice(), user.rate());
    if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>(p);
    req.put("agent_id", uid);
    req.put("agent_amount", totalPrice);
    req.putIfAbsent("title", title);
    Object outlineContent = firstObj(
      req.get("outline_content"),
      req.get("outline"),
      req.get("content")
    );
    if (outlineContent != null) req.put("outline_content", outlineContent);

    if (!req.containsKey("outline_content")) {
      Map<String, Object> outlineData = pptOutline(
        uid,
        Map.of(
          "title",
          title,
          "chapter_count",
          parseInt(firstObj(p.get("chapter_count"), p.get("chapterCount")), 6),
          "section_range",
          first(p.get("section_range"), p.get("sectionRange"))
        )
      );
      Object generatedOutline = firstObj(outlineData.get("outline_content"), outlineData.get("outline"));
      if (generatedOutline != null) {
        req.put("outline_content", generatedOutline);
      }
    }

    UpstreamResp createResp = postByFallback(
      cfg,
      List.of(
        "/tokenapi/ppt/order",
        "/tokenapi/ppt/createOrder",
        "/tokenapi/ppt/create",
        "/tokenapi/ppt/submit",
        "/tokenapi/ppt/generate"
      ),
      req
    );
    if (!createResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + createResp.msg());

    String orderId = extractOrderId(createResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(createResp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, uid, title, SCENE_PPT);
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    UpstreamResp payResp = postByFallback(
      cfg,
      List.of("/tokenapi/pay/balancePpt", "/tokenapi/pay/balancePaper", "/tokenapi/pay/balanceWriting"),
      Map.of("order_sn", orderId)
    );

    deduct(uid, totalPrice, "adzs_ppt", "爱点助手-PPT智能制作 " + title + " #" + orderId);
    saveLocalOrder(uid, orderId, KEY_PPT, title, totalPrice);

    Map<String, Object> out = normalizeUpstream(payResp.ok() ? payResp : createResp);
    if (!payResp.ok()) out.put("payWarning", payResp.msg());
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("scene", SCENE_PPT);
    out.put("serviceKey", KEY_PPT);
    return out;
  }

  @Override
  public Map<String, Object> pptPreview(Integer uid, String orderId) {
    requireLogin(uid);
    String oid = text(orderId);
    if (oid.isEmpty()) throw new AdzsBizEx(400, "order_id_required");
    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = getByFallback(
      cfg,
      List.of("/tokenapi/ppt/getPreviewUrl", "/tokenapi/ppt/preview"),
      Map.of("order_sn", oid)
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    String previewUrl = extractPreviewUrl(resp.data(), 0);
    if (previewUrl.isEmpty()) previewUrl = extractPreviewUrl(resp.raw(), 0);
    if (!previewUrl.isEmpty()) out.put("previewUrl", previewUrl);
    out.put("orderId", oid);
    return out;
  }

  @Override
  public Map<String, Object> autodocCreate(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = copy(payload);
    String name = first(req.get("name"), req.get("title"), req.get("template_name"));
    if (!name.isEmpty()) req.putIfAbsent("name", name);

    UpstreamResp resp = postByFallback(
      cfg,
      List.of(
        "/tokenapi/autodoc/createautodoc",
        "/tokenapi/autodoc/create",
        "/tokenapi/autodoc/add",
        "/tokenapi/autodoc/save"
      ),
      req
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    String templateId = extractTemplateId(resp.data(), 0);
    if (templateId.isEmpty()) templateId = extractTemplateId(resp.raw(), 0);
    if (!templateId.isEmpty()) out.put("templateId", templateId);
    return out;
  }

  @Override
  public Map<String, Object> autodocList(Integer uid, int page, int size, String keyword) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    int safePage = Math.max(1, page);
    int safeSize = Math.min(Math.max(1, size), 100);
    String kw = text(keyword);

    Map<String, Object> query = new LinkedHashMap<>();
    query.put("type", "private");
    query.put("page", safePage);
    query.put("page_no", safePage);
    query.put("page_size", safeSize);
    query.put("limit", safeSize);
    if (!kw.isEmpty()) {
      query.put("keyword", kw);
      query.put("name", kw);
    }

    UpstreamResp resp = getByFallback(cfg, List.of("/tokenapi/paper/templates"), query);

    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    rows = normalizeTemplateRows(rows, cfg);
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", extractTotal(resp.data(), resp.raw(), rows.size()));
    out.put("page", safePage);
    out.put("size", safeSize);
    return out;
  }

  @Override
  public Map<String, Object> autodocDetail(Integer uid, String templateId) {
    requireLogin(uid);
    String id = text(templateId);
    if (id.isEmpty()) throw new AdzsBizEx(400, "template_id_required");
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("tid", id);
    query.put("id", id);
    query.put("template_id", id);
    query.put("agent_id", uid);

    UpstreamResp resp = getByFallback(
      cfg,
      List.of("/tokenapi/template/lwjson", "/tokenapi/autodoc/detail", "/tokenapi/autodoc/info"),
      query
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    return normalizeUpstream(resp);
  }

  @Override
  public Map<String, Object> autodocDelete(Integer uid, String templateId) {
    requireLogin(uid);
    String id = text(templateId);
    if (id.isEmpty()) throw new AdzsBizEx(400, "template_id_required");
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("tid", id);
    req.put("id", id);
    req.put("template_id", id);
    req.put("agent_id", uid);

    UpstreamResp resp = postByFallback(
      cfg,
      List.of("/tokenapi/template/lwdelete", "/tokenapi/autodoc/delete", "/tokenapi/autodoc/remove"),
      req
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    out.put("templateId", id);
    return out;
  }

  @Override
  public Map<String, Object> autodocChangeStatus(Integer uid, String templateId, Integer status) {
    requireLogin(uid);
    String id = text(templateId);
    if (id.isEmpty()) throw new AdzsBizEx(400, "template_id_required");
    int safeStatus = (status != null && status == 0) ? 0 : 1;
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("tid", id);
    req.put("id", id);
    req.put("template_id", id);
    req.put("agent_id", uid);
    req.put("status", safeStatus);

    UpstreamResp resp = postByFallback(
      cfg,
      List.of("/tokenapi/template/lwchange", "/tokenapi/autodoc/change", "/tokenapi/autodoc/status"),
      req
    );
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    out.put("templateId", id);
    out.put("status", safeStatus);
    return out;
  }

  @Override
  public Map<String, Object> paperServices(Integer uid) {
    return paperServicesInternal(uid);
  }

  @Override
  public Map<String, Object> aigcConfig(Integer uid) {
    return aigcConfigInternal(uid);
  }

  @Override
  public Map<String, Object> aigcEstimate(Integer uid, Map<String, Object> payload) {
    return aigcEstimateInternal(uid, payload);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitAigc(Integer uid, Map<String, Object> payload) {
    return submitAigcInternal(uid, payload);
  }

  @Override
  public Map<String, Object> toolLiterature(Integer uid, Map<String, Object> payload) {
    return submitToolJob(uid, payload, KEY_TOOL_LITERATURE, "adzs_literature", "文献获取", "/tokenapi/tools/wxlist");
  }

  @Override
  public Map<String, Object> toolRewrite(Integer uid, Map<String, Object> payload) {
    return submitToolJob(uid, payload, KEY_TOOL_REWRITE, "adzs_rewrite", "段落改写", "/tokenapi/tools/rewrite");
  }

  @Override
  public Map<String, Object> toolIllustration(Integer uid, Map<String, Object> payload) {
    return submitToolJob(
      uid,
      payload,
      KEY_TOOL_ILLUSTRATION,
      "adzs_illustration",
      "段落配图",
      "/tokenapi/tools/illustration"
    );
  }

  @Override
  public Map<String, Object> toolChart(Integer uid, Map<String, Object> payload) {
    return submitToolJob(uid, payload, KEY_TOOL_CHART, "adzs_chart", "图表生成", "/tokenapi/tools/chart");
  }

  @Override
  public Map<String, Object> toolOutline(Integer uid, Map<String, Object> payload) {
    return submitToolJob(
      uid,
      payload,
      KEY_TOOL_OUTLINE,
      "adzs_outline",
      "大纲生成",
      "/tokenapi/tools/createoutline"
    );
  }

  @Override
  public Map<String, Object> checkWordcount(Integer uid, MultipartFile file) {
    requireLogin(uid);
    if (file == null || file.isEmpty()) throw new AdzsBizEx(400, "file_required");
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("file", toUploadResource(file));
    form.put("agent_id", uid);

    UpstreamResp resp = adzsGateway.postMultipart(cfg, "/tokenapi/check/wordcount", form);
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    int wordCount = parseInt(
      firstObj(
        findValue(resp.data(), "wordcount"),
        findValue(resp.data(), "wordCount"),
        findValue(resp.raw(), "wordcount")
      ),
      0
    );
    if (wordCount > 0) out.put("wordCount", wordCount);
    return out;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> checkCreateOrder(
    Integer uid,
    MultipartFile file,
    MultipartFile reportFile,
    Map<String, Object> payload
  ) {
    requireLogin(uid);
    ensurePriceTableReady();
    ensureSeedConfigs();
    if (file == null || file.isEmpty()) throw new AdzsBizEx(400, "file_required");

    Map<String, Object> p = copy(payload);
    String type = first(p.get("type"));
    if (type.isEmpty()) type = "full";
    String level = first(p.get("level"));
    if (level.isEmpty()) level = "normal";
    if (!"full".equalsIgnoreCase(type) && (reportFile == null || reportFile.isEmpty())) {
      throw new AdzsBizEx(400, "report_file_required");
    }

    int wordCount = parseInt(firstObj(p.get("word_count"), p.get("wordCount")), 0);
    if (wordCount <= 0) {
      Map<String, Object> wc = checkWordcount(uid, file);
      wordCount = parseInt(
        firstObj(wc.get("wordCount"), findValue(wc.get("data"), "wordcount"), findValue(wc.get("raw"), "wordcount")),
        0
      );
    }

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), KEY_AIGC);
    BigDecimal pricePerThousand = agentPrice(unit.basePrice(), user.rate());
    int thousandWords = wordCount > 0 ? Math.max(1, (int) Math.ceil(wordCount / 1000D)) : 0;
    BigDecimal totalPrice = thousandWords <= 0
      ? BigDecimal.ZERO
      : round2(pricePerThousand.multiply(BigDecimal.valueOf(thousandWords)));
    if (totalPrice.compareTo(BigDecimal.ZERO) > 0 && user.money().compareTo(totalPrice) < 0) {
      throw new AdzsBizEx(400, "balance_insufficient");
    }

    Map<String, Object> form = new LinkedHashMap<>();
    form.put("file", toUploadResource(file));
    form.put("type", type);
    form.put("level", level);
    form.put("agent_id", uid);
    if (reportFile != null && !reportFile.isEmpty()) {
      form.put("reportFile", toUploadResource(reportFile));
    }
    if (wordCount > 0) form.put("word_count", wordCount);
    if (totalPrice.compareTo(BigDecimal.ZERO) > 0) form.put("agent_amount", totalPrice);
    if (!first(p.get("money")).isEmpty()) form.put("money", first(p.get("money")));

    UpstreamCfg cfg = requireCfg();
    UpstreamResp createResp = adzsGateway.postMultipart(cfg, "/tokenapi/check/createOrder", form);
    if (!createResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + createResp.msg());

    String orderId = extractOrderId(createResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(createResp.raw(), 0);
    if (orderId.isEmpty()) {
      orderId = queryLatestOrderId(cfg, uid, first(file.getOriginalFilename()), SCENE_AIGC);
    }
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    if (totalPrice.compareTo(BigDecimal.ZERO) > 0) {
      deduct(uid, totalPrice, "adzs_aigc", "爱点助手-降重 " + first(file.getOriginalFilename()) + " #" + orderId);
    }
    saveLocalOrder(uid, orderId, KEY_AIGC, first(file.getOriginalFilename(), "AIGC降重"), totalPrice);

    Map<String, Object> out = normalizeUpstream(createResp);
    out.put("orderId", orderId);
    out.put("scene", SCENE_AIGC);
    out.put("serviceKey", KEY_AIGC);
    out.put("wordCount", wordCount);
    out.put("thousandWords", thousandWords);
    out.put("pricePerThousand", pricePerThousand);
    out.put("orderAmount", totalPrice);
    return out;
  }

  @Override
  public Map<String, Object> download(Integer uid, String orderId, String scene) {
    return downloadInternal(uid, orderId, scene);
  }

  @Override
  public PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String scene
  ) {
    return listInternal(uid, page, size, keyword, status, scene);
  }

  @Override
  public Map<String, Object> queryStatus(Integer uid, String orderId, String scene) {
    return queryStatusInternal(uid, orderId, scene);
  }

  private Map<String, Object> submitPaperInternal(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensurePriceTableReady();
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"));
    if (title.isEmpty()) throw new AdzsBizEx(400, "title_required");

    Object outline = firstObj(p.get("outline"), p.get("outlines"), p.get("tigang"));
    if (outline == null || (outline instanceof String s && s.isBlank())) {
      throw new AdzsBizEx(400, "outline_required");
    }

    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> prices = loadServicePrices();
    ServicePrice mainPrice = requireEnabled(prices, KEY_PAPER_MAIN);

    boolean needKt = asFlag(firstObj(p.get("ktbg"), p.get("needKtbg")));
    boolean needRws = asFlag(firstObj(p.get("rws"), p.get("needRws")));
    boolean needAigc = asFlag(firstObj(p.get("jiangchong"), p.get("aigc"), p.get("needAigc")));

    BigDecimal totalPrice = agentPrice(mainPrice.basePrice(), user.rate());
    List<Integer> addonIds = new ArrayList<>();
    if (needKt) {
      totalPrice =
        totalPrice.add(agentPrice(requireEnabled(prices, KEY_PAPER_KAITI).basePrice(), user.rate()));
      addonIds.add(PAPER_ADDON_IDS.get(KEY_PAPER_KAITI));
    }
    if (needRws) {
      totalPrice = totalPrice.add(agentPrice(requireEnabled(prices, KEY_PAPER_RWS).basePrice(), user.rate()));
      addonIds.add(PAPER_ADDON_IDS.get(KEY_PAPER_RWS));
    }
    if (needAigc) {
      totalPrice =
        totalPrice.add(agentPrice(requireEnabled(prices, KEY_PAPER_AIGC).basePrice(), user.rate()));
      addonIds.add(PAPER_ADDON_IDS.get(KEY_PAPER_AIGC));
    }
    totalPrice = round2(totalPrice);

    if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = new LinkedHashMap<>();
    req.put("title", title);
    req.put("outline", outline);
    req.put("agent_id", uid);
    req.put("agent_amount", totalPrice);

    String templateId = first(p.get("templateId"), p.get("template_id"));
    if (!templateId.isEmpty()) req.put("template_id", templateId);
    int selftemp = parseInt(firstObj(p.get("selftemp")), 0);
    if (selftemp != 0) req.put("selftemp", selftemp);
    long recordId = parseLong(firstObj(p.get("recordId"), p.get("record_id")), 0L);
    if (recordId > 0) req.put("record_id", recordId);
    if (!addonIds.isEmpty()) req.put("service_ids", addonIds);

    if (p.containsKey("wxnum")) req.put("literature_count", parseInt(p.get("wxnum"), 0));
    if (p.containsKey("wxtype")) req.put("literature_area", normalizeLiteratureArea(first(p.get("wxtype"))));
    Object wxList = firstObj(p.get("wenxianlist"), p.get("wxlist"), p.get("literatures"));
    if (wxList != null) req.put("literature_list", toList(wxList));

    putIfNotEmpty(req, "studentName", p.get("studentName"));
    putIfNotEmpty(req, "major", p.get("major"));
    putIfNotEmpty(req, "requires", p.get("requires"));

    UpstreamResp orderResp = adzsGateway.postJson(cfg, "/tokenapi/paper/order", req);
    if (!orderResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + orderResp.msg());

    String orderId = extractOrderId(orderResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(orderResp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, uid, title, SCENE_PAPER);
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    UpstreamResp payResp = adzsGateway.postJson(
      cfg,
      "/tokenapi/pay/balancePaper",
      Map.of("order_sn", orderId)
    );
    if (!payResp.ok()) throw new AdzsBizEx(502, "order_pay_failed: " + payResp.msg());

    deduct(uid, totalPrice, "adzs_paper", "爱点助手-高级论文 " + title + " #" + orderId);
    saveLocalOrder(uid, orderId, KEY_PAPER_MAIN, title, totalPrice);

    Map<String, Object> out = normalizeUpstream(payResp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("scene", SCENE_PAPER);
    out.put("serviceIds", addonIds);
    out.put("title", title);
    return out;
  }

  private Map<String, Object> aigcConfigInternal(Integer uid) {
    requireLogin(uid);
    ensureSeedConfigs();
    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = adzsGateway.getJson(cfg, "/tokenapi/check/config", Map.of());
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), KEY_AIGC);

    Map<String, Object> out = normalizeUpstream(resp);
    out.put("serviceKey", KEY_AIGC);
    out.put("serviceName", unit.serviceName());
    out.put("price", round2(unit.basePrice()));
    out.put("agentPrice", agentPrice(unit.basePrice(), user.rate()));
    return out;
  }

  private Map<String, Object> aigcEstimateInternal(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String content = first(p.get("content"), p.get("text"));
    if (content.isEmpty()) throw new AdzsBizEx(400, "content_required");

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), KEY_AIGC);
    BigDecimal unitPrice = agentPrice(unit.basePrice(), user.rate());
    int charCount = Math.max(1, content.codePointCount(0, content.length()));

    UpstreamCfg cfg = requireCfg();
    UpstreamResp confResp = adzsGateway.getJson(cfg, "/tokenapi/check/config", Map.of());
    int perUnitChars = 100;
    if (confResp.ok()) {
      perUnitChars = Math.max(
        1,
        parseInt(firstObj(findValue(confResp.data(), "num"), findValue(confResp.raw(), "num")), 100)
      );
    }
    int units = (int) Math.ceil(charCount / (double) perUnitChars);
    BigDecimal total = round2(unitPrice.multiply(BigDecimal.valueOf(units)));

    UpstreamResp upstreamMoney = adzsGateway.postJson(
      cfg,
      "/tokenapi/tools/aigcreduceweightMoney",
      Map.of("content", content)
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("serviceKey", KEY_AIGC);
    out.put("serviceName", unit.serviceName());
    out.put("charCount", charCount);
    out.put("numPerUnit", perUnitChars);
    out.put("units", units);
    out.put("pricePerUnit", unitPrice);
    out.put("orderAmount", total);
    out.put("balance", user.money());
    out.put("upstream", normalizeUpstream(upstreamMoney));
    return out;
  }

  private Map<String, Object> submitAigcInternal(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensurePriceTableReady();
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String content = first(p.get("content"), p.get("text"));
    if (content.isEmpty()) throw new AdzsBizEx(400, "content_required");

    Map<String, Object> estimate = aigcEstimateInternal(uid, Map.of("content", content));
    BigDecimal totalPrice = parseDecimal(estimate.get("orderAmount"), BigDecimal.ZERO);
    UserBalance user = loadUser(uid);
    if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");

    UpstreamCfg cfg = requireCfg();
    Map<String, Object> req = copy(payload);
    req.put("content", content);
    req.put("agent_id", uid);
    req.put("agent_amount", totalPrice);
    if (estimate.containsKey("charCount")) req.put("word_count", estimate.get("charCount"));

    UpstreamResp createResp = adzsGateway.postJson(cfg, "/tokenapi/tools/aigcreduceweightOrder", req);
    if (!createResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + createResp.msg());

    String orderId = extractOrderId(createResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(createResp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, uid, first(p.get("title"), content), SCENE_AIGC);
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    String title = first(p.get("title"), "AIGC降重");
    deduct(uid, totalPrice, "adzs_aigc", "爱点助手-AIGC降重 " + title + " #" + orderId);
    saveLocalOrder(uid, orderId, KEY_AIGC, title, totalPrice);

    Map<String, Object> out = normalizeUpstream(createResp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("scene", SCENE_AIGC);
    out.put("charCount", estimate.get("charCount"));
    out.put("units", estimate.get("units"));
    return out;
  }

  private Map<String, Object> submitSxrzInternal(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String company = first(p.get("company"));
    String unit = first(p.get("unit"));
    String rzType = first(p.get("rztype"), p.get("rzType"));
    int days = parseInt(firstObj(p.get("num"), p.get("days")), 0);
    int wordsPerDay = parseInt(firstObj(p.get("everynum"), p.get("wordsPerDay")), 0);
    int totalWords = parseInt(firstObj(p.get("textnum"), p.get("totalWords")), 0);
    Object outline = firstObj(p.get("outline"), p.get("outlines"));
    if (
      company.isEmpty() ||
      unit.isEmpty() ||
      rzType.isEmpty() ||
      days <= 0 ||
      wordsPerDay <= 0 ||
      totalWords <= 0 ||
      outline == null
    ) {
      throw new AdzsBizEx(400, "sxrz_required_fields_missing");
    }

    UserBalance user = loadUser(uid);
    ServicePrice unitPrice = requireEnabled(loadServicePrices(), KEY_SXRZ);
    BigDecimal totalPrice = agentPrice(unitPrice.basePrice(), user.rate());
    if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("company", company);
    req.put("unit", unit);
    req.put("rztype", rzType);
    req.put("num", days);
    req.put("everynum", wordsPerDay);
    req.put("textnum", totalWords);
    req.put("outline", outline);
    req.put("agent_id", uid);
    req.put("agent_amount", totalPrice);

    UpstreamCfg cfg = requireCfg();
    UpstreamResp createResp = adzsGateway.postJson(cfg, "/tokenapi/write/sxrzOrder", req);
    if (!createResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + createResp.msg());

    String orderId = extractOrderId(createResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(createResp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, uid, first(p.get("title"), company), SCENE_SXRZ);
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    String title = first(p.get("title"), "实习日志");
    deduct(uid, totalPrice, "adzs_sxrz", "爱点助手-实习日志 " + title + " #" + orderId);
    saveLocalOrder(uid, orderId, KEY_SXRZ, title, totalPrice);

    Map<String, Object> out = normalizeUpstream(createResp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("scene", SCENE_SXRZ);
    return out;
  }

  private Map<String, Object> paperServicesInternal(Integer uid) {
    requireLogin(uid);
    ensureSeedConfigs();
    UserBalance user = loadUser(uid);
    Map<String, ServicePrice> prices = loadServicePrices();

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : PAPER_ADDON_IDS.entrySet()) {
      String key = entry.getKey();
      ServicePrice item = prices.get(key);
      if (item == null) continue;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("id", entry.getValue());
      row.put("serviceKey", key);
      row.put("serviceName", item.serviceName());
      row.put("price", round2(item.basePrice()));
      row.put("agentPrice", agentPrice(item.basePrice(), user.rate()));
      row.put("status", item.status());
      list.add(row);
    }
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("list", list);
    out.put("rows", list);
    out.put("total", list.size());
    return out;
  }

  private Map<String, Object> submitToolJob(
    Integer uid,
    Map<String, Object> payload,
    String serviceKey,
    String logType,
    String logName,
    String path
  ) {
    requireLogin(uid);
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    UserBalance user = loadUser(uid);
    ServicePrice cfgPrice = requireEnabled(loadServicePrices(), serviceKey);
    BigDecimal totalPrice = agentPrice(cfgPrice.basePrice(), user.rate());
    if (totalPrice.compareTo(BigDecimal.ZERO) > 0 && user.money().compareTo(totalPrice) < 0) {
      throw new AdzsBizEx(400, "balance_insufficient");
    }

    UpstreamCfg cfg = requireCfg();
    UpstreamResp resp = adzsGateway.postJson(cfg, path, p);
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    if (totalPrice.compareTo(BigDecimal.ZERO) > 0) {
      String title = first(p.get("title"), p.get("keyword"), p.get("content"));
      deduct(uid, totalPrice, logType, "爱点助手-" + logName + " " + title);
    }
    Map<String, Object> out = normalizeUpstream(resp);
    out.put("serviceKey", serviceKey);
    out.put("price", totalPrice);
    return out;
  }

  private Map<String, Object> downloadInternal(Integer uid, String orderId, String scene) {
    requireLogin(uid);
    String oid = text(orderId);
    if (oid.isEmpty()) throw new AdzsBizEx(400, "order_id_required");
    UpstreamCfg cfg = requireCfg();

    String safeScene = normalizeScene(scene);
    if (SCENE_ALL.equals(safeScene)) safeScene = inferSceneByOrderId(uid, oid);
    if (SCENE_ACTION.equals(safeScene)) safeScene = inferSceneByOrderId(uid, oid);
    if (SCENE_CHECK.equals(safeScene)) safeScene = SCENE_AIGC;
    if (safeScene.isEmpty() || SCENE_ALL.equals(safeScene)) safeScene = SCENE_PAPER;

    List<String> paths = switch (safeScene) {
      case SCENE_PPT -> List.of(
        "/tokenapi/ppt/getDownloadUrl",
        "/tokenapi/ppt/download",
        "/tokenapi/check/getDownloadUrl"
      );
      case SCENE_AIGC, SCENE_KAITI, SCENE_RWS, SCENE_SX, SCENE_SXRZ -> List.of(
        "/tokenapi/check/getDownloadUrl",
        "/tokenapi/write/getDownloadUrl"
      );
      default -> List.of("/tokenapi/paper/download", "/tokenapi/check/getDownloadUrl");
    };
    UpstreamResp resp = getByFallback(cfg, paths, Map.of("order_sn", oid));
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    String url = extractDownloadUrl(resp.data(), 0);
    if (url.isEmpty()) url = extractDownloadUrl(resp.raw(), 0);
    Map<String, Object> out = normalizeUpstream(resp);
    out.put("orderId", oid);
    out.put("scene", safeScene);
    if (!url.isEmpty()) out.put("downloadUrl", url);
    return out;
  }

  private PageData<Map<String, Object>> listInternal(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String scene
  ) {
    requireLogin(uid);
    ensureSeedConfigs();

    int safePage = Math.max(1, page);
    int safeSize = Math.min(Math.max(1, size), 100);
    String safeScene = normalizeScene(scene);
    String kw = text(keyword);
    String st = text(status).toLowerCase(Locale.ROOT);

    CfgPick pick = loadCfgPick();
    if (pick != null && pick.cfg() != null) {
      if (SCENE_ALL.equals(safeScene)) {
        PageData<Map<String, Object>> upstreamAll = listFromUpstreamAll(uid, safePage, safeSize, kw, st, pick.cfg());
        if (upstreamAll != null) return upstreamAll;
      } else {
        PageData<Map<String, Object>> upstream = listFromUpstream(
          uid,
          safePage,
          safeSize,
          kw,
          st,
          safeScene,
          pick.cfg()
        );
        if (upstream != null) return upstream;
      }
    }
    if (!hasOrderTableReady()) {
      return PageData.of(new ArrayList<>(), 0, safePage, safeSize);
    }
    return listFromLocal(uid, safePage, safeSize, kw, st, safeScene);
  }

  private PageData<Map<String, Object>> listFromUpstreamAll(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    UpstreamCfg cfg
  ) {
    List<String> scenes = List.of(
      SCENE_PAPER,
      SCENE_PPT,
      SCENE_KAITI,
      SCENE_RWS,
      SCENE_SX,
      SCENE_SXRZ,
      SCENE_AIGC
    );
    Map<String, Map<String, Object>> mergedByOrderId = new LinkedHashMap<>();
    for (String scene : scenes) {
      PageData<Map<String, Object>> one = listFromUpstream(uid, 1, 200, keyword, status, scene, cfg);
      if (one == null || one.getList() == null || one.getList().isEmpty()) {
        continue;
      }
      for (Map<String, Object> row : one.getList()) {
        String orderId = first(row == null ? null : row.get("orderId"));
        if (orderId.isEmpty()) {
          continue;
        }
        mergedByOrderId.put(orderId, row);
      }
    }

    List<Map<String, Object>> merged = new ArrayList<>(mergedByOrderId.values());
    merged.sort((a, b) -> first(b.get("createTime")).compareTo(first(a.get("createTime"))));

    int total = merged.size();
    int from = Math.max(0, (page - 1) * size);
    int to = Math.min(total, from + size);
    List<Map<String, Object>> pageRows = from >= total ? new ArrayList<>() : new ArrayList<>(merged.subList(from, to));
    return PageData.of(pageRows, total, page, size);
  }

  private Map<String, Object> queryStatusInternal(Integer uid, String orderId, String scene) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    String oid = text(orderId);
    if (oid.isEmpty()) throw new AdzsBizEx(400, "order_id_required");

    String safeScene = normalizeScene(scene);
    if (SCENE_ALL.equals(safeScene)) safeScene = inferSceneByOrderId(uid, oid);
    if (SCENE_ACTION.equals(safeScene)) safeScene = inferSceneByOrderId(uid, oid);
    if (SCENE_CHECK.equals(safeScene)) safeScene = SCENE_AIGC;
    if (safeScene.isEmpty() || SCENE_ALL.equals(safeScene)) safeScene = SCENE_PAPER;

    List<String> paths = switch (safeScene) {
      case SCENE_PPT -> List.of(
        "/tokenapi/ppt/checkStatus",
        "/tokenapi/ppt/status",
        "/tokenapi/check/checkPayStatus"
      );
      case SCENE_KAITI, SCENE_RWS, SCENE_SX, SCENE_SXRZ -> List.of(
        "/tokenapi/write/checkStatus",
        "/tokenapi/write/status"
      );
      case SCENE_AIGC -> List.of("/tokenapi/check/checkPayStatus", "/tokenapi/check/checkStatus");
      default -> List.of("/tokenapi/paper/checkStatus", "/tokenapi/paper/status");
    };
    UpstreamResp resp = getByFallback(cfg, paths, Map.of("order_sn", oid));
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    String statusText = extractStatus(resp.data(), 0);
    if (statusText.isEmpty()) statusText = extractStatus(resp.raw(), 0);
    out.put("orderId", oid);
    out.put("scene", safeScene);
    if (!statusText.isEmpty()) out.put("status", statusText);

    if (!SCENE_PAPER.equals(safeScene)) {
      UpstreamResp downloadResp = getByFallback(
        cfg,
        SCENE_PPT.equals(safeScene)
          ? List.of("/tokenapi/ppt/getDownloadUrl", "/tokenapi/ppt/download", "/tokenapi/check/getDownloadUrl")
          : List.of("/tokenapi/check/getDownloadUrl"),
        Map.of("order_sn", oid)
      );
      if (downloadResp.ok()) {
        String url = extractDownloadUrl(downloadResp.data(), 0);
        if (url.isEmpty()) url = extractDownloadUrl(downloadResp.raw(), 0);
        if (!url.isEmpty()) out.put("downloadUrl", url);
      }
    }
    return out;
  }

  private UpstreamResp getByFallback(UpstreamCfg cfg, List<String> paths, Map<String, Object> query) {
    UpstreamResp last = null;
    for (String rawPath : paths) {
      String path = text(rawPath);
      if (path.isEmpty()) continue;
      UpstreamResp resp = adzsGateway.getJson(cfg, path, query == null ? Map.of() : query);
      last = resp;
      if (resp.ok()) return resp;
    }
    if (last != null) return last;
    return new UpstreamResp(
      false,
      500,
      "upstream_path_not_configured",
      null,
      Map.of("paths", paths, "query", query)
    );
  }

  private UpstreamResp postByFallback(UpstreamCfg cfg, List<String> paths, Map<String, Object> payload) {
    UpstreamResp last = null;
    for (String rawPath : paths) {
      String path = text(rawPath);
      if (path.isEmpty()) continue;
      UpstreamResp resp = adzsGateway.postJson(cfg, path, payload == null ? Map.of() : payload);
      last = resp;
      if (resp.ok()) return resp;
    }
    if (last != null) return last;
    return new UpstreamResp(
      false,
      500,
      "upstream_path_not_configured",
      null,
      Map.of("paths", paths, "payload", payload)
    );
  }

  private Map<String, Object> queryWriteTemplates(Integer uid, int page, String name, String path) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    int safePage = Math.max(1, page);
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("page", safePage);
    if (!text(name).isEmpty()) query.put("name", text(name));
    UpstreamResp resp = adzsGateway.getJson(cfg, path, query);
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());

    Map<String, Object> out = normalizeUpstream(resp);
    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    out.put("rows", rows);
    out.put("list", rows);
    out.put("total", extractTotal(resp.data(), resp.raw(), rows.size()));
    out.put("page", safePage);
    return out;
  }

  private Map<String, Object> generateWriteOutline(Integer uid, Map<String, Object> payload, String path) {
    requireLogin(uid);
    UpstreamCfg cfg = requireCfg();
    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"));
    if (title.isEmpty()) throw new AdzsBizEx(400, "title_required");

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("title", title);
    String templateId = first(p.get("template_id"), p.get("templateId"));
    if (!templateId.isEmpty()) req.put("template_id", templateId);
    if (p.containsKey("outline")) req.put("outline", p.get("outline"));
    if (p.containsKey("outlines")) req.put("outline", p.get("outlines"));
    if (p.containsKey("wxnum")) req.put("literature_count", parseInt(p.get("wxnum"), 0));
    if (p.containsKey("wxtype")) req.put("literature_area", normalizeLiteratureArea(first(p.get("wxtype"))));
    Object wxList = firstObj(p.get("wenxianlist"), p.get("wxlist"), p.get("literatures"));
    if (wxList != null) req.put("literature_list", toList(wxList));

    UpstreamResp resp = adzsGateway.postJson(cfg, path, req);
    if (!resp.ok()) throw new AdzsBizEx(502, resp.msg());
    Map<String, Object> out = normalizeUpstream(resp);
    Object outline = extractOutline(resp.data(), 0);
    if (outline == null) outline = extractOutline(resp.raw(), 0);
    if (outline != null) {
      out.put("outline", outline);
      out.put("outlines", outline);
    }
    return out;
  }

  private Map<String, Object> submitWriteOrder(
    Integer uid,
    Map<String, Object> payload,
    String scene,
    String serviceKey,
    String path
  ) {
    requireLogin(uid);
    ensurePriceTableReady();
    ensureSeedConfigs();

    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"));
    if (title.isEmpty()) throw new AdzsBizEx(400, "title_required");
    String templateId = first(p.get("template_id"), p.get("templateId"));
    if (templateId.isEmpty()) throw new AdzsBizEx(400, "template_id_required");

    UserBalance user = loadUser(uid);
    ServicePrice unit = requireEnabled(loadServicePrices(), serviceKey);
    BigDecimal totalPrice = agentPrice(unit.basePrice(), user.rate());
    if (user.money().compareTo(totalPrice) < 0) throw new AdzsBizEx(400, "balance_insufficient");

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("title", title);
    req.put("template_id", templateId);
    req.put("outline", firstObj(p.get("outline"), p.get("outlines"), List.of()));
    req.put("agent_id", uid);
    req.put("agent_amount", totalPrice);
    if (p.containsKey("wxnum")) req.put("literature_count", parseInt(p.get("wxnum"), 0));
    if (p.containsKey("wxtype")) req.put("literature_area", normalizeLiteratureArea(first(p.get("wxtype"))));
    Object wxList = firstObj(p.get("wenxianlist"), p.get("wxlist"), p.get("literatures"));
    if (wxList != null) req.put("literature_list", toList(wxList));

    UpstreamCfg cfg = requireCfg();
    UpstreamResp createResp = adzsGateway.postJson(cfg, path, req);
    if (!createResp.ok()) throw new AdzsBizEx(502, "order_create_failed: " + createResp.msg());

    String orderId = extractOrderId(createResp.data(), 0);
    if (orderId.isEmpty()) orderId = extractOrderId(createResp.raw(), 0);
    if (orderId.isEmpty()) orderId = queryLatestOrderId(cfg, uid, title, scene);
    if (orderId.isEmpty()) throw new AdzsBizEx(502, "order_id_missing");

    UpstreamResp payResp = adzsGateway.postJson(
      cfg,
      "/tokenapi/pay/balanceWriting",
      Map.of("order_sn", orderId)
    );
    if (!payResp.ok()) throw new AdzsBizEx(502, "order_pay_failed: " + payResp.msg());

    String logType;
    String logTextPrefix;
    switch (scene) {
      case SCENE_RWS -> {
        logType = "adzs_rws";
        logTextPrefix = "爱点助手-任务书 ";
      }
      case SCENE_SX -> {
        logType = "adzs_sx";
        logTextPrefix = "爱点助手-实习报告 ";
      }
      default -> {
        logType = "adzs_kaiti";
        logTextPrefix = "爱点助手-开题报告 ";
      }
    }
    String logText = logTextPrefix + title + " #" + orderId;
    deduct(uid, totalPrice, logType, logText);
    saveLocalOrder(uid, orderId, serviceKey, title, totalPrice);

    Map<String, Object> out = normalizeUpstream(payResp);
    out.put("orderId", orderId);
    out.put("price", totalPrice);
    out.put("scene", scene);
    out.put("serviceKey", serviceKey);
    return out;
  }

  private PageData<Map<String, Object>> listFromUpstream(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String scene,
    UpstreamCfg cfg
  ) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("page_no", page);
    query.put("page_size", size);
    query.put("agent_id", uid);
    if (!keyword.isEmpty()) query.put("keyword", keyword);

    List<String> paths;
    if (
      SCENE_KAITI.equals(scene) ||
      SCENE_RWS.equals(scene) ||
      SCENE_SX.equals(scene) ||
      SCENE_SXRZ.equals(scene)
    ) {
      paths = List.of("/tokenapi/write/orderList", "/tokenapi/write/list");
      query.put("actiontype", scene);
    } else if (SCENE_ACTION.equals(scene)) {
      paths = List.of("/tokenapi/write/orderList", "/tokenapi/write/list");
    } else if (SCENE_AIGC.equals(scene) || SCENE_CHECK.equals(scene)) {
      paths = List.of("/tokenapi/check/orderList", "/tokenapi/check/list");
    } else if (SCENE_PPT.equals(scene)) {
      paths = List.of(
        "/tokenapi/ppt/orderList",
        "/tokenapi/ppt/list",
        "/tokenapi/ppt/tasks"
      );
    } else {
      paths = List.of("/tokenapi/paper/orderList", "/tokenapi/paper/list");
    }

    UpstreamResp resp = getByFallback(cfg, paths, query);
    if (!resp.ok()) return null;

    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    Map<String, BigDecimal> localPriceMap = loadLocalOrderPriceMap(uid, rows);
    Map<String, String> localServiceKeyMap = loadLocalServiceKeyMap(uid, rows);

    List<Map<String, Object>> outRows = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = normalizeOrderRow(row, localPriceMap, localServiceKeyMap, scene);
      if (item.isEmpty()) continue;
      if (!status.isEmpty()) {
        String rowStatus = text(item.get("status")).toLowerCase(Locale.ROOT);
        if (!rowStatus.contains(status)) continue;
      }
      outRows.add(item);
    }

    long total = status.isEmpty()
      ? extractTotal(resp.data(), resp.raw(), outRows.size())
      : outRows.size();
    if (total < outRows.size()) total = outRows.size();
    return PageData.of(outRows, total, page, size);
  }

  private PageData<Map<String, Object>> listFromLocal(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String scene
  ) {
    if (!hasOrderTableReady()) {
      return PageData.of(new ArrayList<>(), 0, page, size);
    }

    StringBuilder where = new StringBuilder(" WHERE uid=? AND (order_id IS NULL OR order_id NOT LIKE ?) ");
    List<Object> args = new ArrayList<>();
    args.add(uid);
    args.add(ADZS_CFG_ORDER_ID_PREFIX + "%");

    List<String> filterKeys = SCENE_ALL.equals(scene) ? new ArrayList<>(ORDER_SERVICE_KEYS) : serviceKeysByScene(scene);
    if (filterKeys.isEmpty()) filterKeys = List.of(KEY_PAPER_MAIN);
    where.append(" AND LOWER(COALESCE(shopcode,'')) IN (");
    for (int i = 0; i < filterKeys.size(); i++) {
      if (i > 0) where.append(',');
      where.append('?');
      args.add(filterKeys.get(i));
    }
    where.append(')');

    if (!keyword.isEmpty()) {
      where.append(" AND (order_id LIKE ? OR title LIKE ?) ");
      String like = "%" + keyword + "%";
      args.add(like);
      args.add(like);
    }

    int total = adzsMap.count("SELECT COUNT(1) FROM " + TABLE_LUNWEN + where, args.toArray());
    int offset = (page - 1) * size;
    List<Object> queryArgs = new ArrayList<>(args);
    queryArgs.add(offset);
    queryArgs.add(size);

    List<Map<String, Object>> rows = adzsMap.queryForList(
      "SELECT id,uid,order_id,shopcode,title,price FROM "
        + TABLE_LUNWEN
        + where
        + " ORDER BY id DESC LIMIT ?,?",
      queryArgs.toArray()
    );

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      String serviceKey = normalizeServiceKey(first(row.get("shopcode"), KEY_PAPER_MAIN));
      String statusText = "本地记录";
      if (!status.isEmpty() && !statusText.contains(status)) continue;

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("orderId", first(row.get("order_id"), row.get("id")));
      item.put("title", first(row.get("title")));
      item.put("orderAmount", round2(parseDecimal(row.get("price"), BigDecimal.ZERO)));
      item.put("status", statusText);
      item.put("scene", inferSceneByServiceKey(serviceKey));
      item.put("serviceKey", serviceKey);
      item.put("createTime", "");
      list.add(item);
    }
    return PageData.of(list, total, page, size);
  }

  private Map<String, Object> normalizeOrderRow(
    Map<String, Object> row,
    Map<String, BigDecimal> localPriceMap,
    Map<String, String> localServiceKeyMap,
    String fallbackScene
  ) {
    if (row == null) return Map.of();
    String orderId = first(row.get("order_sn"), row.get("order_id"), row.get("orderId"), row.get("id"));
    if (orderId.isEmpty()) return Map.of();

    String serviceKey = normalizeServiceKey(
      first(
        localServiceKeyMap.get(orderId),
        row.get("serviceKey"),
        row.get("service_key"),
        row.get("shopcode"),
        row.get("shopCode")
      )
    );
    String scene = fallbackScene;
    if (SCENE_CHECK.equals(scene)) {
      scene = SCENE_AIGC;
    }
    if (SCENE_ACTION.equals(scene)) {
      scene = normalizeScene(first(row.get("actiontype"), row.get("scene"), row.get("type")));
    }
    if (scene.isEmpty() || SCENE_ALL.equals(scene) || SCENE_ACTION.equals(scene)) {
      if (!serviceKey.isEmpty()) {
        scene = inferSceneByServiceKey(serviceKey);
      } else {
        scene = normalizeScene(first(row.get("actiontype")));
      }
      if (scene.isEmpty() || SCENE_ALL.equals(scene)) scene = SCENE_PAPER;
    }
    if (serviceKey.isEmpty()) serviceKey = defaultServiceKeyByScene(scene);

    BigDecimal price = localPriceMap.get(orderId);
    if (price == null) {
      price = parseDecimal(
        firstObj(row.get("agent_amount"), row.get("order_amount"), row.get("price"), row.get("write_price")),
        BigDecimal.ZERO
      );
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("orderId", orderId);
    out.put("title", first(row.get("title"), row.get("paper_title"), row.get("topic"), row.get("name")));
    out.put("studentName", first(row.get("studentName"), row.get("student_name")));
    out.put("major", first(row.get("major")));
    out.put(
      "status",
      first(row.get("status_name"), row.get("status"), row.get("state"), row.get("order_status"), row.get("msg"))
    );
    out.put("orderAmount", round2(price));
    out.put("createTime", first(row.get("create_time"), row.get("created_at"), row.get("addtime"), row.get("createTime")));
    out.put("scene", scene);
    out.put("serviceKey", serviceKey);
    out.put("raw", row);
    return out;
  }

  private Map<String, BigDecimal> loadLocalOrderPriceMap(Integer uid, List<Map<String, Object>> rows) {
    if (!hasOrderTableReady()) return Map.of();

    LinkedHashSet<String> orderIds = new LinkedHashSet<>();
    if (rows != null) {
      for (Map<String, Object> row : rows) {
        String orderId = first(
          row == null ? null : row.get("order_sn"),
          row == null ? null : row.get("order_id"),
          row == null ? null : row.get("orderId"),
          row == null ? null : row.get("id")
        );
        if (!orderId.isEmpty()) orderIds.add(orderId);
      }
    }
    if (orderIds.isEmpty()) return Map.of();

    StringBuilder sql = new StringBuilder(
      "SELECT order_id,price FROM " + TABLE_LUNWEN + " WHERE uid=? AND order_id IN ("
    );
    List<Object> args = new ArrayList<>();
    args.add(uid);
    int idx = 0;
    for (String orderId : orderIds) {
      if (idx++ > 0) sql.append(',');
      sql.append('?');
      args.add(orderId);
    }
    sql.append(") ORDER BY id DESC");

    List<Map<String, Object>> localRows = adzsMap.queryForList(sql.toString(), args.toArray());
    Map<String, BigDecimal> out = new LinkedHashMap<>();
    for (Map<String, Object> row : localRows) {
      String orderId = first(row.get("order_id"));
      if (orderId.isEmpty() || out.containsKey(orderId)) continue;
      out.put(orderId, round2(parseDecimal(row.get("price"), BigDecimal.ZERO)));
    }
    return out;
  }

  private Map<String, String> loadLocalServiceKeyMap(Integer uid, List<Map<String, Object>> rows) {
    if (!hasOrderTableReady()) return Map.of();

    LinkedHashSet<String> orderIds = new LinkedHashSet<>();
    if (rows != null) {
      for (Map<String, Object> row : rows) {
        String orderId = first(
          row == null ? null : row.get("order_sn"),
          row == null ? null : row.get("order_id"),
          row == null ? null : row.get("orderId"),
          row == null ? null : row.get("id")
        );
        if (!orderId.isEmpty()) orderIds.add(orderId);
      }
    }
    if (orderIds.isEmpty()) return Map.of();

    StringBuilder sql = new StringBuilder(
      "SELECT order_id,shopcode FROM " + TABLE_LUNWEN + " WHERE uid=? AND order_id IN ("
    );
    List<Object> args = new ArrayList<>();
    args.add(uid);
    int idx = 0;
    for (String orderId : orderIds) {
      if (idx++ > 0) sql.append(',');
      sql.append('?');
      args.add(orderId);
    }
    sql.append(") ORDER BY id DESC");

    List<Map<String, Object>> localRows = adzsMap.queryForList(sql.toString(), args.toArray());
    Map<String, String> out = new LinkedHashMap<>();
    for (Map<String, Object> row : localRows) {
      String orderId = first(row.get("order_id"));
      if (orderId.isEmpty() || out.containsKey(orderId)) continue;
      out.put(orderId, normalizeServiceKey(first(row.get("shopcode"))));
    }
    return out;
  }

  private void saveLocalOrder(Integer uid, String orderId, String serviceKey, String title, BigDecimal price) {
    if (!hasOrderTableReady()) return;

    String oid = text(orderId);
    if (oid.startsWith(ADZS_CFG_ORDER_ID_PREFIX)) oid = "";
    String key = normalizeServiceKey(serviceKey);
    if (key.isEmpty()) key = KEY_PAPER_MAIN;

    if (!oid.isEmpty()) {
      Map<String, Object> exist = adzsMap.queryOne(
        "SELECT id FROM "
          + TABLE_LUNWEN
          + " WHERE uid=? AND order_id=? AND LOWER(COALESCE(shopcode,''))=? ORDER BY id DESC LIMIT 1",
        uid,
        oid,
        key
      );
      if (exist != null) {
        int id = parseInt(exist.get("id"), 0);
        if (id > 0) {
          adzsMap.update(
            "UPDATE " + TABLE_LUNWEN + " SET title=?, price=? WHERE id=? LIMIT 1",
            first(title, ""),
            round2(price),
            id
          );
          return;
        }
      }
    }

    adzsMap.update(
      "INSERT INTO " + TABLE_LUNWEN + "(uid,order_id,shopcode,title,price) VALUES (?,?,?,?,?)",
      uid,
      oid.isEmpty() ? null : oid,
      key,
      first(title, ""),
      round2(price)
    );
  }

  private void deduct(Integer uid, BigDecimal amount, String logType, String text) {
    BigDecimal safe = round2(amount);
    if (safe.compareTo(BigDecimal.ZERO) <= 0) return;
    int changed = adzsMap.update(
      "UPDATE "
        + TABLE_USER
        + " SET money = CAST(IFNULL(money,0) AS DECIMAL(16,3)) - ? "
        + "WHERE uid=? AND CAST(IFNULL(money,0) AS DECIMAL(16,3)) >= ? LIMIT 1",
      safe,
      uid,
      safe
    );
    if (changed != 1) throw new AdzsBizEx(400, "balance_insufficient");
    wangkeLogSvc.wlog(uid, logType, text, "-" + safe.stripTrailingZeros().toPlainString());
  }

  private UserBalance loadUser(Integer uid) {
    Map<String, Object> row = adzsMap.queryOne(
      "SELECT CAST(IFNULL(addprice,1) AS DECIMAL(16,3)) AS addprice, "
        + "CAST(IFNULL(money,0) AS DECIMAL(16,3)) AS money "
        + "FROM "
        + TABLE_USER
        + " WHERE uid=? LIMIT 1",
      uid
    );
    if (row == null) throw new AdzsBizEx(404, "user_not_found");
    BigDecimal rate = parseDecimal(row.get("addprice"), BigDecimal.ONE);
    if (rate.compareTo(BigDecimal.ZERO) <= 0) rate = BigDecimal.ONE;
    BigDecimal money = parseDecimal(row.get("money"), BigDecimal.ZERO);
    return new UserBalance(rate, money);
  }

  private Map<String, ServicePrice> loadServicePrices() {
    Map<String, ServicePrice> out = defaultServicePriceMap();

    CfgPick pick = loadCfgPick();
    Map<String, Object> source = pick == null ? null : pick.source();
    Map<String, ServicePrice> huoyuanCfg = parseHuoyuanServicePrices(
      source == null ? null : source.get(HUOYUAN_GOODS_COL)
    );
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

  private Map<String, ServicePrice> parseHuoyuanServicePrices(Object goodsConfig) {
    Map<String, Object> root = parseJsonObjectQuietly(goodsConfig);
    if (root.isEmpty()) return Map.of();

    Object rawConfig = firstObj(
      root.get(ADZS_CFG_JSON_KEY),
      root.get(ADZS_CFG_JSON_KEY_ALT1),
      root.get(ADZS_CFG_JSON_KEY_ALT2)
    );
    if (rawConfig == null) return Map.of();

    Map<String, ServicePrice> out = new LinkedHashMap<>();
    if (rawConfig instanceof Map<?, ?> configMap) {
      for (Map.Entry<?, ?> entry : configMap.entrySet()) {
        String key = normalizeServiceKey(entry.getKey() == null ? "" : String.valueOf(entry.getKey()));
        if (key.isEmpty() || !containsPreset(key)) continue;
        Map<String, Object> row = copyMap(entry.getValue());
        if (row.isEmpty()) {
          out.put(
            key,
            new ServicePrice(
              key,
              displayNameForServiceKey(key),
              round2(parseDecimal(entry.getValue(), defaultPriceForServiceKey(key))),
              1
            )
          );
          continue;
        }
        String serviceName = first(row.get("serviceName"), row.get("service_name"), row.get("title"));
        if (serviceName.isEmpty()) serviceName = displayNameForServiceKey(key);
        BigDecimal price = round2(
          parseDecimal(firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")), defaultPriceForServiceKey(key))
        );
        int status = parseInt(firstObj(row.get("status"), row.get("enabled"), 1), 1) == 0 ? 0 : 1;
        out.put(key, new ServicePrice(key, serviceName, price, status));
      }
      return out;
    }

    if (rawConfig instanceof List<?> list) {
      for (Object item : list) {
        Map<String, Object> row = copyMap(item);
        if (row.isEmpty()) continue;
        String key = normalizeServiceKey(first(row.get("serviceKey"), row.get("service_type"), row.get("key")));
        if (key.isEmpty() || !containsPreset(key)) continue;
        String serviceName = first(row.get("serviceName"), row.get("service_name"), row.get("title"));
        if (serviceName.isEmpty()) serviceName = displayNameForServiceKey(key);
        BigDecimal price = round2(
          parseDecimal(firstObj(row.get("price"), row.get("basePrice"), row.get("base_price")), defaultPriceForServiceKey(key))
        );
        int status = parseInt(firstObj(row.get("status"), row.get("enabled"), 1), 1) == 0 ? 0 : 1;
        out.put(key, new ServicePrice(key, serviceName, price, status));
      }
    }
    return out;
  }

  private ServicePrice requireEnabled(Map<String, ServicePrice> prices, String key) {
    ServicePrice price = prices.get(normalizeServiceKey(key));
    if (price == null) throw new AdzsBizEx(400, "service_not_found: " + key);
    if (price.status() != 1) throw new AdzsBizEx(400, "service_disabled: " + key);
    return price;
  }

  private void ensureSeedConfigs() {
    CfgPick pick = loadCfgPick();
    if (pick == null || pick.source() == null) return;
    if (!adzsMap.hasColumn(TABLE_HUOYUAN, HUOYUAN_GOODS_COL)) return;

    Map<String, ServicePrice> current = parseHuoyuanServicePrices(pick.source().get(HUOYUAN_GOODS_COL));
    boolean missing = false;
    for (ServicePreset preset : SERVICE_PRESETS) {
      if (!current.containsKey(preset.serviceKey())) {
        missing = true;
        break;
      }
    }
    if (!missing) return;

    Map<String, ServicePrice> merged = defaultServicePriceMap();
    if (!current.isEmpty()) merged.putAll(current);

    String id = first(pick.source().get("id"));
    int hid = parseInt(id, 0);
    if (hid <= 0) return;

    String mergedJson = mergeHuoyuanConfigJson(pick.source().get(HUOYUAN_GOODS_COL), merged);
    adzsMap.update(
      "UPDATE " + TABLE_HUOYUAN + " SET " + HUOYUAN_GOODS_COL + "=? WHERE " + HUOYUAN_ID_COL + "=? LIMIT 1",
      mergedJson,
      hid
    );
  }

  private String mergeHuoyuanConfigJson(Object source, Map<String, ServicePrice> prices) {
    Map<String, Object> root = parseJsonObjectQuietly(source);
    if (root.isEmpty()) root = new LinkedHashMap<>();

    Map<String, Object> config = new LinkedHashMap<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      ServicePrice price = prices.getOrDefault(
        preset.serviceKey(),
        new ServicePrice(preset.serviceKey(), preset.serviceName(), round2(preset.price()), 1)
      );
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", first(price.serviceName(), preset.serviceName()));
      item.put("price", round2(price.basePrice()));
      item.put("status", price.status() == 0 ? 0 : 1);
      config.put(preset.serviceKey(), item);
    }

    root.put(ADZS_CFG_JSON_KEY, config);
    try {
      return objectMapper.writeValueAsString(root);
    } catch (Exception ignore) {
      return "{}";
    }
  }

  private Map<String, Object> parseJsonObjectQuietly(Object source) {
    if (source instanceof Map<?, ?> map) {
      return copyMap(map);
    }
    String text = first(source);
    if (text.isEmpty()) return Map.of();
    try {
      JsonNode node = objectMapper.readTree(text);
      if (!node.isObject()) return Map.of();
      return objectMapper.convertValue(node, Map.class);
    } catch (Exception ignore) {
      return Map.of();
    }
  }

  private BigDecimal defaultPriceForServiceKey(String serviceKey) {
    String key = normalizeServiceKey(serviceKey);
    for (ServicePreset preset : SERVICE_PRESETS) {
      if (preset.serviceKey().equals(key)) return round2(preset.price());
    }
    return BigDecimal.ZERO;
  }

  private String displayNameForServiceKey(String serviceKey) {
    String key = normalizeServiceKey(serviceKey);
    for (ServicePreset preset : SERVICE_PRESETS) {
      if (preset.serviceKey().equals(key)) return preset.serviceName();
    }
    return key;
  }

  private boolean containsPreset(String key) {
    String target = normalizeServiceKey(key);
    for (ServicePreset preset : SERVICE_PRESETS) {
      if (preset.serviceKey().equals(target)) return true;
    }
    return false;
  }

  private CfgPick loadCfgPick() {
    try {
      if (!adzsMap.hasTable(TABLE_HUOYUAN)) return null;
      boolean hasStatusCol = adzsMap.hasColumn(TABLE_HUOYUAN, "status");
      boolean hasBizCol = adzsMap.hasColumn(TABLE_HUOYUAN, "biz_category");
      String orderCol = adzsMap.hasColumn(TABLE_HUOYUAN, "hid") ? "hid" : "id";

      StringBuilder sql = new StringBuilder(
        "SELECT * FROM "
          + TABLE_HUOYUAN
          + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('adzs','adlw','aidian')"
      );
      if (hasStatusCol) sql.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
      if (hasBizCol) sql.append(" AND LOWER(TRIM(IFNULL(biz_category,'')))='lunwen'");
      sql.append(
        " ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='adzs' THEN 0 "
          + "WHEN LOWER(TRIM(IFNULL(pt,'')))='adlw' THEN 1 ELSE 2 END, "
      );
      sql.append(orderCol).append(" DESC LIMIT 30");

      List<Map<String, Object>> rows = adzsMap.queryForList(sql.toString());
      if (rows.isEmpty() && hasBizCol) {
        StringBuilder fallback = new StringBuilder(
          "SELECT * FROM "
            + TABLE_HUOYUAN
            + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('adzs','adlw','aidian')"
        );
        if (hasStatusCol) fallback.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
        fallback.append(" ORDER BY ").append(orderCol).append(" DESC LIMIT 30");
        rows = adzsMap.queryForList(fallback.toString());
      }

      for (Map<String, Object> row : rows) {
        String url = first(row.get("url"), row.get("api_url"), row.get("base_url"), row.get("host"));
        if (url.isEmpty()) continue;
        String token = first(row.get("token"), row.get("api_token"), row.get("auth_token"));

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("id", first(row.get("hid"), row.get("id")));
        source.put("name", first(row.get("name"), row.get("mc"), row.get("title")));
        source.put("pt", first(row.get("pt")));
        source.put("url", url);
        source.put("status", first(row.get("status")));
        source.put("biz_category", first(row.get("biz_category")));
        source.put(HUOYUAN_GOODS_COL, row.get(HUOYUAN_GOODS_COL));
        return new CfgPick(new UpstreamCfg(url, token), source);
      }
      return null;
    } catch (Exception ignore) {
      return null;
    }
  }

  private UpstreamCfg requireCfg() {
    CfgPick pick = loadCfgPick();
    if (pick == null || pick.cfg() == null) {
      throw new AdzsBizEx(500, "adzs_upstream_not_configured");
    }
    return pick.cfg();
  }

  private String queryLatestOrderId(UpstreamCfg cfg, Integer uid, String keyword, String scene) {
    Map<String, Object> query = new LinkedHashMap<>();
    query.put("page_no", 1);
    query.put("page_size", 50);
    query.put("agent_id", uid);
    if (!text(keyword).isEmpty()) query.put("keyword", keyword);

    List<String> paths;
    if (
      SCENE_KAITI.equals(scene) ||
      SCENE_RWS.equals(scene) ||
      SCENE_SX.equals(scene) ||
      SCENE_SXRZ.equals(scene)
    ) {
      paths = List.of("/tokenapi/write/orderList", "/tokenapi/write/list");
      query.put("actiontype", scene);
    } else if (SCENE_ACTION.equals(scene)) {
      paths = List.of("/tokenapi/write/orderList", "/tokenapi/write/list");
    } else if (SCENE_AIGC.equals(scene) || SCENE_CHECK.equals(scene)) {
      paths = List.of("/tokenapi/check/orderList", "/tokenapi/check/list");
    } else if (SCENE_PPT.equals(scene)) {
      paths = List.of("/tokenapi/ppt/orderList", "/tokenapi/ppt/list", "/tokenapi/ppt/tasks");
    } else {
      paths = List.of("/tokenapi/paper/orderList", "/tokenapi/paper/list");
    }

    UpstreamResp resp = getByFallback(cfg, paths, query);
    if (!resp.ok()) return "";
    List<Map<String, Object>> rows = extractRows(resp.data(), 0);
    if (rows.isEmpty()) rows = extractRows(resp.raw(), 0);
    for (Map<String, Object> row : rows) {
      String oid = first(row.get("order_sn"), row.get("order_id"), row.get("orderId"), row.get("id"));
      if (!oid.isEmpty()) return oid;
    }
    return "";
  }

  private String inferSceneByOrderId(Integer uid, String orderId) {
    if (!hasOrderTableReady()) return "";
    Map<String, Object> row = adzsMap.queryOne(
      "SELECT shopcode FROM "
        + TABLE_LUNWEN
        + " WHERE uid=? AND order_id=? AND (order_id IS NULL OR order_id NOT LIKE ?) ORDER BY id DESC LIMIT 1",
      uid,
      orderId,
      ADZS_CFG_ORDER_ID_PREFIX + "%"
    );
    if (row == null) return "";
    return inferSceneByServiceKey(first(row.get("shopcode")));
  }

  private String inferSceneByServiceKey(String serviceKey) {
    String key = normalizeServiceKey(serviceKey);
    if (KEY_KAITI.equals(key)) return SCENE_KAITI;
    if (KEY_RWS.equals(key)) return SCENE_RWS;
    if (KEY_SX.equals(key)) return SCENE_SX;
    if (KEY_SXRZ.equals(key)) return SCENE_SXRZ;
    if (KEY_AIGC.equals(key)) return SCENE_AIGC;
    if (KEY_PPT.equals(key)) return SCENE_PPT;
    return SCENE_PAPER;
  }

  private List<String> serviceKeysByScene(String scene) {
    return switch (normalizeScene(scene)) {
      case SCENE_KAITI -> List.of(KEY_KAITI);
      case SCENE_RWS -> List.of(KEY_RWS);
      case SCENE_SX -> List.of(KEY_SX);
      case SCENE_SXRZ -> List.of(KEY_SXRZ);
      case SCENE_AIGC -> List.of(KEY_AIGC);
      case SCENE_CHECK -> List.of(KEY_AIGC);
      case SCENE_PPT -> List.of(KEY_PPT);
      case SCENE_ACTION -> List.of(KEY_KAITI, KEY_RWS, KEY_SX, KEY_SXRZ);
      case SCENE_PAPER -> List.of(KEY_PAPER_MAIN, KEY_PAPER_KAITI, KEY_PAPER_RWS, KEY_PAPER_AIGC);
      default -> new ArrayList<>(ORDER_SERVICE_KEYS);
    };
  }

  private String defaultServiceKeyByScene(String scene) {
    return switch (normalizeScene(scene)) {
      case SCENE_KAITI -> KEY_KAITI;
      case SCENE_RWS -> KEY_RWS;
      case SCENE_SX -> KEY_SX;
      case SCENE_SXRZ -> KEY_SXRZ;
      case SCENE_AIGC -> KEY_AIGC;
      case SCENE_CHECK -> KEY_AIGC;
      case SCENE_PPT -> KEY_PPT;
      case SCENE_ACTION -> KEY_KAITI;
      default -> KEY_PAPER_MAIN;
    };
  }

  private String normalizeScene(String raw) {
    String scene = text(raw).toLowerCase(Locale.ROOT);
    if (scene.isEmpty()) return SCENE_ALL;
    if ("kt".equals(scene) || "proposal".equals(scene)) return SCENE_KAITI;
    if ("renwushu".equals(scene) || "taskbook".equals(scene)) return SCENE_RWS;
    if ("shixi".equals(scene) || "internship".equals(scene)) return SCENE_SX;
    if ("shixirizhi".equals(scene) || "internshiplog".equals(scene)) return SCENE_SXRZ;
    if ("reduce".equals(scene) || "dedup".equals(scene)) return SCENE_AIGC;
    if ("check".equals(scene) || "checkorders".equals(scene)) return SCENE_CHECK;
    if ("write".equals(scene) || "writing".equals(scene) || "action".equals(scene) || "actionlist".equals(scene)) return SCENE_ACTION;
    if ("ppt".equals(scene) || "pptlist".equals(scene)) return SCENE_PPT;
    if ("paper".equals(scene) || "lw".equals(scene)) return SCENE_PAPER;
    if (
      SCENE_KAITI.equals(scene) ||
      SCENE_RWS.equals(scene) ||
      SCENE_SX.equals(scene) ||
      SCENE_SXRZ.equals(scene) ||
      SCENE_AIGC.equals(scene) ||
      SCENE_PPT.equals(scene) ||
      SCENE_ACTION.equals(scene) ||
      SCENE_CHECK.equals(scene)
    ) return scene;
    return SCENE_ALL;
  }

  private String normalizeServiceKey(String raw) {
    String key = text(raw).toLowerCase(Locale.ROOT);
    if (key.isEmpty()) return "";
    if ("adzs".equals(key) || "aidian".equals(key)) return KEY_PAPER_MAIN;
    if ("adlw-aigc".equals(key) || "adlw_aigc".equals(key)) return KEY_PAPER_AIGC;
    if ("adreduce".equals(key)) return KEY_AIGC;
    return key;
  }

  private String normalizeLiteratureArea(String raw) {
    String value = text(raw);
    if (value.isEmpty()) return value;
    if (
      "\u5168\u90e8".equals(value) ||
      "\u5168\u90e8\u6587\u732e".equals(value) ||
      "all".equalsIgnoreCase(value)
    ) return "all";
    if (
      "\u4e2d\u6587".equals(value) ||
      "\u4e2d\u6587\u6587\u732e".equals(value) ||
      "zh".equalsIgnoreCase(value)
    ) return "zh";
    if (
      "\u82f1\u6587".equals(value) ||
      "\u82f1\u6587\u6587\u732e".equals(value) ||
      "en".equalsIgnoreCase(value)
    ) return "en";
    return value;
  }

  private List<Object> toList(Object source) {
    if (source instanceof List<?> list) return new ArrayList<>(list);
    String text = first(source);
    if (text.isEmpty()) return List.of();
    String[] lines = text.split("\\r?\\n");
    List<Object> out = new ArrayList<>();
    for (String line : lines) {
      String item = line == null ? "" : line.trim();
      if (!item.isEmpty()) out.add(item);
    }
    return out;
  }

  private Map<String, Object> buildPaperOutlinePayload(Map<String, Object> payload) {
    Map<String, Object> p = copy(payload);
    String title = first(p.get("title"));
    if (title.isEmpty()) throw new AdzsBizEx(400, "title_required");

    int wordCount = parseInt(firstObj(p.get("word_count"), p.get("wordCount"), p.get("lengthnum")), 6000);
    if (wordCount <= 0) wordCount = 6000;
    int literatureCount = parseInt(firstObj(p.get("wxnum"), p.get("literatureCount")), 25);
    if (literatureCount <= 0) literatureCount = 25;

    Map<String, Object> formParams = new LinkedHashMap<>();
    formParams.put("lengthnum", wordCount);
    formParams.put("wxnum", literatureCount);
    formParams.put("codetype", first(p.get("codetype"), "\u5426"));
    formParams.put("wxquote", first(p.get("wxquote"), "\u6807\u6ce8"));
    formParams.put("language", first(p.get("language"), "\u5426"));

    Map<String, Object> req = new LinkedHashMap<>();
    req.put("title", title);
    req.put("form_params", formParams);
    req.put("about_msg", first(p.get("requirements"), p.get("about_msg"), p.get("aboutmsg")));
    req.put("three_level", asFlag(firstObj(p.get("three_level"), p.get("threeLevel"))));
    Object literatures = firstObj(p.get("literatures"), p.get("selected_literatures"), p.get("wxlist"));
    if (literatures != null) req.put("literatures", literatures);
    return req;
  }


  private Map<String, Object> normalizeUpstream(UpstreamResp resp) {
    Map<String, Object> out = copyMap(resp == null ? null : resp.data());
    if (out.isEmpty()) out.put("data", resp == null ? null : resp.data());
    if (resp != null) {
      out.put("ok", resp.ok());
      out.putIfAbsent("msg", resp.msg());
      out.put("httpStatus", resp.httpStatus());
      out.putIfAbsent("raw", resp.raw());
    }
    return out;
  }

  private boolean shouldFallbackToLegacyAutodoc(UpstreamResp resp) {
    if (resp == null) return true;
    if (!resp.ok()) return true;
    return isLikelyHtmlRawBody(resp);
  }

  private boolean isLikelyHtmlRawBody(UpstreamResp resp) {
    if (resp == null || resp.raw() == null) return false;
    String rawBody = text(resp.raw().get("rawBody")).toLowerCase(Locale.ROOT);
    if (rawBody.isEmpty()) return false;
    if (rawBody.startsWith("<!doctype html")) return true;
    if (rawBody.startsWith("<html")) return true;
    return rawBody.contains("<html") && rawBody.contains("</html");
  }

  private List<Map<String, Object>> extractRows(Object source, int depth) {
    if (source == null || depth > 6) return List.of();
    if (source instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) out.add(copyMap(item));
      return out;
    }
    if (source instanceof Map<?, ?> map) {
      List<Map<String, Object>> lists = extractRows(map.get("lists"), depth + 1);
      if (!lists.isEmpty()) return lists;
      List<Map<String, Object>> list = extractRows(map.get("list"), depth + 1);
      if (!list.isEmpty()) return list;
      List<Map<String, Object>> rows = extractRows(map.get("rows"), depth + 1);
      if (!rows.isEmpty()) return rows;
      List<Map<String, Object>> data = extractRows(map.get("data"), depth + 1);
      if (!data.isEmpty()) return data;
      return extractRows(map.get("result"), depth + 1);
    }
    return List.of();
  }

  private List<String> extractTitles(Object source, int depth) {
    if (source == null || depth > 6) return List.of();
    if (source instanceof List<?> list) {
      List<String> out = new ArrayList<>();
      for (Object item : list) {
        String title;
        if (item instanceof String s) {
          title = s.trim();
        } else if (item instanceof Map<?, ?> map) {
          title = first(map.get("title"), map.get("name"), map.get("text"), map.get("value"));
        } else {
          title = first(item);
        }
        if (!title.isEmpty()) out.add(title);
      }
      return out;
    }
    if (source instanceof Map<?, ?> map) {
      List<String> titles = extractTitles(map.get("titles"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitles(map.get("list"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitles(map.get("data"), depth + 1);
      if (!titles.isEmpty()) return titles;
      String one = first(map.get("title"));
      if (!one.isEmpty()) return List.of(one);
    }
    if (source instanceof String s && !s.isBlank()) {
      List<String> out = new ArrayList<>();
      for (String line : s.split("\\r?\\n")) {
        String item = line == null ? "" : line.trim();
        if (!item.isEmpty()) out.add(item);
      }
      return out;
    }
    return List.of();
  }

  private List<Map<String, Object>> extractTitleItems(Object source, int depth) {
    if (source == null || depth > 6) return List.of();
    if (source instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) {
        Map<String, Object> row = copyMap(item);
        String title;
        if (row.isEmpty()) {
          title = first(item);
        } else {
          title = first(row.get("title"), row.get("name"), row.get("text"), row.get("value"));
        }
        if (title.isEmpty()) continue;
        Map<String, Object> normalized = new LinkedHashMap<>();
        normalized.put("title", title);
        String abstractText = first(
          row.get("abstract"),
          row.get("summary"),
          row.get("desc"),
          row.get("description")
        );
        if (!abstractText.isEmpty()) normalized.put("abstract", abstractText);
        out.add(normalized);
      }
      return out;
    }
    if (source instanceof Map<?, ?> map) {
      List<Map<String, Object>> titles = extractTitleItems(map.get("titles"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitleItems(map.get("list"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitleItems(map.get("rows"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitleItems(map.get("data"), depth + 1);
      if (!titles.isEmpty()) return titles;
      titles = extractTitleItems(map.get("result"), depth + 1);
      if (!titles.isEmpty()) return titles;
      String one = first(map.get("title"));
      if (!one.isEmpty()) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("title", one);
        return List.of(row);
      }
    }
    if (source instanceof String s) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (String line : s.split("\\r?\\n")) {
        String item = line == null ? "" : line.trim();
        if (!item.isEmpty()) {
          Map<String, Object> row = new LinkedHashMap<>();
          row.put("title", item);
          out.add(row);
        }
      }
      return out;
    }
    return List.of();
  }

  private List<Map<String, Object>> buildFallbackTitleItems(
    String major,
    String titleType,
    int count
  ) {
    String keyword = text(major);
    String type = text(titleType);
    if (keyword.isEmpty()) return List.of();
    int safeCount = Math.max(1, Math.min(20, count));
    List<String> suffixes = List.of(
      "研究",
      "影响因素分析",
      "现状与优化路径",
      "问题与对策研究",
      "模型构建与实证分析",
      "案例分析",
      "应用研究",
      "对比分析",
      "实践路径探索",
      "机制研究"
    );
    String typeHint = type.isEmpty() ? "" : ("（" + type + "）");
    List<Map<String, Object>> out = new ArrayList<>();
    for (int i = 0; i < safeCount; i++) {
      String suffix = suffixes.get(i % suffixes.size());
      String title = keyword + suffix;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("title", title);
      row.put("abstract", "基于“" + keyword + "”方向生成的推荐题目" + typeHint);
      out.add(row);
    }
    return out;
  }

  private long extractRecordId(Object source, int depth) {
    if (source == null || depth > 6) return 0L;
    if (source instanceof Number n) return Math.max(0L, n.longValue());
    if (source instanceof Map<?, ?> map) {
      long value = parseLong(firstObj(map.get("record_id"), map.get("recordId"), map.get("id")), 0L);
      if (value > 0) return value;
      value = extractRecordId(map.get("data"), depth + 1);
      if (value > 0) return value;
      return extractRecordId(map.get("result"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        long value = extractRecordId(item, depth + 1);
        if (value > 0) return value;
      }
    }
    return 0L;
  }

  private Object extractOutline(Object source, int depth) {
    if (source == null || depth > 6) return null;
    if (source instanceof Map<?, ?> map) {
      Object value = map.get("outlines");
      if (value != null) return value;
      value = map.get("outline");
      if (value != null) return value;
      value = extractOutline(map.get("data"), depth + 1);
      if (value != null) return value;
      return extractOutline(map.get("result"), depth + 1);
    }
    return null;
  }

  private String extractOrderId(Object source, int depth) {
    if (source == null || depth > 6) return "";
    if (source instanceof Map<?, ?> map) {
      String id = first(map.get("order_sn"), map.get("orderId"), map.get("order_id"), map.get("id"));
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

  private String extractTemplateId(Object source, int depth) {
    if (source == null || depth > 6) return "";
    if (source instanceof Map<?, ?> map) {
      String id = first(map.get("template_id"), map.get("templateId"), map.get("id"));
      if (!id.isEmpty()) return id;
      id = extractTemplateId(map.get("data"), depth + 1);
      if (!id.isEmpty()) return id;
      id = extractTemplateId(map.get("result"), depth + 1);
      if (!id.isEmpty()) return id;
      return extractTemplateId(map.get("rows"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        String id = extractTemplateId(item, depth + 1);
        if (!id.isEmpty()) return id;
      }
    }
    return "";
  }

  private String extractStatus(Object source, int depth) {
    if (source == null || depth > 6) return "";
    if (source instanceof Map<?, ?> map) {
      String status = first(
        map.get("status_name"),
        map.get("status"),
        map.get("state"),
        map.get("order_status"),
        map.get("msg")
      );
      if (!status.isEmpty()) return status;
      status = extractStatus(map.get("data"), depth + 1);
      if (!status.isEmpty()) return status;
      return extractStatus(map.get("result"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        String status = extractStatus(item, depth + 1);
        if (!status.isEmpty()) return status;
      }
    }
    return "";
  }

  private String extractDownloadUrl(Object source, int depth) {
    if (source == null || depth > 6) return "";
    if (source instanceof String s) {
      String value = s.trim();
      if (value.startsWith("http://") || value.startsWith("https://")) return value;
      return "";
    }
    if (source instanceof Map<?, ?> map) {
      String url = first(map.get("downloadUrl"), map.get("download_url"), map.get("url"));
      if (url.startsWith("http://") || url.startsWith("https://")) return url;
      url = extractDownloadUrl(map.get("data"), depth + 1);
      if (!url.isEmpty()) return url;
      return extractDownloadUrl(map.get("result"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        String url = extractDownloadUrl(item, depth + 1);
        if (!url.isEmpty()) return url;
      }
    }
    return "";
  }

  private String extractPreviewUrl(Object source, int depth) {
    if (source == null || depth > 6) return "";
    if (source instanceof String s) {
      String value = s.trim();
      if (value.startsWith("http://") || value.startsWith("https://")) return value;
      return "";
    }
    if (source instanceof Map<?, ?> map) {
      String url = first(map.get("previewUrl"), map.get("preview_url"), map.get("url"));
      if (url.startsWith("http://") || url.startsWith("https://")) return url;
      url = extractPreviewUrl(map.get("data"), depth + 1);
      if (!url.isEmpty()) return url;
      return extractPreviewUrl(map.get("result"), depth + 1);
    }
    if (source instanceof List<?> list) {
      for (Object item : list) {
        String url = extractPreviewUrl(item, depth + 1);
        if (!url.isEmpty()) return url;
      }
    }
    return "";
  }

  private ByteArrayResource toUploadResource(MultipartFile file) {
    if (file == null || file.isEmpty()) throw new AdzsBizEx(400, "file_required");
    try {
      String name = first(file.getOriginalFilename(), "upload.bin");
      byte[] data = file.getBytes();
      return new ByteArrayResource(data) {
        @Override
        public String getFilename() {
          return name;
        }
      };
    } catch (Exception ex) {
      throw new AdzsBizEx(500, "file_read_failed");
    }
  }

  private long extractTotal(Object data, Object raw, int dft) {
    long total = parseLong(firstObj(findValue(data, "total"), findValue(data, "count")), 0L);
    if (total > 0) return total;
    total = parseLong(firstObj(findValue(raw, "total"), findValue(raw, "count")), 0L);
    return total > 0 ? total : Math.max(0, dft);
  }

  private Object findValue(Object source, String key) {
    if (!(source instanceof Map<?, ?> map)) return null;
    if (map.containsKey(key)) return map.get(key);
    Object data = map.get("data");
    if (data instanceof Map<?, ?> dataMap && dataMap.containsKey(key)) return dataMap.get(key);
    Object result = map.get("result");
    if (result instanceof Map<?, ?> resultMap && resultMap.containsKey(key)) return resultMap.get(key);
    return null;
  }

  private boolean hasOrderTableReady() {
    return adzsMap.hasTable(TABLE_LUNWEN)
      && adzsMap.hasColumn(TABLE_LUNWEN, "id")
      && adzsMap.hasColumn(TABLE_LUNWEN, "uid")
      && adzsMap.hasColumn(TABLE_LUNWEN, "order_id")
      && adzsMap.hasColumn(TABLE_LUNWEN, "shopcode")
      && adzsMap.hasColumn(TABLE_LUNWEN, "title")
      && adzsMap.hasColumn(TABLE_LUNWEN, "price");
  }

  private void ensurePriceTableReady() {
    // qingka_wangke_lunwen is now optional legacy cache.
    // Pricing and扣费 are sourced from qingka_wangke_huoyuan.goods_pz.
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) throw new AdzsBizEx(401, "unauthorized");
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

  private void putIfNotEmpty(Map<String, Object> target, String key, Object value) {
    String val = first(value);
    if (!val.isEmpty()) {
      target.put(key, val);
    }
  }

  private Map<String, Object> copyMap(Object source) {
    if (source instanceof Map<?, ?> map) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : map.entrySet()) {
        if (entry.getKey() == null) continue;
        out.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      return out;
    }
    return new LinkedHashMap<>();
  }

  private Map<String, Object> copy(Map<String, Object> source) {
    return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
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

  private List<Map<String, Object>> defaultPaperFormFields() {
    List<Map<String, Object>> rows = new ArrayList<>();
    rows.add(formField("WidgetInput", "major", "专业方向", "", null, true, false, 0, null));
    rows.add(formField("WidgetInput", "studentName", "学生姓名", "", null, false, false, 0, null));
    rows.add(
      formField("WidgetInput", "lengthnum", "总字数", "6000", null, true, false, 0, null)
    );
    rows.add(formField("WidgetInput", "wxnum", "文献数量", "25", null, true, false, 0, null));
    rows.add(
      formField(
        "WidgetTextarea",
        "requires",
        "写作要求",
        "",
        "请输入论文要求（选题范围、研究方法、格式要求等）",
        false,
        false,
        6,
        null
      )
    );
    rows.add(
      formField("WidgetSelect", "codetype", "查重", "否", null, false, false, 0, List.of("否", "是"))
    );
    rows.add(
      formField(
        "WidgetSelect",
        "wxquote",
        "文献引用",
        "标注",
        null,
        false,
        false,
        0,
        List.of("标注", "不标注")
      )
    );
    rows.add(
      formField(
        "WidgetSelect",
        "language",
        "是否英文",
        "否",
        null,
        false,
        false,
        0,
        List.of("否", "是")
      )
    );
    rows.add(
      formField(
        "WidgetSelect",
        "wxtype",
        "文献范围",
        "all",
        null,
        false,
        false,
        0,
        List.of("all", "zh", "en")
      )
    );
    return rows;
  }

  private Map<String, Object> formField(
    String widget,
    String field,
    String title,
    String defaultValue,
    String placeholder,
    boolean required,
    boolean disabled,
    int rows,
    List<String> options
  ) {
    Map<String, Object> props = new LinkedHashMap<>();
    props.put("field", field);
    props.put("title", title);
    props.put("defaultValue", defaultValue);
    props.put("required", required);
    props.put("disabled", disabled);
    if (!text(placeholder).isEmpty()) props.put("placeholder", placeholder);
    if (rows > 0) props.put("rows", rows);
    if (options != null && !options.isEmpty()) props.put("options", options);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("name", widget);
    out.put("props", props);
    return out;
  }

  private List<Map<String, Object>> normalizeTemplateRows(List<Map<String, Object>> rows, UpstreamCfg cfg) {
    if (rows == null || rows.isEmpty()) return List.of();
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> rowRaw : rows) {
      Map<String, Object> row = copyMap(rowRaw);
      String id = first(row.get("id"), row.get("template_id"), row.get("tempId"), row.get("templateId"));
      String title = first(row.get("title"), row.get("name"), row.get("template_name"));
      String cover = first(row.get("cover"), row.get("image"), row.get("url"), row.get("thumb"));
      String resolvedCover = resolveAssetUrl(cfg == null ? "" : cfg.baseUrl(), cover);

      if (!id.isEmpty()) {
        row.put("id", id);
        row.putIfAbsent("template_id", id);
      }
      if (!title.isEmpty()) {
        row.put("title", title);
        row.putIfAbsent("name", title);
      }
      if (!resolvedCover.isEmpty()) {
        row.put("cover", resolvedCover);
        row.putIfAbsent("image", resolvedCover);
        row.putIfAbsent("url", resolvedCover);
      }
      out.add(row);
    }
    return out;
  }

  private String resolveAssetUrl(String baseUrl, String source) {
    String value = text(source);
    if (value.isEmpty()) return "";
    if (
      value.startsWith("http://") ||
      value.startsWith("https://") ||
      value.startsWith("data:") ||
      value.startsWith("blob:")
    ) {
      return value;
    }
    String base = text(baseUrl);
    if (base.isEmpty()) return value;
    if (!base.startsWith("http://") && !base.startsWith("https://")) {
      base = "http://" + base;
    }
    while (base.endsWith("/")) {
      base = base.substring(0, base.length() - 1);
    }
    String path = value.startsWith("/") ? value : "/" + value;
    return base + path;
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

  private long parseLong(Object value, long dft) {
    if (value == null) return dft;
    if (value instanceof Number n) return n.longValue();
    try {
      return Long.parseLong(String.valueOf(value).trim());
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



