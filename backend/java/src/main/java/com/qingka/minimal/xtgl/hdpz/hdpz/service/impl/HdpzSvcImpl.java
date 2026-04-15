package com.qingka.minimal.xtgl.hdpz.hdpz.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.hdpz.hdpz.dto.HdpzSaveReq;
import com.qingka.minimal.xtgl.hdpz.hdpz.exception.HdpzBizEx;
import com.qingka.minimal.xtgl.hdpz.hdpz.mapper.HdpzMap;
import com.qingka.minimal.xtgl.hdpz.hdpz.service.HdpzSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglHdpzHdpzSvc")
public class HdpzSvcImpl implements HdpzSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Set<String> SUPPORTED_TYPES =
    Set.of("invite_reward", "spend_day_reward", "spend_master_reward", "recharge_total_reward");

  private final HdpzMap hdpzMap;
  private final AdminRoleSupport adminRoleSupport;

  public HdpzSvcImpl(HdpzMap hdpzMap, AdminRoleSupport adminRoleSupport) {
    this.hdpzMap = hdpzMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> listActivities(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String type,
    Integer status
  ) {
    ensureAdmin(currentUid);
    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    List<String> whereParts = new ArrayList<>();
    List<Object> whereArguments = new ArrayList<>();
    whereParts.add("1=1");

    String keywordValue = trimToNull(keyword);
    if (keywordValue != null) {
      whereParts.add("title LIKE ?");
      whereArguments.add("%" + keywordValue + "%");
    }
    String typeValue = trimToNull(type);
    if (typeValue != null) {
      whereParts.add("type = ?");
      whereArguments.add(typeValue);
    }
    if (status != null && (status == 0 || status == 1)) {
      whereParts.add("status = ?");
      whereArguments.add(status);
    }
    String whereClause = " WHERE " + String.join(" AND ", whereParts);

    long total = hdpzMap.queryForLong("SELECT COUNT(*) FROM qingka_wangke_huodongpz" + whereClause, whereArguments.toArray());

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> listArguments = new ArrayList<>(whereArguments);
      listArguments.add(offset);
      listArguments.add(safeSize);
      rows =
        hdpzMap.queryForList(
          "SELECT hid,title,type,content,require_value,reward,start_time,end_time,status,sort,addtime,endtime "
            + "FROM qingka_wangke_huodongpz"
            + whereClause
            + " ORDER BY sort ASC, hid DESC LIMIT ?, ?",
          listArguments.toArray()
        );
    }

    List<Map<String, Object>> list = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("hid", intValue(row.get("hid"), 0));
      item.put("title", text(row.get("title")));
      item.put("type", text(row.get("type")));
      item.put("content", text(row.get("content")));
      item.put("requireValue", decimalText(row.get("require_value")));
      item.put("reward", decimalText(row.get("reward")));
      item.put("startTime", text(row.get("start_time")));
      item.put("endTime", text(row.get("end_time")));
      item.put("status", intValue(row.get("status"), 0));
      item.put("sort", intValue(row.get("sort"), 0));
      item.put("addtime", text(row.get("addtime")));
      item.put("endtime", text(row.get("endtime")));
      list.add(item);
    }
    return PageData.of(list, total, safePage, safeSize);
  }

  @Override
  @Transactional
  public Integer saveActivity(Integer currentUid, HdpzSaveReq request) {
    ensureAdmin(currentUid);
    if (request == null) {
      throw new HdpzBizEx(400, "request body is required");
    }

    String title = trimToNull(request.getTitle());
    String type = trimToNull(request.getType());
    if (title == null || type == null) {
      throw new HdpzBizEx(400, "title and type are required");
    }
    if (!SUPPORTED_TYPES.contains(type)) {
      throw new HdpzBizEx(400, "type is invalid");
    }

    BigDecimal requireValue = requireNumeric(request.getRequireValue(), "requireValue must be numeric");
    BigDecimal reward = requireNumeric(request.getReward(), "reward must be numeric");
    if (reward.compareTo(BigDecimal.ZERO) < 0) {
      throw new HdpzBizEx(400, "reward must be >= 0");
    }

    String content = request.getContent() == null ? "" : request.getContent().trim();
    String startTime = normalizeDatetimeOrEmpty(request.getStartTime(), "startTime format invalid");
    String endTime = normalizeDatetimeOrEmpty(request.getEndTime(), "endTime format invalid");
    if (!startTime.isEmpty() && !endTime.isEmpty()) {
      LocalDateTime startDateTime = LocalDateTime.parse(startTime, DATETIME);
      LocalDateTime endDateTime = LocalDateTime.parse(endTime, DATETIME);
      if (endDateTime.isBefore(startDateTime)) {
        throw new HdpzBizEx(400, "endTime must be greater than or equal to startTime");
      }
    }

    int sort = request.getSort() == null ? 0 : request.getSort();
    int status = request.getStatus() == null ? 1 : request.getStatus();
    if (status != 0 && status != 1) {
      status = 1;
    }

    Integer hid = request.getHid();
    if (hid == null || hid <= 0) {
      hdpzMap.update(
        "INSERT INTO qingka_wangke_huodongpz(title,type,content,require_value,reward,start_time,end_time,status,sort,addtime) "
          + "VALUES(?,?,?,?,?,?,?,?,?,?)",
        title,
        type,
        content,
        requireValue.toPlainString(),
        reward.toPlainString(),
        startTime.isEmpty() ? null : startTime,
        endTime.isEmpty() ? null : endTime,
        status,
        sort,
        nowText()
      );
      Integer insertedId = hdpzMap.queryForInteger("SELECT hid FROM qingka_wangke_huodongpz ORDER BY hid DESC LIMIT 1");
      return insertedId == null ? 0 : insertedId;
    }

    int updated =
      hdpzMap.update(
        "UPDATE qingka_wangke_huodongpz "
          + "SET title=?,type=?,content=?,require_value=?,reward=?,start_time=?,end_time=?,status=?,sort=?,endtime=? "
          + "WHERE hid=?",
        title,
        type,
        content,
        requireValue.toPlainString(),
        reward.toPlainString(),
        startTime.isEmpty() ? null : startTime,
        endTime.isEmpty() ? null : endTime,
        status,
        sort,
        nowText(),
        hid
      );
    if (updated <= 0) {
      throw new HdpzBizEx(404, "activity not found");
    }
    return hid;
  }

  @Override
  @Transactional
  public boolean deleteActivities(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new HdpzBizEx(400, "ids is required");
    }

    String placeholders = String.join(",", java.util.Collections.nCopies(safeIds.size(), "?"));
    Object[] args = safeIds.toArray();
    hdpzMap.update("DELETE FROM qingka_wangke_huodong WHERE hid IN (" + placeholders + ")", args);
    hdpzMap.update("DELETE FROM qingka_wangke_huodongpz WHERE hid IN (" + placeholders + ")", args);
    return true;
  }

  @Override
  public PageData<Map<String, Object>> listReceiveLogs(
    Integer currentUid,
    int page,
    int size,
    Integer uid,
    Integer hid
  ) {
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

    long total = hdpzMap.queryForLong(
      "SELECT COUNT(*) FROM qingka_wangke_huodong l" + whereClause,
      whereArguments.toArray()
    );

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> listArguments = new ArrayList<>(whereArguments);
      listArguments.add(offset);
      listArguments.add(safeSize);
      rows =
        hdpzMap.queryForList(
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
  public boolean deleteReceiveLogs(Integer currentUid, List<Integer> ids) {
    ensureAdmin(currentUid);
    List<Integer> safeIds = normalizePositiveIds(ids);
    if (safeIds.isEmpty()) {
      throw new HdpzBizEx(400, "ids is required");
    }
    String placeholders = String.join(",", java.util.Collections.nCopies(safeIds.size(), "?"));
    hdpzMap.update("DELETE FROM qingka_wangke_huodong WHERE id IN (" + placeholders + ")", safeIds.toArray());
    return true;
  }

  @Override
  public Map<String, Object> userSummary(Integer currentUid, int limit) {
    ensureAuthenticated(currentUid);
    int safeLimit = Math.min(Math.max(limit, 1), 10);

    UserActivityStats stats = buildUserStats(currentUid);
    List<Map<String, Object>> rows =
      hdpzMap.queryForList(
        "SELECT hid,title,type,content,require_value,reward,start_time,end_time,sort,status "
          + "FROM qingka_wangke_huodongpz WHERE status=1 ORDER BY sort ASC, hid DESC LIMIT ?",
        safeLimit
      );
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("list", buildUserViewList(currentUid, rows, stats));
    return response;
  }

  @Override
  public PageData<Map<String, Object>> userList(Integer currentUid, int page, int size) {
    ensureAuthenticated(currentUid);
    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    long total = hdpzMap.queryForLong("SELECT COUNT(*) FROM qingka_wangke_huodongpz WHERE status=1");

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      rows =
        hdpzMap.queryForList(
          "SELECT hid,title,type,content,require_value,reward,start_time,end_time,sort,status,addtime,endtime "
            + "FROM qingka_wangke_huodongpz WHERE status=1 ORDER BY sort ASC, hid DESC LIMIT ?, ?",
          offset,
          safeSize
        );
    }
    UserActivityStats stats = buildUserStats(currentUid);
    List<Map<String, Object>> list = buildUserViewList(currentUid, rows, stats);
    return PageData.of(list, total, safePage, safeSize);
  }

  @Override
  @Transactional
  public boolean receiveReward(Integer currentUid, Integer hid) {
    ensureAuthenticated(currentUid);
    int activityId = requirePositive(hid, "hid is required");

    List<Map<String, Object>> rows =
      hdpzMap.queryForList("SELECT * FROM qingka_wangke_huodongpz WHERE hid=? AND status=1 LIMIT 1", activityId);
    if (rows.isEmpty()) {
      throw new HdpzBizEx(404, "activity not found");
    }
    Map<String, Object> activity = rows.get(0);
    assertInActivityTime(activity, LocalDateTime.now());

    Integer alreadyReceived =
      hdpzMap.queryForInteger("SELECT COUNT(*) FROM qingka_wangke_huodong WHERE uid=? AND hid=?", currentUid, activityId);
    if (alreadyReceived != null && alreadyReceived > 0) {
      throw new HdpzBizEx(400, "already received");
    }

    BigDecimal requireValue = safeDecimal(activity.get("require_value"));
    BigDecimal progressValue = computeProgressByType(text(activity.get("type")), buildUserStats(currentUid));
    if (requireValue.compareTo(BigDecimal.ZERO) > 0 && progressValue.compareTo(requireValue) < 0) {
      throw new HdpzBizEx(400, "condition not met");
    }

    BigDecimal reward = safeDecimal(activity.get("reward"));
    if (reward.compareTo(BigDecimal.ZERO) <= 0) {
      throw new HdpzBizEx(400, "invalid reward");
    }

    int inserted =
      hdpzMap.update(
        "INSERT INTO qingka_wangke_huodong(uid,hid,reward,addtime) "
          + "SELECT ?,?,?,? FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM qingka_wangke_huodong WHERE uid=? AND hid=?)",
        currentUid,
        activityId,
        reward.toPlainString(),
        nowText(),
        currentUid,
        activityId
      );
    if (inserted <= 0) {
      throw new HdpzBizEx(400, "already received");
    }

    hdpzMap.update(
      "UPDATE qingka_wangke_user SET money = CAST(money AS DECIMAL(18,6)) + ? WHERE uid=?",
      reward.toPlainString(),
      currentUid
    );
    return true;
  }

  private List<Map<String, Object>> buildUserViewList(Integer currentUid, List<Map<String, Object>> activityRows, UserActivityStats stats) {
    List<Map<String, Object>> list = new ArrayList<>(activityRows.size());
    LocalDateTime now = LocalDateTime.now();
    for (Map<String, Object> activity : activityRows) {
      int hid = intValue(activity.get("hid"), 0);
      String type = text(activity.get("type"));
      BigDecimal requireValue = safeDecimal(activity.get("require_value"));
      BigDecimal reward = safeDecimal(activity.get("reward"));
      BigDecimal progressValue = computeProgressByType(type, stats);
      double percent = requireValue.compareTo(BigDecimal.ZERO) > 0
        ? progressValue.multiply(new BigDecimal("100")).divide(requireValue, 2, RoundingMode.HALF_UP).doubleValue()
        : 0D;
      if (percent > 100D) {
        percent = 100D;
      }
      boolean inTime = isInActivityTime(activity, now);
      boolean received = hasReceived(currentUid, hid);

      String receiveStatus = "not_reached";
      int canReceive = 0;
      if (!inTime) {
        receiveStatus = "ended";
      } else if (received) {
        receiveStatus = "received";
      } else if (requireValue.compareTo(BigDecimal.ZERO) > 0 && progressValue.compareTo(requireValue) >= 0) {
        receiveStatus = "claimable";
        canReceive = 1;
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("hid", hid);
      item.put("title", text(activity.get("title")));
      item.put("type", type);
      item.put("typeText", typeText(type));
      item.put("content", text(activity.get("content")));
      item.put("requireValue", requireValue.stripTrailingZeros().toPlainString());
      item.put("requireText", requireText(type, requireValue));
      item.put("reward", reward.stripTrailingZeros().toPlainString());
      item.put("progressValue", progressValue.stripTrailingZeros().toPlainString());
      item.put("progressPercent", percent);
      item.put("receiveStatus", receiveStatus);
      item.put("canReceive", canReceive);
      item.put("received", received ? 1 : 0);
      item.put("timeText", timeText(activity));
      item.put("startTime", text(activity.get("start_time")));
      item.put("endTime", text(activity.get("end_time")));
      item.put("sort", intValue(activity.get("sort"), 0));
      item.put("addtime", text(activity.get("addtime")));
      item.put("endtime", text(activity.get("endtime")));
      list.add(item);
    }
    return list;
  }

  private UserActivityStats buildUserStats(Integer uid) {
    Integer inviteCountValue = hdpzMap.queryForInteger("SELECT COUNT(*) FROM qingka_wangke_user WHERE uuid=?", uid);
    int inviteCount = inviteCountValue == null ? 0 : inviteCountValue;

    Map<String, Object> feeRow =
      hdpzMap.queryForMap(
        "SELECT "
          + "COALESCE(SUM(CASE WHEN addtime >= DATE_FORMAT(NOW(), '%Y-%m-%d 00:00:00') "
          + "AND addtime < DATE_FORMAT(DATE_ADD(NOW(), INTERVAL 1 DAY), '%Y-%m-%d 00:00:00') "
          + "THEN CAST(fees AS DECIMAL(18,6)) ELSE 0 END),0) AS today_fee, "
          + "COALESCE(SUM(CAST(fees AS DECIMAL(18,6))),0) AS total_fee "
          + "FROM qingka_wangke_order WHERE uid=?",
        uid
      );

    BigDecimal todayFee = safeDecimal(feeRow.get("today_fee"));
    BigDecimal totalFee = safeDecimal(feeRow.get("total_fee"));
    Object totalRechargeObject =
      hdpzMap.queryForObject("SELECT COALESCE(zcz,0) FROM qingka_wangke_user WHERE uid=? LIMIT 1", Object.class, uid);
    BigDecimal totalRecharge = safeDecimal(totalRechargeObject);

    return new UserActivityStats(inviteCount, todayFee, totalFee, totalRecharge);
  }

  private BigDecimal computeProgressByType(String type, UserActivityStats stats) {
    if ("invite_reward".equals(type)) {
      return BigDecimal.valueOf(stats.inviteCount());
    }
    if ("spend_day_reward".equals(type)) {
      return stats.todayFee();
    }
    if ("spend_master_reward".equals(type)) {
      return stats.totalFee();
    }
    if ("recharge_total_reward".equals(type)) {
      return stats.totalRecharge();
    }
    return BigDecimal.ZERO;
  }

  private boolean hasReceived(Integer uid, int hid) {
    Integer value = hdpzMap.queryForInteger("SELECT COUNT(*) FROM qingka_wangke_huodong WHERE uid=? AND hid=? LIMIT 1", uid, hid);
    return value != null && value > 0;
  }

  private String typeText(String type) {
    if ("invite_reward".equals(type)) {
      return "invite_reward";
    }
    if ("spend_day_reward".equals(type)) {
      return "spend_day_reward";
    }
    if ("spend_master_reward".equals(type)) {
      return "spend_master_reward";
    }
    if ("recharge_total_reward".equals(type)) {
      return "recharge_total_reward";
    }
    return type == null ? "-" : type;
  }

  private String requireText(String type, BigDecimal requireValue) {
    String valueText = requireValue.stripTrailingZeros().toPlainString();
    if ("invite_reward".equals(type)) {
      return "invite >= " + valueText;
    }
    if ("spend_day_reward".equals(type)) {
      return "spend_day >= " + valueText;
    }
    if ("spend_master_reward".equals(type)) {
      return "spend_total >= " + valueText;
    }
    if ("recharge_total_reward".equals(type)) {
      return "recharge_total >= " + valueText;
    }
    return valueText;
  }

  private boolean isInActivityTime(Map<String, Object> activity, LocalDateTime now) {
    String startTime = trimToNull(text(activity.get("start_time")));
    String endTime = trimToNull(text(activity.get("end_time")));
    if (startTime != null) {
      LocalDateTime start = LocalDateTime.parse(startTime, DATETIME);
      if (now.isBefore(start)) {
        return false;
      }
    }
    if (endTime != null) {
      LocalDateTime end = LocalDateTime.parse(endTime, DATETIME);
      if (now.isAfter(end)) {
        return false;
      }
    }
    return true;
  }

  private void assertInActivityTime(Map<String, Object> activity, LocalDateTime now) {
    String startTime = trimToNull(text(activity.get("start_time")));
    String endTime = trimToNull(text(activity.get("end_time")));
    if (startTime != null && now.isBefore(LocalDateTime.parse(startTime, DATETIME))) {
      throw new HdpzBizEx(400, "activity not started");
    }
    if (endTime != null && now.isAfter(LocalDateTime.parse(endTime, DATETIME))) {
      throw new HdpzBizEx(400, "activity ended");
    }
  }

  private String timeText(Map<String, Object> activity) {
    String startTime = trimToNull(text(activity.get("start_time")));
    String endTime = trimToNull(text(activity.get("end_time")));
    if (startTime == null && endTime == null) {
      return "-";
    }
    return (startTime == null ? "unlimited" : startTime) + " ~ " + (endTime == null ? "unlimited" : endTime);
  }

  private String normalizeDatetimeOrEmpty(String value, String errorMessage) {
    String trimmed = trimToNull(value);
    if (trimmed == null) {
      return "";
    }
    try {
      LocalDateTime dateTime = LocalDateTime.parse(trimmed, DATETIME);
      return dateTime.format(DATETIME);
    } catch (Exception ignored) {
      throw new HdpzBizEx(400, errorMessage);
    }
  }

  private BigDecimal requireNumeric(String value, String errorMessage) {
    String trimmed = trimToNull(value);
    if (trimmed == null) {
      throw new HdpzBizEx(400, errorMessage);
    }
    try {
      return new BigDecimal(trimmed);
    } catch (Exception ignored) {
      throw new HdpzBizEx(400, errorMessage);
    }
  }

  private BigDecimal safeDecimal(Object value) {
    try {
      return new BigDecimal(String.valueOf(value)).stripTrailingZeros();
    } catch (Exception ignored) {
      return BigDecimal.ZERO;
    }
  }

  private String decimalText(Object value) {
    return safeDecimal(value).toPlainString();
  }

  private int requirePositive(Integer value, String message) {
    if (value == null || value <= 0) {
      throw new HdpzBizEx(400, message);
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

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new HdpzBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new HdpzBizEx(403, "Permission denied");
    }
  }

  private record UserActivityStats(int inviteCount, BigDecimal todayFee, BigDecimal totalFee, BigDecimal totalRecharge) {}
}
