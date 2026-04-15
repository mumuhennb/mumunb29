package com.qingka.minimal.xtgl.sjtj.phb.service.impl;

import com.qingka.minimal.xtgl.sjtj.phb.exception.PhbBizEx;
import com.qingka.minimal.xtgl.sjtj.phb.service.PhbSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service("xtglSjtjPhbSvc")
public class PhbSvcImpl implements PhbSvc {
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private static final String TYPE_ORDER = "order";
  private static final String TYPE_RECHARGE = "recharge";
  private static final String TYPE_COURSE = "course";
  private static final String TYPE_INVITE = "invite";

  private static final String PERIOD_THIS_WEEK = "this-week";
  private static final String PERIOD_LAST_WEEK = "last-week";
  private static final String PERIOD_TOTAL = "total";

  private static final String INVITE_LOG_TYPE = "邀请码注册商户";

  private final JdbcTemplate jdbcTemplate;

  public PhbSvcImpl(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  public Map<String, Object> getOverview(Integer currentUid, String period, String dateText) {
    ensureAuthenticated(currentUid);
    if (!isSuperAdmin(currentUid)) {
      return buildNoPermissionPayload();
    }

    String normalizedPeriod = normalizePeriod(period);
    LocalDate selectedDate = resolveDate(dateText);

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("weekly", buildWeeklySection(normalizedPeriod));
    payload.put("daily", buildDailySection(selectedDate));
    payload.put(
      "meta",
      Map.of(
        "generated_at",
        formatDateTime(LocalDateTime.now()),
        "period_options",
        List.of(PERIOD_THIS_WEEK, PERIOD_LAST_WEEK, PERIOD_TOTAL)
      )
    );
    return payload;
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new PhbBizEx(401, "Unauthorized");
    }
  }

  private boolean isSuperAdmin(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      return false;
    }
    String sql = """
      SELECT COUNT(1)
      FROM qingka_wangke_user_role ur
      JOIN qingka_wangke_role r ON r.id = ur.role_id
      WHERE ur.uid = ?
        AND r.status = 1
        AND r.enabled = 1
        AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'SUPER')
      """;
    Integer total = jdbcTemplate.queryForObject(sql, Integer.class, currentUid);
    return total != null && total > 0;
  }

  private Map<String, Object> buildNoPermissionPayload() {
    LocalDate selectedDate = LocalDate.now();

    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("forbidden", true);
    payload.put("forbidden_message", "仅超级管理员（R_SUPER）可访问该页面");
    payload.put("weekly", Map.of("period", PERIOD_THIS_WEEK, "cards", buildEmptyRankCardList()));
    payload.put("daily", Map.of("date", selectedDate.format(DATE_FORMATTER), "cards", buildEmptyRankCardList()));
    payload.put(
      "meta",
      Map.of(
        "generated_at",
        formatDateTime(LocalDateTime.now()),
        "period_options",
        List.of(PERIOD_THIS_WEEK, PERIOD_LAST_WEEK, PERIOD_TOTAL)
      )
    );
    return payload;
  }

  private List<Map<String, Object>> buildEmptyRankCardList() {
    List<Map<String, Object>> rankCards = new ArrayList<>();
    for (RankCardDefinition definition : buildRankCardDefinitions()) {
      Map<String, Object> rankCard = new LinkedHashMap<>();
      rankCard.put("type", definition.type());
      rankCard.put("title", definition.title());
      rankCard.put("name_label", definition.nameLabel());
      rankCard.put("value_label", definition.valueLabel());
      rankCard.put("items", List.of());
      rankCards.add(rankCard);
    }
    return rankCards;
  }

  private Map<String, Object> buildWeeklySection(String period) {
    List<Map<String, Object>> rankCards = new ArrayList<>();
    for (RankCardDefinition definition : buildRankCardDefinitions()) {
      rankCards.add(buildRankCard(definition, buildPeriodCondition(definition.timeField(), period)));
    }
    Map<String, Object> weekly = new LinkedHashMap<>();
    weekly.put("period", period);
    weekly.put("cards", rankCards);
    return weekly;
  }

  private Map<String, Object> buildDailySection(LocalDate selectedDate) {
    List<Map<String, Object>> rankCards = new ArrayList<>();
    for (RankCardDefinition definition : buildRankCardDefinitions()) {
      rankCards.add(buildRankCard(definition, buildDateCondition(definition.timeField(), selectedDate)));
    }
    Map<String, Object> daily = new LinkedHashMap<>();
    daily.put("date", selectedDate.format(DATE_FORMATTER));
    daily.put("cards", rankCards);
    return daily;
  }

  private Map<String, Object> buildRankCard(RankCardDefinition definition, TimeCondition condition) {
    List<Map<String, Object>> items = queryRankItems(definition, condition);
    Map<String, Object> rankCard = new LinkedHashMap<>();
    rankCard.put("type", definition.type());
    rankCard.put("title", definition.title());
    rankCard.put("name_label", definition.nameLabel());
    rankCard.put("value_label", definition.valueLabel());
    rankCard.put("items", items);
    return rankCard;
  }

  private List<Map<String, Object>> queryRankItems(RankCardDefinition definition, TimeCondition condition) {
    String querySql = buildRankQuery(definition, condition.sqlCondition());
    List<Object> args = new ArrayList<>();
    if (TYPE_INVITE.equals(definition.type())) {
      args.add(INVITE_LOG_TYPE);
    }
    args.addAll(condition.arguments());

    List<Map<String, Object>> rows = jdbcTemplate.queryForList(querySql, args.toArray());
    List<Map<String, Object>> rankItems = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      String rankName = text(row.get("rank_name"));
      BigDecimal rankValue = decimalValue(row.get("rank_value"));

      Map<String, Object> rankItem = new LinkedHashMap<>();
      rankItem.put("name", rankName.isEmpty() ? fallbackRankName(definition.type()) : rankName);
      rankItem.put("value", normalizeNumericValue(definition.type(), rankValue));
      rankItem.put("formatted_value", formatRankValue(definition.type(), rankValue));
      rankItems.add(rankItem);
    }
    return rankItems;
  }

  private String buildRankQuery(RankCardDefinition definition, String sqlCondition) {
    String type = definition.type();
    if (TYPE_ORDER.equals(type)) {
      return "SELECT CAST(user_table.uid AS CHAR) AS rank_name, COUNT(order_table.uid) AS rank_value "
        + "FROM qingka_wangke_order order_table "
        + "JOIN qingka_wangke_user user_table ON order_table.uid = user_table.uid "
        + "WHERE 1=1 " + sqlCondition
        + "GROUP BY order_table.uid "
        + "ORDER BY rank_value DESC LIMIT 10";
    }
    if (TYPE_RECHARGE.equals(type)) {
      return "SELECT CAST(user_table.uid AS CHAR) AS rank_name, "
        + "COALESCE(SUM(CAST(pay_table.money AS DECIMAL(15,2))), 0) AS rank_value "
        + "FROM qingka_wangke_pay pay_table "
        + "JOIN qingka_wangke_user user_table ON pay_table.uid = user_table.uid "
        + "WHERE 1=1 " + sqlCondition
        + "GROUP BY pay_table.uid "
        + "ORDER BY rank_value DESC LIMIT 10";
    }
    if (TYPE_COURSE.equals(type)) {
      return "SELECT COALESCE(order_table.ptname, '') AS rank_name, COUNT(order_table.oid) AS rank_value "
        + "FROM qingka_wangke_order order_table "
        + "WHERE 1=1 " + sqlCondition
        + "GROUP BY order_table.ptname "
        + "ORDER BY rank_value DESC LIMIT 10";
    }
    if (TYPE_INVITE.equals(type)) {
      return "SELECT CAST(user_table.uid AS CHAR) AS rank_name, COUNT(log_table.uid) AS rank_value "
        + "FROM qingka_wangke_log log_table "
        + "JOIN qingka_wangke_user user_table ON log_table.uid = user_table.uid "
        + "WHERE log_table.type = ? " + sqlCondition
        + "GROUP BY log_table.uid "
        + "ORDER BY rank_value DESC LIMIT 10";
    }
    throw new PhbBizEx(400, "Invalid rank type");
  }

  private TimeCondition buildPeriodCondition(String timeField, String period) {
    String timeExpr = sqlTimeExpr(timeField);
    if (PERIOD_THIS_WEEK.equals(period)) {
      return new TimeCondition(
        "AND YEARWEEK(" + timeExpr + ", 1) = YEARWEEK(NOW(), 1) ",
        List.of()
      );
    }
    if (PERIOD_LAST_WEEK.equals(period)) {
      return new TimeCondition(
        "AND YEARWEEK(" + timeExpr + ", 1) = YEARWEEK(DATE_SUB(NOW(), INTERVAL 1 WEEK), 1) ",
        List.of()
      );
    }
    return new TimeCondition("", List.of());
  }

  private TimeCondition buildDateCondition(String timeField, LocalDate date) {
    String timeExpr = sqlTimeExpr(timeField);
    return new TimeCondition("AND DATE(" + timeExpr + ") = ? ", List.of(date.format(DATE_FORMATTER)));
  }

  private List<RankCardDefinition> buildRankCardDefinitions() {
    return List.of(
      new RankCardDefinition(TYPE_RECHARGE, "充值金额排名", "代理UID", "充值金额", "pay_table.addtime"),
      new RankCardDefinition(TYPE_ORDER, "订单数量排名", "用户UID", "订单数量", "order_table.addtime"),
      new RankCardDefinition(TYPE_COURSE, "热门课程排名", "课程名称", "下单数量", "order_table.addtime"),
      new RankCardDefinition(TYPE_INVITE, "邀请注册排名", "用户UID", "邀请人数", "log_table.addtime")
    );
  }

  private String normalizePeriod(String periodText) {
    if (periodText == null) {
      return PERIOD_THIS_WEEK;
    }
    String value = periodText.trim();
    if (PERIOD_LAST_WEEK.equals(value)) {
      return PERIOD_LAST_WEEK;
    }
    if (PERIOD_TOTAL.equals(value)) {
      return PERIOD_TOTAL;
    }
    return PERIOD_THIS_WEEK;
  }

  private LocalDate resolveDate(String dateText) {
    if (dateText == null || dateText.trim().isEmpty()) {
      return LocalDate.now();
    }
    try {
      return LocalDate.parse(dateText.trim(), DATE_FORMATTER);
    } catch (Exception ignored) {
      return LocalDate.now();
    }
  }

  private Object normalizeNumericValue(String rankType, BigDecimal rankValue) {
    if (TYPE_RECHARGE.equals(rankType)) {
      return rankValue.setScale(2, RoundingMode.HALF_UP);
    }
    return rankValue.setScale(0, RoundingMode.DOWN).longValue();
  }

  private String formatRankValue(String rankType, BigDecimal rankValue) {
    if (TYPE_RECHARGE.equals(rankType)) {
      return "¥ " + rankValue.setScale(2, RoundingMode.HALF_UP);
    }
    return String.valueOf(rankValue.setScale(0, RoundingMode.DOWN).longValue());
  }

  private String fallbackRankName(String rankType) {
    if (TYPE_COURSE.equals(rankType)) {
      return "未命名课程";
    }
    return "未知用户";
  }

  private String formatDateTime(LocalDateTime dateTime) {
    return dateTime.format(DATE_TIME_FORMATTER);
  }

  private String text(Object rawValue) {
    if (rawValue == null) {
      return "";
    }
    return String.valueOf(rawValue).trim();
  }

  private BigDecimal decimalValue(Object rawValue) {
    if (rawValue == null) {
      return BigDecimal.ZERO;
    }
    if (rawValue instanceof BigDecimal value) {
      return value;
    }
    if (rawValue instanceof Number number) {
      return BigDecimal.valueOf(number.doubleValue());
    }
    try {
      return new BigDecimal(String.valueOf(rawValue).trim());
    } catch (Exception ignored) {
      return BigDecimal.ZERO;
    }
  }

  private String sqlTimeExpr(String column) {
    return "COALESCE("
      + "STR_TO_DATE(" + column + ", '%Y-%m-%d %H:%i:%s'),"
      + "STR_TO_DATE(" + column + ", '%Y-%m-%d'),"
      + "STR_TO_DATE(" + column + ", '%Y/%m/%d %H:%i:%s'),"
      + "STR_TO_DATE(" + column + ", '%Y/%m/%d')"
      + ")";
  }

  private record RankCardDefinition(
    String type,
    String title,
    String nameLabel,
    String valueLabel,
    String timeField
  ) {}

  private record TimeCondition(String sqlCondition, List<Object> arguments) {}
}
