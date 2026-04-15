package com.qingka.minimal.lwxd.yylw.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.PageData;
import com.qingka.minimal.lwxd.yylw.exception.YylwBizEx;
import com.qingka.minimal.lwxd.yylw.mapper.YylwMap;
import com.qingka.minimal.lwxd.yylw.service.YylwSvc;
import com.qingka.minimal.lwxd.yylw.support.YylwGateway;
import com.qingka.minimal.lwxd.yylw.support.YylwGateway.BinaryResp;
import com.qingka.minimal.lwxd.yylw.support.YylwGateway.GatewayCfg;
import com.qingka.minimal.lwxd.yylw.support.YylwGateway.GatewayResp;
import com.qingka.minimal.service.WangkeLogSvc;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLDecoder;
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
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service("lwxdYylwSvc")
public class YylwSvcImpl implements YylwSvc {
  private static final String TABLE_ORDER = "youyou_paper_order";
  private static final String TABLE_USER = "qingka_wangke_user";
  private static final String TABLE_HUOYUAN = "qingka_wangke_huoyuan";
  private static final String TABLE_DEDUCT = "youyou_deduct_log";
  private static final String HUOYUAN_GOODS_COL = "goods_pz";
  private static final String YYLW_CFG_JSON_KEY = "yylw_service_config";
  private static final String YYLW_CFG_JSON_KEY_ALT1 = "yylwPriceConfig";
  private static final String YYLW_CFG_JSON_KEY_ALT2 = "yylw_price_config";
  private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Set<String> TASK_TYPES = Set.of("paper", "rewrite", "polish", "taskbook", "proposal", "internship_log", "internship_weekly", "internship_report", "format", "literature_review", "ppt");
  private static final List<ServicePreset> SERVICE_PRESETS = List.of(
    new ServicePreset("paper", "Paper Generation", new BigDecimal("5.00")),
    new ServicePreset("rewrite_text", "Rewrite Text", new BigDecimal("16.25")),
    new ServicePreset("rewrite_document", "Rewrite Document", new BigDecimal("16.25")),
    new ServicePreset("polish_text", "Polish Text", new BigDecimal("16.25")),
    new ServicePreset("polish_document", "Polish Document", new BigDecimal("16.25")),
    new ServicePreset("taskbook", "Taskbook", new BigDecimal("16.25")),
    new ServicePreset("proposal", "Proposal", new BigDecimal("13.25")),
    new ServicePreset("reduce_aigc", "Reduce AIGC", new BigDecimal("25.00")),
    new ServicePreset("internship_log", "Internship Log", new BigDecimal("1.00")),
    new ServicePreset("internship_weekly", "Internship Weekly", new BigDecimal("1.00")),
    new ServicePreset("internship_report", "Internship Report", new BigDecimal("1.00")),
    new ServicePreset("format", "Format", new BigDecimal("3.00")),
    new ServicePreset("literature_review", "Literature Review", new BigDecimal("1.20")),
    new ServicePreset("ppt", "PPT", new BigDecimal("5.00"))
  );
  private static final Map<String, ServicePreset> SERVICE_PRESET_MAP = new LinkedHashMap<>();
  private static final Pattern DOCX_TEXT_PATTERN = Pattern.compile("<w:t[^>]*>(.*?)</w:t>", Pattern.DOTALL);
  private static final Pattern CHINESE_PATTERN = Pattern.compile("[\\u4e00-\\u9fff\\u3400-\\u4dbf\\uf900-\\ufaff\\u3000-\\u303f\\uff01-\\uff5e]");
  private static final Pattern WORD_PATTERN = Pattern.compile("[A-Za-z0-9]+");

  static {
    for (ServicePreset preset : SERVICE_PRESETS) {
      SERVICE_PRESET_MAP.put(preset.serviceKey(), preset);
    }
  }

  private final YylwMap yylwMap;
  private final YylwGateway yylwGateway;
  private final WangkeLogSvc wangkeLogSvc;
  private final ObjectMapper objectMapper;

  public YylwSvcImpl(YylwMap yylwMap, YylwGateway yylwGateway, WangkeLogSvc wangkeLogSvc, ObjectMapper objectMapper) {
    this.yylwMap = yylwMap;
    this.yylwGateway = yylwGateway;
    this.wangkeLogSvc = wangkeLogSvc;
    this.objectMapper = objectMapper;
  }

  @Override
  public Map<String, Object> health(Integer uid) {
    requireLogin(uid);
    GatewayCfgPick pick = loadCfgPick();
    GatewayCfg cfg = pick == null ? null : pick.cfg();
    Map<String, ServiceConfig> serviceConfigMap = loadServiceConfigs();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("orderTable", yylwMap.hasTable(TABLE_ORDER));
    out.put("priceTable", !serviceConfigMap.isEmpty());
    out.put("priceSource", "qingka_wangke_huoyuan.goods_pz.yylw_service_config");
    out.put("deductTable", yylwMap.hasTable(TABLE_DEDUCT));
    out.put("upstreamConfigured", cfg != null);
    out.put("upstreamBaseUrl", cfg == null ? "" : cfg.baseUrl());
    out.put("upstreamSource", pick == null ? Map.of() : pick.source());
    out.put("now", LocalDateTime.now().format(DT_FMT));
    return out;
  }

  @Override
  public Map<String, Object> priceInfo(Integer uid) {
    requireLogin(uid);
    ensureTables();
    UserBal bal = loadUser(uid);
    Map<String, ServiceConfig> serviceMap = loadServiceConfigs();
    List<Map<String, Object>> rows = new ArrayList<>();
    Set<String> added = new LinkedHashSet<>();

    for (ServicePreset preset : SERVICE_PRESETS) {
      ServiceConfig cfg = serviceMap.get(preset.serviceKey());
      if (cfg == null) continue;
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("service_type", cfg.serviceKey());
      row.put("serviceType", cfg.serviceKey());
      row.put("serviceKey", cfg.serviceKey());
      row.put("service_name", cfg.serviceName());
      row.put("serviceName", cfg.serviceName());
      row.put("base_price", round2(cfg.basePrice()));
      row.put("basePrice", round2(cfg.basePrice()));
      row.put("price", round2(cfg.basePrice()));
      row.put("status", cfg.status() == 0 ? 0 : 1);
      rows.add(row);
      added.add(cfg.serviceKey());
    }

    for (Map.Entry<String, ServiceConfig> entry : serviceMap.entrySet()) {
      if (added.contains(entry.getKey())) continue;
      ServiceConfig cfg = entry.getValue();
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("service_type", cfg.serviceKey());
      row.put("serviceType", cfg.serviceKey());
      row.put("serviceKey", cfg.serviceKey());
      row.put("service_name", cfg.serviceName());
      row.put("serviceName", cfg.serviceName());
      row.put("base_price", round2(cfg.basePrice()));
      row.put("basePrice", round2(cfg.basePrice()));
      row.put("price", round2(cfg.basePrice()));
      row.put("status", cfg.status() == 0 ? 0 : 1);
      rows.add(row);
    }
    return Map.of("userRate", bal.rate, "balance", bal.money, "priceConfig", rows);
  }

  @Override
  public Map<String, Object> generateTitles(Integer uid, String major, Integer count) {
    requireLogin(uid);
    String m = trim(major);
    if (m.isEmpty()) throw new YylwBizEx(400, "major_required");
    int c = count == null ? 5 : Math.max(1, Math.min(20, count));
    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      List<String> list = new ArrayList<>();
      for (int i = 1; i <= c; i++) list.add(m + " 闂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾惧綊鏌熼梻瀵割槮缁惧墽鎳撻—鍐偓锝庝簻椤掋垺銇勯幇顏嗙煓闁哄被鍔戦幃銏ゅ传閸曟垯鍨婚惀顏堝箚瑜滈悡濂告煛鐏炲墽娲寸€殿喗鎸虫俊鎼佸Ψ瑜夐崑鎾活敆閸曨剛鍘遍梺闈涱樈閸犳牗鏅堕鐐寸厱閻庯絻鍔屾慨鍌炴煛瀹€鈧崰鏍箠閺嶎厼鐓涘ù锝夋敱閻繘姊?" + i);
      return Map.of("mock", true, "titles", list);
    }
    GatewayResp r = yylwGateway.generateTitles(cfg, m, c);
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return wrap(r);
  }

  @Override
  public Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = cp(payload);
    if (trim(p.get("title")).isEmpty()) throw new YylwBizEx(400, "title_required");
    p.put("word_count", Math.max(1000, iv(p.get("word_count"), iv(p.get("wordCount"), 6000))));
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return Map.of("mock", true, "outline", "1. research background\n2. research method\n3. research conclusion");
    GatewayResp r = yylwGateway.generateOutline(cfg, p);
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return wrap(r);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    String title = trim(p.get("title"));
    if (title.isEmpty()) throw new YylwBizEx(400, "title_required");
    int wc = Math.max(1000, iv(p.get("word_count"), iv(p.get("wordCount"), 0)));
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    return createOrder(uid, "paper", "text", "paper", title, wc, qty, p, cfg -> yylwGateway.submitPaper(cfg, p), trim(p.get("major")), trim(p.get("requirements")), null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitRewrite(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    String text = fb(p.get("text"), p.get("content"));
    int wc = iv(p.get("word_count"), iv(p.get("wordCount"), text.length()));
    if (wc <= 0) throw new YylwBizEx(400, "word_count_invalid");
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    String rewriteMode = fb(p.get("rewrite_mode"), p.get("mode"), "duplicate");
    String platform = trim(p.get("platform"));
    Map<String, Object> up = new LinkedHashMap<>();
    up.put("text", text);
    up.put("mode", rewriteMode);
    if (!platform.isEmpty()) up.put("platform", platform);
    return createOrder(uid, "rewrite", "text", "rewrite_text", fb(p.get("title"), "rewrite_text"), wc, qty, p, cfg -> yylwGateway.submitRewrite(cfg, false, up), "", trim(p.get("requirements")), null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitRewriteDocument(Integer uid, Map<String, Object> payload, MultipartFile file) {
    vd(file);
    Map<String, Object> p = cp(payload);
    int wc = uwc(p, file);
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("mode", fb(p.get("rewrite_mode"), p.get("mode"), "duplicate"));
    String platform = trim(p.get("platform"));
    if (!platform.isEmpty()) fields.put("platform", platform);
    return createOrder(uid, "rewrite", "document", "rewrite_document", fb(p.get("title"), trim(file.getOriginalFilename()), "rewrite_document"), wc, qty, p, cfg -> yylwGateway.postMultipart(cfg, "/api/rewrite/document", file, "file", file.getOriginalFilename(), fields), "", trim(p.get("requirements")), trim(file.getOriginalFilename()));
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPolish(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    String text = fb(p.get("text"), p.get("content"));
    String req = trim(p.get("requirements"));
    int wc = iv(p.get("word_count"), iv(p.get("wordCount"), text.length()));
    if (wc <= 0 || req.isEmpty()) throw new YylwBizEx(400, "text_or_requirements_invalid");
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    return createOrder(uid, "polish", "text", "polish_text", fb(p.get("title"), "polish_text"), wc, qty, p, cfg -> yylwGateway.submitPolish(cfg, false, Map.of("text", text, "requirements", req)), "", req, null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPolishDocument(Integer uid, Map<String, Object> payload, MultipartFile file) {
    vd(file);
    Map<String, Object> p = cp(payload);
    String req = trim(p.get("requirements"));
    if (req.isEmpty()) throw new YylwBizEx(400, "requirements_required");
    int wc = uwc(p, file);
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    return createOrder(uid, "polish", "document", "polish_document", fb(p.get("title"), trim(file.getOriginalFilename()), "polish_document"), wc, qty, p, cfg -> yylwGateway.postMultipart(cfg, "/api/polish/document", file, "file", file.getOriginalFilename(), Map.of("requirements", req)), "", req, trim(file.getOriginalFilename()));
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitTaskbook(Integer uid, Map<String, Object> payload) { return submitSimple(uid, "taskbook", "taskbook", "/api/taskbook/generate-by-title", payload); }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitTaskbookFile(Integer uid, Map<String, Object> payload, MultipartFile file) { return submitUpload(uid, "taskbook", "taskbook", "/api/taskbook/generate-by-file", payload, file); }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitProposal(Integer uid, Map<String, Object> payload) { return submitSimple(uid, "proposal", "proposal", "/api/proposal/generate-by-title", payload); }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitProposalFile(Integer uid, Map<String, Object> payload, MultipartFile file) { return submitUpload(uid, "proposal", "proposal", "/api/proposal/generate-by-file", payload, file); }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitInternshipLog(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    int n = Math.max(1, iv(p.get("log_count"), 1));
    return createOrder(uid, "internship_log", "text", "internship_log", fb(p.get("title"), "internship_log"), n, n, p, cfg -> yylwGateway.postJson(cfg, "/api/internship/log/generate", p), "", trim(p.get("work_content")), null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitInternshipWeekly(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    int n = Math.max(1, iv(p.get("weekly_count"), 1));
    return createOrder(uid, "internship_weekly", "text", "internship_weekly", fb(p.get("title"), "internship_weekly"), n, n, p, cfg -> yylwGateway.postJson(cfg, "/api/internship/weekly/generate", p), "", trim(p.get("work_content")), null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitInternshipReport(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    int wc = Math.max(1000, iv(p.get("word_count"), 3000));
    return createOrder(uid, "internship_report", "text", "internship_report", fb(p.get("title"), "internship_report"), wc, 1, p, cfg -> yylwGateway.postJson(cfg, "/api/internship/report/generate", p), "", trim(p.get("work_content")), null);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitFormat(Integer uid, Map<String, Object> payload, MultipartFile file) { return submitUpload(uid, "format", "format", "/api/format/format", payload, file); }

  @Override
  public Map<String, Object> searchLiterature(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = cp(payload);
    String keyword = trim(p.get("keyword"));
    if (keyword.isEmpty()) throw new YylwBizEx(400, "keyword_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return Map.of("mock", true, "list", List.of(Map.of("title", keyword + " research review", "author", "system", "year", "2025")));
    GatewayResp r = yylwGateway.postJson(cfg, "/api/literature-review/search", Map.of("keyword", keyword));
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return wrap(r);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitLiterature(Integer uid, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    String keyword = trim(p.get("keyword"));
    if (keyword.isEmpty()) throw new YylwBizEx(400, "keyword_required");
    int wc = Math.max(1000, iv(p.get("word_count"), 3000));
    int qty = Math.max(1, (int) Math.ceil(wc / 1000D));
    return createOrder(uid, "literature_review", "text", "literature_review", fb(p.get("title"), "literature_review"), wc, qty, p, cfg -> yylwGateway.postJson(cfg, "/api/literature-review/generate", p), trim(p.get("major")), trim(p.get("requirements")), null);
  }

  @Override
  public Map<String, Object> parseWordCount(Integer uid, MultipartFile file) {
    requireLogin(uid);
    vd(file);
    int wc = dwc(file);
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("word_count", wc);
    out.put("wordCount", wc);
    out.put("filename", trim(file.getOriginalFilename()));
    out.put("fileName", trim(file.getOriginalFilename()));
    out.put("msg", "parse_success");
    return out;
  }

  @Override
  public Map<String, Object> parseProposal(Integer uid, MultipartFile file) {
    requireLogin(uid);
    vd(file);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      int wc = dwc(file);
      Map<String, Object> mock = new LinkedHashMap<>();
      mock.put("mock", true);
      mock.put("word_count", wc);
      mock.put("wordCount", wc);
      mock.put("title", fb(trim(file.getOriginalFilename()), "proposal"));
      mock.put("major", "");
      mock.put("author_name", "");
      mock.put("msg", "parse_success");
      return mock;
    }
    GatewayResp r = yylwGateway.postMultipart(cfg, "/api/paper/parse-proposal", file, "file", file.getOriginalFilename(), Map.of());
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    int wc = iv(out.get("word_count"), iv(out.get("wordCount"), 0));
    if (wc > 0) {
      out.put("word_count", wc);
      out.put("wordCount", wc);
    }
    out.putIfAbsent("title", trim(file.getOriginalFilename()));
    out.putIfAbsent("msg", "parse_success");
    return out;
  }

  @Override
  public Map<String, Object> queryHistory(Integer uid, String historyType) {
    requireLogin(uid);
    String type = normalizeHistoryType(historyType);
    List<Map<String, Object>> local = localHistory(uid, type);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return historyOut(type, local, true, "upstream_not_configured");

    String action = historyAction(type);
    String path = historyDirectPath(type);
    GatewayResp r = null;
    if (!action.isEmpty()) {
      r = yylwGateway.callLegacyAction(cfg, action, Map.of());
    }
    if ((r == null || !r.ok()) && !path.isEmpty()) {
      r = yylwGateway.getJson(cfg, path);
    }
    if (r == null || !r.ok()) {
      Map<String, Object> out = historyOut(type, local, true, msg(r));
      out.put("upstreamMsg", msg(r));
      return out;
    }

    List<Map<String, Object>> items = extractItems(r.data());
    if (items.isEmpty()) items = extractItems(wrap(r));
    if (items.isEmpty()) items = local;
    return historyOut(type, items, false, fb(wrap(r).get("msg"), "query_success"));
  }

  @Override
  public Map<String, Object> paperManagementList(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = cp(payload);
    String taskId = fb(p.get("task_id"), p.get("taskId"));
    List<Map<String, Object>> local = localHistory(uid, "paper");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return historyOut("paper", local, true, "upstream_not_configured");

    Map<String, Object> query = new LinkedHashMap<>();
    if (!taskId.isEmpty()) {
      query.put("task_id", taskId);
      query.put("taskId", taskId);
      query.put("keyword", taskId);
    }
    query.put("page", iv(p.get("page"), 1));
    query.put("page_size", iv(p.get("page_size"), iv(p.get("size"), 20)));

    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, "get_paper_list", query);
    if (!r.ok()) r = yylwGateway.callLegacyAction(cfg, "paper_history", Map.of());
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/paper/history");
    if (!r.ok()) {
      Map<String, Object> out = historyOut("paper", local, true, msg(r));
      out.put("upstreamMsg", msg(r));
      return out;
    }

    List<Map<String, Object>> items = extractItems(r.data());
    if (items.isEmpty()) items = extractItems(wrap(r));
    if (!taskId.isEmpty() && !items.isEmpty()) {
      List<Map<String, Object>> filtered = new ArrayList<>();
      for (Map<String, Object> item : items) {
        String tid = fb(item.get("task_id"), item.get("taskId"), item.get("id"));
        if (taskId.equals(tid)) filtered.add(item);
      }
      items = filtered;
    }
    if (items.isEmpty()) items = local;
    return historyOut("paper", items, false, fb(wrap(r).get("msg"), "query_success"));
  }

  @Override
  public Map<String, Object> paperAddonGenerate(Integer uid, String taskId, String addonType) {
    requireLogin(uid);
    String tid = trim(taskId);
    if (tid.isEmpty()) throw new YylwBizEx(400, "task_id_required");
    String type = normalizeAddonType(addonType);
    if (type.isEmpty()) throw new YylwBizEx(400, "addonType婵犵數濮烽弫鍛婃叏閻戣棄鏋侀柟闂寸绾剧粯绻涢幋娆忕労闁轰礁顑嗛妵鍕箻鐠虹儤鐎鹃梺鍛婄懃缁绘﹢寮婚悢铏圭＜闁靛繒濮甸悘鍫㈢磽娴ｅ搫啸濠电偐鍋撻梺缁樻惄閸嬪﹤鐣烽崼鏇炍╃憸澶娢ｉ崼銉︹拺闁告繂瀚烽崕搴ㄦ煟閹虹偟鐣靛┑锛勬暬瀹曠喖顢涘顒€绁繝寰锋澘鈧劙宕戦幘瓒佺懓顭ㄩ崟顐㈠Б闁剧粯鐗犻弻锝咁潨閳ь剙顭囪缁傛帡鏁冮崒娑氬幈闂佸搫鍟犻崑鎾绘煟濡や胶鐭岄柛鎺撳笒閳诲酣骞囬鍓ф闂備礁鎲″ú锕傚磻閸曨垼鏁嬬憸鏂款潖閸濆嫅褔宕惰椤牆顪冮妶鍌涙珖閻庣數顨宱k/proposal");

    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("mock", true);
      out.put("task_id", tid);
      out.put("taskId", tid);
      out.put("addon_type", type);
      out.put("addonType", type);
      out.put("status", "processing");
      out.put("generating", true);
      out.put("msg", "task_submitted");
      return out;
    }

    String action = "taskbook".equals(type) ? "generate_paper_taskbook" : "generate_paper_proposal";
    GatewayResp r = yylwGateway.callLegacyAction(cfg, action, Map.of("task_id", tid));
    if (!r.ok()) {
      String path = "taskbook".equals(type)
        ? "/api/paper-management/" + enc(tid) + "/generate-taskbook"
        : "/api/paper-management/" + enc(tid) + "/generate-proposal";
      r = yylwGateway.postJson(cfg, path, Map.of());
    }
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return normalizePaperAddonOut(wrap(r), tid, type, true);
  }

  @Override
  public Map<String, Object> paperAddonStatus(Integer uid, String taskId, String addonType) {
    requireLogin(uid);
    String tid = trim(taskId);
    if (tid.isEmpty()) throw new YylwBizEx(400, "task_id_required");
    String type = normalizeAddonType(addonType);
    if (type.isEmpty()) throw new YylwBizEx(400, "addonType婵犵數濮烽弫鍛婃叏閻戣棄鏋侀柟闂寸绾剧粯绻涢幋娆忕労闁轰礁顑嗛妵鍕箻鐠虹儤鐎鹃梺鍛婄懃缁绘﹢寮婚悢铏圭＜闁靛繒濮甸悘鍫㈢磽娴ｅ搫啸濠电偐鍋撻梺缁樻惄閸嬪﹤鐣烽崼鏇炍╃憸澶娢ｉ崼銉︹拺闁告繂瀚烽崕搴ㄦ煟閹虹偟鐣靛┑锛勬暬瀹曠喖顢涘顒€绁繝寰锋澘鈧劙宕戦幘瓒佺懓顭ㄩ崟顐㈠Б闁剧粯鐗犻弻锝咁潨閳ь剙顭囪缁傛帡鏁冮崒娑氬幈闂佸搫鍟犻崑鎾绘煟濡や胶鐭岄柛鎺撳笒閳诲酣骞囬鍓ф闂備礁鎲″ú锕傚磻閸曨垼鏁嬬憸鏂款潖閸濆嫅褔宕惰椤牆顪冮妶鍌涙珖閻庣數顨宱k/proposal");

    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("mock", true);
      out.put("task_id", tid);
      out.put("taskId", tid);
      out.put("addon_type", type);
      out.put("addonType", type);
      out.put("status", "processing");
      out.put("progress", 50);
      out.put("generating", true);
      out.put("msg", "query_success");
      return out;
    }

    String action = "taskbook".equals(type) ? "get_paper_taskbook_status" : "get_paper_proposal_status";
    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, action, Map.of("task_id", tid));
    if (!r.ok()) {
      String path = "taskbook".equals(type)
        ? "/api/paper-management/" + enc(tid) + "/taskbook-status"
        : "/api/paper-management/" + enc(tid) + "/proposal-status";
      r = yylwGateway.getJson(cfg, path);
    }
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return normalizePaperAddonOut(wrap(r), tid, type, false);
  }

  @Override
  public Map<String, Object> paperManagementDownload(Integer uid, String taskId, String fileType) {
    requireLogin(uid);
    String tid = trim(taskId);
    if (tid.isEmpty()) throw new YylwBizEx(400, "task_id_required");
    String ft = normalizeFileType(fileType);

    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("task_id", tid);
      out.put("taskId", tid);
      out.put("file_type", ft);
      out.put("fileType", ft);
      out.put("downloadUrl", "");
      out.put("resultUrl", "");
      out.put("msg", "query_success");
      return out;
    }

    Map<String, Object> query = Map.of("task_id", tid, "file_type", ft);
    String legacyUrl = yylwGateway.buildLegacyActionUrl(cfg, "download_paper_management", query);
    String directUrl = switch (ft) {
      case "rewrite" -> yylwGateway.directUrl(cfg, "/api/rewrite/download/" + enc(tid));
      case "polish" -> yylwGateway.directUrl(cfg, "/api/polish/download/" + enc(tid));
      default -> yylwGateway.directUrl(cfg, "/api/paper-management/" + enc(tid) + "/download?file_type=" + enc(ft));
    };

    String base = trim(cfg.baseUrl()).toLowerCase(Locale.ROOT);
    String url = base.contains("ajax.php") ? legacyUrl : directUrl;
    if (url.isEmpty()) url = legacyUrl;

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("task_id", tid);
    out.put("taskId", tid);
    out.put("file_type", ft);
    out.put("fileType", ft);
    out.put("downloadUrl", url);
    out.put("resultUrl", url);
    out.put("legacyUrl", legacyUrl);
    out.put("directUrl", directUrl);
    out.put("msg", "query_success");
    return out;
  }

  @Override
  public List<Map<String, Object>> templateList(Integer uid, String keyword, Boolean isPublic) {
    requireLogin(uid);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return List.of();

    Map<String, Object> query = new LinkedHashMap<>();
    if (!trim(keyword).isEmpty()) query.put("keyword", trim(keyword));
    if (isPublic != null) query.put("is_public", isPublic ? 1 : 0);

    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, "get_templates", query);
    if (!r.ok()) {
      Map<String, Object> p = new LinkedHashMap<>();
      if (!trim(keyword).isEmpty()) p.put("search", trim(keyword));
      if (isPublic != null) p.put("is_public", isPublic ? 1 : 0);
      r = yylwGateway.getJson(cfg, "/api/templates/list" + queryString(p));
    }
    if (!r.ok()) return List.of();

    List<Map<String, Object>> items = extractItems(r.data());
    if (items.isEmpty()) items = extractItems(wrap(r));
    for (Map<String, Object> item : items) {
      String id = fb(item.get("template_id"), item.get("id"));
      if (!id.isEmpty()) {
        item.put("id", id);
        item.put("template_id", id);
      }
    }
    return items;
  }

  @Override
  public Map<String, Object> templateDetail(Integer uid, String templateId) {
    requireLogin(uid);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");

    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, "get_template", Map.of("template_id", id));
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/templates/" + enc(id));
    if (!r.ok()) throw new YylwBizEx(502, msg(r));

    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public Map<String, Object> templateCreate(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    Map<String, Object> p = cp(payload);
    if (trim(p.get("name")).isEmpty()) throw new YylwBizEx(400, "template_name_required");
    if (p.get("config") == null) throw new YylwBizEx(400, "template_config_required");
    Map<String, Object> req = normalizeTemplatePayload(p, false);
    GatewayResp r = yylwGateway.callLegacyAction(cfg, "create_template", req);
    if (!r.ok()) r = yylwGateway.postJson(cfg, "/api/templates/create", req);
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    String id = fb(out.get("id"), out.get("template_id"));
    if (!id.isEmpty()) {
      out.put("id", id);
      out.put("template_id", id);
    }
    return out;
  }

  @Override
  public Map<String, Object> templateUpdate(Integer uid, String templateId, Map<String, Object> payload) {
    requireLogin(uid);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    Map<String, Object> req = normalizeTemplatePayload(payload, true);
    req.put("id", id);
    req.put("template_id", id);
    GatewayResp r = yylwGateway.callLegacyAction(cfg, "update_template", req);
    if (!r.ok()) {
      Map<String, Object> body = cp(req);
      body.remove("id");
      body.remove("template_id");
      r = yylwGateway.putJson(cfg, "/api/templates/" + enc(id), body);
    }
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public Map<String, Object> templateDelete(Integer uid, String templateId) {
    requireLogin(uid);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    GatewayResp r = yylwGateway.callLegacyAction(cfg, "delete_template", Map.of("template_id", id));
    if (!r.ok()) r = yylwGateway.deleteJson(cfg, "/api/templates/" + enc(id));
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public Map<String, Object> templateUploadCover(Integer uid, String templateId, MultipartFile file) {
    requireLogin(uid);
    vd(file);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    GatewayResp r = yylwGateway.postMultipart(cfg, "/api/templates/" + enc(id) + "/upload-cover", file, "file", file.getOriginalFilename(), Map.of());
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public Map<String, Object> templateDeleteCover(Integer uid, String templateId) {
    requireLogin(uid);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    GatewayResp r = yylwGateway.deleteJson(cfg, "/api/templates/" + enc(id) + "/cover");
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public Map<String, Object> templateParseFormat(Integer uid, String templateId, MultipartFile file) {
    requireLogin(uid);
    vd(file);
    String id = trim(templateId);
    if (id.isEmpty()) throw new YylwBizEx(400, "template_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");
    GatewayResp r = yylwGateway.postMultipart(cfg, "/api/templates/" + enc(id) + "/parse-format", file, "file", file.getOriginalFilename(), Map.of());
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    Map<String, Object> out = wrap(r);
    out.putIfAbsent("id", id);
    out.put("template_id", fb(out.get("template_id"), out.get("id"), id));
    return out;
  }

  @Override
  public List<Map<String, Object>> listFormatTemplates(Integer uid) {
    requireLogin(uid);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return List.of();

    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, "get_format_templates", Map.of());
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/templates/list?is_public=1");
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/format/templates");
    if (!r.ok()) return List.of();

    List<Map<String, Object>> items = extractItems(r.data());
    if (items.isEmpty()) items = extractItems(wrap(r));
    for (Map<String, Object> item : items) {
      String id = fb(item.get("template_id"), item.get("id"));
      if (!id.isEmpty()) {
        item.put("id", id);
        item.put("template_id", id);
      }
    }
    return items;
  }

  @Override
  public List<Map<String, Object>> listPptTemplates(Integer uid) {
    requireLogin(uid);
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return List.of();

    GatewayResp r = yylwGateway.callLegacyActionGet(cfg, "ppt_templates", Map.of());
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/ppt/local-templates");
    if (!r.ok()) r = yylwGateway.getJson(cfg, "/api/ppt/templates");
    if (!r.ok()) return List.of();

    List<Map<String, Object>> items = extractItems(r.data());
    if (items.isEmpty()) items = extractItems(wrap(r));
    for (Map<String, Object> item : items) {
      String id = fb(item.get("template_id"), item.get("id"));
      if (!id.isEmpty()) {
        item.put("id", id);
        item.put("template_id", id);
      }

      String preview = normalizePptPreviewUrl(cfg, id, fb(item.get("preview"), item.get("preview_url"), item.get("cover"), item.get("cover_url")));
      if (!preview.isEmpty()) {
        item.put("preview", preview);
        item.put("preview_url", preview);
      }
    }
    return items;
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> submitPpt(Integer uid, Map<String, Object> payload, MultipartFile file) {
    vd(file);
    Map<String, Object> p = cp(payload);
    int wc = uwc(p, file);
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("title", fb(p.get("title"), trim(file.getOriginalFilename()), "ppt"));
    String templateId = trim(p.get("template_id"));
    if (!templateId.isEmpty()) fields.put("template_id", templateId);
    return createOrder(uid, "ppt", "document", "ppt", fb(p.get("title"), trim(file.getOriginalFilename()), "ppt"), wc, 1, p, cfg -> yylwGateway.postMultipart(cfg, "/api/ppt/upload", file, "file", file.getOriginalFilename(), fields), trim(p.get("major")), trim(p.get("requirements")), trim(file.getOriginalFilename()));
  }

  @Override
  public Map<String, Object> updatePptOutline(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = cp(payload);
    String taskId = fb(p.get("task_id"), p.get("taskId"));
    if (taskId.isEmpty()) throw new YylwBizEx(400, "task_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return Map.of("mock", true, "taskId", taskId, "updated", true);
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("task_id", taskId);
    Object outline = p.get("outline");
    if (outline != null) form.put("outline", outline instanceof String ? outline : js(outline));
    GatewayResp r = yylwGateway.postForm(cfg, "/api/ppt/update-outline", form);
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return wrap(r);
  }

  @Override
  public Map<String, Object> generatePpt(Integer uid, Map<String, Object> payload) {
    requireLogin(uid);
    Map<String, Object> p = cp(payload);
    String taskId = fb(p.get("task_id"), p.get("taskId"));
    if (taskId.isEmpty()) throw new YylwBizEx(400, "task_id_required");
    GatewayCfg cfg = loadCfg();
    if (cfg == null) return Map.of("mock", true, "taskId", taskId, "status", "submitted");
    GatewayResp r = yylwGateway.postForm(cfg, "/api/ppt/generate-ppt", Map.of("task_id", taskId));
    if (!r.ok()) throw new YylwBizEx(502, msg(r));
    return wrap(r);
  }

  @Override
  public Map<String, Object> status(Integer uid, Integer id, String taskId) {
    requireLogin(uid);
    ensureTables();
    Map<String, Object> row = findOrder(uid, id, taskId);
    String tid = fb(row.get("task_id"), row.get("taskId"));
    String type = trim(row.get("task_type")).toLowerCase(Locale.ROOT);
    if (tid.isEmpty() || type.isEmpty()) return orderOut(row);

    GatewayCfg cfg = loadCfg();
    if (cfg == null) {
      Map<String, Object> out = orderOut(row);
      out.put("syncMsg", "upstream_not_configured_local_synced");
      return out;
    }

    GatewayResp r = yylwGateway.queryStatus(cfg, type, tid);
    if (!r.ok()) {
      Map<String, Object> out = orderOut(row);
      out.put("syncMsg", "闂傚倸鍊搁崐鎼佸磹閹间礁纾归柟闂寸绾剧懓顪冪€ｎ亝鎹ｉ柣顓炴閵嗘帒顫濋敐鍛婵°倗濮烽崑娑⑺囬悽绋挎瀬闁瑰墽绮崑鎰版煕閹邦剙绾ч柣銈呭閳规垶骞婇柛濞у懎绶ゅù鐘差儏閻ゎ喗銇勯幇鈺佲偓鎰板磻閹炬剚娼╂い鎺戭槹鏁堥梻渚€娼уú銈団偓姘嵆閻涱噣骞掑Δ鈧粻锝嗙節閸偄濮冪紒杈ㄧ箞濮婄粯鎷呴懞銉ｂ偓鍐磼閳ь剚鎷呴懖婵囩☉閳规垹鈧綆浜ｉ幗鏇㈡⒑閹稿海绠撴い锔诲灣缁鈽夊▎宥勭盎闂佽宕樺▔娑㈠几閺冨倻纾奸悗锝庝簼瀹告繄绱掓潏銊﹀鞍闁瑰嘲鎳愮划娆忊枎閻愵剚顔戦梻鍌欒兌椤牓顢栭崘顔肩９闁哄洢鍩勯弫瀣煥濠靛棭妲搁梺鍗炴喘閺岋繝宕堕埡浣锋闂佸摜鍋犲▔娑⑩€旈崘顔嘉ч柛鈩冾殔琚濇繝鐢靛Л閹冲洭宕戦幘缁樷拺闁告稑锕ら悘锝囩磼椤旂晫鎳囨? " + msg(r));
      out.put("upstreamRaw", r.raw());
      return out;
    }

    Map<String, Object> d = asMap(r.data());
    String nextStatus = fb(d.get("status"), d.get("task_status"), trim(row.get("status")));
    int nextProgress = iv(d.get("progress"), iv(row.get("progress"), 0));
    String nextMessage = fb(d.get("message"), d.get("msg"), trim(row.get("message")));
    String nextResultUrl = fb(d.get("download_url"), d.get("result_url"), d.get("url"), trim(row.get("result_url")));
    String completedAt = isDoneStatus(nextStatus) ? now() : null;

    yylwMap.update("UPDATE " + TABLE_ORDER + " SET status=?,progress=?,message=?,result_url=?,upstream_raw=?,completed_at=?,updated_at=NOW() WHERE id=?", nextStatus, nextProgress, nextMessage, nextResultUrl, js(r.raw()), completedAt, iv(row.get("id"), 0));
    Map<String, Object> refreshed = findOrder(uid, iv(row.get("id"), 0), tid);
    Map<String, Object> out = orderOut(refreshed);
    out.put("syncMsg", "status_sync_failed: " + msg(r));
    return out;
  }

  @Override
  public Map<String, Object> download(Integer uid, Integer id, String taskId) {
    requireLogin(uid);
    ensureTables();
    Map<String, Object> row = findOrder(uid, id, taskId);
    String ready = fb(row.get("result_url"), row.get("resultUrl"));
    if (!ready.isEmpty()) return Map.of("downloadUrl", ready, "resultUrl", ready, "taskId", fb(row.get("task_id"), row.get("taskId")));
    String tid = fb(row.get("task_id"), row.get("taskId"));
    String type = trim(row.get("task_type")).toLowerCase(Locale.ROOT);
    GatewayCfg cfg = loadCfg();
    if (cfg == null || tid.isEmpty()) return Map.of("downloadUrl", "", "resultUrl", "", "taskId", tid);

    try {
      GatewayResp statusResp = yylwGateway.queryStatus(cfg, type, tid);
      if (statusResp != null && statusResp.ok()) {
        Map<String, Object> d = asMap(statusResp.data());
        String statusUrl = fb(
          d.get("download_url"),
          d.get("result_url"),
          d.get("downloadUrl"),
          d.get("resultUrl"),
          d.get("url")
        );
        if (statusUrl.isEmpty()) {
          String filePath = fb(d.get("filepath"), d.get("file_path"), d.get("paper_path"), d.get("result_path"));
          if (!filePath.isEmpty()) {
            statusUrl = yylwGateway.directUrl(cfg, "/api/paper/download?filepath=" + enc(filePath));
          }
        }
        if (!statusUrl.isEmpty()) {
          yylwMap.update(
            "UPDATE " + TABLE_ORDER + " SET result_url=?,updated_at=NOW() WHERE id=?",
            statusUrl,
            iv(row.get("id"), 0)
          );
          return Map.of("downloadUrl", statusUrl, "resultUrl", statusUrl, "taskId", tid);
        }
      }
    } catch (Exception ignore) {
      // fallback to generic download URL builder
    }

    String url = yylwGateway.buildDownloadUrl(cfg, type, tid);
    return Map.of("downloadUrl", url, "resultUrl", url, "taskId", tid);
  }

  @Override
  public FilePayload downloadFile(Integer uid, Integer id, String taskId, String fileType) {
    requireLogin(uid);
    ensureTables();

    int oid = id == null ? 0 : Math.max(0, id);
    String tid = trim(taskId);
    Map<String, Object> row = new LinkedHashMap<>();
    if (oid > 0 || !tid.isEmpty()) {
      row = findOrder(uid, oid > 0 ? oid : null, tid);
      if (tid.isEmpty()) tid = fb(row.get("task_id"), row.get("taskId"));
    }
    if (tid.isEmpty()) throw new YylwBizEx(400, "task_id_required");

    GatewayCfg cfg = loadCfg();
    if (cfg == null) throw new YylwBizEx(400, "upstream_not_configured");

    String rawType = trim(fileType).toLowerCase(Locale.ROOT);
    if (rawType.isEmpty()) rawType = trim(row.get("task_type")).toLowerCase(Locale.ROOT);
    boolean pmType = Set.of("paper", "taskbook", "proposal", "rewrite", "polish").contains(rawType);
    String ft = pmType ? normalizeFileType(rawType) : rawType;
    String url = "";
    if (pmType) {
      try {
        Map<String, Object> pm = paperManagementDownload(uid, tid, ft);
        url = fb(pm.get("directUrl"), pm.get("downloadUrl"), pm.get("resultUrl"), pm.get("legacyUrl"));
      } catch (Exception ignore) {
        // fallback to generic download query
      }
    }
    if (url.isEmpty()) {
      Map<String, Object> out = download(uid, oid > 0 ? oid : null, tid);
      url = fb(out.get("downloadUrl"), out.get("resultUrl"));
    }
    if (url.isEmpty()) throw new YylwBizEx(404, "download_url_not_found");

    BinaryResp file = yylwGateway.downloadBinary(cfg, url);
    if (!file.ok() || file.body() == null || file.body().length == 0) {
      throw new YylwBizEx(502, "download_failed: " + trim(file.msg()));
    }

    String name = resolveDownloadFileName(file.headers(), row, tid, ft);
    String contentType = resolveDownloadContentType(file.headers());
    return new FilePayload(file.body(), name, contentType);
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public Map<String, Object> deleteTask(Integer uid, Integer id, String taskId) {
    requireLogin(uid);
    ensureTables();
    Map<String, Object> row = findOrder(uid, id, taskId);
    String tid = fb(row.get("task_id"), row.get("taskId"));
    String type = trim(row.get("task_type")).toLowerCase(Locale.ROOT);
    String upstreamMsg = "upstream_failed";

    GatewayCfg cfg = loadCfg();
    String action = switch (type) {
      case "taskbook" -> "delete_taskbook";
      case "proposal" -> "delete_proposal";
      case "internship_log" -> "delete_internship_log";
      case "internship_weekly" -> "delete_internship_weekly";
      case "internship_report" -> "delete_internship_report";
      case "format" -> "delete_format_task";
      case "literature_review" -> "literature_delete";
      default -> "";
    };
    if (cfg != null && !tid.isEmpty() && !action.isEmpty()) {
      GatewayResp r = yylwGateway.callLegacyAction(cfg, action, Map.of("task_id", tid));
      upstreamMsg = msg(r);
    }

    yylwMap.update("UPDATE " + TABLE_ORDER + " SET status='deleted',message=?,updated_at=NOW() WHERE id=?", upstreamMsg, iv(row.get("id"), 0));
    return Map.of("id", iv(row.get("id"), 0), "taskId", tid, "upstreamMsg", upstreamMsg, "deleted", true);
  }

  @Override
  public PageData<Map<String, Object>> list(Integer uid, int page, int size, String taskType, String status, String keyword) {
    requireLogin(uid);
    ensureTables();
    int p = Math.max(1, page);
    int s = Math.max(1, Math.min(200, size));

    StringBuilder where = new StringBuilder(" WHERE uid=? ");
    List<Object> args = new ArrayList<>();
    args.add(uid);

    String tt = trim(taskType).toLowerCase(Locale.ROOT);
    if (!tt.isEmpty()) {
      where.append(" AND task_type=? ");
      args.add(tt);
    }
    String st = trim(status);
    if (!st.isEmpty()) {
      where.append(" AND status LIKE ? ");
      args.add("%" + st + "%");
    }
    String kw = trim(keyword);
    if (!kw.isEmpty()) {
      where.append(" AND (title LIKE ? OR task_id LIKE ? OR message LIKE ?) ");
      args.add("%" + kw + "%");
      args.add("%" + kw + "%");
      args.add("%" + kw + "%");
    }

    int total = yylwMap.count("SELECT COUNT(1) FROM " + TABLE_ORDER + where, args.toArray());
    List<Object> listArgs = new ArrayList<>(args);
    listArgs.add((p - 1) * s);
    listArgs.add(s);
    List<Map<String, Object>> rows = yylwMap.queryForList("SELECT id,uid,task_id,task_type,mode,title,major,requirements,source_file_name,product_type,product_name,word_count,base_price,final_price,status,progress,message,result_url,created_at,updated_at,completed_at FROM " + TABLE_ORDER + where + " ORDER BY id DESC LIMIT ?,?", listArgs.toArray());
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) out.add(orderOut(row));
    return PageData.of(out, total, p, s);
  }

  @Override
  public Map<String, Object> detail(Integer uid, Integer id) {
    requireLogin(uid);
    ensureTables();
    int oid = id == null ? 0 : id;
    if (oid <= 0) throw new YylwBizEx(400, "id_required");
    List<Map<String, Object>> rows = yylwMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? AND uid=? LIMIT 1", oid, uid);
    if (rows.isEmpty()) throw new YylwBizEx(404, "task_not_found");
    return orderOut(rows.get(0));
  }

  private Map<String, Object> submitSimple(Integer uid, String taskType, String serviceType, String path, Map<String, Object> payload) {
    Map<String, Object> p = cp(payload);
    String title = fb(p.get("title"), "untitled_task");
    int wc = Math.max(1000, iv(p.get("word_count"), iv(p.get("wordCount"), 2000)));
    return createOrder(uid, taskType, "text", serviceType, title, wc, 1, p, cfg -> yylwGateway.postJson(cfg, path, p), trim(p.get("major")), trim(p.get("requirements")), null);
  }

  private Map<String, Object> submitUpload(Integer uid, String taskType, String serviceType, String path, Map<String, Object> payload, MultipartFile file) {
    vd(file);
    Map<String, Object> p = cp(payload);
    int wc = uwc(p, file);
    return createOrder(uid, taskType, "document", serviceType, fb(p.get("title"), trim(file.getOriginalFilename()), "untitled_task"), wc, 1, p, cfg -> yylwGateway.postMultipart(cfg, path, file, "file", file.getOriginalFilename(), p), trim(p.get("major")), trim(p.get("requirements")), trim(file.getOriginalFilename()));
  }

  private Map<String, Object> createOrder(Integer uid, String taskType, String mode, String serviceType, String title, int wordCount, int quantity, Map<String, Object> payload, Function<GatewayCfg, GatewayResp> call, String major, String requirements, String sourceFileName) {
    requireLogin(uid);
    ensureTables();
    if (!TASK_TYPES.contains(taskType)) throw new YylwBizEx(400, "濠电姷鏁告慨鐑藉极閸涘﹥鍙忛柣鎴ｆ閺嬩線鏌熼梻瀵割槮缁炬儳顭烽弻锝夊箛椤掍焦鍎撻梺鎼炲妼閸婂潡寮诲☉銏╂晝闁挎繂妫涢ˇ銉х磽娴ｅ搫小闁告濞婂璇测槈濡攱鏂€闂佸憡娲﹂崑鍕叏閵忋倖鈷戞繛鑼额嚙楠炴鏌熼悷鐗堝枠鐎殿喖顭烽弫鎰緞婵犲孩缍傞梻渚€娼х换鍡涘疾濠靛绀夐柟闂寸劍閳锋垿鏌涘┑鍡楊伌闁稿骸閰ｉ弻锝夊箳閻愮數鏆ゆ繝纰夌磿閺佽鐣烽悢纰辨晬婵﹩鍓欑粊顔界節瀵伴攱婢橀埀顒佸姍瀹曟垿骞樼搾浣烘嚀椤劑宕熼銏犘戦梺鍓х帛閻楃娀寮婚敐鍜佹建闁逞屽墮椤洩顦崇紒鍌涘浮閺佸啴宕掑☉姘箞闂備礁鎼崯鐘诲磻閹剧粯鐓熸俊銈呭暙閳诲牓鏌ｅ☉鍗炴灕缂佺姵绋戦埥澶娢熼搹鍦春闂備浇顕х€涒晝绮欓幒妤佹櫔闂備線鈧偛鑻晶鎵磼椤曞懎鐏＄紒宀冮哺缁绘繈宕堕懜鍨珫婵犳鍠楅敃鈺呭礈濮樿泛纾规い鏍ㄥ焹閺€浠嬫煟閹邦垰鐨哄褋鍨洪妵鍕敇閻愰潧鈪甸梺绯曟櫇閸嬨倝鐛€ｎ喗鏅滈柦妯侯槴閸嬫挻顦版惔妯轰壕闁荤喐婢橀ˉ蹇涙煕閻樺磭澧柍缁樻崌閹虫粓鎮介悽鐢垫婵犵數鍋涢悧鍡涙倶濠靛棌鏋嶇€广儱娲ㄧ壕濂告煟濡櫣锛嶅褏鏁婚弻鏇㈠幢閺囩媭妲銈庡亝缁诲牓鐛崶銊﹀闁告挻鍔︽禍顏勵潖缂佹鐟归柍褜鍓熼崺鈧い鎺嶈兌閵嗘帡鏌嶇憴鍕诞闁哄本鐩顕€鍩€椤掑嫬鍨傞柛褎顨堝畵渚€鏌涢幇闈涙灈妞ゎ偄鎳橀弻鏇㈠醇濠靛浂妫￠梺绋垮瘨娴滎亜顫忓ú顏呭殥闁靛牆鎳忛悘浣圭節閳封偓閸曞灚鐣堕梺宕囩帛閹瑰洭銆侀弴銏℃櫆閻熸瑱绲剧€氬ジ姊绘担鍝勫付妞ゎ偅娲熷畷鎰板即閻愬灚鎳冩繝鐢靛Х閺佹悂宕戦悙鐢电焾闁圭虎鍠栭悿鐐節闂堟稒宸濇い鈺勫皺缁辨帞鈧綆浜炲銊╂煛鐎ｎ亪鍙勯柡宀€鍠栭獮鍡氼槾闁挎稑绉归弻? " + taskType);

    UserBal bal = loadUser(uid);
    PriceMeta priceMeta = loadPriceMeta(serviceType);
    if (priceMeta.status() == 0) throw new YylwBizEx(400, "service_disabled: " + trim(serviceType));
    BigDecimal basePrice = priceMeta.basePrice;
    BigDecimal qty = BigDecimal.valueOf(Math.max(1, quantity));
    BigDecimal finalPrice = round2(basePrice.multiply(bal.rate).multiply(qty));
    if (bal.money.compareTo(finalPrice) < 0) throw new YylwBizEx(400, "婵犵數濮烽弫鎼佸磻閻樿绠垫い蹇撴缁躲倕螖閿濆懎鏆為柛瀣剁節閺屽秹宕崟顒€浠洪梺缁樺灱濡嫮澹曢崗鑲╃闁瑰鍋涢悞褰掓煛鐎ｎ偆澧甸柟顔筋殜閻涱噣宕归鐓庮潛闂備胶绮〃鍛涘┑鍡欐殾濞村吋娼欓崡鎶芥煏韫囥儳纾块柛娆忔閳规垿鎮欓弶鎴犱桓濡炪値鍘奸悧蹇涘焵椤掍胶顣插鐟版濡叉劙骞橀幇浣告倯闂佸憡绮堢粈渚€宕滈崼鏇熷€甸悷娆忓缁€鍐磼椤旇偐鐒告い銏∩戠缓鐣岀矙鐠侯煈妲规俊鐐€栭幐鐐叏椤撱垹鍑犻煫鍥ㄦ尨閺€? " + bal.money + "闂傚倸鍊搁崐鐑芥倿閿旈敮鍋撶粭娑樻噽閻瑩鏌熸潏鍓х暠閻庢艾顦伴妵鍕箳瀹ュ洤濡藉┑鐐叉噽婵兘鍩€椤掆偓缁犲秹宕曢柆宓ュ洦瀵煎銈咁樀瀹曞崬鈽夊▎鎴濆笚闁荤喐绮嶇划鎾崇暦濠婂牊鍋勯柣鎾虫唉閹芥洟鎮楅崗澶婁壕闂佸憡娲﹂崑鍡涱敇濞差亝鈷戦柟绋垮閳锋帞绱掗鍛仩妞? " + finalPrice);

    GatewayCfg cfg = loadCfg();
    String taskId;
    String status;
    String message;
    String resultUrl = "";
    int progress = 0;
    Object upstreamRaw = Map.of();

    if (cfg == null) {
      taskId = "mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
      status = "mock_pending";
      message = "upstream_not_configured";
    } else {
      GatewayResp upstream = call.apply(cfg);
      if (upstream == null || !upstream.ok()) throw new YylwBizEx(502, msg(upstream));
      Map<String, Object> data = asMap(upstream.data());
      taskId = fb(data.get("task_id"), data.get("taskId"), data.get("id"));
      if (taskId.isEmpty()) taskId = "yy_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
      status = fb(data.get("status"), data.get("task_status"), "processing");
      message = fb(data.get("message"), data.get("msg"), upstream.msg(), "task_failed");
      resultUrl = fb(data.get("download_url"), data.get("result_url"), data.get("url"));
      progress = Math.max(0, Math.min(100, iv(data.get("progress"), 0)));
      upstreamRaw = upstream.raw();
    }

    Number key = yylwMap.insertAndReturnKey("INSERT INTO " + TABLE_ORDER + " (uid,task_id,task_type,mode,title,major,requirements,word_count,source_file_name,product_type,product_name,base_price,final_price,status,progress,message,result_url,payload_json,upstream_raw,created_at,updated_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,NOW(),NOW())", "id", uid, taskId, taskType, mode, fb(title, "untitled_task"), major, requirements, Math.max(0, wordCount), sourceFileName, serviceType, priceMeta.serviceName, basePrice, finalPrice, status, progress, message, resultUrl, js(payload), js(upstreamRaw));
    int orderId = key == null ? 0 : key.intValue();
    if (orderId <= 0) orderId = iv(findOrderByTaskId(taskId).get("id"), 0);

    BigDecimal before = bal.money;
    BigDecimal after = round2(before.subtract(finalPrice));
    yylwMap.update("UPDATE " + TABLE_USER + " SET money=? WHERE uid=?", after, uid);
    yylwMap.update("INSERT INTO " + TABLE_DEDUCT + " (uid,order_id,task_id,task_type,deduct_amount,balance_before,balance_after,status,remark,created_at) VALUES (?,?,?,?,?,?,?,?,?,NOW())", uid, orderId, taskId, taskType, finalPrice, before, after, "success", priceMeta.serviceName + " deduct");
    wangkeLogSvc.wlog(uid, "yylw_deduct", priceMeta.serviceName + " deduct taskId=" + taskId, "-" + finalPrice);

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", orderId);
    out.put("taskId", taskId);
    out.put("task_id", taskId);
    out.put("status", status);
    out.put("progress", progress);
    out.put("message", message);
    out.put("downloadUrl", resultUrl);
    out.put("resultUrl", resultUrl);
    out.put("basePrice", basePrice);
    out.put("finalPrice", finalPrice);
    out.put("balanceBefore", before);
    out.put("balanceAfter", after);
    return out;
  }

  private Map<String, Object> findOrder(Integer uid, Integer id, String taskId) {
    ensureTables();
    int oid = id == null ? 0 : id;
    String tid = trim(taskId);
    List<Map<String, Object>> rows;
    if (oid > 0) rows = yylwMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE id=? AND uid=? LIMIT 1", oid, uid);
    else if (!tid.isEmpty()) rows = yylwMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE task_id=? AND uid=? LIMIT 1", tid, uid);
    else throw new YylwBizEx(400, "id_or_taskId_required");
    if (rows.isEmpty()) throw new YylwBizEx(404, "task_not_found");
    return rows.get(0);
  }

  private Map<String, Object> findOrderByTaskId(String taskId) {
    if (trim(taskId).isEmpty()) return Map.of();
    List<Map<String, Object>> rows = yylwMap.queryForList("SELECT * FROM " + TABLE_ORDER + " WHERE task_id=? LIMIT 1", taskId);
    return rows.isEmpty() ? Map.of() : rows.get(0);
  }

  private List<Map<String, Object>> localHistory(Integer uid, String historyType) {
    if (!yylwMap.hasTable(TABLE_ORDER)) return List.of();
    String type = normalizeHistoryType(historyType);
    if (type.isEmpty()) type = "paper";
    List<Map<String, Object>> rows = yylwMap.queryForList("SELECT id,task_id,task_type,title,status,progress,message,result_url,created_at,updated_at FROM " + TABLE_ORDER + " WHERE uid=? AND task_type=? ORDER BY id DESC LIMIT 100", uid, type);
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) out.add(orderOut(row));
    return out;
  }

  private String normalizeHistoryType(String historyType) {
    String t = trim(historyType).toLowerCase(Locale.ROOT);
    if (t.endsWith("_history")) t = t.substring(0, t.length() - "_history".length());
    if ("literature".equals(t)) return "literature_review";
    if ("internship".equals(t)) return "internship_report";
    return t;
  }

  private String historyAction(String type) {
    return switch (normalizeHistoryType(type)) {
      case "paper" -> "paper_history";
      case "rewrite" -> "rewrite_history";
      case "taskbook" -> "taskbook_history";
      case "proposal" -> "proposal_history";
      case "internship_log" -> "internship_log_history";
      case "internship_weekly" -> "internship_weekly_history";
      case "internship_report" -> "internship_report_history";
      case "format" -> "format_history";
      case "literature_review" -> "literature_history";
      case "ppt" -> "ppt_history";
      default -> "";
    };
  }

  private String historyDirectPath(String type) {
    return switch (normalizeHistoryType(type)) {
      case "paper" -> "/api/paper/history";
      case "rewrite" -> "/api/rewrite/history";
      case "taskbook" -> "/api/taskbook/history";
      case "proposal" -> "/api/proposal/history";
      case "internship_log" -> "/api/internship/log/history";
      case "internship_weekly" -> "/api/internship/weekly/history";
      case "internship_report" -> "/api/internship/report/history";
      case "format" -> "/api/format/history";
      case "literature_review" -> "/api/literature-review/history";
      case "ppt" -> "/api/ppt/tasks";
      default -> "";
    };
  }

  private Map<String, Object> historyOut(String type, List<Map<String, Object>> items, boolean fallback, String msg) {
    List<Map<String, Object>> safeItems = items == null ? List.of() : items;
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("historyType", normalizeHistoryType(type));
    out.put("items", safeItems);
    out.put("list", safeItems);
    out.put("fallback", fallback);
    out.put("ok", !fallback);
    out.put("msg", fb(msg, "query_success"));
    return out;
  }

  private String normalizeAddonType(String addonType) {
    String type = trim(addonType).toLowerCase(Locale.ROOT);
    if ("rw".equals(type) || "task_book".equals(type)) return "taskbook";
    if ("kt".equals(type) || "kai_ti".equals(type)) return "proposal";
    if ("taskbook".equals(type) || "proposal".equals(type)) return type;
    return "";
  }

  private Map<String, Object> normalizePaperAddonOut(Map<String, Object> source, String taskId, String addonType, boolean submitMode) {
    Map<String, Object> out = new LinkedHashMap<>(source == null ? Map.of() : source);
    String tid = fb(out.get("task_id"), out.get("taskId"), taskId);
    String type = normalizeAddonType(addonType);
    out.put("task_id", tid);
    out.put("taskId", tid);
    out.put("addon_type", type);
    out.put("addonType", type);

    Object pathKey = "taskbook".equals(type) ? out.get("task_book_path") : out.get("proposal_path");
    boolean generating = "true".equalsIgnoreCase(trim(out.get("generating"))) || Boolean.TRUE.equals(out.get("generating"));
    if (!trim(pathKey).isEmpty()) {
      out.put("status", "completed");
      out.put("progress", 100);
      out.put("generating", false);
    } else if (submitMode || generating) {
      out.putIfAbsent("status", "processing");
      out.putIfAbsent("progress", 50);
      out.put("generating", true);
    } else {
      out.putIfAbsent("status", "pending");
      out.putIfAbsent("progress", 0);
      out.put("generating", false);
    }
    out.putIfAbsent("msg", submitMode ? "task_submitted" : "query_success");
    return out;
  }

  private String normalizeFileType(String fileType) {
    String ft = trim(fileType).toLowerCase(Locale.ROOT);
    if (ft.isEmpty()) return "paper";
    return switch (ft) {
      case "paper", "taskbook", "proposal", "rewrite", "polish" -> ft;
      default -> "paper";
    };
  }

  private Map<String, Object> normalizeTemplatePayload(Map<String, Object> payload, boolean includeId) {
    Map<String, Object> p = cp(payload);
    Map<String, Object> out = new LinkedHashMap<>();
    String name = trim(p.get("name"));
    if (!name.isEmpty()) out.put("name", name);
    if (p.containsKey("config")) out.put("config", p.get("config"));

    String id = fb(p.get("template_id"), p.get("id"));
    if (includeId && !id.isEmpty()) {
      out.put("template_id", id);
      out.put("id", id);
    }

    String isPublic = fb(
      p.get("is_public"),
      p.get("isPublic"),
      p.get("public")
    );
    if (!isPublic.isEmpty()) {
      String normalized = ("1".equals(isPublic) || "true".equalsIgnoreCase(isPublic)) ? "1" : "0";
      out.put("is_public", normalized);
      out.put("isPublic", "1".equals(normalized));
    }
    return out;
  }

  private List<Map<String, Object>> extractItems(Object source) {
    if (source instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) out.add(asMap(item));
      return out;
    }
    if (source instanceof Map<?, ?> map) {
      Object arr = map.get("list");
      if (!(arr instanceof List<?>)) arr = map.get("items");
      if (!(arr instanceof List<?>)) arr = map.get("templates");
      if (!(arr instanceof List<?>)) arr = map.get("records");
      if (!(arr instanceof List<?>)) arr = map.get("rows");
      if (!(arr instanceof List<?>)) arr = map.get("data");
      if (arr instanceof List<?> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) out.add(asMap(item));
        return out;
      }
      if (arr instanceof Map<?, ?> nestedMap) {
        return extractItems(asMap(nestedMap));
      }
    }
    return List.of();
  }

  private String queryString(Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) return "";
    List<String> pairs = new ArrayList<>();
    payload.forEach((k, v) -> {
      String key = trim(k);
      String val = trim(v);
      if (key.isEmpty() || val.isEmpty()) return;
      pairs.add(enc(key) + "=" + enc(val));
    });
    return pairs.isEmpty() ? "" : "?" + String.join("&", pairs);
  }

  private String enc(String value) { return URLEncoder.encode(trim(value), StandardCharsets.UTF_8); }

  private void ensureTables() {
    if (!yylwMap.hasTable(TABLE_ORDER)) throw new YylwBizEx(500, "missing table " + TABLE_ORDER);
    if (!yylwMap.hasTable(TABLE_DEDUCT)) throw new YylwBizEx(500, "missing table " + TABLE_DEDUCT);
  }

  private UserBal loadUser(Integer uid) {
    requireLogin(uid);
    List<Map<String, Object>> rows = yylwMap.queryForList("SELECT uid,IFNULL(addprice,1) addprice,IFNULL(money,0) money FROM " + TABLE_USER + " WHERE uid=? LIMIT 1", uid);
    if (rows.isEmpty()) throw new YylwBizEx(404, "user_not_found");
    Map<String, Object> row = rows.get(0);
    BigDecimal rate = bd(row.get("addprice"), BigDecimal.ONE);
    if (rate.compareTo(BigDecimal.ZERO) <= 0) rate = BigDecimal.ONE;
    BigDecimal money = bd(row.get("money"), BigDecimal.ZERO);
    return new UserBal(rate, money);
  }

  private PriceMeta loadPriceMeta(String serviceType) {
    String st = trim(serviceType);
    if (st.isEmpty()) st = "paper";
    String key = normalizeYylwServiceKey(st);
    Map<String, ServiceConfig> serviceMap = loadServiceConfigs();
    ServiceConfig hit = serviceMap.get(key);
    if (hit != null) {
      return new PriceMeta(round2(hit.basePrice()), fb(hit.serviceName(), st), hit.status() == 0 ? 0 : 1);
    }
    ServicePreset preset = SERVICE_PRESET_MAP.get(key);
    if (preset != null) {
      return new PriceMeta(round2(preset.price()), preset.serviceName(), 1);
    }
    return new PriceMeta(new BigDecimal("1.00"), st, 1);
  }

  private GatewayCfg loadCfg() {
    GatewayCfgPick pick = loadCfgPick();
    return pick == null ? null : pick.cfg();
  }

  private GatewayCfgPick loadCfgPick() {
    try {
      if (!yylwMap.hasTable(TABLE_HUOYUAN)) return null;
      boolean hasPtCol = hasHuoyuanColumn("pt");
      if (!hasPtCol) return null;
      boolean hasStatusCol = hasHuoyuanColumn("status");
      boolean hasBizCategoryCol = hasHuoyuanColumn("biz_category");
      String orderCol = hasHuoyuanColumn("hid") ? "hid" : "id";

      List<Map<String, Object>> rows = new ArrayList<>();
      if (hasBizCategoryCol) {
        StringBuilder strict = new StringBuilder("SELECT * FROM " + TABLE_HUOYUAN + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('yylw','youyou')");
        if (hasStatusCol) strict.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
        strict.append(" AND LOWER(TRIM(IFNULL(biz_category,'')))='lunwen'");
        strict.append(" ORDER BY CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='yylw' THEN 0 ELSE 1 END,");
        strict.append(orderCol).append(" DESC LIMIT 30");
        rows.addAll(yylwMap.queryForList(strict.toString()));
      }
      if (rows.isEmpty() && !hasBizCategoryCol) {
        StringBuilder fallback = new StringBuilder("SELECT * FROM " + TABLE_HUOYUAN + " WHERE LOWER(TRIM(IFNULL(pt,''))) IN ('yylw','youyou')");
        if (hasStatusCol) fallback.append(" AND CAST(IFNULL(status,'0') AS CHAR)='0'");
        fallback.append(" ORDER BY ");
        fallback.append("CASE WHEN LOWER(TRIM(IFNULL(pt,'')))='yylw' THEN 0 ELSE 1 END,");
        fallback.append(orderCol).append(" DESC LIMIT 30");
        rows.addAll(yylwMap.queryForList(fallback.toString()));
      }
      if (rows.isEmpty() && hasBizCategoryCol) return null;

      for (Map<String, Object> row : rows) {
        String pt = trim(row.get("pt")).toLowerCase(Locale.ROOT);
        if (!"yylw".equals(pt) && !"youyou".equals(pt)) continue;
        String url = fb(row.get("url"), row.get("api_url"), row.get("base_url"), row.get("host"));
        if (url.isEmpty()) continue;
        String token = fb(row.get("token"), row.get("api_token"), row.get("auth_token"));
        String username = fb(row.get("user"), row.get("username"), row.get("account"), row.get("login_username"));
        String password = fb(row.get("password"), row.get("pass"), row.get("pwd"), row.get("login_password"));
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("id", fb(row.get("hid"), row.get("id")));
        source.put("name", fb(row.get("name"), row.get("mc"), row.get("title")));
        source.put("pt", pt);
        source.put("biz_category", trim(row.get("biz_category")));
        source.put("status", trim(row.get("status")));
        source.put("url", url);
        source.put(HUOYUAN_GOODS_COL, row.get(HUOYUAN_GOODS_COL));
        return new GatewayCfgPick(new GatewayCfg(url, token, username, password), source);
      }
      return null;
    } catch (Exception ex) {
      return null;
    }
  }

  private Map<String, ServiceConfig> loadServiceConfigs() {
    Map<String, ServiceConfig> out = defaultServiceConfigs();
    GatewayCfgPick pick = ensureSeedServiceConfigs();
    if (pick == null || pick.source() == null) {
      return out;
    }
    Map<String, ServiceConfig> fromGoods = parseHuoyuanServiceConfigs(pick.source().get(HUOYUAN_GOODS_COL));
    if (!fromGoods.isEmpty()) {
      out.putAll(fromGoods);
    }
    return out;
  }

  private GatewayCfgPick ensureSeedServiceConfigs() {
    GatewayCfgPick pick = loadCfgPick();
    if (pick == null || pick.source() == null) {
      return pick;
    }
    if (!hasHuoyuanColumn(HUOYUAN_GOODS_COL)) {
      return pick;
    }

    Map<String, ServiceConfig> current = parseHuoyuanServiceConfigs(pick.source().get(HUOYUAN_GOODS_COL));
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

    int hid = iv(pick.source().get("id"), 0);
    if (hid <= 0) {
      return pick;
    }

    Map<String, ServiceConfig> merged = defaultServiceConfigs();
    if (!current.isEmpty()) {
      merged.putAll(current);
    }

    String mergedJson = mergeHuoyuanConfigJson(pick.source().get(HUOYUAN_GOODS_COL), merged);
    yylwMap.update(
      "UPDATE " + TABLE_HUOYUAN + " SET " + HUOYUAN_GOODS_COL + "=? WHERE " + resolveHuoyuanIdColumn() + "=? LIMIT 1",
      mergedJson,
      hid
    );
    return loadCfgPick();
  }

  private String mergeHuoyuanConfigJson(Object source, Map<String, ServiceConfig> configs) {
    Map<String, Object> root = parseJsonMapQuietly(source);
    if (root.isEmpty()) {
      root = new LinkedHashMap<>();
    }

    Map<String, Object> normalized = new LinkedHashMap<>();
    Set<String> usedKeys = new LinkedHashSet<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      String key = preset.serviceKey();
      ServiceConfig cfg = configs.getOrDefault(
        key,
        new ServiceConfig(key, preset.serviceName(), round2(preset.price()), 1)
      );
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", fb(cfg.serviceName(), preset.serviceName()));
      item.put("price", round2(cfg.basePrice()));
      item.put("status", cfg.status() == 0 ? 0 : 1);
      normalized.put(key, item);
      usedKeys.add(key);
    }

    for (Map.Entry<String, ServiceConfig> entry : configs.entrySet()) {
      String key = normalizeYylwServiceKey(entry.getKey());
      if (key.isEmpty() || usedKeys.contains(key)) {
        continue;
      }
      ServiceConfig cfg = entry.getValue();
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("serviceName", fb(cfg.serviceName(), key));
      item.put("price", round2(cfg.basePrice()));
      item.put("status", cfg.status() == 0 ? 0 : 1);
      normalized.put(key, item);
    }

    root.remove(YYLW_CFG_JSON_KEY_ALT1);
    root.remove(YYLW_CFG_JSON_KEY_ALT2);
    root.put(YYLW_CFG_JSON_KEY, normalized);
    try {
      return objectMapper.writeValueAsString(root);
    } catch (Exception ignore) {
      return "{}";
    }
  }

  private String resolveHuoyuanIdColumn() {
    return hasHuoyuanColumn("hid") ? "hid" : "id";
  }

  private Map<String, ServiceConfig> defaultServiceConfigs() {
    Map<String, ServiceConfig> out = new LinkedHashMap<>();
    for (ServicePreset preset : SERVICE_PRESETS) {
      out.put(
        preset.serviceKey(),
        new ServiceConfig(preset.serviceKey(), preset.serviceName(), round2(preset.price()), 1)
      );
    }
    return out;
  }

  private Map<String, ServiceConfig> parseHuoyuanServiceConfigs(Object goodsConfig) {
    Map<String, Object> root = parseJsonMapQuietly(goodsConfig);
    if (root.isEmpty()) {
      return Map.of();
    }

    Object rawConfig = root.get(YYLW_CFG_JSON_KEY);
    if (rawConfig == null) rawConfig = root.get(YYLW_CFG_JSON_KEY_ALT1);
    if (rawConfig == null) rawConfig = root.get(YYLW_CFG_JSON_KEY_ALT2);
    if (rawConfig == null) {
      return Map.of();
    }

    Map<String, ServiceConfig> out = new LinkedHashMap<>();
    if (rawConfig instanceof Map<?, ?> configMap) {
      for (Map.Entry<?, ?> entry : configMap.entrySet()) {
        String key = normalizeYylwServiceKey(entry.getKey());
        if (key.isEmpty()) continue;
        ServicePreset preset = SERVICE_PRESET_MAP.get(key);
        BigDecimal defaultPrice = preset == null ? BigDecimal.ONE : preset.price();
        String defaultName = preset == null ? key : preset.serviceName();

        Map<String, Object> row = asMap(entry.getValue());
        if (row.isEmpty()) {
          BigDecimal price = round2(bd(entry.getValue(), defaultPrice));
          out.put(key, new ServiceConfig(key, defaultName, price, 1));
          continue;
        }

        String serviceName = fb(row.get("serviceName"), row.get("service_name"), row.get("title"), defaultName);
        BigDecimal price = round2(
          bd(
            row.containsKey("price")
              ? row.get("price")
              : (row.containsKey("basePrice") ? row.get("basePrice") : row.get("base_price")),
            defaultPrice
          )
        );
        int status = parseBinaryStatus(row.containsKey("status") ? row.get("status") : row.get("enabled"), 1);
        out.put(key, new ServiceConfig(key, serviceName, price, status));
      }
      return out;
    }

    if (rawConfig instanceof List<?> list) {
      for (Object item : list) {
        Map<String, Object> row = asMap(item);
        if (row.isEmpty()) continue;
        String key = normalizeYylwServiceKey(
          row.containsKey("serviceKey")
            ? row.get("serviceKey")
            : (row.containsKey("service_type") ? row.get("service_type") : row.get("serviceType"))
        );
        if (key.isEmpty()) continue;
        ServicePreset preset = SERVICE_PRESET_MAP.get(key);
        BigDecimal defaultPrice = preset == null ? BigDecimal.ONE : preset.price();
        String defaultName = preset == null ? key : preset.serviceName();
        String serviceName = fb(row.get("serviceName"), row.get("service_name"), row.get("title"), defaultName);
        BigDecimal price = round2(
          bd(
            row.containsKey("price")
              ? row.get("price")
              : (row.containsKey("basePrice") ? row.get("basePrice") : row.get("base_price")),
            defaultPrice
          )
        );
        int status = parseBinaryStatus(row.containsKey("status") ? row.get("status") : row.get("enabled"), 1);
        out.put(key, new ServiceConfig(key, serviceName, price, status));
      }
    }
    return out;
  }

  private Map<String, Object> parseJsonMapQuietly(Object source) {
    if (source instanceof Map<?, ?> map) {
      return asMap(map);
    }
    String text = trim(source);
    if (text.isEmpty()) {
      return new LinkedHashMap<>();
    }
    try {
      Object parsed = objectMapper.readValue(text, Map.class);
      return asMap(parsed);
    } catch (Exception ignore) {
      return new LinkedHashMap<>();
    }
  }

  private String normalizeYylwServiceKey(Object value) {
    String key = trim(value).toLowerCase(Locale.ROOT);
    if (key.isEmpty()) return "";
    if ("task_book".equals(key)) return "taskbook";
    if ("internship_report_3000".equals(key) || "internship_report_5000".equals(key)) {
      return "internship_report";
    }
    if ("reduceaigc".equals(key) || "reduce-aigc".equals(key)) return "reduce_aigc";
    return key;
  }

  private int parseBinaryStatus(Object value, int dft) {
    int status = iv(value, dft);
    return status == 0 ? 0 : 1;
  }

  private boolean hasHuoyuanColumn(String col) {
    try {
      Integer c = yylwMap.queryForObject(
        "SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME=? AND COLUMN_NAME=?",
        Integer.class,
        TABLE_HUOYUAN,
        col
      );
      return c != null && c > 0;
    } catch (Exception ex) {
      return false;
    }
  }

  private Map<String, Object> wrap(GatewayResp r) {
    Map<String, Object> out = new LinkedHashMap<>();
    if (r == null) return out;
    Object data = r.data();
    if (data instanceof Map<?, ?> map) {
      for (Map.Entry<?, ?> e : map.entrySet()) {
        if (e.getKey() == null) continue;
        out.put(String.valueOf(e.getKey()), e.getValue());
      }
    } else if (data != null) {
      out.put("data", data);
    }
    out.putIfAbsent("msg", r.msg());
    out.put("ok", r.ok());
    return out;
  }

  private String msg(GatewayResp r) {
    if (r == null) return "upstream_request_failed";
    return fb(r.msg(), r.raw() == null ? "" : r.raw().get("msg"), "upstream_request_failed");
  }

  private Map<String, Object> cp(Map<String, Object> source) {
    if (source == null) return new LinkedHashMap<>();
    return new LinkedHashMap<>(source);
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

  private String resolveDownloadContentType(HttpHeaders headers) {
    if (headers == null) return "application/octet-stream";
    String ct = trim(headers.getFirst(HttpHeaders.CONTENT_TYPE));
    if (ct.isEmpty()) return "application/octet-stream";
    int sep = ct.indexOf(';');
    return sep > 0 ? ct.substring(0, sep).trim() : ct;
  }

  private String resolveDownloadFileName(HttpHeaders headers, Map<String, Object> row, String taskId, String fileType) {
    String cd = headers == null ? "" : fb(headers.getFirst(HttpHeaders.CONTENT_DISPOSITION), headers.getFirst("content-disposition"));
    String parsed = parseFilenameFromDisposition(cd);
    if (!parsed.isEmpty()) return parsed;

    String title = trim(row.get("title"));
    if (title.isEmpty()) title = "yylw_" + (taskId.isEmpty() ? UUID.randomUUID() : taskId);
    String ext = switch (trim(fileType).toLowerCase(Locale.ROOT)) {
      case "ppt" -> ".pptx";
      default -> ".docx";
    };
    return safeFileName(title + ext);
  }

  private String parseFilenameFromDisposition(String disposition) {
    String cd = trim(disposition);
    if (cd.isEmpty()) return "";
    Matcher utf8 = Pattern.compile("filename\\*=UTF-8''([^;]+)", Pattern.CASE_INSENSITIVE).matcher(cd);
    if (utf8.find()) {
      try {
        return safeFileName(URLDecoder.decode(utf8.group(1), StandardCharsets.UTF_8));
      } catch (Exception ignore) {
        return safeFileName(utf8.group(1));
      }
    }
    Matcher plain = Pattern.compile("filename=\"?([^\";]+)\"?", Pattern.CASE_INSENSITIVE).matcher(cd);
    if (plain.find()) {
      return safeFileName(plain.group(1));
    }
    return "";
  }

  private String safeFileName(String source) {
    String name = trim(source);
    if (name.isEmpty()) return "download.docx";
    String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\r\\n]+", "_");
    return cleaned.isEmpty() ? "download.docx" : cleaned;
  }

  private int iv(Object value, int def) {
    if (value == null) return def;
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return def;
    }
  }

  private BigDecimal bd(Object value, BigDecimal def) {
    if (value == null) return def;
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return def;
    }
  }

  private String trim(Object value) { return value == null ? "" : String.valueOf(value).trim(); }

  private String fb(Object... values) {
    if (values == null) return "";
    for (Object v : values) {
      String s = trim(v);
      if (!s.isEmpty()) return s;
    }
    return "";
  }

  private BigDecimal round2(BigDecimal v) { return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP); }

  private String normalizePptPreviewUrl(GatewayCfg cfg, String templateId, String preview) {
    String out = trim(preview);
    if (!out.isEmpty()) {
      if (out.startsWith("/")) {
        out = yylwGateway.directUrl(cfg, out);
      } else if (!(out.startsWith("http://") || out.startsWith("https://"))) {
        out = yylwGateway.directUrl(cfg, "/" + out);
      }
    } else if (!trim(templateId).isEmpty()) {
      out = yylwGateway.directUrl(cfg, "/api/ppt/template-preview/" + enc(templateId) + ".jpg");
    }

    // Dev/local upstream URLs will trigger app auth on <img> requests; fallback to public upstream preview.
    if (isLocalHttpUrl(out) && !trim(templateId).isEmpty()) {
      return "https://uuwrite.com/api/ppt/template-preview/" + enc(templateId) + ".jpg";
    }
    return out;
  }

  private boolean isLocalHttpUrl(String url) {
    String u = trim(url).toLowerCase(Locale.ROOT);
    return u.startsWith("http://localhost") || u.startsWith("https://localhost") || u.startsWith("http://127.0.0.1") || u.startsWith("https://127.0.0.1") || u.startsWith("http://[::1]") || u.startsWith("https://[::1]");
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) throw new YylwBizEx(401, "unauthorized");
  }

  private void vd(MultipartFile file) {
    if (file == null || file.isEmpty()) throw new YylwBizEx(400, "file_required");
    String name = trim(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
    if (!(name.endsWith(".doc") || name.endsWith(".docx"))) throw new YylwBizEx(400, "only_doc_docx_supported");
  }

  private int uwc(Map<String, Object> payload, MultipartFile file) {
    int wc = iv(payload == null ? null : payload.get("word_count"), iv(payload == null ? null : payload.get("wordCount"), 0));
    if (wc > 0) return wc;
    return Math.max(1000, dwc(file));
  }

  private int dwc(MultipartFile file) {
    try {
      String name = trim(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
      if (name.endsWith(".docx")) return Math.max(100, countDocxWords(file.getBytes()));
      return Math.max(100, iv(file.getSize() / 4, 1000));
    } catch (Exception ignore) {
      return 1000;
    }
  }

  private int countDocxWords(byte[] bytes) {
    if (bytes == null || bytes.length == 0) return 0;
    String xml = extractDocxDocumentXml(bytes);
    if (xml.isEmpty()) return 0;
    StringBuilder plain = new StringBuilder();
    Matcher mt = DOCX_TEXT_PATTERN.matcher(xml);
    while (mt.find()) {
      plain.append(unescapeXml(mt.group(1)));
      plain.append(' ');
    }
    String txt = plain.toString();
    int chinese = 0;
    Matcher cm = CHINESE_PATTERN.matcher(txt);
    while (cm.find()) chinese++;
    int words = 0;
    Matcher wm = WORD_PATTERN.matcher(txt);
    while (wm.find()) words++;
    return chinese + words;
  }

  private String extractDocxDocumentXml(byte[] bytes) {
    try (ByteArrayInputStream bis = new ByteArrayInputStream(bytes); ZipInputStream zis = new ZipInputStream(bis, StandardCharsets.UTF_8); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
      ZipEntry e;
      while ((e = zis.getNextEntry()) != null) {
        if (!"word/document.xml".equals(e.getName())) continue;
        byte[] buf = new byte[4096];
        int n;
        while ((n = zis.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toString(StandardCharsets.UTF_8);
      }
      return "";
    } catch (Exception ignore) {
      return "";
    }
  }

  private String unescapeXml(String text) {
    String s = text == null ? "" : text;
    return s.replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&").replace("&quot;", "\"").replace("&apos;", "'");
  }

  private String js(Object obj) {
    try {
      return objectMapper.writeValueAsString(obj == null ? Collections.emptyMap() : obj);
    } catch (Exception ignore) {
      return "{}";
    }
  }

  private boolean isDoneStatus(String status) {
    String s = trim(status).toLowerCase(Locale.ROOT);
    return s.contains("done") || s.contains("success") || s.contains("completed") || s.contains("finish");
  }

  private String now() { return LocalDateTime.now().format(DT_FMT); }

  private Map<String, Object> orderOut(Map<String, Object> row) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", iv(row.get("id"), 0));
    out.put("uid", iv(row.get("uid"), 0));
    out.put("taskId", fb(row.get("task_id"), row.get("taskId")));
    out.put("taskType", fb(row.get("task_type"), row.get("taskType")));
    out.put("mode", fb(row.get("mode")));
    out.put("title", fb(row.get("title")));
    out.put("major", fb(row.get("major")));
    out.put("requirements", fb(row.get("requirements")));
    out.put("sourceFileName", fb(row.get("source_file_name"), row.get("sourceFileName")));
    out.put("productType", fb(row.get("product_type"), row.get("productType")));
    out.put("productName", fb(row.get("product_name"), row.get("productName")));
    out.put("wordCount", iv(row.get("word_count"), iv(row.get("wordCount"), 0)));
    out.put("basePrice", bd(row.get("base_price"), bd(row.get("basePrice"), BigDecimal.ZERO)));
    out.put("finalPrice", bd(row.get("final_price"), bd(row.get("finalPrice"), BigDecimal.ZERO)));
    out.put("status", fb(row.get("status")));
    out.put("progress", iv(row.get("progress"), 0));
    out.put("message", fb(row.get("message")));
    out.put("resultUrl", fb(row.get("result_url"), row.get("resultUrl")));
    out.put("createdAt", fb(row.get("created_at"), row.get("createdAt")));
    out.put("updatedAt", fb(row.get("updated_at"), row.get("updatedAt")));
    out.put("completedAt", fb(row.get("completed_at"), row.get("completedAt")));
    out.put("payloadJson", row.get("payload_json"));
    out.put("upstreamRaw", row.get("upstream_raw"));
    return out;
  }

  private record UserBal(BigDecimal rate, BigDecimal money) {}
  private record PriceMeta(BigDecimal basePrice, String serviceName, int status) {}
  private record ServicePreset(String serviceKey, String serviceName, BigDecimal price) {}
  private record ServiceConfig(String serviceKey, String serviceName, BigDecimal basePrice, int status) {}
  private record GatewayCfgPick(GatewayCfg cfg, Map<String, Object> source) {}
}













