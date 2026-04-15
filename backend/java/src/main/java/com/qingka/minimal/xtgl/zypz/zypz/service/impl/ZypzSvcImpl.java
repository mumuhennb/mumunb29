package com.qingka.minimal.xtgl.zypz.zypz.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.zypz.zypz.dto.ZypzConfigSaveReq;
import com.qingka.minimal.xtgl.zypz.zypz.exception.ZypzBizEx;
import com.qingka.minimal.xtgl.zypz.zypz.mapper.ZypzMap;
import com.qingka.minimal.xtgl.zypz.zypz.service.ZypzSvc;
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

@Service("xtglZypzZypzSvc")
public class ZypzSvcImpl implements ZypzSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final ZypzMap zypzMap;
  private final AdminRoleSupport adminRoleSupport;

  public ZypzSvcImpl(ZypzMap zypzMap, AdminRoleSupport adminRoleSupport) {
    this.zypzMap = zypzMap;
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

    long total = zypzMap.queryForLong(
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
        zypzMap.queryForList(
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

    List<Map<String, Object>> rows = zypzMap.queryForList(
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
  public Integer saveConfig(Integer currentUid, ZypzConfigSaveReq request) {
    ensureAdmin(currentUid);
    if (request == null) {
      throw new ZypzBizEx(400, "request body is required");
    }

    int categoryId = requirePositive(request.getCategoryId(), "categoryId is required");
    BigDecimal amount = normalizeAmount(request.getAmount());
    BigDecimal discountRate = normalizeDiscountRate(request.getDiscountRate());
    int days = requirePositive(request.getDays(), "days is required");

    Integer configId = request.getId();
    ensureCategoryConfigUnique(categoryId, configId);
    if (configId == null || configId <= 0) {
      Integer insertedId =
        zypzMap.insertAndReturnKey(
          "INSERT INTO qingka_wangke_zhiya_config(category_id,amount,discount_rate,days,status,addtime) VALUES(?,?,?,?,1,?)",
          List.of(categoryId, amount.toPlainString(), discountRate.toPlainString(), days, nowText())
        );
      if (insertedId != null) {
        return insertedId;
      }
      Integer latestId = zypzMap.queryForInteger("SELECT id FROM qingka_wangke_zhiya_config ORDER BY id DESC LIMIT 1");
      return latestId == null ? 0 : latestId;
    }

    int updated =
      zypzMap.update(
        "UPDATE qingka_wangke_zhiya_config SET category_id=?, amount=?, discount_rate=?, days=? WHERE id=?",
        categoryId,
        amount.toPlainString(),
        discountRate.toPlainString(),
        days,
        configId
      );
    if (updated <= 0) {
      throw new ZypzBizEx(404, "config not found");
    }
    return configId;
  }

  private void ensureCategoryConfigUnique(int categoryId, Integer currentConfigId) {
    Integer duplicatedCount;
    if (currentConfigId != null && currentConfigId > 0) {
      duplicatedCount =
        zypzMap.queryForInteger(
          "SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE category_id=? AND status<>-1 AND id<>?",
          categoryId,
          currentConfigId
        );
    } else {
      duplicatedCount =
        zypzMap.queryForInteger(
          "SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE category_id=? AND status<>-1",
          categoryId
        );
    }
    if (intValue(duplicatedCount, 0) > 0) {
      throw new ZypzBizEx(400, "category already has a pledge config");
    }
  }

  @Override
  @Transactional
  public boolean deleteConfigs(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new ZypzBizEx(400, "ids is required");
    }
    for (Integer id : safeIds) {
      deleteSingleConfig(id);
    }
    return true;
  }

  @Override
  @Transactional
  public boolean updateConfigStatus(Integer currentUid, Integer id, Integer status) {
    ensureAdmin(currentUid);
    int configId = requirePositive(id, "id is required");
    if (status == null) {
      throw new ZypzBizEx(400, "status must be 0 or 1");
    }
    int statusValue;
    if (status == 1) {
      statusValue = 1;
    } else if (status == 0) {
      statusValue = 0;
    } else {
      throw new ZypzBizEx(400, "status must be 0 or 1");
    }

    int updated = zypzMap.update(
      "UPDATE qingka_wangke_zhiya_config SET status=(CASE WHEN ? = 1 THEN 1 ELSE 0 END) WHERE id=? AND status<>-1",
      statusValue,
      configId
    );
    if (updated <= 0) {
      throw new ZypzBizEx(404, "config not found");
    }
    return true;
  }

  @Override
  public Map<String, Object> listConfigUsers(Integer currentUid, Integer configId) {
    ensureAdmin(currentUid);
    int safeConfigId = requirePositive(configId, "configId is required");

    List<Map<String, Object>> rows =
      zypzMap.queryForList(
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
      zypzMap.queryForLong(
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
        zypzMap.queryForList(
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

    List<Map<String, Object>> rows = zypzMap.queryForList(
      "SELECT id,uid,money,status FROM qingka_wangke_zhiya_records WHERE id=? LIMIT 1",
      safeRecordId
    );
    if (rows.isEmpty()) {
      throw new ZypzBizEx(404, "record not found");
    }

    Map<String, Object> row = rows.get(0);
    int statusValue = intValue(row.get("status"), 0);
    if (statusValue == 3) {
      throw new ZypzBizEx(400, "record already refunded");
    }

    int uid = intValue(row.get("uid"), 0);
    BigDecimal refundAmount = safeDecimal(row.get("money"));
    zypzMap.update("UPDATE qingka_wangke_user SET money = money + ? WHERE uid = ?", refundAmount.toPlainString(), uid);
    zypzMap.update(
      "UPDATE qingka_wangke_zhiya_records SET status=3, endtime=? WHERE id=?",
      nowText(),
      safeRecordId
    );
    return true;
  }

  private void deleteSingleConfig(Integer id) {
    List<Map<String, Object>> configRows =
      zypzMap.queryForList("SELECT id FROM qingka_wangke_zhiya_config WHERE id=? LIMIT 1", id);
    if (configRows.isEmpty()) {
      throw new ZypzBizEx(404, "config not found");
    }

    List<Map<String, Object>> activeRows =
      zypzMap.queryForList("SELECT id,uid,money FROM qingka_wangke_zhiya_records WHERE config_id=? AND status=1", id);
    for (Map<String, Object> record : activeRows) {
      int userId = intValue(record.get("uid"), 0);
      int recordId = intValue(record.get("id"), 0);
      BigDecimal refundAmount = safeDecimal(record.get("money"));
      zypzMap.update(
        "UPDATE qingka_wangke_user SET money = money + ? WHERE uid = ?",
        refundAmount.toPlainString(),
        userId
      );
      zypzMap.update("UPDATE qingka_wangke_zhiya_records SET status=3, endtime=? WHERE id=?", nowText(), recordId);
    }

    try {
      zypzMap.update("DELETE FROM qingka_wangke_zhiya_config WHERE id=?", id);
    } catch (DataIntegrityViolationException ignored) {
      zypzMap.update("UPDATE qingka_wangke_zhiya_config SET status=-1 WHERE id=?", id);
    }

    int visibleCount = intValue(
      zypzMap.queryForInteger("SELECT COUNT(*) FROM qingka_wangke_zhiya_config WHERE id=? AND status<>-1", id),
      0
    );
    if (visibleCount > 0) {
      throw new ZypzBizEx(500, "delete failed");
    }
  }

  private BigDecimal normalizeAmount(String value) {
    BigDecimal amount = safeDecimal(value);
    if (amount.compareTo(BigDecimal.ZERO) < 0) {
      throw new ZypzBizEx(400, "amount must be >= 0");
    }
    return amount;
  }

  private BigDecimal normalizeDiscountRate(String value) {
    BigDecimal discountRate = safeDecimal(value);
    if (discountRate.compareTo(BigDecimal.ZERO) <= 0 || discountRate.compareTo(BigDecimal.ONE) > 0) {
      throw new ZypzBizEx(400, "discountRate must be in (0,1]");
    }
    return discountRate;
  }

  private BigDecimal safeDecimal(Object value) {
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ignored) {
      throw new ZypzBizEx(400, "numeric value is invalid");
    }
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new ZypzBizEx(400, message);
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

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new ZypzBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new ZypzBizEx(403, "No permission");
    }
  }
}
