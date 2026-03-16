package com.qingka.minimal.grzx.zysq.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.zysq.mapper.ZysqMap;
import com.qingka.minimal.grzx.zysq.service.ZysqSvc;
import com.qingka.minimal.service.WangkeLogSvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ZysqSvcImpl implements ZysqSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final ZysqMap zysqMap;
  private final WangkeLogSvc wangkeLogSvc;

  public ZysqSvcImpl(ZysqMap zysqMap, WangkeLogSvc wangkeLogSvc) {
    this.zysqMap = zysqMap;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  @Override
  public Map<String, Object> listPlans(Integer uid, int page, int limit, boolean needPage, Integer status, String keyword) {
    requireUser(uid);
    int safePage = Math.max(page, 1);
    int safeLimit = Math.min(Math.max(limit, 1), 100);
    int offset = (safePage - 1) * safeLimit;

    StringBuilder where = new StringBuilder(" WHERE a.status<>-1");
    List<Object> args = new ArrayList<>();
    if (status != null) {
      where.append(" AND a.status=?");
      args.add(status);
    }
    String keywordValue = trimToNull(keyword);
    if (keywordValue != null) {
      where.append(" AND b.name LIKE ?");
      args.add("%" + keywordValue + "%");
    }

    Long totalObj = zysqMap.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_zhiya_config a "
        + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id "
        + where,
      Long.class,
      args.toArray()
    );
    long total = totalObj == null ? 0L : totalObj;

    List<Object> listArgs = new ArrayList<>(args);
    String limitSql = "";
    if (needPage) {
      limitSql = " LIMIT ?,?";
      listArgs.add(offset);
      listArgs.add(safeLimit);
    }

    List<Map<String, Object>> rows = zysqMap.queryForList(
      "SELECT a.id,a.category_id,a.amount,a.discount_rate,a.days,CAST(a.status AS SIGNED) AS status,a.addtime,b.name AS category_name "
        + "FROM qingka_wangke_zhiya_config a "
        + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id "
        + where
        + " ORDER BY a.id DESC"
        + limitSql,
      listArgs.toArray()
    );

    List<Map<String, Object>> data = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("category_id", intValue(row.get("category_id"), 0));
      item.put("amount", decimalText(row.get("amount")));
      item.put("discount_rate", decimalText(row.get("discount_rate")));
      item.put("days", intValue(row.get("days"), 0));
      item.put("status", intValue(row.get("status"), 0));
      item.put("addtime", text(row.get("addtime")));
      item.put("category_name", text(row.get("category_name")));
      data.add(item);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("code", 1);
    result.put("data", data);
    if (needPage) {
      result.put("current_page", safePage);
      result.put("last_page", (int) Math.ceil(total * 1.0 / safeLimit));
      result.put("total", total);
      result.put("per_page", safeLimit);
    }
    return result;
  }

  @Override
  public Map<String, Object> listRecords(
    Integer uid,
    int page,
    int limit,
    Integer categoryId,
    Integer status,
    String startTime,
    String endTime
  ) {
    requireUser(uid);
    refreshExpiredRecords(uid);

    int safePage = Math.max(page, 1);
    int safeLimit = Math.min(Math.max(limit, 1), 100);
    int offset = (safePage - 1) * safeLimit;

    StringBuilder where = new StringBuilder(" WHERE a.uid=?");
    List<Object> args = new ArrayList<>();
    args.add(uid);

    if (categoryId != null && categoryId > 0) {
      where.append(" AND b.category_id=?");
      args.add(categoryId);
    }
    if (status != null) {
      where.append(" AND CAST(a.status AS SIGNED)=?");
      args.add(status);
    }

    String start = trimToNull(startTime);
    String end = trimToNull(endTime);
    if (start != null) {
      where.append(" AND a.addtime>=?");
      args.add(start);
    }
    if (end != null) {
      where.append(" AND a.addtime<=?");
      args.add(end);
    }

    Long totalObj = zysqMap.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_zhiya_records a "
        + "LEFT JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id "
        + "LEFT JOIN qingka_wangke_fenlei c ON c.id = b.category_id "
        + where,
      Long.class,
      args.toArray()
    );
    long total = totalObj == null ? 0L : totalObj;

    List<Object> listArgs = new ArrayList<>(args);
    listArgs.add(offset);
    listArgs.add(safeLimit);
    List<Map<String, Object>> rows = zysqMap.queryForList(
      "SELECT a.id,a.uid,a.config_id,a.money,a.addtime,a.endtime,CAST(a.status AS SIGNED) AS status,b.category_id,b.amount,b.discount_rate,b.days,c.name AS category_name "
        + "FROM qingka_wangke_zhiya_records a "
        + "LEFT JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id "
        + "LEFT JOIN qingka_wangke_fenlei c ON c.id = b.category_id "
        + where
        + " ORDER BY a.id DESC LIMIT ?,?",
      listArgs.toArray()
    );

    List<Map<String, Object>> data = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("uid", intValue(row.get("uid"), 0));
      item.put("config_id", intValue(row.get("config_id"), 0));
      item.put("money", decimalText(row.get("money")));
      item.put("amount", decimalText(row.get("amount")));
      item.put("discount_rate", decimalText(row.get("discount_rate")));
      item.put("days", intValue(row.get("days"), 0));
      item.put("status", intValue(row.get("status"), 0));
      item.put("addtime", text(row.get("addtime")));
      item.put("endtime", text(row.get("endtime")));
      item.put("category_id", intValue(row.get("category_id"), 0));
      item.put("category_name", text(row.get("category_name")));
      data.add(item);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("code", 1);
    result.put("data", data);
    result.put("current_page", safePage);
    result.put("last_page", (int) Math.ceil(total * 1.0 / safeLimit));
    result.put("total", total);
    result.put("per_page", safeLimit);
    return result;
  }

  @Override
  @Transactional
  public Map<String, Object> apply(Integer uid, Integer configId) {
    Map<String, Object> user = requireUserForUpdate(uid);
    int safeConfigId = requirePositive(configId, "configId is required");
    refreshExpiredRecords(uid);

    List<Map<String, Object>> configs = zysqMap.queryForList(
      "SELECT id,category_id,amount,days FROM qingka_wangke_zhiya_config WHERE id=? AND status=1 LIMIT 1",
      safeConfigId
    );
    if (configs.isEmpty()) {
      throw new BizException(404, "pledge config not found or disabled");
    }

    Map<String, Object> config = configs.get(0);
    int categoryId = intValue(config.get("category_id"), 0);
    String now = nowText();
    Integer existingCount = zysqMap.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_zhiya_records a "
        + "LEFT JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id "
        + "WHERE a.uid=? AND a.status=1 AND b.category_id=? AND a.endtime>?",
      Integer.class,
      uid,
      categoryId,
      now
    );
    if (intValue(existingCount, 0) > 0) {
      throw new BizException(400, "current category already has an active pledge");
    }

    BigDecimal amount = safeDecimal(config.get("amount"));
    int days = intValue(config.get("days"), 0);

    BigDecimal userMoney = safeDecimal(user.get("money"));
    if (userMoney.compareTo(amount) < 0) {
      throw new BizException(400, "insufficient balance");
    }

    String endTime = LocalDateTime.now().plusDays(days).format(DATETIME);

    zysqMap.update("UPDATE qingka_wangke_user SET money=money-? WHERE uid=?", amount.toPlainString(), uid);
    zysqMap.update(
      "INSERT INTO qingka_wangke_zhiya_records(uid,config_id,status,money,addtime,endtime) VALUES(?,?,?,?,?,?)",
      uid,
      safeConfigId,
      1,
      amount.toPlainString(),
      now,
      endTime
    );

    recordAction(
      uid,
      "质押申请",
      "提交质押申请成功：配置ID=" + safeConfigId + "，质押金额=" + amount.toPlainString() + "，质押天数=" + days,
      amount.negate()
    );

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("code", 1);
    result.put("msg", "pledge success");
    return result;
  }
  @Override
  @Transactional
  public Map<String, Object> redeem(Integer uid, Integer recordId) {
    requireUser(uid);
    int safeRecordId = requirePositive(recordId, "recordId is required");

    List<Map<String, Object>> rows = zysqMap.queryForList(
      "SELECT id,uid,money,status,endtime FROM qingka_wangke_zhiya_records WHERE id=? LIMIT 1",
      safeRecordId
    );
    if (rows.isEmpty()) {
      throw new BizException(404, "record not found");
    }

    Map<String, Object> record = rows.get(0);
    int ownerUid = intValue(record.get("uid"), 0);
    if (ownerUid != uid) {
      throw new BizException(403, "no permission");
    }

    int status = intValue(record.get("status"), 0);
    if (status == 3) {
      throw new BizException(400, "record already refunded");
    }

    String endTime = text(record.get("endtime"));
    LocalDateTime end = parseDatetime(endTime);
    if (end != null && LocalDateTime.now().isBefore(end)) {
      throw new BizException(400, "pledge is not expired yet");
    }

    BigDecimal money = safeDecimal(record.get("money"));
    zysqMap.update("UPDATE qingka_wangke_user SET money=money+? WHERE uid=?", money.toPlainString(), uid);
    zysqMap.update("DELETE FROM qingka_wangke_zhiya_records WHERE id=?", safeRecordId);

    recordAction(uid, "质押赎回", "质押赎回成功：记录ID=" + safeRecordId + "，返还金额=" + money.toPlainString(), money);

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("code", 1);
    result.put("msg", "redeem success");
    return result;
  }

  private void refreshExpiredRecords(Integer uid) {
    if (uid == null || uid <= 0) {
      return;
    }
    zysqMap.update(
      "UPDATE qingka_wangke_zhiya_records SET status=0 WHERE uid=? AND status=1 AND endtime<?",
      uid,
      nowText()
    );
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "unauthorized");
    }
    Map<String, Object> user = zysqMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "user not found");
    }
    return user;
  }

  private Map<String, Object> requireUserForUpdate(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "unauthorized");
    }
    Map<String, Object> user = zysqMap.selectUserByUidForUpdate(uid);
    if (user == null) {
      throw new BizException(404, "user not found");
    }
    return user;
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new BizException(400, message);
    }
    return value;
  }

  private int intValue(Object value, int fallback) {
    if (value == null) {
      return fallback;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return fallback;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String decimalText(Object value) {
    try {
      return new BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
    } catch (Exception ignore) {
      return "0";
    }
  }

  private BigDecimal safeDecimal(Object value) {
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ex) {
      throw new BizException(400, "numeric value is invalid");
    }
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private LocalDateTime parseDatetime(String value) {
    try {
      String text = trimToNull(value);
      if (text == null) {
        return null;
      }
      return LocalDateTime.parse(text, DATETIME);
    } catch (Exception ignore) {
      return null;
    }
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private void recordAction(Integer uid, String type, String text, BigDecimal money) {
    try {
      String actionType = trimToNull(type);
      if (actionType == null) {
        actionType = "质押申请";
      }
      String actionText = text == null ? "" : text.replaceAll("\\s+", " ").trim();
      if (actionText.isEmpty()) {
        actionText = "-";
      }
      if (actionText.length() > 220) {
        actionText = actionText.substring(0, 220);
      }
      BigDecimal amount = money == null ? BigDecimal.ZERO : money;
      String moneyText;
      if (amount.compareTo(BigDecimal.ZERO) > 0) {
        moneyText = "+" + amount.stripTrailingZeros().toPlainString();
      } else if (amount.compareTo(BigDecimal.ZERO) < 0) {
        moneyText = amount.stripTrailingZeros().toPlainString();
      } else {
        moneyText = "0";
      }
      wangkeLogSvc.recordAction(uid == null ? 0 : uid, actionType, actionText, moneyText);
    } catch (Exception ignore) {
    }
  }
}
