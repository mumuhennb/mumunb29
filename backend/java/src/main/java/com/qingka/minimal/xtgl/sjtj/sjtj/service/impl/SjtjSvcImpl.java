package com.qingka.minimal.xtgl.sjtj.sjtj.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.xtgl.sjtj.sjtj.exception.SjtjBizEx;
import com.qingka.minimal.xtgl.sjtj.sjtj.service.SjtjSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("xtglSjtjSvc")
public class SjtjSvcImpl implements SjtjSvc {
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
  private static final ConcurrentHashMap<String, AiCacheEntry> AI_CACHE = new ConcurrentHashMap<>();

  private static final String STATUS_COMPLETED = "已完成";
  private static final String STATUS_ABNORMAL = "异常";
  private static final int DEFAULT_AI_CACHE_SECONDS = 3600;

  private static final List<String> INVALID_AMOUNT_STATUSES = List.of(
    "已取消",
    "退款",
    "已退款",
    "cancel",
    "cancelled",
    "refunded"
  );

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public SjtjSvcImpl(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @Override
  public Map<String, Object> getOverview(Integer currentUserId, boolean forceRefreshAi, String requestApiKey) {
    ensureSuperAdmin(currentUserId);

    TimeRangeSet timeRangeSet = buildTimeRangeSet();
    Map<String, Object> kpi = buildKpi(timeRangeSet);
    Map<String, Object> trend = buildTrend();
    Map<String, Object> status = buildStatusDistribution();
    List<Map<String, Object>> topPlatformList = buildTopPlatformList(timeRangeSet.last30Start(), timeRangeSet.tomorrowStart());
    List<Map<String, Object>> topClassList = buildTopClassList(timeRangeSet.last30Start(), timeRangeSet.tomorrowStart());
    Map<String, Object> ruleSuggestions = buildRuleSuggestions(timeRangeSet.last30Start());

    Map<String, Object> aiContext = buildAiContext(kpi, trend, topPlatformList, topClassList);
    Map<String, Object> aiResult = buildAiResult(currentUserId, forceRefreshAi, requestApiKey, aiContext);

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("kpi", kpi);
    payload.put("trend", trend);
    payload.put("status", status);
    payload.put("top_plat", topPlatformList);
    payload.put("top_class", topClassList);
    payload.put("rules", ruleSuggestions);
    payload.put("ai", aiResult);
    return payload;
  }

  private void ensureSuperAdmin(Integer currentUserId) {
    if (currentUserId == null || currentUserId <= 0) {
      throw new SjtjBizEx(401, "Unauthorized");
    }
    Long matched =
      jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM qingka_wangke_user_role ur
        INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
        WHERE ur.uid = ?
          AND r.status = 1
          AND r.enabled = 1
          AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
        """,
        Long.class,
        currentUserId
      );
    if (matched == null || matched <= 0L) {
      throw new SjtjBizEx(403, "No permission");
    }
  }

  private String notSuperUserSql(String uidExpr) {
    return "NOT EXISTS ("
      + "SELECT 1 FROM qingka_wangke_user_role ur "
      + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
      + "WHERE ur.uid = " + uidExpr + " "
      + "AND r.status = 1 AND r.enabled = 1 "
      + "AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER','SUPER')"
      + ")";
  }

  private TimeRangeSet buildTimeRangeSet() {
    LocalDate today = LocalDate.now();
    LocalDateTime todayStart = today.atStartOfDay();
    LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();

    LocalDate weekStartDate = today.with(java.time.DayOfWeek.MONDAY);
    LocalDateTime weekStart = weekStartDate.atStartOfDay();
    LocalDateTime nextWeekStart = weekStartDate.plusWeeks(1).atStartOfDay();

    LocalDate monthStartDate = today.withDayOfMonth(1);
    LocalDateTime monthStart = monthStartDate.atStartOfDay();
    LocalDateTime nextMonthStart = monthStartDate.plusMonths(1).atStartOfDay();

    LocalDate yearStartDate = today.withDayOfYear(1);
    LocalDateTime yearStart = yearStartDate.atStartOfDay();
    LocalDateTime nextYearStart = yearStartDate.plusYears(1).atStartOfDay();

    LocalDateTime last30Start = today.minusDays(29).atStartOfDay();

    return new TimeRangeSet(
      formatDateTime(todayStart),
      formatDateTime(tomorrowStart),
      formatDateTime(weekStart),
      formatDateTime(nextWeekStart),
      formatDateTime(monthStart),
      formatDateTime(nextMonthStart),
      formatDateTime(yearStart),
      formatDateTime(nextYearStart),
      formatDateTime(last30Start)
    );
  }

  private Map<String, Object> buildKpi(TimeRangeSet timeRangeSet) {
    Map<String, Object> kpi = new LinkedHashMap<>();
    kpi.put("day", buildPeriodStats(timeRangeSet.todayStart(), timeRangeSet.tomorrowStart()));
    kpi.put("week", buildPeriodStats(timeRangeSet.weekStart(), timeRangeSet.nextWeekStart()));
    kpi.put("month", buildPeriodStats(timeRangeSet.monthStart(), timeRangeSet.nextMonthStart()));
    kpi.put("year", buildPeriodStats(timeRangeSet.yearStart(), timeRangeSet.nextYearStart()));
    return kpi;
  }

  private Map<String, Object> buildPeriodStats(String startTime, String endTime) {
    long orderCount = queryLong(
      "SELECT COUNT(*) FROM qingka_wangke_order WHERE addtime >= ? AND addtime < ?",
      startTime,
      endTime
    );
    long completedCount = queryLong(
      "SELECT COUNT(*) FROM qingka_wangke_order WHERE status = ? AND addtime >= ? AND addtime < ?",
      STATUS_COMPLETED,
      startTime,
      endTime
    );

    String amountSql =
      "SELECT COALESCE(SUM(CAST(fees AS DECIMAL(12,2))),0) FROM qingka_wangke_order "
        + "WHERE status NOT IN (" + buildPlaceholderSegment(INVALID_AMOUNT_STATUSES.size()) + ") "
        + "AND addtime >= ? AND addtime < ?";
    List<Object> amountArgs = new ArrayList<>(INVALID_AMOUNT_STATUSES);
    amountArgs.add(startTime);
    amountArgs.add(endTime);
    BigDecimal amount = queryDecimal(amountSql, amountArgs.toArray());

    long newAgentCount = queryLong(
      "SELECT COUNT(*) FROM qingka_wangke_user u WHERE " + notSuperUserSql("u.uid") + " AND addtime >= ? AND addtime < ?",
      startTime,
      endTime
    );

    BigDecimal completionRate = BigDecimal.ZERO;
    if (orderCount > 0) {
      completionRate =
        BigDecimal.valueOf(completedCount)
          .multiply(BigDecimal.valueOf(100))
          .divide(BigDecimal.valueOf(orderCount), 1, RoundingMode.HALF_UP);
    }

    Map<String, Object> stats = new LinkedHashMap<>();
    stats.put("orders", orderCount);
    stats.put("amount", amount.setScale(2, RoundingMode.HALF_UP));
    stats.put("completed", completedCount);
    stats.put("completion_rate", completionRate);
    stats.put("new_agents", newAgentCount);
    return stats;
  }

  private Map<String, Object> buildTrend() {
    LocalDate today = LocalDate.now();
    LocalDate primaryStart = today.minusDays(29);
    LocalDate primaryEndExclusive = today.plusDays(1);

    String primaryStartText = formatDateTime(primaryStart.atStartOfDay());
    String primaryEndText = formatDateTime(primaryEndExclusive.atStartOfDay());
    long primaryOrders = queryLong(
      "SELECT COUNT(*) FROM qingka_wangke_order WHERE addtime >= ? AND addtime < ?",
      primaryStartText,
      primaryEndText
    );
    if (primaryOrders > 0) {
      return buildTrendByWindow(primaryStart, primaryEndExclusive);
    }

    LocalDate latestOrderDate = resolveLatestOrderDate();
    if (latestOrderDate != null) {
      LocalDate fallbackEndExclusive = latestOrderDate.plusDays(1);
      LocalDate fallbackStart = latestOrderDate.minusDays(29);
      if (!fallbackStart.equals(primaryStart) || !fallbackEndExclusive.equals(primaryEndExclusive)) {
        return buildTrendByWindow(fallbackStart, fallbackEndExclusive);
      }
    }

    return buildTrendByWindow(primaryStart, primaryEndExclusive);
  }

  private Map<String, Object> buildTrendByWindow(LocalDate windowStart, LocalDate windowEndExclusive) {
    String startTime = formatDateTime(windowStart.atStartOfDay());
    String endTime = formatDateTime(windowEndExclusive.atStartOfDay());

    String amountSql =
      "SELECT LEFT(addtime,10) day_key, COALESCE(SUM(CAST(fees AS DECIMAL(12,2))),0) amount_total "
        + "FROM qingka_wangke_order "
        + "WHERE status NOT IN (" + buildPlaceholderSegment(INVALID_AMOUNT_STATUSES.size()) + ") "
        + "AND addtime >= ? AND addtime < ? "
        + "GROUP BY LEFT(addtime,10) ORDER BY day_key ASC";
    List<Object> amountArgs = new ArrayList<>(INVALID_AMOUNT_STATUSES);
    amountArgs.add(startTime);
    amountArgs.add(endTime);
    List<Map<String, Object>> amountRows = jdbcTemplate.queryForList(amountSql, amountArgs.toArray());

    List<Map<String, Object>> countRows =
      jdbcTemplate.queryForList(
        "SELECT LEFT(addtime,10) day_key, COUNT(*) order_total "
          + "FROM qingka_wangke_order "
          + "WHERE addtime >= ? AND addtime < ? "
          + "GROUP BY LEFT(addtime,10) ORDER BY day_key ASC",
        startTime,
        endTime
      );

    Map<String, BigDecimal> amountByDay = new LinkedHashMap<>();
    for (Map<String, Object> row : amountRows) {
      amountByDay.put(text(row.get("day_key")), decimalValue(row.get("amount_total")));
    }
    Map<String, Long> countByDay = new LinkedHashMap<>();
    for (Map<String, Object> row : countRows) {
      countByDay.put(text(row.get("day_key")), longValue(row.get("order_total")));
    }

    List<String> days = new ArrayList<>();
    List<BigDecimal> amountSeries = new ArrayList<>();
    List<Long> countSeries = new ArrayList<>();
    for (int offset = 0; offset < 30; offset++) {
      LocalDate day = windowStart.plusDays(offset);
      String dayKey = day.toString();
      days.add(dayKey);
      amountSeries.add(amountByDay.getOrDefault(dayKey, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
      countSeries.add(countByDay.getOrDefault(dayKey, 0L));
    }

    Map<String, Object> trend = new LinkedHashMap<>();
    trend.put("days", days);
    trend.put("amount", amountSeries);
    trend.put("orders", countSeries);
    return trend;
  }

  private LocalDate resolveLatestOrderDate() {
    String latestDateText = jdbcTemplate.queryForObject(
      "SELECT MAX(LEFT(addtime,10)) FROM qingka_wangke_order WHERE addtime IS NOT NULL "
        + "AND LEFT(addtime,10) REGEXP '^[0-9]{4}-[0-9]{2}-[0-9]{2}$'",
      String.class
    );
    if (latestDateText == null || latestDateText.isBlank()) {
      return null;
    }
    try {
      return LocalDate.parse(latestDateText);
    } catch (Exception ignored) {
      return null;
    }
  }

  private Map<String, Object> buildStatusDistribution() {
    List<Map<String, Object>> statusRows =
      jdbcTemplate.queryForList(
        "SELECT status, COUNT(*) status_count FROM qingka_wangke_order GROUP BY status ORDER BY status_count DESC"
      );
    List<String> labels = new ArrayList<>();
    List<Long> counts = new ArrayList<>();
    for (Map<String, Object> row : statusRows) {
      labels.add(text(row.get("status")));
      counts.add(longValue(row.get("status_count")));
    }
    Map<String, Object> status = new LinkedHashMap<>();
    status.put("labels", labels);
    status.put("counts", counts);
    return status;
  }

  private List<Map<String, Object>> buildTopPlatformList(String startTime, String endTime) {
    String sql =
      "SELECT ptname, COALESCE(SUM(CAST(fees AS DECIMAL(12,2))),0) total_fee, COUNT(*) order_cnt "
        + "FROM qingka_wangke_order "
        + "WHERE status NOT IN (" + buildPlaceholderSegment(INVALID_AMOUNT_STATUSES.size()) + ") "
        + "AND addtime >= ? AND addtime < ? "
        + "GROUP BY ptname HAVING total_fee > 0 ORDER BY total_fee DESC LIMIT 10";
    List<Object> args = new ArrayList<>(INVALID_AMOUNT_STATUSES);
    args.add(startTime);
    args.add(endTime);
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args.toArray());

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("ptname", text(row.get("ptname")));
      item.put("total_fee", decimalValue(row.get("total_fee")).setScale(2, RoundingMode.HALF_UP));
      item.put("order_cnt", longValue(row.get("order_cnt")));
      list.add(item);
    }
    return list;
  }

  private List<Map<String, Object>> buildTopClassList(String startTime, String endTime) {
    List<Map<String, Object>> rows =
      jdbcTemplate.queryForList(
        "SELECT c.name class_name, COUNT(o.oid) order_count, "
          + "SUM(CASE WHEN o.status=? THEN 1 ELSE 0 END) completed_count, "
          + "SUM(CASE WHEN o.status<>? THEN 1 ELSE 0 END) processing_count "
          + "FROM qingka_wangke_class c "
          + "LEFT JOIN qingka_wangke_order o ON c.cid=o.cid AND o.addtime >= ? AND o.addtime < ? "
          + "WHERE c.status=1 GROUP BY c.cid HAVING order_count > 0 ORDER BY order_count DESC LIMIT 10",
        STATUS_COMPLETED,
        STATUS_COMPLETED,
        startTime,
        endTime
      );
    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      long orderCount = longValue(row.get("order_count"));
      long completedCount = longValue(row.get("completed_count"));
      long processingCount = longValue(row.get("processing_count"));
      BigDecimal completionRate = BigDecimal.ZERO;
      if (orderCount > 0) {
        completionRate =
          BigDecimal.valueOf(completedCount)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(orderCount), 1, RoundingMode.HALF_UP);
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("class_name", text(row.get("class_name")));
      item.put("order_count", orderCount);
      item.put("completed_count", completedCount);
      item.put("processing_count", processingCount);
      item.put("completion_rate", completionRate);
      list.add(item);
    }
    return list;
  }

  private Map<String, Object> buildRuleSuggestions(String last30Start) {
    List<Map<String, Object>> sourceSuggestions = new ArrayList<>();
    String recent7Start = formatDateTime(LocalDate.now().minusDays(6).atStartOfDay());
    List<Map<String, Object>> sourceRows =
      jdbcTemplate.queryForList(
        "SELECT o.hid, h.name huoyuan_name, COUNT(*) total_cnt, "
          + "SUM(CASE WHEN o.status=? THEN 1 ELSE 0 END) abnormal_cnt "
          + "FROM qingka_wangke_order o "
          + "LEFT JOIN qingka_wangke_huoyuan h ON h.hid=o.hid "
          + "WHERE o.addtime >= ? "
          + "GROUP BY o.hid HAVING COUNT(*) > 10 "
          + "ORDER BY (SUM(CASE WHEN o.status=? THEN 1 ELSE 0 END) / COUNT(*)) DESC LIMIT 5",
        STATUS_ABNORMAL,
        recent7Start,
        STATUS_ABNORMAL
      );
    for (Map<String, Object> row : sourceRows) {
      long totalCount = longValue(row.get("total_cnt"));
      long abnormalCount = longValue(row.get("abnormal_cnt"));
      BigDecimal abnormalRate = BigDecimal.ZERO;
      if (totalCount > 0) {
        abnormalRate =
          BigDecimal.valueOf(abnormalCount)
            .multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(totalCount), 1, RoundingMode.HALF_UP);
      }
      if (abnormalRate.compareTo(BigDecimal.valueOf(15)) < 0) {
        continue;
      }

      String sourceName = text(row.get("huoyuan_name"));
      if (sourceName.isBlank()) {
        sourceName = "货源ID:" + longValue(row.get("hid"));
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("title", sourceName + " 异常率偏高(" + abnormalRate + "%)");
      item.put("detail", "近7天总单量" + totalCount + "，异常单量" + abnormalCount + "。建议暂时停用或联系上游排查。");
      sourceSuggestions.add(item);
    }

    List<Map<String, Object>> productSuggestions = new ArrayList<>();
    List<Map<String, Object>> productRows =
      jdbcTemplate.queryForList(
        "SELECT c.cid, c.name product_name, c.price "
          + "FROM qingka_wangke_class c "
          + "LEFT JOIN qingka_wangke_order o ON o.cid=c.cid AND o.addtime >= ? "
          + "WHERE c.status=1 GROUP BY c.cid HAVING COUNT(o.oid)=0 ORDER BY c.addtime DESC LIMIT 5",
        last30Start
      );
    for (Map<String, Object> row : productRows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("title", "滞销商品: " + text(row.get("product_name")));
      item.put(
        "detail",
        "近30天无销量，售价 ¥" + decimalValue(row.get("price")).setScale(2, RoundingMode.HALF_UP) + "。建议优化标题、降价或下架。"
      );
      productSuggestions.add(item);
    }

    Map<String, Object> rules = new LinkedHashMap<>();
    rules.put("sources", sourceSuggestions);
    rules.put("products", productSuggestions);
    rules.put("categories", new ArrayList<>());
    return rules;
  }

  private Map<String, Object> buildAiContext(
    Map<String, Object> kpi,
    Map<String, Object> trend,
    List<Map<String, Object>> topPlatformList,
    List<Map<String, Object>> topClassList
  ) {
    List<?> amountSeries = (List<?>) trend.getOrDefault("amount", List.of());
    List<?> orderSeries = (List<?>) trend.getOrDefault("orders", List.of());
    BigDecimal totalAmount = BigDecimal.ZERO;
    long totalOrders = 0L;
    for (Object amount : amountSeries) {
      totalAmount = totalAmount.add(decimalValue(amount));
    }
    for (Object orderCount : orderSeries) {
      totalOrders += longValue(orderCount);
    }

    Map<String, Object> trendSummary = new LinkedHashMap<>();
    trendSummary.put("last_30_days_total_amount", totalAmount.setScale(2, RoundingMode.HALF_UP));
    trendSummary.put("last_30_days_total_orders", totalOrders);

    Map<String, Object> context = new LinkedHashMap<>();
    context.put("role", "管理员");
    context.put("kpi", kpi);
    context.put("trend_summary", trendSummary);
    context.put("top_platforms", topPlatformList.stream().limit(5).toList());
    context.put("top_classes", topClassList.stream().limit(5).toList());
    return context;
  }

  private Map<String, Object> buildAiResult(
    Integer currentUserId,
    boolean forceRefreshAi,
    String requestApiKey,
    Map<String, Object> aiContext
  ) {
    int aiCacheSeconds = getConfigInt("ai_deepseek_cache_time", DEFAULT_AI_CACHE_SECONDS, 60, 86400);
    String contextKey = contextCacheKey(currentUserId, aiContext);
    if (!forceRefreshAi) {
      AiCacheEntry cachedItem = AI_CACHE.get(contextKey);
      if (cachedItem != null && cachedItem.expireEpochSecond() > epochSecond()) {
        return cachedItem.payload();
      }
    }

    String apiKey = resolveApiKey(requestApiKey);
    if (apiKey.isBlank()) {
      return failedAiResult("未配置 DeepSeek Key");
    }

    Map<String, Object> result = callDeepSeek(apiKey, aiContext);
    if (Boolean.TRUE.equals(result.get("ok"))) {
      AI_CACHE.put(contextKey, new AiCacheEntry(result, epochSecond() + aiCacheSeconds));
    }
    return result;
  }

  private String resolveApiKey(String requestApiKey) {
    String overrideKey = trimToEmpty(requestApiKey);
    if (!overrideKey.isBlank()) {
      return overrideKey;
    }
    String configKey = trimToEmpty(getConfigValueByKey("ai_deepseek"));
    if (!configKey.isBlank()) {
      return configKey;
    }
    return trimToEmpty(System.getenv("DEEPSEEK_API_KEY"));
  }

  private Map<String, Object> callDeepSeek(String apiKey, Map<String, Object> context) {
    try {
      String deepSeekBaseUrl = trimToEmpty(getConfigValueByKey("ai_deepseek_base_url"));
      if (deepSeekBaseUrl.isBlank()) {
        deepSeekBaseUrl = "https://api.deepseek.com";
      }
      String deepSeekModel = trimToEmpty(getConfigValueByKey("ai_deepseek_model"));
      if (deepSeekModel.isBlank()) {
        deepSeekModel = "deepseek-chat";
      }
      int timeoutSeconds = getConfigInt("ai_deepseek_timeout", 60, 10, 180);

      String systemPrompt =
        "你是电商运营数据分析师。请基于输入数据输出 JSON。"
          + "必须包含 summary、highlights、risks、actions 四个字段。"
          + "actions 每项包含 title、priority、detail。不要输出 Markdown。";

      Map<String, Object> deepSeekRequestPayload = new LinkedHashMap<>();
      deepSeekRequestPayload.put("model", deepSeekModel);
      deepSeekRequestPayload.put(
        "messages",
        List.of(
          Map.of("role", "system", "content", systemPrompt),
          Map.of("role", "user", "content", objectMapper.writeValueAsString(context))
        )
      );
      deepSeekRequestPayload.put("temperature", 0.3);
      deepSeekRequestPayload.put("max_tokens", 1000);
      deepSeekRequestPayload.put("stream", false);

      HttpRequest deepSeekRequest =
        HttpRequest.newBuilder()
          .uri(URI.create(deepSeekBaseUrl + "/chat/completions"))
          .timeout(Duration.ofSeconds(timeoutSeconds))
          .header("Content-Type", "application/json")
          .header("Authorization", "Bearer " + apiKey)
          .POST(
            HttpRequest.BodyPublishers.ofString(
              objectMapper.writeValueAsString(deepSeekRequestPayload),
              StandardCharsets.UTF_8
            )
          )
          .build();

      HttpResponse<String> deepSeekResponse = HTTP_CLIENT.send(
        deepSeekRequest,
        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
      );
      if (deepSeekResponse.statusCode() != 200) {
        return failedAiResult("DeepSeek 请求失败，HTTP " + deepSeekResponse.statusCode());
      }

      Map<String, Object> root = objectMapper.readValue(deepSeekResponse.body(), new TypeReference<>() {});
      String content = extractAiContent(root);
      if (content.isBlank()) {
        return failedAiResult("DeepSeek 返回内容为空");
      }

      String cleanedContent = cleanMarkdownJson(content);
      Map<String, Object> aiData = objectMapper.readValue(cleanedContent, new TypeReference<>() {});

      Map<String, Object> result = new LinkedHashMap<>();
      result.put("ok", true);
      result.put("data", normalizeAiData(aiData));
      result.put("generated_at", formatDateTime(LocalDateTime.now()));
      return result;
    } catch (Exception exception) {
      return failedAiResult("DeepSeek 调用异常: " + exception.getMessage());
    }
  }

  private String extractAiContent(Map<String, Object> root) {
    Object choicesObject = root.get("choices");
    if (!(choicesObject instanceof List<?> choices) || choices.isEmpty()) {
      return "";
    }
    Object firstChoice = choices.get(0);
    if (!(firstChoice instanceof Map<?, ?> firstChoiceMap)) {
      return "";
    }
    Object messageObject = firstChoiceMap.get("message");
    if (!(messageObject instanceof Map<?, ?> messageMap)) {
      return "";
    }
    Object contentObject = messageMap.get("content");
    return contentObject == null ? "" : String.valueOf(contentObject);
  }

  private String cleanMarkdownJson(String content) {
    String trimmed = content.trim();
    if (trimmed.startsWith("```")) {
      int lineBreak = trimmed.indexOf('\n');
      if (lineBreak > -1) {
        trimmed = trimmed.substring(lineBreak + 1);
      }
      if (trimmed.endsWith("```")) {
        trimmed = trimmed.substring(0, trimmed.length() - 3);
      }
    }
    return trimmed.trim();
  }

  private Map<String, Object> normalizeAiData(Map<String, Object> aiData) {
    Map<String, Object> normalized = new LinkedHashMap<>();
    normalized.put("summary", text(aiData.get("summary")));
    normalized.put("highlights", listOfStrings(aiData.get("highlights")));
    normalized.put("risks", listOfStrings(aiData.get("risks")));

    List<Map<String, Object>> actions = new ArrayList<>();
    Object actionsObject = aiData.get("actions");
    if (actionsObject instanceof List<?> actionList) {
      for (Object action : actionList) {
        if (!(action instanceof Map<?, ?> actionMap)) {
          continue;
        }
        Map<String, Object> actionItem = new LinkedHashMap<>();
        actionItem.put("title", text(actionMap.get("title")));
        actionItem.put("priority", text(actionMap.get("priority")));
        actionItem.put("detail", text(actionMap.get("detail")));
        actions.add(actionItem);
      }
    }
    normalized.put("actions", actions);
    return normalized;
  }

  private Map<String, Object> failedAiResult(String errorMessage) {
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("ok", false);
    result.put("error", errorMessage);
    return result;
  }

  private String contextCacheKey(Integer uid, Map<String, Object> context) {
    try {
      return uid + ":" + objectMapper.writeValueAsString(context).hashCode();
    } catch (Exception exception) {
      return uid + ":fallback";
    }
  }

  private long queryLong(String sql, Object... args) {
    Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  private BigDecimal queryDecimal(String sql, Object... args) {
    BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
    return value == null ? BigDecimal.ZERO : value;
  }

  private String getConfigValueByKey(String key) {
    try {
      String sql =
        "SELECT COALESCE((SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),"
          + "(SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1))";
      return jdbcTemplate.queryForObject(sql, String.class, key, key);
    } catch (Exception ignored) {
      return "";
    }
  }

  private int getConfigInt(String key, int fallbackValue, int minValue, int maxValue) {
    return intValue(getConfigValueByKey(key), fallbackValue, minValue, maxValue);
  }

  private int intValue(String rawText, int fallbackValue, int minValue, int maxValue) {
    if (rawText == null || rawText.trim().isEmpty()) {
      return fallbackValue;
    }
    try {
      int parsedValue = Integer.parseInt(rawText.trim());
      return Math.min(Math.max(parsedValue, minValue), maxValue);
    } catch (Exception exception) {
      return fallbackValue;
    }
  }

  private long longValue(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Number number) {
      return number.longValue();
    }
    try {
      return Long.parseLong(String.valueOf(value).trim());
    } catch (Exception exception) {
      return 0L;
    }
  }

  private BigDecimal decimalValue(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal bigDecimal) {
      return bigDecimal;
    }
    if (value instanceof Number number) {
      return BigDecimal.valueOf(number.doubleValue());
    }
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception exception) {
      return BigDecimal.ZERO;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String trimToEmpty(String value) {
    return value == null ? "" : value.trim();
  }

  private List<String> listOfStrings(Object value) {
    List<String> list = new ArrayList<>();
    if (value instanceof List<?> rawList) {
      for (Object item : rawList) {
        String text = text(item);
        if (!text.isBlank()) {
          list.add(text);
        }
      }
    }
    return list;
  }

  private String buildPlaceholderSegment(int size) {
    if (size <= 0) {
      return "?";
    }
    return String.join(",", Collections.nCopies(size, "?"));
  }

  private long epochSecond() {
    return System.currentTimeMillis() / 1000L;
  }

  private String formatDateTime(LocalDateTime localDateTime) {
    return DATE_TIME_FORMATTER.format(localDateTime);
  }

  private record TimeRangeSet(
    String todayStart,
    String tomorrowStart,
    String weekStart,
    String nextWeekStart,
    String monthStart,
    String nextMonthStart,
    String yearStart,
    String nextYearStart,
    String last30Start
  ) {}

  private record AiCacheEntry(Map<String, Object> payload, long expireEpochSecond) {}
}
