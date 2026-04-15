package com.qingka.minimal.xtgl.hdpz.hdgl.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.hdpz.hdgl.exception.HdglBizEx;
import com.qingka.minimal.xtgl.hdpz.hdgl.mapper.HdglMap;
import com.qingka.minimal.xtgl.hdpz.hdgl.service.HdglSvc;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglHdpzHdglSvc")
public class HdglSvcImpl implements HdglSvc {
  private final HdglMap hdglMap;
  private final AdminRoleSupport adminRoleSupport;

  public HdglSvcImpl(HdglMap hdglMap, AdminRoleSupport adminRoleSupport) {
    this.hdglMap = hdglMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> listLogs(Integer currentUid, int page, int size, Integer uid, Integer hid) {
    ensureAdmin(currentUid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    List<String> whereParts = new ArrayList<>();
    List<Object> whereArguments = new ArrayList<>();
    whereParts.add("1=1");
    if (uid != null && uid > 0) {
      whereParts.add("l.uid = ?");
      whereArguments.add(uid);
    }
    if (hid != null && hid > 0) {
      whereParts.add("l.hid = ?");
      whereArguments.add(hid);
    }
    String whereClause = " WHERE " + String.join(" AND ", whereParts);

    long total = hdglMap.queryForLong("SELECT COUNT(*) FROM qingka_wangke_huodong l" + whereClause, whereArguments.toArray());

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> listArguments = new ArrayList<>(whereArguments);
      listArguments.add(offset);
      listArguments.add(safeSize);
      rows =
        hdglMap.queryForList(
          "SELECT l.id,l.uid,l.hid,l.reward,l.addtime,COALESCE(p.title,'') AS title "
            + "FROM qingka_wangke_huodong l "
            + "LEFT JOIN qingka_wangke_huodongpz p ON p.hid=l.hid"
            + whereClause
            + " ORDER BY l.id DESC LIMIT ?, ?",
          listArguments.toArray()
        );
    }

    List<Map<String, Object>> list = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", intValue(row.get("id"), 0));
      item.put("uid", intValue(row.get("uid"), 0));
      item.put("hid", intValue(row.get("hid"), 0));
      item.put("title", text(row.get("title")));
      item.put("reward", decimalText(row.get("reward")));
      item.put("addtime", text(row.get("addtime")));
      list.add(item);
    }
    return PageData.of(list, total, safePage, safeSize);
  }

  @Override
  @Transactional
  public boolean deleteLogs(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new HdglBizEx(400, "ids is required");
    }
    String placeholders = String.join(",", java.util.Collections.nCopies(safeIds.size(), "?"));
    hdglMap.update("DELETE FROM qingka_wangke_huodong WHERE id IN (" + placeholders + ")", safeIds.toArray());
    return true;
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
    if (rawValue instanceof Number number) {
      return number.intValue();
    }
    if (rawValue instanceof Boolean bool) {
      return bool ? 1 : 0;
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

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new HdglBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new HdglBizEx(403, "Permission denied");
    }
  }
}
