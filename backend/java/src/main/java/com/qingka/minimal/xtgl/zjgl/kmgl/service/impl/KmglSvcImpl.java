package com.qingka.minimal.xtgl.zjgl.kmgl.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglCreateReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.dto.KmglUpdateReq;
import com.qingka.minimal.xtgl.zjgl.kmgl.exception.KmglBizEx;
import com.qingka.minimal.xtgl.zjgl.kmgl.mapper.KmglMap;
import com.qingka.minimal.xtgl.zjgl.kmgl.service.KmglSvc;
import java.math.BigDecimal;
import java.security.SecureRandom;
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

@Service("xtglZjglKmglSvc")
public class KmglSvcImpl implements KmglSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final SecureRandom RANDOM = new SecureRandom();

  private final KmglMap kmglMap;

  public KmglSvcImpl(KmglMap kmglMap) {
    this.kmglMap = kmglMap;
  }

  @Override
  @Transactional
  public PageData<Map<String, Object>> list(Integer uid, int page, int size) {
    ensureAdmin(uid);
    markExpiredCodes();

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 500);
    int offset = (safePage - 1) * safeSize;

    long total = kmglMap.queryForLong("SELECT COUNT(*) FROM qingka_wangke_kami");
    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      rows =
        kmglMap.queryForList(
          "SELECT id,codeKey,code,price,status,user,user_uid,usetime,addtime,uptime,onlynum,endtime "
            + "FROM qingka_wangke_kami ORDER BY id DESC LIMIT ?, ?",
          offset,
          safeSize
        );
    }

    List<Map<String, Object>> result = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("codeKey", text(row.get("codeKey")));
      item.put("code", text(row.get("code")));
      item.put("price", text(row.get("price")));
      item.put("status", text(row.get("status")));
      item.put("user", text(row.get("user")));
      item.put("userUid", text(row.get("user_uid")));
      item.put("useTime", text(row.get("usetime")));
      item.put("addTime", text(row.get("addtime")));
      item.put("updateTime", text(row.get("uptime")));
      item.put("limitPerBatch", text(row.get("onlynum")));
      item.put("expireAt", text(row.get("endtime")));
      result.add(item);
    }
    return PageData.of(result, total, safePage, safeSize);
  }

  @Override
  @Transactional
  public Integer create(Integer uid, KmglCreateReq request) {
    ensureAdmin(uid);
    if (request == null) {
      throw new KmglBizEx(400, "request body is required");
    }

    String codeKey = trimToNull(request.getCodeKey());
    if (codeKey == null) {
      throw new KmglBizEx(400, "codeKey is required");
    }
    String price = normalizePrice(request.getPrice());
    int quantity = request.getQuantity() == null ? 0 : request.getQuantity();
    if (quantity <= 0) {
      throw new KmglBizEx(400, "quantity must be positive");
    }

    String limitPerBatch = "";
    if (request.getLimitPerBatch() != null && request.getLimitPerBatch() > 0) {
      limitPerBatch = String.valueOf(request.getLimitPerBatch());
    }
    String expireAt = normalizeOptionalDatetime(request.getExpireAt());
    String now = nowText();

    int insertedCount = 0;
    for (int i = 0; i < quantity; i++) {
      insertedCount += kmglMap.update(
        "INSERT INTO qingka_wangke_kami(codeKey,code,price,status,addtime,onlynum,endtime) VALUES(?,?,?,?,?,?,?)",
        codeKey,
        generateCardCode(codeKey, now, i),
        price,
        "1",
        now,
        limitPerBatch,
        expireAt
      );
    }
    return insertedCount;
  }

  @Override
  @Transactional
  public void update(Integer uid, Integer id, KmglUpdateReq request) {
    ensureAdmin(uid);
    int recordId = requirePositive(id, "id is required");
    if (request == null) {
      throw new KmglBizEx(400, "request body is required");
    }

    List<Map<String, Object>> rows = kmglMap.queryForList(
      "SELECT id,codeKey,price,status FROM qingka_wangke_kami WHERE id=? LIMIT 1",
      recordId
    );
    if (rows.isEmpty()) {
      throw new KmglBizEx(404, "kmgl record not found");
    }
    Map<String, Object> row = rows.get(0);

    String codeKey = trimToNull(request.getCodeKey());
    if (codeKey == null) {
      codeKey = text(row.get("codeKey"));
    }
    String price = request.getPrice() == null ? text(row.get("price")) : normalizePrice(request.getPrice());
    String status = normalizeStatus(request.getStatus(), text(row.get("status")));

    kmglMap.update(
      "UPDATE qingka_wangke_kami SET codeKey=?, price=?, status=?, uptime=? WHERE id=?",
      codeKey,
      price,
      status,
      nowText(),
      recordId
    );
  }

  @Override
  @Transactional
  public void markUsed(Integer uid, Integer id) {
    ensureAdmin(uid);
    int recordId = requirePositive(id, "id is required");
    int updated = kmglMap.update(
      "UPDATE qingka_wangke_kami SET status='0', uptime=? WHERE id=? AND status='1'",
      nowText(),
      recordId
    );
    if (updated <= 0) {
      throw new KmglBizEx(400, "only unused records can be marked as used");
    }
  }

  @Override
  @Transactional
  public void deleteBatch(Integer uid, List<Integer> ids) {
    ensureAdmin(uid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new KmglBizEx(400, "ids is required");
    }
    kmglMap.update(
      "DELETE FROM qingka_wangke_kami WHERE id IN (" + placeholders(safeIds.size()) + ")",
      safeIds.toArray()
    );
  }

  private void markExpiredCodes() {
    kmglMap.update(
      "UPDATE qingka_wangke_kami "
        + "SET status='2', uptime=? "
        + "WHERE status='1' "
        + "AND endtime IS NOT NULL AND TRIM(endtime) <> '' "
        + "AND STR_TO_DATE(SUBSTRING_INDEX(endtime,'--',1),'%Y-%m-%d %H:%i:%s') IS NOT NULL "
        + "AND STR_TO_DATE(SUBSTRING_INDEX(endtime,'--',1),'%Y-%m-%d %H:%i:%s') < NOW()",
      nowText()
    );
  }

  private String generateCardCode(String codeKey, String now, int index) {
    String seed = Integer.toHexString(Math.abs(codeKey.hashCode()));
    String timePart = Long.toHexString(System.currentTimeMillis());
    String randomPart = String.format("%05d", RANDOM.nextInt(100000));
    String indexPart = String.format("%03d", index % 1000);
    String shortNow = now.replace("-", "").replace(":", "").replace(" ", "");
    String rawCode = timePart + seed + shortNow.substring(Math.max(0, shortNow.length() - 6)) + randomPart + indexPart;
    return rawCode.substring(0, Math.min(rawCode.length(), 22));
  }

  private String normalizePrice(String rawPrice) {
    String price = trimToNull(rawPrice);
    if (price == null) {
      throw new KmglBizEx(400, "price is required");
    }
    try {
      BigDecimal decimal = new BigDecimal(price);
      if (decimal.compareTo(BigDecimal.ZERO) <= 0) {
        throw new KmglBizEx(400, "price must be positive");
      }
      return decimal.stripTrailingZeros().toPlainString();
    } catch (KmglBizEx ex) {
      throw ex;
    } catch (Exception ex) {
      throw new KmglBizEx(400, "price must be numeric");
    }
  }

  private String normalizeOptionalDatetime(String rawValue) {
    String datetimeText = trimToNull(rawValue);
    if (datetimeText == null) {
      return "";
    }
    try {
      LocalDateTime parsed = LocalDateTime.parse(datetimeText, DATETIME);
      return parsed.format(DATETIME);
    } catch (Exception ignored) {
      throw new KmglBizEx(400, "expireAt must be yyyy-MM-dd HH:mm:ss");
    }
  }

  private String normalizeStatus(Integer requestStatus, String fallbackStatus) {
    if (requestStatus == null) {
      String status = trimToNull(fallbackStatus);
      if (status == null || !Set.of("0", "1", "2").contains(status)) {
        return "1";
      }
      return status;
    }
    if (requestStatus < 0 || requestStatus > 2) {
      throw new KmglBizEx(400, "status must be in [0,1,2]");
    }
    return String.valueOf(requestStatus);
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new KmglBizEx(400, message);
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

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private int intValue(Object value, int fallbackValue) {
    if (value == null) {
      return fallbackValue;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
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

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new KmglBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    long matched =
      kmglMap.queryForLong(
        """
        SELECT COUNT(*)
        FROM qingka_wangke_user_role ur
        INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
        WHERE ur.uid = ?
          AND r.status = 1
          AND r.enabled = 1
          AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER','SUPER')
        """,
        uid
      );
    if (matched <= 0L) {
      throw new KmglBizEx(403, "No permission");
    }
  }
}
