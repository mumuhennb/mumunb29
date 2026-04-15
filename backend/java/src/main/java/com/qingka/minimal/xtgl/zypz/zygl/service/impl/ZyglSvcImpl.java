package com.qingka.minimal.xtgl.zypz.zygl.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.xtgl.zypz.zygl.dto.ZyglConfigSaveReq;
import com.qingka.minimal.xtgl.zypz.zygl.exception.ZyglBizEx;
import com.qingka.minimal.xtgl.zypz.zygl.mapper.ZyglMap;
import com.qingka.minimal.xtgl.zypz.zygl.service.ZyglSvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglZypzZyglSvc")
public class ZyglSvcImpl implements ZyglSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final ZyglMap zyglMap;
  private final WangkeLogSvc wangkeLogSvc;
  private final AdminRoleSupport adminRoleSupport;

  public ZyglSvcImpl(ZyglMap zyglMap, WangkeLogSvc wangkeLogSvc, AdminRoleSupport adminRoleSupport) {
    this.zyglMap = zyglMap;
    this.wangkeLogSvc = wangkeLogSvc;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> listConfigs(Integer currentUid, int page, int size, String keyword, Integer status) {
    ensureAdmin(currentUid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 100);
    int offset = (safePage - 1) * safeSize;

    List<String> whereParts = new ArrayList<>();
    List<Object> whereArgs = new ArrayList<>();
    whereParts.add("a.status <> -1");

    String keywordValue = trimToNull(keyword);
    if (keywordValue != null) {
      whereParts.add("b.name LIKE ?");
      whereArgs.add("%" + keywordValue + "%");
    }
    if (status != null) {
      whereParts.add("a.status = ?");
      whereArgs.add(status);
    }
    String whereClause = " WHERE " + String.join(" AND ", whereParts);

    long total = zyglMap.queryForLong(
      "SELECT COUNT(*) FROM qingka_wangke_zhiya_config a "
        + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id"
        + whereClause,
      whereArgs.toArray()
    );

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> args = new ArrayList<>(whereArgs);
      args.add(offset);
      args.add(safeSize);
      rows =
        zyglMap.queryForList(
          "SELECT a.id,a.category_id,a.amount,a.discount_rate,a.days,CAST(a.status AS SIGNED) AS status,a.addtime,b.name AS category_name "
            + "FROM qingka_wangke_zhiya_config a "
            + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id"
            + whereClause
            + " ORDER BY a.id DESC LIMIT ?, ?",
          args
        );
    }

    List<Map<String, Object>> result = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("categoryId", intValue(row.get("category_id"), 0));
      item.put("categoryName", text(row.get("category_name")));
      item.put("amount", decimalText(row.get("amount")));
      item.put("discountRate", decimalText(row.get("discount_rate")));
      item.put("days", intValue(row.get("days"), 0));
      item.put("status", intValue(row.get("status"), 0));
      item.put("addtime", text(row.get("addtime")));
      result.add(item);
    }
    return PageData.of(result, total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> listCategories(Integer currentUid) {
    ensureAdmin(currentUid);

    List<Map<String, Object>> rows = zyglMap.queryForList(
      "SELECT id,name FROM qingka_wangke_fenlei WHERE status<>0 ORDER BY sort ASC, id ASC"
    );
    List<Map<String, Object>> categories = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("name", text(row.get("name")));
      categories.add(item);
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("categories", categories);
    return result;
  }

  @Override
  @Transactional
  public Integer saveConfig(Integer currentUid, ZyglConfigSaveReq request) {
    ensureAdmin(currentUid);
    if (request == null) {
      throw new ZyglBizEx(400, "request body is required");
    }

    int categoryId = requirePositive(request.getCategoryId(), "categoryId is required");
    BigDecimal amount = normalizeAmount(request.getAmount());
    BigDecimal discountRate = normalizeDiscountRate(request.getDiscountRate());
    int days = requirePositive(request.getDays(), "days is required");
    String categoryName = findCategoryName(categoryId);

    Integer configId = request.getId();
    ensureCategoryConfigUnique(categoryId, configId);
    if (configId == null || configId <= 0) {
      Integer insertedId =
        zyglMap.insertAndReturnKey(
          "INSERT INTO qingka_wangke_zhiya_config(category_id,amount,discount_rate,days,status,addtime) VALUES(?,?,?,?,1,?)",
          List.of(categoryId, amount.toPlainString(), discountRate.toPlainString(), days, nowText())
        );
      Integer savedId = insertedId;
      if (savedId == null || savedId <= 0) {
        savedId = zyglMap.queryForInteger("SELECT id FROM qingka_wangke_zhiya_config ORDER BY id DESC LIMIT 1");
      }
      int finalId = savedId == null ? 0 : savedId;
      recordAction(
        currentUid,
        "质押配置新增",
        "新增质押配置：ID="
          + finalId
          + "，分类="
          + categoryName
          + "，质押金额="
          + amount.toPlainString()
          + "，折扣比例="
          + discountRate.toPlainString()
          + "，质押天数="
          + days
          + "天",
        BigDecimal.ZERO
      );
      return finalId;
    }

    int updated =
      zyglMap.update(
        "UPDATE qingka_wangke_zhiya_config SET category_id=?, amount=?, discount_rate=?, days=? WHERE id=?",
        categoryId,
        amount.toPlainString(),
        discountRate.toPlainString(),
        days,
        configId
      );
    if (updated <= 0) {
      throw new ZyglBizEx(404, "config not found");
    }
    recordAction(
      currentUid,
      "质押配置修改",
      "修改质押配置：ID="
        + configId
        + "，分类="
        + categoryName
        + "，质押金额="
        + amount.toPlainString()
        + "，折扣比例="
        + discountRate.toPlainString()
        + "，质押天数="
        + days
        + "天",
      BigDecimal.ZERO
    );
    return configId;
  }

  private void ensureCategoryConfigUnique(int categoryId, Integer currentConfigId) {
    Integer duplicatedCount;
    if (currentConfigId != null && currentConfigId > 0) {
      duplicatedCount =
        zyglMap.queryForInteger(
          "SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE category_id=? AND status<>-1 AND id<>?",
          categoryId,
          currentConfigId
        );
    } else {
      duplicatedCount =
        zyglMap.queryForInteger(
          "SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE category_id=? AND status<>-1",
          categoryId
        );
    }
    if (intValue(duplicatedCount, 0) > 0) {
      throw new ZyglBizEx(400, "category already has a pledge config");
    }
  }

  @Override
  @Transactional
  public boolean deleteConfigs(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new ZyglBizEx(400, "ids is required");
    }
    for (Integer id : safeIds) {
      deleteSingleConfig(currentUid, id);
    }
    return true;
  }

  @Override
  @Transactional
  public boolean updateConfigStatus(Integer currentUid, Integer id, Integer status) {
    ensureAdmin(currentUid);
    int configId = requirePositive(id, "id is required");
    if (status == null) {
      throw new ZyglBizEx(400, "status must be 0 or 1");
    }
    int statusValue;
    if (status == 1) {
      statusValue = 1;
    } else if (status == 0) {
      statusValue = 0;
    } else {
      throw new ZyglBizEx(400, "status must be 0 or 1");
    }
    List<Map<String, Object>> configRows =
      zyglMap.queryForList(
        "SELECT a.id,a.category_id,b.name AS category_name,CAST(a.status AS SIGNED) AS status "
          + "FROM qingka_wangke_zhiya_config a "
          + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id "
          + "WHERE a.id=? AND a.status<>-1 LIMIT 1",
        configId
      );
    if (configRows.isEmpty()) {
      throw new ZyglBizEx(404, "config not found");
    }
    Map<String, Object> before = configRows.get(0);
    int beforeStatus = intValue(before.get("status"), 0);

    int updated = zyglMap.update(
      "UPDATE qingka_wangke_zhiya_config SET status=(CASE WHEN ? = 1 THEN 1 ELSE 0 END) WHERE id=? AND status<>-1",
      statusValue,
      configId
    );
    if (updated <= 0) {
      throw new ZyglBizEx(404, "config not found");
    }
    String beforeStatusText = beforeStatus == 1 ? "启用" : "停用";
    String afterStatusText = statusValue == 1 ? "启用" : "停用";
    recordAction(
      currentUid,
      "质押配置状态",
      "更新质押配置状态：ID="
        + configId
        + "，分类="
        + text(before.get("category_name"))
        + "，状态 "
        + beforeStatusText
        + " -> "
        + afterStatusText,
      BigDecimal.ZERO
    );
    return true;
  }

  @Override
  public Map<String, Object> listConfigUsers(Integer currentUid, Integer configId) {
    ensureAdmin(currentUid);
    int safeConfigId = requirePositive(configId, "configId is required");

    List<Map<String, Object>> rows =
      zyglMap.queryForList(
        "SELECT a.id,a.uid,CAST(a.status AS SIGNED) AS status,a.money,a.addtime,a.endtime,b.user,c.days "
          + "FROM qingka_wangke_zhiya_records a "
          + "LEFT JOIN qingka_wangke_user b ON b.uid = a.uid "
          + "LEFT JOIN qingka_wangke_zhiya_config c ON c.id = a.config_id "
          + "WHERE a.config_id=? ORDER BY a.id DESC",
        safeConfigId
      );

    List<Map<String, Object>> users = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("uid", intValue(row.get("uid"), 0));
      item.put("user", text(row.get("user")));
      item.put("status", intValue(row.get("status"), 0));
      item.put("money", decimalText(row.get("money")));
      item.put("addtime", text(row.get("addtime")));
      item.put("endtime", text(row.get("endtime")));
      item.put("days", intValue(row.get("days"), 0));
      users.add(item);
    }

    Map<String, Object> response = new LinkedHashMap<>();
    response.put("users", users);
    return response;
  }

  @Override
  public PageData<Map<String, Object>> listRecords(
    Integer currentUid,
    int page,
    int size,
    Integer uid,
    Integer categoryId,
    Integer status
  ) {
    ensureAdmin(currentUid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 100);
    int offset = (safePage - 1) * safeSize;

    List<String> whereParts = new ArrayList<>();
    List<Object> whereArgs = new ArrayList<>();
    whereParts.add("1=1");
    if (uid != null && uid > 0) {
      whereParts.add("a.uid = ?");
      whereArgs.add(uid);
    }
    if (categoryId != null && categoryId > 0) {
      whereParts.add("b.category_id = ?");
      whereArgs.add(categoryId);
    }
    if (status != null) {
      if (status == 2) {
        whereParts.add("a.status IN (0,2)");
      } else if (status == 1 || status == 3 || status == 0) {
        whereParts.add("a.status = ?");
        whereArgs.add(status);
      }
    }
    String whereClause = " WHERE " + String.join(" AND ", whereParts);

    long total =
      zyglMap.queryForLong(
        "SELECT COUNT(*) FROM qingka_wangke_zhiya_records a "
          + "LEFT JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id "
          + "LEFT JOIN qingka_wangke_fenlei c ON c.id = b.category_id "
          + "LEFT JOIN qingka_wangke_user u ON u.uid = a.uid "
          + whereClause,
        whereArgs.toArray()
      );

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> args = new ArrayList<>(whereArgs);
      args.add(offset);
      args.add(safeSize);
      rows =
        zyglMap.queryForList(
          "SELECT a.id,a.uid,u.user AS user,c.name AS category_name,a.money AS amount,b.discount_rate,b.days,a.addtime,a.endtime,CAST(a.status AS SIGNED) AS status "
            + "FROM qingka_wangke_zhiya_records a "
            + "LEFT JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id "
            + "LEFT JOIN qingka_wangke_fenlei c ON c.id = b.category_id "
            + "LEFT JOIN qingka_wangke_user u ON u.uid = a.uid "
            + whereClause
            + " ORDER BY a.id DESC LIMIT ?, ?",
          args
        );
    }

    List<Map<String, Object>> result = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("uid", intValue(row.get("uid"), 0));
      item.put("user", text(row.get("user")));
      item.put("categoryName", text(row.get("category_name")));
      item.put("amount", decimalText(row.get("amount")));
      item.put("discountRate", decimalText(row.get("discount_rate")));
      item.put("days", intValue(row.get("days"), 0));
      item.put("addtime", text(row.get("addtime")));
      item.put("endtime", text(row.get("endtime")));
      item.put("status", intValue(row.get("status"), 0));
      result.add(item);
    }

    return PageData.of(result, total, safePage, safeSize);
  }

  @Override
  @Transactional
  public boolean cancelRecord(Integer currentUid, Integer recordId) {
    ensureAdmin(currentUid);
    int safeRecordId = requirePositive(recordId, "recordId is required");

    List<Map<String, Object>> rows = zyglMap.queryForList(
      "SELECT id,uid,money,status FROM qingka_wangke_zhiya_records WHERE id=? LIMIT 1",
      safeRecordId
    );
    if (rows.isEmpty()) {
      throw new ZyglBizEx(404, "record not found");
    }

    Map<String, Object> row = rows.get(0);
    int statusValue = intValue(row.get("status"), 0);
    if (statusValue == 3) {
      throw new ZyglBizEx(400, "record already refunded");
    }

    int uid = intValue(row.get("uid"), 0);
    BigDecimal refundAmount = safeDecimal(row.get("money"));
    zyglMap.update("UPDATE qingka_wangke_user SET money = money + ? WHERE uid = ?", refundAmount.toPlainString(), uid);
    zyglMap.update(
      "UPDATE qingka_wangke_zhiya_records SET status=3, endtime=? WHERE id=?",
      nowText(),
      safeRecordId
    );
    recordAction(
      currentUid,
      "质押记录取消",
      "管理员取消质押记录：记录ID=" + safeRecordId + "，用户UID=" + uid + "，退款金额=" + refundAmount.toPlainString(),
      BigDecimal.ZERO
    );
    recordAction(
      uid,
      "质押退款",
      "管理员已取消您的质押记录：记录ID=" + safeRecordId + "，返还金额=" + refundAmount.toPlainString(),
      refundAmount
    );
    return true;
  }

  private void deleteSingleConfig(Integer currentUid, Integer id) {
    List<Map<String, Object>> configRows =
      zyglMap.queryForList(
        "SELECT a.id,a.category_id,a.amount,a.discount_rate,a.days,b.name AS category_name "
          + "FROM qingka_wangke_zhiya_config a "
          + "LEFT JOIN qingka_wangke_fenlei b ON b.id = a.category_id "
          + "WHERE a.id=? LIMIT 1",
        id
      );
    if (configRows.isEmpty()) {
      throw new ZyglBizEx(404, "config not found");
    }
    Map<String, Object> config = configRows.get(0);

    List<Map<String, Object>> activeRows =
      zyglMap.queryForList("SELECT id,uid,money FROM qingka_wangke_zhiya_records WHERE config_id=? AND status=1", id);
    BigDecimal refundTotal = BigDecimal.ZERO;
    for (Map<String, Object> record : activeRows) {
      int userId = intValue(record.get("uid"), 0);
      int recordId = intValue(record.get("id"), 0);
      BigDecimal refundAmount = safeDecimal(record.get("money"));
      refundTotal = refundTotal.add(refundAmount);
      zyglMap.update(
        "UPDATE qingka_wangke_user SET money = money + ? WHERE uid = ?",
        refundAmount.toPlainString(),
        userId
      );
      zyglMap.update("UPDATE qingka_wangke_zhiya_records SET status=3, endtime=? WHERE id=?", nowText(), recordId);
      recordAction(
        userId,
        "质押退款",
        "质押配置下线自动退款：配置ID=" + id + "，记录ID=" + recordId + "，返还金额=" + refundAmount.toPlainString(),
        refundAmount
      );
    }

    try {
      zyglMap.update("DELETE FROM qingka_wangke_zhiya_config WHERE id=?", id);
    } catch (DataIntegrityViolationException ignored) {
      zyglMap.update("UPDATE qingka_wangke_zhiya_config SET status=-1 WHERE id=?", id);
    }

    int visibleCount = intValue(
      zyglMap.queryForInteger("SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE id=? AND status<>-1", id),
      0
    );
    if (visibleCount > 0) {
      throw new ZyglBizEx(500, "delete failed");
    }
    recordAction(
      currentUid,
      "质押配置删除",
      "删除质押配置：ID="
        + id
        + "，分类="
        + text(config.get("category_name"))
        + "，质押金额="
        + decimalText(config.get("amount"))
        + "，折扣比例="
        + decimalText(config.get("discount_rate"))
        + "，质押天数="
        + intValue(config.get("days"), 0)
        + "天，退款记录="
        + activeRows.size()
        + "，退款总额="
        + refundTotal.stripTrailingZeros().toPlainString(),
      BigDecimal.ZERO
    );
  }

  private BigDecimal normalizeAmount(String value) {
    BigDecimal amount = safeDecimal(value);
    if (amount.compareTo(BigDecimal.ZERO) < 0) {
      throw new ZyglBizEx(400, "amount must be >= 0");
    }
    return amount;
  }

  private BigDecimal normalizeDiscountRate(String value) {
    BigDecimal discountRate = safeDecimal(value);
    if (discountRate.compareTo(BigDecimal.ZERO) <= 0 || discountRate.compareTo(BigDecimal.ONE) > 0) {
      throw new ZyglBizEx(400, "discountRate must be in (0,1]");
    }
    return discountRate;
  }

  private BigDecimal safeDecimal(Object value) {
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ignored) {
      throw new ZyglBizEx(400, "numeric value is invalid");
    }
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new ZyglBizEx(400, message);
    }
    return value;
  }

  private List<Integer> normalizePositiveIds(List<Integer> values) {
    if (values == null || values.isEmpty()) {
      return new ArrayList<>();
    }
    Set<Integer> set = new LinkedHashSet<>();
    for (Integer value : values) {
      if (value != null && value > 0) {
        set.add(value);
      }
    }
    return new ArrayList<>(set);
  }

  private int intValue(Object rawValue, int fallbackValue) {
    if (rawValue == null) {
      return fallbackValue;
    }
    if (rawValue instanceof Boolean booleanValue) {
      return booleanValue ? 1 : 0;
    }
    if (rawValue instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(rawValue).trim());
    } catch (Exception ignored) {
      return fallbackValue;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String decimalText(Object value) {
    try {
      return new BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
    } catch (Exception ignored) {
      return "0";
    }
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    if (trimmed.isEmpty()) {
      return null;
    }
    return trimmed;
  }

  private String findCategoryName(int categoryId) {
    List<Map<String, Object>> rows = zyglMap.queryForList("SELECT name FROM qingka_wangke_fenlei WHERE id=? LIMIT 1", categoryId);
    if (rows.isEmpty()) {
      return "分类#" + categoryId;
    }
    String name = trimToNull(text(rows.get(0).get("name")));
    return name == null ? "分类#" + categoryId : name;
  }

  private void recordAction(Integer uid, String type, String text, BigDecimal money) {
    try {
      String actionType = trimToNull(type);
      if (actionType == null) {
        actionType = "质押管理";
      }
      String actionText = text == null ? "" : text.replaceAll("\\s+", " ").trim();
      if (actionText.isEmpty()) {
        actionText = "-";
      }
      if (actionText.length() > 220) {
        actionText = actionText.substring(0, 220);
      }
      wangkeLogSvc.recordAction(uid == null ? 0 : uid, actionType, actionText, formatMoney(money));
    } catch (Exception ignore) {
    }
  }

  private String formatMoney(BigDecimal money) {
    BigDecimal value = money == null ? BigDecimal.ZERO : money;
    value = value.stripTrailingZeros();
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return "0";
    }
    if (value.compareTo(BigDecimal.ZERO) > 0) {
      return "+" + value.toPlainString();
    }
    return value.toPlainString();
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new ZyglBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new ZyglBizEx(403, "No permission");
    }
  }
}



