package com.qingka.minimal.xtgl.zjgl.mjsz.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszCreateReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.dto.MjszUpdateReq;
import com.qingka.minimal.xtgl.zjgl.mjsz.exception.MjszBizEx;
import com.qingka.minimal.xtgl.zjgl.mjsz.mapper.MjszMap;
import com.qingka.minimal.xtgl.zjgl.mjsz.service.MjszSvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglZjglMjszSvc")
public class MjszSvcImpl implements MjszSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final MjszMap mjszMap;
  private final AdminRoleSupport adminRoleSupport;

  public MjszSvcImpl(MjszMap mjszMap, AdminRoleSupport adminRoleSupport) {
    this.mjszMap = mjszMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> list(Integer uid, int page, int size, String uidKeyword) {
    ensureAdmin(uid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 500);
    int offset = (safePage - 1) * safeSize;

    String keyword = trimToNull(uidKeyword);
    List<String> whereParts = new ArrayList<>();
    List<Object> whereArgs = new ArrayList<>();
    if (keyword != null) {
      whereParts.add("CAST(m.uid AS CHAR) LIKE ?");
      whereArgs.add("%" + keyword + "%");
    }
    String whereSql = whereParts.isEmpty() ? "" : (" WHERE " + String.join(" AND ", whereParts));

    long total = mjszMap.queryForLong(
      "SELECT COUNT(*) FROM qingka_wangke_mijia m" + whereSql,
      whereArgs.toArray()
    );

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> args = new ArrayList<>(whereArgs);
      args.add(offset);
      args.add(safeSize);
      rows =
        mjszMap.queryForList(
          "SELECT m.mid,m.uid,m.cid,m.mode,m.price,m.addtime,m.uptime,"
            + "c.name AS class_name,c.fenlei AS category_id,f.name AS category_name "
            + "FROM qingka_wangke_mijia m "
            + "LEFT JOIN qingka_wangke_class c ON c.cid = m.cid "
            + "LEFT JOIN qingka_wangke_fenlei f ON CAST(c.fenlei AS CHAR) = CAST(f.id AS CHAR)"
            + whereSql
            + " ORDER BY m.mid DESC LIMIT ?, ?",
          args.toArray()
        );
    }

    List<Map<String, Object>> result = new ArrayList<>(rows.size());
    for (Map<String, Object> source : rows) {
      Map<String, Object> target = new LinkedHashMap<>();
      target.put("mid", intValue(source.get("mid"), 0));
      target.put("uid", intValue(source.get("uid"), 0));
      target.put("cid", intValue(source.get("cid"), 0));
      target.put("mode", intValue(source.get("mode"), 0));
      target.put("price", text(source.get("price")));
      target.put("addtime", text(source.get("addtime")));
      target.put("uptime", text(source.get("uptime")));
      target.put("className", text(source.get("class_name")));
      target.put("categoryId", intValue(source.get("category_id"), 0));
      target.put("categoryName", text(source.get("category_name")));
      result.add(target);
    }

    return PageData.of(result, total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> options(Integer uid) {
    ensureAdmin(uid);

    List<Map<String, Object>> goods = mjszMap.queryForList(
      "SELECT cid AS id,name FROM qingka_wangke_class WHERE status=1 ORDER BY sort ASC, cid ASC"
    );
    List<Map<String, Object>> categories = mjszMap.queryForList(
      "SELECT id,name FROM qingka_wangke_fenlei WHERE status=1 ORDER BY sort ASC, id ASC"
    );
    List<Map<String, Object>> agents = mjszMap.queryForList(
      "SELECT u.uid AS id,u.name FROM qingka_wangke_user u "
        + "WHERE NOT EXISTS (SELECT 1 FROM qingka_wangke_user_role ur "
        + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
        + "WHERE ur.uid = u.uid AND COALESCE(r.status,1)=1 AND COALESCE(r.enabled,1)=1 "
        + "AND UPPER(TRIM(IFNULL(r.role_key,''))) IN ('R_SUPER','R_ADMIN','SUPER','ADMIN')) "
        + "ORDER BY u.uid ASC"
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("goods", goods);
    out.put("categories", categories);
    out.put("agents", agents);
    return out;
  }

  @Override
  @Transactional
  public Integer create(Integer uid, MjszCreateReq request) {
    ensureAdmin(uid);
    if (request == null) {
      throw new MjszBizEx(400, "request body is required");
    }

    int addType = normalizeAddType(request.getType());
    int targetUid = requirePositive(request.getUid(), "uid is required");
    if (adminRoleSupport.isAdminOrSuper(targetUid)) {
      throw new MjszBizEx(400, "uid cannot be admin");
    }
    int mode = normalizePricingMode(request.getMode());
    String price = normalizePrice(request.getPrice());
    validateModeAndPrice(mode, price);

    List<Integer> classIds = resolveTargetClassIds(addType, request.getCid(), request.getCidList());
    if (classIds.isEmpty()) {
      throw new MjszBizEx(400, "no class ids to insert");
    }

    String now = nowText();
    int insertedCount = 0;
    for (Integer classId : classIds) {
      insertedCount += mjszMap.update(
        "INSERT INTO qingka_wangke_mijia(uid,cid,mode,price,addtime) VALUES(?,?,?,?,?)",
        targetUid,
        classId,
        mode,
        price,
        now
      );
    }
    return insertedCount;
  }

  @Override
  @Transactional
  public void update(Integer uid, Integer mid, MjszUpdateReq request) {
    ensureAdmin(uid);
    int recordId = requirePositive(mid, "mid is required");
    if (request == null) {
      throw new MjszBizEx(400, "request body is required");
    }

    List<Map<String, Object>> rows = mjszMap.queryForList(
      "SELECT uid,cid,mode,price FROM qingka_wangke_mijia WHERE mid=? LIMIT 1",
      recordId
    );
    if (rows.isEmpty()) {
      throw new MjszBizEx(404, "mjsz record not found");
    }
    Map<String, Object> row = rows.get(0);

    int safeUid = request.getUid() == null ? intValue(row.get("uid"), 0) : requirePositive(request.getUid(), "uid must be positive");
    if (adminRoleSupport.isAdminOrSuper(safeUid)) {
      throw new MjszBizEx(400, "uid cannot be admin");
    }
    int safeCid = request.getCid() == null ? intValue(row.get("cid"), 0) : requirePositive(request.getCid(), "cid must be positive");
    int safeMode =
      request.getMode() == null ? normalizePricingMode(intValue(row.get("mode"), 0)) : normalizePricingMode(request.getMode());
    String safePrice = request.getPrice() == null ? normalizePrice(text(row.get("price"))) : normalizePrice(request.getPrice());
    validateModeAndPrice(safeMode, safePrice);

    int updated = mjszMap.update(
      "UPDATE qingka_wangke_mijia SET uid=?, cid=?, mode=?, price=?, uptime=? WHERE mid=?",
      safeUid,
      safeCid,
      safeMode,
      safePrice,
      nowText(),
      recordId
    );
    if (updated <= 0) {
      throw new MjszBizEx(500, "update failed");
    }
  }

  @Override
  @Transactional
  public void deleteBatch(Integer uid, List<Integer> ids) {
    ensureAdmin(uid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new MjszBizEx(400, "ids is required");
    }

    mjszMap.update(
      "DELETE FROM qingka_wangke_mijia WHERE mid IN (" + placeholders(safeIds.size()) + ")",
      safeIds.toArray()
    );
  }

  private List<Integer> resolveTargetClassIds(int addType, Integer singleValue, List<Integer> listValue) {
    if (addType == 0) {
      return List.of(requirePositive(singleValue, "cid is required"));
    }

    if (addType == 1) {
      List<Integer> classIds = normalizePositiveIds(listValue);
      if (classIds.isEmpty()) {
        throw new MjszBizEx(400, "cidList is required for goods batch");
      }
      return classIds;
    }

    if (addType == 2) {
      return queryClassIdsByCategoryIds(List.of(requirePositive(singleValue, "category id is required")));
    }

    List<Integer> categoryIds = normalizePositiveIds(listValue);
    if (categoryIds.isEmpty()) {
      throw new MjszBizEx(400, "cidList is required for category batch");
    }
    return queryClassIdsByCategoryIds(categoryIds);
  }

  private List<Integer> queryClassIdsByCategoryIds(List<Integer> categoryIds) {
    if (categoryIds.isEmpty()) {
      return new ArrayList<>();
    }
    List<Map<String, Object>> rows = mjszMap.queryForList(
      "SELECT cid FROM qingka_wangke_class WHERE CAST(fenlei AS UNSIGNED) IN (" + placeholders(categoryIds.size()) + ")",
      categoryIds.toArray()
    );
    List<Integer> classIds = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      int classId = intValue(row.get("cid"), 0);
      if (classId > 0) {
        classIds.add(classId);
      }
    }
    List<Integer> safeClassIds = normalizePositiveIds(classIds);
    if (safeClassIds.isEmpty()) {
      throw new MjszBizEx(400, "selected categories have no goods");
    }
    return safeClassIds;
  }

  private int normalizeAddType(Integer rawType) {
    int safeType = rawType == null ? 0 : rawType;
    if (safeType < 0 || safeType > 3) {
      throw new MjszBizEx(400, "type must be in [0,1,2,3]");
    }
    return safeType;
  }

  private int normalizePricingMode(Integer rawMode) {
    if (rawMode == null) {
      throw new MjszBizEx(400, "mode is required");
    }
    if (rawMode < 0 || rawMode > 5) {
      throw new MjszBizEx(400, "mode must be in [0,1,2,3,4,5]");
    }
    return rawMode;
  }

  private String normalizePrice(String rawPrice) {
    String price = trimToNull(rawPrice);
    if (price == null) {
      throw new MjszBizEx(400, "price is required");
    }
    try {
      return new BigDecimal(price).stripTrailingZeros().toPlainString();
    } catch (Exception ex) {
      throw new MjszBizEx(400, "price must be numeric");
    }
  }

  private void validateModeAndPrice(int mode, String normalizedPrice) {
    BigDecimal priceValue;
    try {
      priceValue = new BigDecimal(normalizedPrice);
    } catch (Exception ex) {
      throw new MjszBizEx(400, "price must be numeric");
    }

    if (mode == 4 && priceValue.compareTo(BigDecimal.ZERO) == 0) {
      throw new MjszBizEx(400, "division value cannot be 0");
    }
    if (mode == 5 && (priceValue.compareTo(BigDecimal.ZERO) <= 0 || priceValue.compareTo(new BigDecimal("100")) > 0)) {
      throw new MjszBizEx(400, "discount must be in (0,100]");
    }
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new MjszBizEx(400, message);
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

  private String placeholders(int size) {
    if (size <= 0) {
      return "";
    }
    return String.join(",", Collections.nCopies(size, "?"));
  }

  private int intValue(Object rawValue, int fallbackValue) {
    if (rawValue == null) {
      return fallbackValue;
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

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new MjszBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!adminRoleSupport.isAdminOrSuper(uid)) {
      throw new MjszBizEx(403, "No permission");
    }
  }
}
