
package com.qingka.minimal.wkgl.ljxd.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.wkgl.ljxd.dto.LegacyResult;
import com.qingka.minimal.wkgl.ljxd.dto.OrderBatchQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderClassListRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderCourseData;
import com.qingka.minimal.wkgl.ljxd.dto.OrderFavoriteToggleRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderProgressRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderRepairRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderSubmitItem;
import com.qingka.minimal.wkgl.ljxd.dto.OrderSubmitRequest;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderClassMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderHuoyuanMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderLogMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderMijiaMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderTradeMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderUserMapper;
import com.qingka.minimal.wkgl.ljxd.mapper.OrderZhiyaMapper;
import com.qingka.minimal.wkgl.ljxd.service.LjxdService;
import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGatewayRouter;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import com.qingka.minimal.wkgl.ljxd.support.ProgressNormalizeUtils;
import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class LjxdServiceImpl implements LjxdService {
  private static final BigDecimal MIN_RATE = new BigDecimal("0.1");
  private static final BigDecimal CHECK_PENALTY = new BigDecimal("0.05");
  private static final long CLASS_CACHE_TTL_MS = 120_000L;
  private static final long MIJIA_CACHE_TTL_MS = 30_000L;
  private static final long ZHIYA_CACHE_TTL_MS = 30_000L;
  private static final long FENLEI_CACHE_TTL_MS = 300_000L;
  private static final int QUERY_BATCH_PARALLEL = 6;
  private static final int COMMON_CLASS_MAX = 100;
  private static final int AI_MAX_LEN = 20_000;
  private static final int AI_TIMEOUT_SECONDS = 30;
  private static final String AUTO_DETECT_SCHOOL = "自动识别";

  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final HttpClient HTTP_CLIENT =
    HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

  private static final Set<String> PLATFORM_KEYWORDS = Set.of(
    "xxt", "chaoxing", "ykt", "zhihuishu", "mooc", "youxueyuan", "xuetang", "lanmo",
    "zjy", "u-campus", "erya", "fanya", "guokai", "icourse", "muke", "study", "platform"
  );

  private static final Pattern PASSWORD_PATTERN = Pattern.compile("^[A-Za-z0-9@#._!$%^&*\\-]{3,20}$");

  private final OrderClassMapper classMapper;
  private final OrderMijiaMapper mijiaMapper;
  private final OrderHuoyuanMapper huoyuanMapper;
  private final OrderTradeMapper tradeMapper;
  private final OrderUserMapper userMapper;
  private final OrderZhiyaMapper zhiyaMapper;
  private final OrderLogMapper logMapper;
  private final OrderGatewayRouter gatewayRouter;
  private final WangkeLogSvc wangkeLogSvc;
  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  private final Map<String, CacheBox<List<Map<String, Object>>>> classListCache = new ConcurrentHashMap<>();
  private final Map<Integer, CacheBox<Map<Integer, Map<String, Object>>>> mijiaCache = new ConcurrentHashMap<>();
  private final Map<Integer, CacheBox<Map<Integer, BigDecimal>>> zhiyaCache = new ConcurrentHashMap<>();
  private final Map<String, Boolean> userColumnExists = new ConcurrentHashMap<>();
  private volatile CacheBox<List<Map<String, Object>>> fenleiCache;

  public LjxdServiceImpl(
    OrderClassMapper classMapper,
    OrderMijiaMapper mijiaMapper,
    OrderHuoyuanMapper huoyuanMapper,
    OrderTradeMapper tradeMapper,
    OrderUserMapper userMapper,
    OrderZhiyaMapper zhiyaMapper,
    OrderLogMapper logMapper,
    OrderGatewayRouter gatewayRouter,
    WangkeLogSvc wangkeLogSvc,
    JdbcTemplate jdbcTemplate,
    ObjectMapper objectMapper
  ) {
    this.classMapper = classMapper;
    this.mijiaMapper = mijiaMapper;
    this.huoyuanMapper = huoyuanMapper;
    this.tradeMapper = tradeMapper;
    this.userMapper = userMapper;
    this.zhiyaMapper = zhiyaMapper;
    this.logMapper = logMapper;
    this.gatewayRouter = gatewayRouter;
    this.wangkeLogSvc = wangkeLogSvc;
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @Override
  public LegacyResult getClassList(Integer uid, OrderClassListRequest request) {
    Map<String, Object> user = getUser(uid);
    if (user == null) {
      return LegacyResult.fail("用户不存在");
    }
    String fenlei = request == null ? null : normalizeFenlei(request.getId());
    String keyword = request == null ? null : normalizeKeyword(request.getKeyword());
    int page = request == null ? 1 : normalizePage(request.getPage());
    int size = request == null ? 0 : normalizeSize(request.getSize());
    return LegacyResult.ok("获取成功", loadClassList(user, fenlei, keyword, page, size));
  }

  @Override
  public LegacyResult getFenleiList(Integer uid) {
    Map<String, Object> user = getUser(uid);
    if (user == null) {
      return LegacyResult.fail("用户不存在");
    }
    return LegacyResult.ok("获取成功", loadFenleiList());
  }

  @Override
  public LegacyResult getClassListForBatch(Integer uid) {
    Map<String, Object> user = getUser(uid);
    if (user == null) {
      return LegacyResult.fail("用户不存在");
    }
    return LegacyResult.ok("获取成功", loadClassList(user, null, null, 1, 0));
  }

  @Override
  public LegacyResult getCommonClassList(Integer uid, Integer limit) {
    Map<String, Object> user = getUser(uid);
    if (user == null) {
      return LegacyResult.fail("用户不存在");
    }
    int safeLimit = COMMON_CLASS_MAX;
    if (limit != null && limit > 0) {
      safeLimit = Math.min(Math.max(limit, 1), COMMON_CLASS_MAX);
    }

    List<Map<String, Object>> raw = tradeMapper.selectTopClassByUser(uid, safeLimit);
    if (raw == null || raw.isEmpty()) {
      return LegacyResult.ok("暂无常用项目", Collections.emptyList());
    }
    return LegacyResult.ok("获取成功", buildClassListView(user, raw));
  }

  @Override
  public LegacyResult getFavoriteCidList(Integer uid) {
    if (uid == null || uid <= 0) {
      return LegacyResult.fail("未登录");
    }
    if (!hasUserColumn("favorite")) {
      return LegacyResult.fail("当前数据库缺少 favorite 字段");
    }
    if (getUser(uid) == null) {
      return LegacyResult.fail("用户不存在");
    }
    return LegacyResult.ok("获取成功", new ArrayList<>(loadFavoriteCidSet(uid)));
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public LegacyResult toggleFavorite(Integer uid, OrderFavoriteToggleRequest request) {
    if (uid == null || uid <= 0) {
      return LegacyResult.fail("未登录");
    }
    if (request == null || request.getCid() == null || request.getCid() <= 0) {
      return LegacyResult.fail("请求参数错误");
    }
    if (!hasUserColumn("favorite")) {
      return LegacyResult.fail("当前数据库缺少 favorite 字段");
    }
    if (getUser(uid) == null) {
      return LegacyResult.fail("用户不存在");
    }

    int cid = request.getCid();
    LinkedHashSet<Integer> favorites = loadFavoriteCidSet(uid);
    boolean oldValue = favorites.contains(cid);
    boolean target = request.getFavorite() == null ? !oldValue : request.getFavorite();

    if (target) {
      Map<String, Object> classRow = classMapper.selectByCid(cid);
      if (classRow == null || OrderValueUtils.intVal(classRow.get("status")) != 1) {
        return LegacyResult.fail("商品不存在或已下架");
      }
    }

    if (target) {
      favorites.add(cid);
    } else {
      favorites.remove(cid);
    }

    if (target != oldValue && saveFavoriteCidSet(uid, favorites) <= 0) {
      return LegacyResult.fail("收藏状态更新失败");
    }
    if (target != oldValue) {
      classListCache.clear();
    }

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("cid", cid);
    data.put("favorite", favorites.contains(cid) ? 1 : 0);
    data.put("favorites", new ArrayList<>(favorites));
    return LegacyResult.ok(target ? "收藏成功" : "取消收藏成功", data);
  }

  @Override
  public LegacyResult queryCourses(Integer uid, OrderQueryRequest request) {
    if (request == null || request.getCid() == null) {
      return LegacyResult.fail("请求参数错误");
    }
    List<String> lines = splitLines(request.getUserinfo());
    if (lines.isEmpty()) {
      return LegacyResult.fail("账号信息不能为空");
    }

    QueryContext context = buildQueryContext(uid, request.getCid());
    if (context.error() != null) {
      return context.error();
    }

    if (hasUserColumn("ck1")) {
      userMapper.increaseCheckInputCount(uid, 1);
    }

    return runSingleCourseQuery(uid, context, lines.get(0), true, true);
  }

  @Override
  public LegacyResult queryCoursesBatch(Integer uid, OrderBatchQueryRequest request) {
    if (request == null || request.getCid() == null) {
      return LegacyResult.fail("请求参数错误");
    }
    List<String> lines = collectBatchLines(request);
    if (lines.isEmpty()) {
      return LegacyResult.fail("账号信息不能为空");
    }

    QueryContext context = buildQueryContext(uid, request.getCid());
    if (context.error() != null) {
      return context.error();
    }

    if (hasUserColumn("ck1")) {
      userMapper.increaseCheckInputCount(uid, lines.size());
    }

    int threadCount = Math.max(1, Math.min(Math.min(lines.size(), QUERY_BATCH_PARALLEL), 8));
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    List<CompletableFuture<LegacyResult>> futures = new ArrayList<>(lines.size());
    try {
      for (String line : lines) {
        futures.add(
          CompletableFuture.supplyAsync(() -> runSingleCourseQuery(uid, context, line, false, false), executor)
        );
      }
    } finally {
      executor.shutdown();
    }

    List<Map<String, Object>> rows = new ArrayList<>(lines.size());
    for (int i = 0; i < lines.size(); i++) {
      LegacyResult one;
      try {
        one = futures.get(i).join();
      } catch (Exception ex) {
        one = LegacyResult.fail("查课失败");
      }
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("code", one.getCode());
      row.put("msg", one.getMsg());
      row.put("data", one.getData());
      row.put("userinfo", lines.get(i));
      rows.add(row);

      AccountInfo account = parseAccount(lines.get(i));
      if (account != null) {
        String school = normalizeSchool(account.school());
        String className = OrderValueUtils.str(context.classRow().get("name"));
        String accountText = school + " " + account.user() + " " + account.pass();
        wangkeLogSvc.wlog(uid, "查课", className + "-查课信息：" + accountText, "0");
      }
    }

    wangkeLogSvc.wlog(uid, "本地查课率", context.rateText(), "0");
    return LegacyResult.ok("查课成功", rows);
  }

  @Override
  public LegacyResult aiRevise(Integer uid, String text) {
    Map<String, Object> user = getUser(uid);
    if (user == null) {
      return LegacyResult.fail("用户不存在");
    }

    String input = OrderValueUtils.str(text).trim();
    if (input.isEmpty()) {
      return LegacyResult.fail("待校准文本不能为空");
    }
    if (input.length() > AI_MAX_LEN) {
      return LegacyResult.fail("文本过长，请分段处理");
    }

    String apiKey = resolveDeepSeekApiKey();
    if (apiKey.isBlank()) {
      return LegacyResult.fail("未配置 DeepSeek Key");
    }

    try {
      String model = configValue("ai_deepseek_model", "deepseek-chat");
      int timeoutSeconds = configInt("ai_deepseek_timeout", AI_TIMEOUT_SECONDS, 8, 120);
      String baseUrl = configValue("ai_deepseek_base_url", "https://api.deepseek.com/v1");
      String normalizedBase = normalizeDeepSeekBaseUrl(baseUrl);

      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("model", model);
      payload.put(
        "messages",
        List.of(
          Map.of("role", "system", "content", buildAiRevisePrompt()),
          Map.of("role", "user", "content", "Normalize each account into one line:\n\n" + input)
        )
      );
      payload.put("temperature", 0.1);
      payload.put("stream", false);

      HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create(normalizedBase + "/chat/completions"))
        .timeout(Duration.ofSeconds(timeoutSeconds))
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer " + apiKey)
        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
        .build();

      HttpResponse<String> response = HTTP_CLIENT.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (response.statusCode() < 200 || response.statusCode() >= 300) {
        return LegacyResult.fail("智能校准接口异常，HTTP " + response.statusCode());
      }

      Map<String, Object> root = objectMapper.readValue(response.body(), MAP_TYPE);
      String content = extractDeepSeekContent(root);
      if (content.isBlank()) {
        return LegacyResult.fail("智能校准返回为空");
      }

      String finalText = postNormalizeAiText(content);
      if (finalText.isBlank()) {
        return LegacyResult.fail("校准结果为空");
      }
      return LegacyResult.ok("校准成功", finalText);
    } catch (Exception ex) {
      return LegacyResult.fail("智能校准失败：" + ex.getMessage());
    }
  }

  @Override
  @Transactional(rollbackFor = Exception.class)
  public LegacyResult addOrder(Integer uid, OrderSubmitRequest request) {
    if (request == null || request.getCid() == null) return LegacyResult.fail("请求参数错误");
    if (request.getData() == null || request.getData().isEmpty()) return LegacyResult.fail("提交数据不能为空");

    Map<String, Object> user = getUser(uid);
    if (user == null) return LegacyResult.fail("用户不存在");

    Map<String, Object> classRow = classMapper.selectByCid(request.getCid());
    if (classRow == null) return LegacyResult.fail("商品不存在");

    BigDecimal addprice = defaultRate(user.get("addprice"));
    if (addprice.compareTo(MIN_RATE) < 0) return LegacyResult.fail("用户费率异常");

    Map<String, Object> mijia = mijiaMapper.selectOne(uid, request.getCid());
    Map<Integer, BigDecimal> zhiyaMap = loadZhiyaDiscountMap(uid);
    BigDecimal zhiyaDiscount = pickZhiyaDiscount(zhiyaMap, classRow);
    PriceDecision priceDecision = decidePrice(classRow, addprice, mijia, zhiyaDiscount);
    BigDecimal unitPrice = priceDecision.price();
    if (unitPrice.compareTo(BigDecimal.ZERO) < 0) unitPrice = BigDecimal.ZERO;

    List<Map<String, Object>> rows = new ArrayList<>();
    for (OrderSubmitItem item : request.getData()) {
      if (item == null) continue;

      AccountInfo account = parseAccount(OrderValueUtils.str(item.getUserinfo()));
      if (account == null) return LegacyResult.fail("账号格式错误：" + OrderValueUtils.str(item.getUserinfo()));

      OrderCourseData courseData = item.getData();
      if (courseData == null || OrderValueUtils.isBlank(courseData.getId()) || OrderValueUtils.isBlank(courseData.getName())) {
        return LegacyResult.fail("课程信息不完整");
      }

      String ptname = OrderValueUtils.str(classRow.get("name"));
      String resolvedSchool = normalizeSchool(account.school());
      String resolvedUserName = normalizeUserName(item.getUserName());
      long dup = tradeMapper.countDuplicate(
        uid,
        ptname,
        resolvedSchool,
        account.user(),
        account.pass(),
        OrderValueUtils.str(courseData.getId()),
        OrderValueUtils.str(courseData.getName())
      );
      if (dup > 0) return LegacyResult.fail("存在重复订单");

      rows.add(buildInsertRow(uid, request, classRow, unitPrice, resolvedSchool, resolvedUserName, account, courseData));
    }

    if (rows.isEmpty()) return LegacyResult.fail("无可提交数据");

    BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(rows.size())).setScale(2, RoundingMode.HALF_UP);
    if (userMapper.decreaseMoneyIfEnough(uid, total) != 1) return LegacyResult.fail("余额不足");

    for (Map<String, Object> row : rows) {
      int insert = tradeMapper.insertOrder(row);
      if (insert != 1) throw new IllegalStateException("insert order failed");

      String logText = OrderValueUtils.str(classRow.get("name"))
        + " " + OrderValueUtils.str(row.get("user"))
        + " " + OrderValueUtils.str(row.get("pass"))
        + " " + OrderValueUtils.str(row.get("kcname"))
        + " \u6263\u9664" + unitPrice.toPlainString() + "\u79ef\u5206\uff01";
      wangkeLogSvc.wlog(uid, "添加任务", logText, "-" + unitPrice.toPlainString());
    }

    return LegacyResult.ok("提交成功，共" + rows.size() + "条，合计" + total.toPlainString() + "积分", null);
  }

  @Override
  public LegacyResult queryProgress(Integer uid, OrderProgressRequest request) {
    if (request == null || request.getOid() == null) return LegacyResult.fail("请求参数错误");
    Map<String, Object> order = tradeMapper.selectByOidAndUid(request.getOid(), uid);
    if (order == null) return LegacyResult.fail("订单不存在");
    Map<String, Object> huoyuan = huoyuanMapper.selectByHid(OrderValueUtils.str(order.get("hid")));
    if (huoyuan == null) return LegacyResult.fail("对接渠道不存在");

    OrderGateway gateway = gatewayRouter.resolve(OrderValueUtils.str(huoyuan.get("pt")));
    Map<String, Object> resp = gateway.queryProgress(huoyuan, order);
    LegacyResult out = adaptGatewayResult(resp);
    if (out.getCode() != 1) return out;

    Map<String, Object> data = null;
    if (out.getData() instanceof Map<?, ?> map) {
      @SuppressWarnings("unchecked")
      Map<String, Object> cast = (Map<String, Object>) map;
      data = cast;
    }
    if (data != null) {
      Map<String, Object> normalized = ProgressNormalizeUtils.normalizeForSync(data, order);
      String status = OrderValueUtils.str(normalized.get("status_text"));
      String process = OrderValueUtils.str(normalized.get("process"));
      String remarks = OrderValueUtils.str(normalized.get("remarks"));
      String cst = OrderValueUtils.str(normalized.get("courseStartTime"));
      String cet = OrderValueUtils.str(normalized.get("courseEndTime"));
      String est = OrderValueUtils.str(normalized.get("examStartTime"));
      String eet = OrderValueUtils.str(normalized.get("examEndTime"));
      String yid = OrderValueUtils.str(normalized.get("yid"));

      Map<String, Object> outData = new LinkedHashMap<>(data);
      outData.putAll(normalized);
      out.setData(outData);

      tradeMapper.updateProgress(uid, request.getOid(), status, process, remarks, cst, cet, est, eet, yid, OrderValueUtils.now());
    }
    return out;
  }

  @Override
  public LegacyResult repairOrder(Integer uid, OrderRepairRequest request) {
    if (request == null || request.getOid() == null) return LegacyResult.fail("请求参数错误");
    Map<String, Object> order = tradeMapper.selectByOidAndUid(request.getOid(), uid);
    if (order == null) return LegacyResult.fail("订单不存在");
    Map<String, Object> huoyuan = huoyuanMapper.selectByHid(OrderValueUtils.str(order.get("hid")));
    if (huoyuan == null) return LegacyResult.fail("对接渠道不存在");

    OrderGateway gateway = gatewayRouter.resolve(OrderValueUtils.str(huoyuan.get("pt")));
    Map<String, Object> resp = gateway.repairOrder(huoyuan, order);
    LegacyResult out = adaptGatewayResult(resp);
    if (out.getCode() == 1) {
      tradeMapper.increaseRepairCount(uid, request.getOid(), OrderValueUtils.now());
    }
    return out;
  }

  private PriceDecision decidePrice(
    Map<String, Object> classRow,
    BigDecimal addprice,
    Map<String, Object> mijia,
    BigDecimal zhiyaDiscount
  ) {
    BigDecimal basePrice = calculateBasePrice(classRow, addprice);
    BigDecimal price = basePrice;
    PriceSource source = PriceSource.NORMAL;

    BigDecimal mijiaPrice = calculateMijiaPrice(basePrice, mijia);
    BigDecimal zhiyaPrice = calculateZhiyaPrice(basePrice, zhiyaDiscount);

    boolean hasMijia = mijiaPrice != null;
    boolean hasZhiya = zhiyaPrice != null;
    if (hasMijia && hasZhiya) {
      if (mijiaPrice.compareTo(zhiyaPrice) <= 0) {
        price = mijiaPrice;
        source = PriceSource.MIJIA;
      } else {
        price = zhiyaPrice;
        source = PriceSource.ZHIYA;
      }
    } else if (hasMijia) {
      price = mijiaPrice;
      source = PriceSource.MIJIA;
    } else if (hasZhiya) {
      price = zhiyaPrice;
      source = PriceSource.ZHIYA;
    }

    BigDecimal suo = OrderValueUtils.dec(classRow.get("suo"));
    if (suo.compareTo(BigDecimal.ZERO) > 0) {
      return new PriceDecision(suo.setScale(2, RoundingMode.HALF_UP), PriceSource.NORMAL);
    }
    return new PriceDecision(price.setScale(2, RoundingMode.HALF_UP), source);
  }

  private BigDecimal calculateBasePrice(Map<String, Object> classRow, BigDecimal addprice) {
    BigDecimal rowPrice = OrderValueUtils.dec(classRow.get("price"));
    String yunsuan = OrderValueUtils.str(classRow.get("yunsuan"));
    BigDecimal base;
    if ("+".equals(yunsuan)) {
      base = rowPrice.add(addprice);
    } else {
      base = rowPrice.multiply(addprice);
    }
    if (base.compareTo(BigDecimal.ZERO) < 0) base = BigDecimal.ZERO;
    return base.setScale(2, RoundingMode.HALF_UP);
  }

  private BigDecimal calculateMijiaPrice(BigDecimal basePrice, Map<String, Object> mijia) {
    if (mijia == null) return null;

    int mode = OrderValueUtils.intVal(mijia.get("mode"));
    BigDecimal mjPrice = OrderValueUtils.dec(mijia.get("price"));
    BigDecimal out;
    switch (mode) {
      case 0 -> out = mjPrice;
      case 1 -> out = basePrice.add(mjPrice);
      case 2 -> out = basePrice.subtract(mjPrice);
      case 3 -> out = basePrice.multiply(mjPrice);
      case 4 -> {
        if (mjPrice.compareTo(BigDecimal.ZERO) == 0) {
          out = basePrice;
        } else {
          out = basePrice.divide(mjPrice, 8, RoundingMode.HALF_UP);
        }
      }
      case 5 -> out = basePrice.multiply(mjPrice).divide(new BigDecimal("100"), 8, RoundingMode.HALF_UP);
      default -> out = basePrice;
    }
    if (out.compareTo(BigDecimal.ZERO) < 0) out = BigDecimal.ZERO;
    return out.setScale(2, RoundingMode.HALF_UP);
  }

  private BigDecimal calculateZhiyaPrice(BigDecimal basePrice, BigDecimal discountRate) {
    if (discountRate == null) return null;
    if (discountRate.compareTo(BigDecimal.ZERO) <= 0) return null;
    BigDecimal out = basePrice.multiply(discountRate);
    if (out.compareTo(BigDecimal.ZERO) < 0) out = BigDecimal.ZERO;
    return out.setScale(2, RoundingMode.HALF_UP);
  }

  private String decorateClassName(String className, PriceSource source) {
    return switch (source) {
      case MIJIA -> "[密价]-" + className;
      case ZHIYA -> "[质押]-" + className;
      default -> className;
    };
  }

  private List<Map<String, Object>> loadFenleiList() {
    CacheBox<List<Map<String, Object>>> cache = fenleiCache;
    if (cache != null && !cache.expired()) return cache.value();

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : classMapper.selectActiveFenleiList()) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("id", OrderValueUtils.str(row.get("id")));
      out.put("name", OrderValueUtils.str(row.get("name")));
      out.put("sort", OrderValueUtils.intVal(row.get("sort")));
      out.put("topSort", OrderValueUtils.intVal(row.get("topSort")));
      out.put("tjxm", OrderValueUtils.intVal(row.get("tjxm")));
      out.put("tagsJson", OrderValueUtils.str(row.get("tagsJson")));
      list.add(out);
    }
    fenleiCache = new CacheBox<>(list, System.currentTimeMillis() + FENLEI_CACHE_TTL_MS);
    return list;
  }

  private List<Map<String, Object>> loadClassList(
    Map<String, Object> user,
    String fenlei,
    String keyword,
    int page,
    int size
  ) {
    int uid = OrderValueUtils.intVal(user.get("uid"));
    BigDecimal addprice = defaultRate(user.get("addprice"));
    int safePage = Math.max(1, page);
    int safeSize = Math.max(0, Math.min(size, 300));
    Integer limit = safeSize > 0 ? safeSize : null;
    Integer offset = safeSize > 0 ? (safePage - 1) * safeSize : null;
    String safeKeyword = normalizeKeyword(keyword);
    String key =
      uid + "|" + addprice.toPlainString() + "|" + (fenlei == null ? "all" : fenlei) + "|" + (safeKeyword == null ? "" : safeKeyword) + "|" + safePage + "|" + safeSize;

    CacheBox<List<Map<String, Object>>> cache = classListCache.get(key);
    if (cache != null && !cache.expired()) return cache.value();

    List<Map<String, Object>> sourceRows = classMapper.selectActiveList(fenlei, safeKeyword, offset, limit);
    List<Map<String, Object>> list = buildClassListView(user, sourceRows);

    classListCache.put(key, new CacheBox<>(list, System.currentTimeMillis() + CLASS_CACHE_TTL_MS));
    return list;
  }

  private List<Map<String, Object>> buildClassListView(
    Map<String, Object> user,
    List<Map<String, Object>> sourceRows
  ) {
    if (sourceRows == null || sourceRows.isEmpty()) return Collections.emptyList();

    int uid = OrderValueUtils.intVal(user.get("uid"));
    BigDecimal addprice = defaultRate(user.get("addprice"));
    Map<Integer, Map<String, Object>> mjMap = loadMijiaMap(uid);
    Map<Integer, BigDecimal> zhiyaMap = loadZhiyaDiscountMap(uid);
    Set<Integer> favorites = loadFavoriteCidSet(uid);

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : sourceRows) {
      int cid = OrderValueUtils.intVal(row.get("cid"));
      if (cid <= 0) continue;
      BigDecimal zhiyaDiscount = pickZhiyaDiscount(zhiyaMap, row);
      PriceDecision decision = decidePrice(row, addprice, mjMap.get(cid), zhiyaDiscount);
      BigDecimal price = decision.price();

      Map<String, Object> out = new LinkedHashMap<>();
      out.put("sort", OrderValueUtils.intVal(row.get("sort")));
      out.put("cid", cid);
      out.put("name", decorateClassName(OrderValueUtils.str(row.get("name")), decision.source()));
      out.put("noun", OrderValueUtils.str(row.get("noun")));
      out.put("price", price);
      out.put("priceSource", decision.source().name().toLowerCase(Locale.ROOT));
      out.put("content", OrderValueUtils.str(row.get("content")));
      out.put("status", OrderValueUtils.intVal(row.get("status")));
      out.put("miaoshua", "nana".equalsIgnoreCase(OrderValueUtils.str(row.get("docking"))) ? 1 : 0);
      out.put("fenlei", OrderValueUtils.str(row.get("fenlei")));
      out.put("fenleiName", OrderValueUtils.str(row.get("fenleiName")));
      out.put("nocheck", OrderValueUtils.intVal(row.get("nocheck")));
      out.put("gaimi", OrderValueUtils.intVal(row.get("gaimi")));
      out.put("zanting", OrderValueUtils.intVal(row.get("zanting")));
      out.put("rizhi", OrderValueUtils.intVal(row.get("rizhi")));
      out.put("fankui", OrderValueUtils.intVal(row.get("fankui")));
      out.put("youxian", OrderValueUtils.intVal(row.get("youxian")));
      out.put("qiehuanxiangmu", OrderValueUtils.intVal(row.get("qiehuanxiangmu")));
      out.put("zdyfskg", OrderValueUtils.intVal(row.get("zdyfskg")));
      out.put("zdysckg", OrderValueUtils.intVal(row.get("zdysckg")));
      out.put("kjxxkg", OrderValueUtils.intVal(row.get("kjxxkg")));
      out.put("shoudongjiaojuankg", OrderValueUtils.intVal(row.get("shoudongjiaojuankg")));
      out.put("anquanmoshikg", OrderValueUtils.intVal(row.get("anquanmoshikg")));
      out.put("zhsrzkg", OrderValueUtils.intVal(row.get("zhsrzkg")));
      out.put("favorite", favorites.contains(cid) ? 1 : 0);
      int orderCount = OrderValueUtils.intVal(row.get("orderCount"));
      if (orderCount > 0) {
        out.put("orderCount", orderCount);
      }
      list.add(out);
    }
    return list;
  }

  private Map<Integer, Map<String, Object>> loadMijiaMap(int uid) {
    CacheBox<Map<Integer, Map<String, Object>>> cache = mijiaCache.get(uid);
    if (cache != null && !cache.expired()) return cache.value();

    Map<Integer, Map<String, Object>> map = new LinkedHashMap<>();
    for (Map<String, Object> row : mijiaMapper.selectByUid(uid)) {
      map.put(OrderValueUtils.intVal(row.get("cid")), row);
    }
    mijiaCache.put(uid, new CacheBox<>(map, System.currentTimeMillis() + MIJIA_CACHE_TTL_MS));
    return map;
  }

  private Map<Integer, BigDecimal> loadZhiyaDiscountMap(int uid) {
    CacheBox<Map<Integer, BigDecimal>> cache = zhiyaCache.get(uid);
    if (cache != null && !cache.expired()) return cache.value();

    Map<Integer, BigDecimal> map = new LinkedHashMap<>();
    for (Map<String, Object> row : zhiyaMapper.selectActiveDiscountByUid(uid)) {
      int categoryId = OrderValueUtils.intVal(row.get("categoryId"));
      if (categoryId <= 0) continue;
      BigDecimal discount = OrderValueUtils.dec(row.get("discountRate"));
      if (discount.compareTo(BigDecimal.ZERO) <= 0) continue;
      map.put(categoryId, discount);
    }
    zhiyaCache.put(uid, new CacheBox<>(map, System.currentTimeMillis() + ZHIYA_CACHE_TTL_MS));
    return map;
  }

  private BigDecimal pickZhiyaDiscount(Map<Integer, BigDecimal> zhiyaMap, Map<String, Object> classRow) {
    if (zhiyaMap == null || zhiyaMap.isEmpty() || classRow == null) return null;
    int fenleiId = OrderValueUtils.intVal(classRow.get("fenlei"));
    if (fenleiId <= 0) return null;
    return zhiyaMap.get(fenleiId);
  }

  private String normalizeFenlei(String raw) {
    String value = OrderValueUtils.str(raw);
    return value.isEmpty() ? null : value;
  }

  private String normalizeKeyword(String raw) {
    String value = toSingleSpaces(raw);
    return value.isEmpty() ? null : value;
  }

  private int normalizePage(Integer raw) {
    if (raw == null || raw <= 0) return 1;
    return raw;
  }

  private int normalizeSize(Integer raw) {
    if (raw == null || raw <= 0) return 0;
    return Math.min(raw, 300);
  }

  private List<String> splitLines(String raw) {
    if (OrderValueUtils.isBlank(raw)) return List.of();
    String[] lines = raw.replace("\r\n", "\n").replace('\r', '\n').split("\n");
    List<String> out = new ArrayList<>();
    for (String line : lines) {
      String normalized = toSingleSpaces(line);
      if (!normalized.isEmpty()) out.add(normalized);
    }
    return out;
  }

  private List<String> collectBatchLines(OrderBatchQueryRequest request) {
    if (request == null) return List.of();
    List<String> out = new ArrayList<>();
    if (request.getUserinfos() != null) {
      for (String item : request.getUserinfos()) {
        String line = toSingleSpaces(item);
        if (!line.isEmpty()) out.add(line);
      }
    }
    if (!out.isEmpty()) return out;
    return splitLines(request.getUserinfo());
  }

  private AccountInfo parseAccount(String line) {
    String normalized = toSingleSpaces(line);
    if (normalized.isEmpty()) return null;
    String[] parts = normalized.split("\\s+");
    if (parts.length < 2) return null;

    String pass = parts[parts.length - 1];
    String user = parts[parts.length - 2];
    String school = "";
    if (parts.length > 2) {
      school = toSingleSpaces(String.join(" ", Arrays.asList(parts).subList(0, parts.length - 2)));
    }
    return new AccountInfo(school, user, pass, normalized);
  }

  private String normalizeSchool(String school) {
    String out = toSingleSpaces(school);
    return out.isBlank() ? AUTO_DETECT_SCHOOL : out;
  }

  private String normalizeUserName(String userName) {
    return toSingleSpaces(userName);
  }

  private String extractStudentName(Map<String, Object> resp) {
    if (resp == null || resp.isEmpty()) return "";
    String[] keys = { "userName", "studentName", "realName", "realname", "uname", "name" };
    for (String key : keys) {
      String val = toSingleSpaces(OrderValueUtils.str(resp.get(key)));
      if (!val.isEmpty()) return val;
    }
    Object dataObj = resp.get("data");
    if (dataObj instanceof Map<?, ?> dataMap) {
      for (String key : keys) {
        String val = toSingleSpaces(OrderValueUtils.str(dataMap.get(key)));
        if (!val.isEmpty()) return val;
      }
    }
    return "";
  }

  private QueryContext buildQueryContext(Integer uid, Integer cid) {
    Map<String, Object> user = getUser(uid);
    if (user == null) return new QueryContext(null, null, null, null, 0D, "", LegacyResult.fail("用户不存在"));

    Map<String, Object> classRow = classMapper.selectByCid(cid);
    if (classRow == null) return new QueryContext(null, null, null, null, 0D, "", LegacyResult.fail("商品不存在"));

    String hid = OrderValueUtils.str(classRow.get("queryplat"));
    if (OrderValueUtils.isBlank(hid)) hid = OrderValueUtils.str(classRow.get("docking"));
    Map<String, Object> huoyuan = huoyuanMapper.selectByHid(hid);
    if (huoyuan == null) return new QueryContext(null, null, null, null, 0D, "", LegacyResult.fail("查课渠道不存在"));

    double rate = handleCheckRateRisk(uid, user);
    if (rate < 0D) return new QueryContext(null, null, null, null, 0D, "", LegacyResult.fail("余额不足，请充值后重试"));
    if (isBalanceAbnormal(user)) return new QueryContext(null, null, null, null, 0D, "", LegacyResult.fail("余额数据异常"));

    OrderGateway gateway = gatewayRouter.resolve(OrderValueUtils.str(huoyuan.get("pt")));
    String rateText = String.format(Locale.ROOT, "%.2f%%", rate);
    return new QueryContext(user, classRow, huoyuan, gateway, rate, rateText, null);
  }

  private LegacyResult runSingleCourseQuery(Integer uid, QueryContext context, String line, boolean withRateLog, boolean withDetailLog) {
    AccountInfo account = parseAccount(line);
    if (account == null) return LegacyResult.fail("账号格式错误");
    String school = normalizeSchool(account.school());

    Map<String, Object> resp;
    try {
      resp = context.gateway().queryCourses(
        context.huoyuan(),
        context.classRow(),
        school,
        account.user(),
        account.pass()
      );
    } catch (Exception ex) {
      return LegacyResult.fail("查课失败：" + ex.getMessage());
    }

    if (resp == null) {
      resp = new LinkedHashMap<>();
      resp.put("code", -1);
      resp.put("msg", "上游返回为空");
    }

    Map<String, Object> wrapped = new LinkedHashMap<>(resp);
    wrapped.put("userinfo", account.raw());
    wrapped.put("school", school);
    wrapped.put("username", account.user());
    String studentName = extractStudentName(resp);
    if (!studentName.isBlank()) {
      wrapped.put("userName", studentName);
      wrapped.put("name", studentName);
    }

    if (withDetailLog) {
      String className = OrderValueUtils.str(context.classRow().get("name"));
      String accountText = school + " " + account.user() + " " + account.pass();
      wangkeLogSvc.wlog(uid, "查课", className + "-查课信息：" + accountText, "0");
    }
    if (withRateLog) {
      wangkeLogSvc.wlog(uid, "本地查课率", context.rateText(), "0");
    }

    return rewriteQueryResult(adaptGatewayResult(wrapped));
  }

  private LegacyResult rewriteQueryResult(LegacyResult source) {
    if (source == null) return LegacyResult.fail("查课失败");

    String msg = OrderValueUtils.str(source.getMsg());
    String lower = msg.toLowerCase(Locale.ROOT);
    if ("UPSTREAM_STUDY_HOURS_LT_10".equals(msg)) return new LegacyResult(0, "对接站点学时低于10，暂不支持查课", null);
    if ("BALANCE_LT_10".equals(msg) || (lower.contains("balance") && lower.contains("less than"))) {
      return new LegacyResult(0, "对接站点余额不足", null);
    }
    if ("ACCOUNT_OR_PASSWORD_ERROR".equals(msg) || "INFO_ERROR_OR_RETRY".equals(msg)) {
      return new LegacyResult(0, "账号或密码错误", null);
    }
    return source;
  }

  private String resolveDeepSeekApiKey() {
    String configApiKey = trimToEmpty(queryConfigValue("ai_deepseek"));
    if (!configApiKey.isBlank()) return configApiKey;
    return trimToEmpty(System.getenv("DEEPSEEK_API_KEY"));
  }

  private String normalizeDeepSeekBaseUrl(String baseUrl) {
    String text = trimToEmpty(baseUrl);
    if (text.isBlank()) return "https://api.deepseek.com/v1";
    String out = text.endsWith("/") ? text.substring(0, text.length() - 1) : text;
    if (!out.endsWith("/v1")) out = out + "/v1";
    return out;
  }

  private String buildAiRevisePrompt() {
    return "Normalize mixed account lines into one account per line."
      + " Output format: optional school + account + password."
      + " Keep leading zeros in passwords."
      + " Return plain text only.";
  }

  private String extractDeepSeekContent(Map<String, Object> rootPayload) {
    Object choicesObject = rootPayload.get("choices");
    if (!(choicesObject instanceof List<?> choices) || choices.isEmpty()) return "";
    Object firstChoice = choices.get(0);
    if (!(firstChoice instanceof Map<?, ?> choiceMap)) return "";
    Object messageObject = choiceMap.get("message");
    if (!(messageObject instanceof Map<?, ?> messageMap)) return "";
    Object contentObject = messageMap.get("content");
    return contentObject == null ? "" : String.valueOf(contentObject).trim();
  }

  private String postNormalizeAiText(String text) {
    List<String> lines = splitLines(text);
    if (lines.isEmpty()) return "";

    List<String> cleaned = new ArrayList<>();
    for (String line : lines) {
      String normalized = toSingleSpaces(stripLeadingBulletsAndLabels(convertCnPunct(line)));
      if (!normalized.isEmpty()) cleaned.add(normalized);
    }
    cleaned = normalizeJoiningAlonePasswordLines(cleaned);

    LinkedHashSet<String> out = new LinkedHashSet<>();
    for (String line : cleaned) {
      AccountInfo parsed = parseAccount(line);
      if (parsed == null) {
        out.add(line);
      } else {
        List<String> parts = new ArrayList<>();
        if (!parsed.school().isBlank()) parts.add(parsed.school());
        parts.add(parsed.user());
        if (!parsed.pass().isBlank()) parts.add(parsed.pass());
        out.add(toSingleSpaces(String.join(" ", parts)));
      }
    }
    return String.join("\n", out);
  }

  private List<String> normalizeJoiningAlonePasswordLines(List<String> lines) {
    if (lines == null || lines.isEmpty()) return Collections.emptyList();
    List<String> out = new ArrayList<>();
    for (String rawLine : lines) {
      String line = toSingleSpaces(rawLine);
      if (line.isEmpty()) continue;

      if (looksLikePassword(line) && !line.matches(".*[A-Za-z\\u4e00-\\u9fa5].*") && !out.isEmpty()) {
        String prev = out.get(out.size() - 1);
        AccountInfo prevParsed = parseAccount(prev);
        if (prevParsed != null && prevParsed.pass().isBlank()) {
          out.set(out.size() - 1, toSingleSpaces(prev + " " + line));
          continue;
        }
      }
      out.add(line);
    }
    return out;
  }

  private String convertCnPunct(String text) {
    return OrderValueUtils.str(text)
      .replace('\uFF0C', ',')
      .replace('\u3002', '.')
      .replace('\uFF01', '!')
      .replace('\uFF1F', '?')
      .replace('\uFF1B', ';')
      .replace('\uFF1A', ':')
      .replace('\u201C', '"')
      .replace('\u201D', '"')
      .replace('\u2018', '\'')
      .replace('\u2019', '\'')
      .replace('\uFF08', '(')
      .replace('\uFF09', ')')
      .replace('\u3010', '[')
      .replace('\u3011', ']');
  }

  private String stripLeadingBulletsAndLabels(String line) {
    String out = OrderValueUtils.str(line);
    out = out.replaceAll("^\\s*(?:\\d+[\\.?:?\\-]|[-*????????])+\\s*", "");
    out = out.replaceAll("(?iu)\\b(school|account|username|password|pass|pwd)\\s*[:?\\-]?\\s*", " ");
    return out;
  }

  private String toSingleSpaces(String text) {
    return OrderValueUtils.str(text).replace('\u3000', ' ').replaceAll("[ \\t]+", " ").trim();
  }

  private boolean looksLikePassword(String text) {
    String value = OrderValueUtils.str(text);
    return PASSWORD_PATTERN.matcher(value).matches();
  }

  private String queryConfigValue(String key) {
    try {
      String sql =
        "SELECT COALESCE((SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),"
          + "(SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1))";
      String value = jdbcTemplate.queryForObject(sql, String.class, key, key);
      return value == null ? "" : value;
    } catch (Exception ignored) {
      return "";
    }
  }

  private String configValue(String key, String fallback) {
    String value = trimToEmpty(queryConfigValue(key));
    return value.isBlank() ? fallback : value;
  }

  private int configInt(String key, int fallback, int min, int max) {
    String value = trimToEmpty(queryConfigValue(key));
    if (value.isBlank()) return fallback;
    try {
      int parsed = Integer.parseInt(value);
      return Math.max(min, Math.min(max, parsed));
    } catch (Exception ignored) {
      return fallback;
    }
  }

  private String trimToEmpty(String value) {
    return value == null ? "" : value.trim();
  }

  private LegacyResult adaptGatewayResult(Map<String, Object> resp) {
    if (resp == null || resp.isEmpty()) return LegacyResult.fail("操作失败");

    int code = OrderValueUtils.successCode(resp.get("code")) ? 1 : -1;
    String msg = OrderValueUtils.str(resp.get("msg"));
    if (OrderValueUtils.isBlank(msg)) msg = code == 1 ? "成功" : "失败";

    Object data = resp.get("data");
    Map<String, Object> extra = new LinkedHashMap<>(resp);
    extra.remove("code");
    extra.remove("msg");
    extra.remove("data");

    if (!extra.isEmpty()) {
      if (data instanceof Map<?, ?> mapData) {
        Map<String, Object> merged = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : mapData.entrySet()) {
          if (entry.getKey() != null) merged.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        merged.putAll(extra);
        data = merged;
      } else {
        Map<String, Object> wrapped = new LinkedHashMap<>();
        wrapped.put("data", data);
        wrapped.putAll(extra);
        data = wrapped;
      }
    } else if (data == null) {
      data = new LinkedHashMap<String, Object>();
    }

    return new LegacyResult(code, msg, data);
  }

  private BigDecimal defaultRate(Object value) {
    BigDecimal rate = OrderValueUtils.dec(value);
    return rate.compareTo(BigDecimal.ZERO) > 0 ? rate : BigDecimal.ONE;
  }

  private Map<String, Object> getUser(Integer uid) {
    return userMapper.selectUserForTrade(uid);
  }

  private LinkedHashSet<Integer> loadFavoriteCidSet(Integer uid) {
    LinkedHashSet<Integer> out = new LinkedHashSet<>();
    if (uid == null || uid <= 0) return out;
    if (!hasUserColumn("favorite")) return out;
    try {
      Map<String, Object> row = userMapper.selectFavoriteByUid(uid);
      if (row == null) return out;
      return parseFavoriteRaw(row.get("favorite"));
    } catch (Exception ignored) {
      return out;
    }
  }

  private int saveFavoriteCidSet(Integer uid, Set<Integer> favorites) {
    if (uid == null || uid <= 0) return 0;
    if (!hasUserColumn("favorite")) return 0;
    try {
      if (favorites == null || favorites.isEmpty()) {
        return userMapper.updateFavoriteByUid(uid, "");
      }

      List<String> items = new ArrayList<>();
      for (Integer cid : favorites) {
        int value = OrderValueUtils.intVal(cid);
        if (value <= 0) continue;
        items.add(String.valueOf(value));
      }
      if (items.isEmpty()) {
        return userMapper.updateFavoriteByUid(uid, "");
      }
      return userMapper.updateFavoriteByUid(uid, String.join(",", items));
    } catch (Exception ignored) {
      return 0;
    }
  }

  private LinkedHashSet<Integer> parseFavoriteRaw(Object raw) {
    LinkedHashSet<Integer> out = new LinkedHashSet<>();
    if (raw == null) return out;

    if (raw instanceof List<?> list) {
      for (Object item : list) addFavoriteCid(out, item);
      return out;
    }
    if (raw instanceof Set<?> set) {
      for (Object item : set) addFavoriteCid(out, item);
      return out;
    }
    if (raw instanceof Number) {
      addFavoriteCid(out, raw);
      return out;
    }

    String text = trimToEmpty(String.valueOf(raw));
    if (text.isEmpty()) return out;
    if (text.startsWith("[") && text.endsWith("]")) {
      try {
        Object parsed = objectMapper.readValue(text, Object.class);
        if (parsed instanceof List<?> jsonList) {
          for (Object item : jsonList) addFavoriteCid(out, item);
          return out;
        }
      } catch (Exception ignored) {
        // fallback to delimiter split
      }
    }
    String[] parts = text.split("[,，\\s]+");
    for (String part : parts) addFavoriteCid(out, part);
    return out;
  }

  private void addFavoriteCid(Set<Integer> out, Object raw) {
    int cid = OrderValueUtils.intVal(raw);
    if (cid > 0) out.add(cid);
  }

  private boolean hasUserColumn(String column) {
    return userColumnExists.computeIfAbsent(column, key -> {
      Long count = userMapper.countColumn(key);
      return count != null && count > 0;
    });
  }

  private boolean isBalanceAbnormal(Map<String, Object> user) {
    BigDecimal money = OrderValueUtils.dec(user.get("money"));
    BigDecimal totalRecharge = OrderValueUtils.dec(user.get("zcz"));
    if (totalRecharge.compareTo(BigDecimal.ZERO) <= 0) return false;
    return money.compareTo(totalRecharge) > 0;
  }

  private double handleCheckRateRisk(Integer uid, Map<String, Object> user) {
    Map<String, Object> stats = logMapper.selectOrderRateStats(uid);
    long taskCount = stats == null ? 0L : OrderValueUtils.longVal(stats.get("task_cnt"));
    long checkCount = stats == null ? 0L : OrderValueUtils.longVal(stats.get("check_cnt"));
    double rate = checkCount > 0 ? (taskCount * 100.0 / checkCount) : 0.0;

    if (rate < 30.0) {
      int ok = userMapper.decreaseMoneyIfEnough(uid, CHECK_PENALTY);
      if (ok != 1) return -1D;
      wangkeLogSvc.wlog(
        uid,
        "扣费操作",
        "因下单比率低于30%扣除费用 " + CHECK_PENALTY.toPlainString(),
        "-" + CHECK_PENALTY.toPlainString()
      );
      Map<String, Object> latest = getUser(uid);
      if (latest != null) user.putAll(latest);
    }
    return rate;
  }

  private Map<String, Object> buildInsertRow(
    Integer uid,
    OrderSubmitRequest request,
    Map<String, Object> classRow,
    BigDecimal unitPrice,
    String school,
    String userName,
    AccountInfo account,
    OrderCourseData courseData
  ) {
    String now = OrderValueUtils.now();
    String docking = OrderValueUtils.str(classRow.get("docking"));
    int xiuxi = normalizeXiuxiValue(request.getXiuxi());

    Map<String, Object> row = new LinkedHashMap<>();
    row.put("uid", uid);
    row.put("cid", OrderValueUtils.intVal(classRow.get("cid")));
    row.put("fenlei", OrderValueUtils.intVal(classRow.get("fenlei")));
    row.put("hid", OrderValueUtils.intVal(classRow.get("docking")));
    row.put("yid", "");
    row.put("noun", OrderValueUtils.str(classRow.get("noun")));
    row.put("ptname", OrderValueUtils.str(classRow.get("name")));
    row.put("school", school);
    row.put("name", userName);
    row.put("user", account.user());
    row.put("pass", account.pass());
    row.put("phone", "");
    row.put("kcname", OrderValueUtils.str(courseData.getName()));
    row.put("kcid", OrderValueUtils.str(courseData.getId()));
    row.put("status", "pending");
    row.put("dockstatus", "0".equals(docking) ? "99" : "0");
    row.put("process", "");
    row.put("remarks", "");
    row.put("jindutiao", "");
    row.put("fees", unitPrice.toPlainString());
    row.put("addtime", now);
    row.put("uptime", now);
    row.put("bsnum", "0");
    row.put("shichang", OrderValueUtils.str(request.getShichang()));
    row.put("score", OrderValueUtils.str(request.getScore()));
    row.put("xiuxi", xiuxi);
    row.put("ip", wangkeLogSvc.resolveClientIp(currentRequest()));
    row.put("courseStartTime", "");
    row.put("courseEndTime", OrderValueUtils.str(courseData.getKcjs()));
    row.put("examStartTime", "");
    row.put("chapterCount", "");
    row.put("unfinishedChapterCount", "");
    row.put("cookie", "");
    row.put("examEndTime", "");
    row.put("dlip", "");
    row.put("dakatime", "");
    row.put("leixing", "");
    row.put("jiaojuan", normalizeToggleValue(request.getJiaojuan()));
    row.put("anquan", normalizeToggleValue(request.getAnquan()));
    row.put("wuchake", OrderValueUtils.intVal(classRow.get("nocheck")) == 1 ? "1" : "0");
    return row;
  }

  private String normalizeToggleValue(String raw) {
    String value = OrderValueUtils.str(raw).trim().toLowerCase(Locale.ROOT);
    return ("1".equals(value) || "true".equals(value)) ? "true" : "";
  }

  private int normalizeXiuxiValue(String raw) {
    int value = OrderValueUtils.intVal(raw);
    if (value <= 0) return 0;
    if (value < 10) return 10;
    return Math.min(value, 300);
  }

  private HttpServletRequest currentRequest() {
    try {
      RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
      if (attrs instanceof ServletRequestAttributes sra) {
        return sra.getRequest();
      }
    } catch (Exception ignored) {
      // no request context
    }
    return null;
  }

  private enum PriceSource {
    NORMAL,
    MIJIA,
    ZHIYA
  }

  private record PriceDecision(BigDecimal price, PriceSource source) {}

  private record AccountInfo(String school, String user, String pass, String raw) {}

  private record QueryContext(
    Map<String, Object> user,
    Map<String, Object> classRow,
    Map<String, Object> huoyuan,
    OrderGateway gateway,
    double rate,
    String rateText,
    LegacyResult error
  ) {}

  private record CacheBox<T>(T value, long expireAt) {
    boolean expired() {
      return System.currentTimeMillis() > expireAt;
    }
  }
}
