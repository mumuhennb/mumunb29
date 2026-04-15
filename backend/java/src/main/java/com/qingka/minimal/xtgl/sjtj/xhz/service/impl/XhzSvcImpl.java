package com.qingka.minimal.xtgl.sjtj.xhz.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.xtgl.sjtj.xhz.exception.XhzBizEx;
import com.qingka.minimal.xtgl.sjtj.xhz.service.XhzSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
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
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("xtglSjtjXhzSvc")
public class XhzSvcImpl implements XhzSvc {
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
  private static final ConcurrentHashMap<String, AiCacheEntry> AI_CACHE = new ConcurrentHashMap<>();

  private static final int DEFAULT_LOG_DAYS = 7;
  private static final int DEFAULT_TOP_CATEGORY_DAYS = 30;
  private static final int DEFAULT_AI_CACHE_SECONDS = 3600;
  private static final int MAX_RISK_SCAN_USERS = 100;

  private static final BigDecimal DEFAULT_RISK_BALANCE_THRESHOLD = BigDecimal.valueOf(10);
  private static final BigDecimal DEFAULT_RISK_RECHARGE_THRESHOLD = BigDecimal.valueOf(100);
  private static final BigDecimal DEFAULT_RECHARGE_AMPLIFICATION = BigDecimal.valueOf(1.2);
  private static final BigDecimal DEFAULT_ALLOWANCE_AMOUNT = BigDecimal.valueOf(50);
  private static final BigDecimal DEFAULT_LOW_CONSUMPTION_RECHARGE_THRESHOLD = BigDecimal.valueOf(200);
  private static final BigDecimal DEFAULT_LOW_CONSUMPTION_RATIO = BigDecimal.valueOf(0.1);
  private static final BigDecimal DEFAULT_OVERSPEND_ALLOWANCE = BigDecimal.valueOf(100);

  private static final List<String> INVALID_ORDER_STATUSES = List.of(
    "已取消",
    "退款",
    "已退款",
    "cancel",
    "cancelled",
    "refunded"
  );

  private final JdbcTemplate jdbcTemplate;
  private final ObjectMapper objectMapper;

  public XhzSvcImpl(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
    this.jdbcTemplate = jdbcTemplate;
    this.objectMapper = objectMapper;
  }

  @Override
  public Map<String, Object> getOverview(Integer currentUserId, boolean forceRefreshAi, String requestApiKey) {
    ensureSuperAdmin(currentUserId);

    int logDays = getConfigInt("sjtjxhz_log_days", DEFAULT_LOG_DAYS, 3, 30);
    int aiCacheSeconds = getConfigInt("ai_deepseek_cache_time", DEFAULT_AI_CACHE_SECONDS, 60, 86400);

    Map<String, Object> financeSummary = buildFinanceSummary();
    Map<String, Object> conversionFunnel = buildConversionFunnel(logDays);
    List<Map<String, Object>> levelDistribution = buildLevelDistribution();
    List<Map<String, Object>> topCategorySales = buildTopCategorySales(DEFAULT_TOP_CATEGORY_DAYS);
    Map<String, Object> riskAudit = buildRiskAudit();

    Map<String, Object> aiContext = buildAiContext(financeSummary, conversionFunnel, riskAudit);
    Map<String, Object> aiAudit = buildAiAuditResult(
      currentUserId,
      aiContext,
      forceRefreshAi,
      requestApiKey,
      aiCacheSeconds
    );

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("finance", financeSummary);
    payload.put("conversion", conversionFunnel);
    payload.put("level_distribution", levelDistribution);
    payload.put("top_categories", topCategorySales);
    payload.put("risk", riskAudit);
    payload.put("ai", aiAudit);
    payload.put("meta", Map.of("generated_at", formatDateTime(LocalDateTime.now()), "log_days", logDays));
    return payload;
  }

  private void ensureSuperAdmin(Integer currentUserId) {
    if (currentUserId == null || currentUserId <= 0) {
      throw new XhzBizEx(401, "Unauthorized");
    }
    if (!hasSuperRole(currentUserId)) {
      throw new XhzBizEx(403, "No permission");
    }
  }

  private boolean hasSuperRole(Integer currentUserId) {
    String sql = """
      SELECT COUNT(1)
      FROM qingka_wangke_user_role ur
      JOIN qingka_wangke_role r ON r.id = ur.role_id
      WHERE ur.uid = ?
        AND r.status = 1
        AND r.enabled = 1
        AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
      """;
    Integer total = jdbcTemplate.queryForObject(sql, Integer.class, currentUserId);
    return total != null && total > 0;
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

  private Map<String, Object> buildFinanceSummary() {
    BigDecimal totalLiability = queryDecimalOrZero(
      "SELECT COALESCE(SUM(u.money),0) FROM qingka_wangke_user u WHERE " + notSuperUserSql("u.uid")
    );
    BigDecimal totalRecharge = queryDecimalOrZero(
      "SELECT COALESCE(SUM(CAST(u.zcz AS DECIMAL(15,2))),0) FROM qingka_wangke_user u WHERE " + notSuperUserSql("u.uid")
    );

    String orderStatusPlaceholder = buildPlaceholderSegment(INVALID_ORDER_STATUSES.size());
    String totalConsumptionSql =
      "SELECT COALESCE(SUM(CAST(fees AS DECIMAL(15,2))),0) FROM qingka_wangke_order "
        + "WHERE " + notSuperUserSql("uid") + " AND status NOT IN (" + orderStatusPlaceholder + ")";
    BigDecimal totalConsumption = queryDecimalOrZero(totalConsumptionSql, INVALID_ORDER_STATUSES.toArray());
    long totalUsers = queryLongOrZero("SELECT COUNT(*) FROM qingka_wangke_user u WHERE " + notSuperUserSql("u.uid"));

    Map<String, Object> financeSummary = new LinkedHashMap<>();
    financeSummary.put("total_liability", totalLiability.setScale(2, RoundingMode.HALF_UP));
    financeSummary.put("total_recharge", totalRecharge.setScale(2, RoundingMode.HALF_UP));
    financeSummary.put("total_consumption", totalConsumption.setScale(2, RoundingMode.HALF_UP));
    financeSummary.put("total_users", totalUsers);
    financeSummary.put("net_exposure", totalLiability.subtract(totalRecharge).setScale(2, RoundingMode.HALF_UP));
    return financeSummary;
  }

  private Map<String, Object> buildConversionFunnel(int logDays) {
    LocalDateTime rangeStartTime = LocalDateTime.now().minusDays(logDays);
    String rangeStartText = formatDateTime(rangeStartTime);

    String conversionSql =
      "SELECT "
        + "SUM(CASE WHEN type LIKE ? THEN 1 ELSE 0 END) api_check_count, "
        + "SUM(CASE WHEN type LIKE ? THEN 1 ELSE 0 END) api_order_count, "
        + "SUM(CASE WHEN type LIKE ? AND type NOT LIKE ? THEN 1 ELSE 0 END) web_check_count, "
        + "SUM(CASE WHEN type LIKE ? AND type NOT LIKE ? THEN 1 ELSE 0 END) web_order_count, "
        + "SUM(CASE WHEN type LIKE ? THEN 1 ELSE 0 END) invite_register_count "
        + "FROM qingka_wangke_log "
        + "WHERE addtime >= ? AND " + notSuperUserSql("uid");

    Map<String, Object> conversionRow = querySingleRow(
      conversionSql,
      "%API查询%",
      "%API添加任务%",
      "%查询%",
      "%API%",
      "%添加任务%",
      "%API%",
      "%用户邀请注册%",
      rangeStartText
    );

    long apiCheckCount = longValue(conversionRow.get("api_check_count"));
    long apiOrderCount = longValue(conversionRow.get("api_order_count"));
    long webCheckCount = longValue(conversionRow.get("web_check_count"));
    long webOrderCount = longValue(conversionRow.get("web_order_count"));
    long inviteRegisterCount = longValue(conversionRow.get("invite_register_count"));

    Map<String, Object> apiTrack = new LinkedHashMap<>();
    apiTrack.put("check_count", apiCheckCount);
    apiTrack.put("order_count", apiOrderCount);
    apiTrack.put("conversion_rate", calculateConversionRate(apiOrderCount, apiCheckCount));

    Map<String, Object> webTrack = new LinkedHashMap<>();
    webTrack.put("check_count", webCheckCount);
    webTrack.put("order_count", webOrderCount);
    webTrack.put("conversion_rate", calculateConversionRate(webOrderCount, webCheckCount));

    Map<String, Object> conversionFunnel = new LinkedHashMap<>();
    conversionFunnel.put("api", apiTrack);
    conversionFunnel.put("web", webTrack);
    conversionFunnel.put("invite_register_count", inviteRegisterCount);
    conversionFunnel.put("start_time", rangeStartText);
    conversionFunnel.put("log_days", logDays);
    return conversionFunnel;
  }

  private List<Map<String, Object>> buildLevelDistribution() {
    String distributionSql =
      "SELECT d.id level_id, d.name level_name, "
        + "COUNT(u.uid) user_count, "
        + "COALESCE(SUM(u.money),0) total_balance "
        + "FROM qingka_wangke_dengji d "
        + "LEFT JOIN qingka_wangke_user u ON u.addprice = d.rate AND " + notSuperUserSql("u.uid") + " "
        + "GROUP BY d.id, d.name, d.sort "
        + "ORDER BY d.sort ASC, d.id ASC";

    List<Map<String, Object>> distributionRows = jdbcTemplate.queryForList(distributionSql);
    List<Map<String, Object>> levelDistribution = new ArrayList<>();
    for (Map<String, Object> distributionRow : distributionRows) {
      Map<String, Object> levelItem = new LinkedHashMap<>();
      levelItem.put("level_id", intValue(distributionRow.get("level_id")));
      levelItem.put("level_name", text(distributionRow.get("level_name"), "默认"));
      levelItem.put("user_count", longValue(distributionRow.get("user_count")));
      levelItem.put("total_balance", decimalValue(distributionRow.get("total_balance")).setScale(2, RoundingMode.HALF_UP));
      levelDistribution.add(levelItem);
    }
    return levelDistribution;
  }

  private List<Map<String, Object>> buildTopCategorySales(int statDays) {
    String statusPlaceholderSegment = buildPlaceholderSegment(INVALID_ORDER_STATUSES.size());
    String categorySalesSql =
      "SELECT f.id category_id, f.name category_name, "
        + "COUNT(o.oid) order_count, "
        + "COALESCE(SUM(CAST(o.fees AS DECIMAL(15,2))),0) total_amount "
        + "FROM qingka_wangke_fenlei f "
        + "LEFT JOIN qingka_wangke_order o ON o.fenlei = f.id "
        + "AND o.addtime >= ? "
        + "AND o.status NOT IN (" + statusPlaceholderSegment + ") "
        + "GROUP BY f.id, f.name "
        + "ORDER BY total_amount DESC "
        + "LIMIT 5";

    List<Object> queryArguments = new ArrayList<>();
    queryArguments.add(formatDateTime(LocalDateTime.now().minusDays(statDays)));
    queryArguments.addAll(INVALID_ORDER_STATUSES);

    List<Map<String, Object>> categoryRows = jdbcTemplate.queryForList(categorySalesSql, queryArguments.toArray());
    List<Map<String, Object>> topCategorySales = new ArrayList<>();
    for (Map<String, Object> categoryRow : categoryRows) {
      Map<String, Object> categoryItem = new LinkedHashMap<>();
      categoryItem.put("category_id", intValue(categoryRow.get("category_id")));
      categoryItem.put("category_name", text(categoryRow.get("category_name"), "未分类"));
      categoryItem.put("order_count", longValue(categoryRow.get("order_count")));
      categoryItem.put("total_amount", decimalValue(categoryRow.get("total_amount")).setScale(2, RoundingMode.HALF_UP));
      topCategorySales.add(categoryItem);
    }
    return topCategorySales;
  }

  private Map<String, Object> buildRiskAudit() {
    List<Map<String, Object>> scannedUserRows = queryRiskScanUsers();
    List<Map<String, Object>> abnormalUsers = new ArrayList<>();

    for (Map<String, Object> scannedUserRow : scannedUserRows) {
      BigDecimal accountBalance = decimalValue(scannedUserRow.get("account_balance"));
      BigDecimal totalRecharge = decimalValue(scannedUserRow.get("total_recharge"));
      BigDecimal totalConsumption = decimalValue(scannedUserRow.get("total_consumption"));

      List<Map<String, Object>> warningList = buildRiskWarningList(accountBalance, totalRecharge, totalConsumption);
      if (warningList.isEmpty()) {
        continue;
      }

      Map<String, Object> abnormalUserItem = new LinkedHashMap<>();
      abnormalUserItem.put("uid", intValue(scannedUserRow.get("uid")));
      abnormalUserItem.put("account", text(scannedUserRow.get("account"), ""));
      abnormalUserItem.put("balance", accountBalance.setScale(2, RoundingMode.HALF_UP));
      abnormalUserItem.put("recharge", totalRecharge.setScale(2, RoundingMode.HALF_UP));
      abnormalUserItem.put("consumption", totalConsumption.setScale(2, RoundingMode.HALF_UP));
      abnormalUserItem.put("warnings", warningList);
      abnormalUserItem.put("registered_at", text(scannedUserRow.get("registered_at"), ""));
      abnormalUsers.add(abnormalUserItem);
    }

    Map<String, Object> riskAudit = new LinkedHashMap<>();
    riskAudit.put("scanned_user_count", scannedUserRows.size());
    riskAudit.put("abnormal_user_count", abnormalUsers.size());
    riskAudit.put("users", abnormalUsers);
    riskAudit.put("top_samples", abnormalUsers.stream().limit(3).toList());
    return riskAudit;
  }

  private List<Map<String, Object>> queryRiskScanUsers() {
    String statusPlaceholderSegment = buildPlaceholderSegment(INVALID_ORDER_STATUSES.size());
    String riskUserSql =
      "SELECT user_info.uid uid, user_info.user account, user_info.money account_balance, "
        + "COALESCE(CAST(user_info.zcz AS DECIMAL(15,2)),0) total_recharge, "
        + "COALESCE(order_stats.total_consumption,0) total_consumption, "
        + "user_info.addtime registered_at "
        + "FROM qingka_wangke_user user_info "
        + "LEFT JOIN ("
        + "  SELECT uid, COALESCE(SUM(CAST(fees AS DECIMAL(15,2))),0) total_consumption "
        + "  FROM qingka_wangke_order "
        + "  WHERE status NOT IN (" + statusPlaceholderSegment + ") "
        + "  GROUP BY uid"
        + ") order_stats ON order_stats.uid = user_info.uid "
        + "WHERE " + notSuperUserSql("user_info.uid") + " "
        + "AND (user_info.money > ? OR COALESCE(CAST(user_info.zcz AS DECIMAL(15,2)),0) > ?) "
        + "ORDER BY user_info.money DESC "
        + "LIMIT ?";

    List<Object> queryArguments = new ArrayList<>(INVALID_ORDER_STATUSES);
    queryArguments.add(DEFAULT_RISK_BALANCE_THRESHOLD);
    queryArguments.add(DEFAULT_RISK_RECHARGE_THRESHOLD);
    queryArguments.add(MAX_RISK_SCAN_USERS);
    return jdbcTemplate.queryForList(riskUserSql, queryArguments.toArray());
  }

  private List<Map<String, Object>> buildRiskWarningList(
    BigDecimal accountBalance,
    BigDecimal totalRecharge,
    BigDecimal totalConsumption
  ) {
    List<Map<String, Object>> warningList = new ArrayList<>();

    BigDecimal allowedBalanceUpperBound =
      totalRecharge.multiply(DEFAULT_RECHARGE_AMPLIFICATION).add(DEFAULT_ALLOWANCE_AMOUNT);
    if (accountBalance.compareTo(allowedBalanceUpperBound) > 0) {
      warningList.add(createRiskWarning("high", "资金倒挂：余额远超充值"));
    }

    if (totalRecharge.compareTo(BigDecimal.ZERO) <= 0 && accountBalance.compareTo(DEFAULT_RISK_BALANCE_THRESHOLD) > 0) {
      warningList.add(createRiskWarning("high", "零充值有余额"));
    }

    BigDecimal lowConsumptionThreshold = totalRecharge.multiply(DEFAULT_LOW_CONSUMPTION_RATIO);
    if (
      totalRecharge.compareTo(DEFAULT_LOW_CONSUMPTION_RECHARGE_THRESHOLD) > 0
        && totalConsumption.compareTo(lowConsumptionThreshold) < 0
    ) {
      warningList.add(createRiskWarning("mid", "沉默资金：高充值低消费"));
    }

    BigDecimal overspendThreshold = totalRecharge.add(DEFAULT_OVERSPEND_ALLOWANCE);
    if (totalConsumption.compareTo(overspendThreshold) > 0 && accountBalance.compareTo(BigDecimal.ZERO) < 0) {
      warningList.add(createRiskWarning("high", "透支消费"));
    }

    return warningList;
  }

  private Map<String, Object> createRiskWarning(String level, String message) {
    Map<String, Object> warningItem = new LinkedHashMap<>();
    warningItem.put("level", level);
    warningItem.put("message", message);
    return warningItem;
  }

  private Map<String, Object> buildAiContext(
    Map<String, Object> financeSummary,
    Map<String, Object> conversionFunnel,
    Map<String, Object> riskAudit
  ) {
    Map<String, Object> context = new LinkedHashMap<>();
    context.put("finance", financeSummary);
    context.put("conversion", conversionFunnel);
    context.put(
      "risk",
      Map.of(
        "total_scanned", riskAudit.get("scanned_user_count"),
        "abnormal_found", riskAudit.get("abnormal_user_count"),
        "top_risk_samples", riskAudit.get("top_samples")
      )
    );
    return context;
  }

  private Map<String, Object> buildAiAuditResult(
    Integer currentUserId,
    Map<String, Object> aiContext,
    boolean forceRefreshAi,
    String requestApiKey,
    int cacheSeconds
  ) {
    String contextCacheKey = buildContextCacheKey(currentUserId, aiContext);
    AiCacheEntry validCacheEntry = getValidCacheEntry(contextCacheKey);
    if (!forceRefreshAi && validCacheEntry != null) {
      return buildCachePayload(validCacheEntry.payload(), true);
    }

    String apiKey = resolveApiKey(requestApiKey);
    if (apiKey.isBlank()) {
      return failedAiResult("未配置 DeepSeek Key");
    }

    Map<String, Object> aiCallResult = callDeepSeek(apiKey, aiContext);
    if (Boolean.TRUE.equals(aiCallResult.get("ok"))) {
      AI_CACHE.put(contextCacheKey, new AiCacheEntry(aiCallResult, epochSecond() + cacheSeconds));
      return buildCachePayload(aiCallResult, false);
    }

    if (validCacheEntry != null) {
      Map<String, Object> cachePayload = buildCachePayload(validCacheEntry.payload(), true);
      cachePayload.put("warning", text(aiCallResult.get("error"), "AI 更新失败，已回退缓存"));
      return cachePayload;
    }
    return aiCallResult;
  }

  private Map<String, Object> callDeepSeek(String apiKey, Map<String, Object> aiContext) {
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
      String systemPrompt = buildDeepSeekSystemPrompt();

      Map<String, Object> deepSeekRequestPayload = new LinkedHashMap<>();
      deepSeekRequestPayload.put("model", deepSeekModel);
      deepSeekRequestPayload.put(
        "messages",
        List.of(
          Map.of("role", "system", "content", systemPrompt),
          Map.of("role", "user", "content", objectMapper.writeValueAsString(aiContext))
        )
      );
      deepSeekRequestPayload.put("temperature", 0.4);
      deepSeekRequestPayload.put("response_format", Map.of("type", "json_object"));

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

      Map<String, Object> deepSeekRoot = objectMapper.readValue(deepSeekResponse.body(), new TypeReference<>() {});
      String rawContent = extractDeepSeekContent(deepSeekRoot);
      if (rawContent.isBlank()) {
        return failedAiResult("DeepSeek 返回内容为空");
      }

      String cleanContent = cleanMarkdownFence(rawContent);
      Map<String, Object> parsedContent = objectMapper.readValue(cleanContent, new TypeReference<>() {});
      Map<String, Object> normalizedData = normalizeAiAuditData(parsedContent);

      Map<String, Object> successPayload = new LinkedHashMap<>();
      successPayload.put("ok", true);
      successPayload.put("data", normalizedData);
      successPayload.put("generated_at", formatDateTime(LocalDateTime.now()));
      return successPayload;
    } catch (Exception exception) {
      return failedAiResult("DeepSeek 调用异常: " + exception.getMessage());
    }
  }

  private String buildDeepSeekSystemPrompt() {
    return "你是一个电商数据分析师与风控专家。请基于输入 JSON 输出运营诊断结果。"
      + "只输出 JSON，不要 Markdown。"
      + "必须包含字段：score(0-100整数)、summary、risk_alerts(含title/level/desc)、"
      + "growth_points(含title/desc)、abnormal_users_comment。";
  }

  private Map<String, Object> normalizeAiAuditData(Map<String, Object> rawData) {
    Map<String, Object> normalizedData = new LinkedHashMap<>();
    normalizedData.put("score", normalizeScore(rawData.get("score")));
    normalizedData.put("summary", text(rawData.get("summary"), ""));
    normalizedData.put("risk_alerts", normalizeRiskAlertList(rawData.get("risk_alerts")));
    normalizedData.put("growth_points", normalizeGrowthPointList(rawData.get("growth_points")));
    normalizedData.put("abnormal_users_comment", text(rawData.get("abnormal_users_comment"), ""));
    return normalizedData;
  }

  private List<Map<String, Object>> normalizeRiskAlertList(Object value) {
    List<Map<String, Object>> riskAlertList = new ArrayList<>();
    if (!(value instanceof List<?> rawList)) {
      return riskAlertList;
    }

    for (Object rawItem : rawList) {
      if (!(rawItem instanceof Map<?, ?> rawMap)) {
        continue;
      }
      Map<String, Object> riskAlertItem = new LinkedHashMap<>();
      riskAlertItem.put("title", text(rawMap.get("title"), ""));
      riskAlertItem.put("level", text(rawMap.get("level"), "中"));
      riskAlertItem.put("desc", text(rawMap.get("desc"), ""));
      riskAlertList.add(riskAlertItem);
    }
    return riskAlertList;
  }

  private List<Map<String, Object>> normalizeGrowthPointList(Object value) {
    List<Map<String, Object>> growthPointList = new ArrayList<>();
    if (!(value instanceof List<?> rawList)) {
      return growthPointList;
    }

    for (Object rawItem : rawList) {
      if (!(rawItem instanceof Map<?, ?> rawMap)) {
        continue;
      }
      Map<String, Object> growthPointItem = new LinkedHashMap<>();
      growthPointItem.put("title", text(rawMap.get("title"), ""));
      growthPointItem.put("desc", text(rawMap.get("desc"), ""));
      growthPointList.add(growthPointItem);
    }
    return growthPointList;
  }

  private int normalizeScore(Object scoreObject) {
    int scoreValue = intValue(scoreObject);
    if (scoreValue < 0) {
      return 0;
    }
    if (scoreValue > 100) {
      return 100;
    }
    return scoreValue;
  }

  private String extractDeepSeekContent(Map<String, Object> rootPayload) {
    Object choicesObject = rootPayload.get("choices");
    if (!(choicesObject instanceof List<?> choices) || choices.isEmpty()) {
      return "";
    }
    Object firstChoiceObject = choices.get(0);
    if (!(firstChoiceObject instanceof Map<?, ?> firstChoiceMap)) {
      return "";
    }
    Object messageObject = firstChoiceMap.get("message");
    if (!(messageObject instanceof Map<?, ?> messageMap)) {
      return "";
    }
    Object contentObject = messageMap.get("content");
    return contentObject == null ? "" : String.valueOf(contentObject);
  }

  private String cleanMarkdownFence(String content) {
    String trimmedContent = content.trim();
    if (trimmedContent.startsWith("```")) {
      int firstLineBreakPosition = trimmedContent.indexOf('\n');
      if (firstLineBreakPosition > -1) {
        trimmedContent = trimmedContent.substring(firstLineBreakPosition + 1);
      }
      if (trimmedContent.endsWith("```")) {
        trimmedContent = trimmedContent.substring(0, trimmedContent.length() - 3);
      }
    }
    return trimmedContent.trim();
  }

  private Map<String, Object> failedAiResult(String message) {
    Map<String, Object> failedPayload = new LinkedHashMap<>();
    failedPayload.put("ok", false);
    failedPayload.put("error", message);
    return failedPayload;
  }

  private String resolveApiKey(String requestApiKey) {
    String overrideApiKey = trimToEmpty(requestApiKey);
    if (!overrideApiKey.isBlank()) {
      return overrideApiKey;
    }
    String configApiKey = trimToEmpty(getConfigValueByKey("ai_deepseek"));
    if (!configApiKey.isBlank()) {
      return configApiKey;
    }
    return trimToEmpty(System.getenv("DEEPSEEK_API_KEY"));
  }

  private String buildContextCacheKey(Integer currentUserId, Map<String, Object> context) {
    try {
      return currentUserId + ":" + objectMapper.writeValueAsString(context).hashCode();
    } catch (Exception exception) {
      return currentUserId + ":fallback";
    }
  }

  private AiCacheEntry getValidCacheEntry(String contextCacheKey) {
    AiCacheEntry cacheEntry = AI_CACHE.get(contextCacheKey);
    if (cacheEntry == null) {
      return null;
    }
    if (cacheEntry.expireEpochSecond() <= epochSecond()) {
      AI_CACHE.remove(contextCacheKey);
      return null;
    }
    return cacheEntry;
  }

  private Map<String, Object> buildCachePayload(Map<String, Object> cachePayload, boolean fromCache) {
    Map<String, Object> clonedPayload = new LinkedHashMap<>(cachePayload);
    clonedPayload.put("from_cache", fromCache);
    return clonedPayload;
  }

  private BigDecimal calculateConversionRate(long orderCount, long checkCount) {
    if (checkCount <= 0) {
      return BigDecimal.ZERO;
    }
    return BigDecimal.valueOf(orderCount)
      .multiply(BigDecimal.valueOf(100))
      .divide(BigDecimal.valueOf(checkCount), 2, RoundingMode.HALF_UP);
  }

  private Map<String, Object> querySingleRow(String sql, Object... args) {
    List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args);
    if (rows.isEmpty()) {
      return Collections.emptyMap();
    }
    return rows.get(0);
  }

  private long queryLongOrZero(String sql, Object... args) {
    Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
    return value == null ? 0L : value;
  }

  private BigDecimal queryDecimalOrZero(String sql, Object... args) {
    BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
    return value == null ? BigDecimal.ZERO : value;
  }

  private String buildPlaceholderSegment(int size) {
    if (size <= 0) {
      return "?";
    }
    return String.join(",", Collections.nCopies(size, "?"));
  }

  private String formatDateTime(LocalDateTime dateTime) {
    return DATE_TIME_FORMATTER.format(dateTime);
  }

  private int getConfigInt(String key, int fallbackValue, int minValue, int maxValue) {
    return intValue(getConfigValueByKey(key), fallbackValue, minValue, maxValue);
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

  private int intValue(Object rawValue) {
    if (rawValue == null) {
      return 0;
    }
    if (rawValue instanceof Number numberValue) {
      return numberValue.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(rawValue).trim());
    } catch (Exception exception) {
      return 0;
    }
  }

  private long longValue(Object rawValue) {
    if (rawValue == null) {
      return 0L;
    }
    if (rawValue instanceof Number numberValue) {
      return numberValue.longValue();
    }
    try {
      return Long.parseLong(String.valueOf(rawValue).trim());
    } catch (Exception exception) {
      return 0L;
    }
  }

  private BigDecimal decimalValue(Object rawValue) {
    if (rawValue == null) {
      return BigDecimal.ZERO;
    }
    if (rawValue instanceof BigDecimal bigDecimalValue) {
      return bigDecimalValue;
    }
    if (rawValue instanceof Number numberValue) {
      return BigDecimal.valueOf(numberValue.doubleValue());
    }
    try {
      return new BigDecimal(String.valueOf(rawValue).trim());
    } catch (Exception exception) {
      return BigDecimal.ZERO;
    }
  }

  private String text(Object rawValue, String fallbackValue) {
    if (rawValue == null) {
      return fallbackValue;
    }
    String textValue = String.valueOf(rawValue).trim();
    return textValue.isEmpty() ? fallbackValue : textValue;
  }

  private String trimToEmpty(String value) {
    return value == null ? "" : value.trim();
  }

  private long epochSecond() {
    return System.currentTimeMillis() / 1000L;
  }

  private record AiCacheEntry(Map<String, Object> payload, long expireEpochSecond) {}
}
