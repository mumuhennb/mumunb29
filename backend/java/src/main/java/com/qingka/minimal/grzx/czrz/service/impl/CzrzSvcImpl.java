package com.qingka.minimal.grzx.czrz.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.grzx.czrz.dto.CzrzClearReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzExportReq;
import com.qingka.minimal.grzx.czrz.dto.CzrzListReq;
import com.qingka.minimal.grzx.czrz.mapper.CzrzMap;
import com.qingka.minimal.grzx.czrz.service.CzrzSvc;
import com.qingka.minimal.grzx.czrz.vo.CzrzItemVo;
import com.qingka.minimal.grzx.czrz.vo.CzrzPageVo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class CzrzSvcImpl implements CzrzSvc {
  private static final int DEFAULT_PAGE_SIZE = 20;
  private static final int MAX_PAGE_SIZE = 200;
  private static final int DEFAULT_EXPORT_LIMIT = 2000;
  private static final int MAX_EXPORT_LIMIT = 10000;
  private static final String LOG_TIME_EXPR = "REPLACE(LEFT(IFNULL(l.addtime,''), 19), '/', '-')";
  private static final String SENSITIVE_TYPE_RETRY = "对接重试";
  private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

  private final CzrzMap czrzMap;
  private final AdminRoleSupport adminRoleSupport;

  public CzrzSvcImpl(CzrzMap czrzMap, AdminRoleSupport adminRoleSupport) {
    this.czrzMap = czrzMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public CzrzPageVo list(Integer currentUid, CzrzListReq request) {
    Map<String, Object> currentUser = requireUser(currentUid);
    boolean admin = isAdmin(currentUser);

    int current = resolveCurrent(request == null ? null : request.getCurrent(), request == null ? null : request.getPage());
    int size = resolveSize(request == null ? null : request.getSize(), request == null ? null : request.getLimit());
    FilterSpec filter = buildFilter(
      admin,
      currentUid,
      request == null ? null : request.getType(),
      request == null ? null : request.getTypes(),
      request == null ? null : request.getQq(),
      request == null ? null : request.getStartTime(),
      request == null ? null : request.getEndTime(),
      request == null ? null : request.getDateRange()
    );

    long total = czrzMap.countLogs(filter.getWhereSql(), filter.getArgs());
    List<Map<String, Object>> rows = czrzMap.selectLogs(filter.getWhereSql(), filter.getArgs(), (current - 1) * size, size);
    return toPage(rows, total, current, size);
  }

  @Override
  public CzrzItemVo detail(Integer currentUid, Integer id) {
    Map<String, Object> currentUser = requireUser(currentUid);
    if (id == null || id <= 0) {
      throw new BizException(400, "\u65E5\u5FD7ID\u65E0\u6548");
    }

    FilterSpec scope = buildScope(isAdmin(currentUser), currentUid);
    Map<String, Object> row = czrzMap.selectLogById(scope.getWhereSql(), scope.getArgs(), id);
    if (row == null) {
      throw new BizException(404, "\u65E5\u5FD7\u4E0D\u5B58\u5728\u6216\u65E0\u6743\u9650\u67E5\u770B");
    }
    return toItem(row);
  }

  @Override
  public List<String> listTypes(Integer currentUid) {
    Map<String, Object> currentUser = requireUser(currentUid);
    FilterSpec scope = buildScope(isAdmin(currentUser), currentUid);
    return czrzMap.listDistinctTypes(scope.getWhereSql(), scope.getArgs(), 200);
  }

  @Override
  public int clear(Integer currentUid, CzrzClearReq request) {
    Map<String, Object> currentUser = requireUser(currentUid);
    boolean admin = isAdmin(currentUser);

    List<Integer> ids = sanitizeIds(request == null ? null : request.getIds());
    boolean clearAll = request != null && Boolean.TRUE.equals(request.getAll());
    FilterSpec filter = buildFilter(
      admin,
      currentUid,
      request == null ? null : request.getType(),
      request == null ? null : request.getTypes(),
      request == null ? null : request.getQq(),
      request == null ? null : request.getStartTime(),
      request == null ? null : request.getEndTime(),
      request == null ? null : request.getDateRange()
    );

    if (ids.isEmpty() && !clearAll && !filter.hasSearchFilter()) {
      throw new BizException(400, "\u8BF7\u81F3\u5C11\u63D0\u4F9B\u6E05\u7406\u6761\u4EF6");
    }

    if (!ids.isEmpty()) {
      appendIdsFilter(filter, ids);
    }

    return czrzMap.deleteLogs(filter.getWhereSql(), filter.getArgs());
  }

  @Override
  public CzrzPageVo export(Integer currentUid, CzrzExportReq request) {
    Map<String, Object> currentUser = requireUser(currentUid);
    boolean admin = isAdmin(currentUser);

    int limit = request == null ? DEFAULT_EXPORT_LIMIT : clampInt(request.getLimit(), DEFAULT_EXPORT_LIMIT, MAX_EXPORT_LIMIT);
    FilterSpec filter = buildFilter(
      admin,
      currentUid,
      request == null ? null : request.getType(),
      request == null ? null : request.getTypes(),
      request == null ? null : request.getQq(),
      request == null ? null : request.getStartTime(),
      request == null ? null : request.getEndTime(),
      request == null ? null : request.getDateRange()
    );

    long total = czrzMap.countLogs(filter.getWhereSql(), filter.getArgs());
    List<Map<String, Object>> rows = czrzMap.selectLogsForExport(filter.getWhereSql(), filter.getArgs(), limit);
    return toPage(rows, total, 1, limit);
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "\u672A\u767B\u5F55");
    }
    Map<String, Object> user = czrzMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "\u7528\u6237\u4E0D\u5B58\u5728");
    }
    return user;
  }

  private boolean isAdmin(Map<String, Object> user) {
    return adminRoleSupport.isAdminOrSuper(toInt(user.get("uid"), 0));
  }

  private int resolveCurrent(Integer current, Integer page) {
    int value = current != null ? current : (page != null ? page : 1);
    return Math.max(value, 1);
  }

  private int resolveSize(Integer size, Integer limit) {
    int value = size != null ? size : (limit != null ? limit : DEFAULT_PAGE_SIZE);
    return clampInt(value, DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE);
  }

  private int clampInt(Integer value, int defaultValue, int max) {
    if (value == null) {
      return defaultValue;
    }
    if (value <= 0) {
      return defaultValue;
    }
    return Math.min(value, max);
  }

  private FilterSpec buildScope(boolean admin, Integer currentUid) {
    FilterSpec scope = new FilterSpec();
    scope.addClause(" AND IFNULL(TRIM(l.`type`),'') <> ?");
    scope.addArg(SENSITIVE_TYPE_RETRY);
    if (!admin) {
      scope.addClause(" AND l.uid = ?");
      scope.addArg(currentUid);
    }
    return scope;
  }

  private FilterSpec buildFilter(
    boolean admin,
    Integer currentUid,
    String type,
    String types,
    String qq,
    String startTime,
    String endTime,
    List<String> dateRange
  ) {
    FilterSpec filter = buildScope(admin, currentUid);

    String typeValue = trimToNull(type);
    if (typeValue != null) {
      filter.addClause(" AND l.`type` = ?");
      filter.addArg(typeValue);
      filter.setHasSearchFilter(true);
    }

    String keyword = trimToNull(qq);
    String fieldType = trimToNull(types);
    if (keyword != null) {
      switch (fieldType == null ? "2" : fieldType) {
        case "1" -> {
          Integer uid = safeParseInt(keyword);
          if (uid == null) {
            filter.addClause(" AND 1=0");
          } else {
            filter.addClause(" AND l.uid = ?");
            filter.addArg(uid);
          }
        }
        case "2" -> {
          filter.addClause(" AND l.`text` LIKE ?");
          filter.addArg("%" + keyword + "%");
        }
        case "3" -> {
          filter.addClause(" AND l.money LIKE ?");
          filter.addArg("%" + keyword + "%");
        }
        case "4" -> {
          filter.addClause(" AND " + LOG_TIME_EXPR + " LIKE ?");
          filter.addArg("%" + normalizeTimeText(keyword) + "%");
        }
        default -> {
          filter.addClause(" AND l.`text` LIKE ?");
          filter.addArg("%" + keyword + "%");
        }
      }
      filter.setHasSearchFilter(true);
    }

    String rangeStart = trimToNull(startTime);
    String rangeEnd = trimToNull(endTime);
    if ((rangeStart == null || rangeEnd == null) && dateRange != null && dateRange.size() >= 2) {
      if (rangeStart == null) {
        rangeStart = trimToNull(dateRange.get(0));
      }
      if (rangeEnd == null) {
        rangeEnd = trimToNull(dateRange.get(1));
      }
    }
    rangeStart = normalizeTimeBound(rangeStart, true);
    rangeEnd = normalizeTimeBound(rangeEnd, false);

    if (rangeStart != null && rangeEnd != null && rangeStart.compareTo(rangeEnd) > 0) {
      String tmp = rangeStart;
      rangeStart = rangeEnd;
      rangeEnd = tmp;
    }
    if (rangeStart != null) {
      filter.addClause(" AND " + LOG_TIME_EXPR + " >= ?");
      filter.addArg(rangeStart);
      filter.setHasSearchFilter(true);
    }
    if (rangeEnd != null) {
      filter.addClause(" AND " + LOG_TIME_EXPR + " <= ?");
      filter.addArg(rangeEnd);
      filter.setHasSearchFilter(true);
    }

    return filter;
  }

  private void appendIdsFilter(FilterSpec filter, List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return;
    }
    filter.addClause(" AND l.id IN (" + placeholders(ids.size()) + ")");
    for (Integer id : ids) {
      filter.addArg(id);
    }
    filter.setHasSearchFilter(true);
  }

  private List<Integer> sanitizeIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return List.of();
    }
    Set<Integer> unique = new LinkedHashSet<>();
    for (Integer id : ids) {
      if (id != null && id > 0) {
        unique.add(id);
      }
    }
    return new ArrayList<>(unique);
  }

  private String placeholders(int count) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < count; i++) {
      if (i > 0) {
        out.append(",");
      }
      out.append("?");
    }
    return out.toString();
  }

  private CzrzPageVo toPage(List<Map<String, Object>> rows, long total, int current, int size) {
    CzrzPageVo page = new CzrzPageVo();
    List<CzrzItemVo> records = new ArrayList<>();
    if (rows != null) {
      for (Map<String, Object> row : rows) {
        records.add(toItem(row));
      }
    }
    page.setRecords(records);
    page.setTotal(total);
    page.setCurrent(current);
    page.setSize(size);
    return page;
  }

  private CzrzItemVo toItem(Map<String, Object> row) {
    CzrzItemVo item = new CzrzItemVo();
    item.setId(toInt(row.get("id"), 0));
    item.setUid(toInt(row.get("uid"), 0));
    item.setType(text(row.get("type")));
    item.setText(text(row.get("text")));
    item.setMoney(text(row.get("money")));
    item.setSmoney(text(row.get("smoney")));
    item.setIp(text(row.get("ip")));
    item.setCity(text(row.get("city")));
    item.setAddress(text(row.get("address")));
    item.setAddtime(text(row.get("addtime")));
    return item;
  }

  private Integer safeParseInt(String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private int toInt(Object value, int defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return defaultValue;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return defaultValue;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String normalizeTimeText(String value) {
    return value.replace('/', '-');
  }

  private String normalizeTimeBound(String value, boolean start) {
    String text = trimToNull(value);
    if (text == null) {
      return null;
    }
    text = normalizeTimeText(text);

    if (text.length() == 10) {
      try {
        LocalDate date = LocalDate.parse(text, DATE_FMT);
        LocalDateTime dt = start ? date.atStartOfDay() : date.atTime(23, 59, 59);
        return dt.format(DATE_TIME_FMT);
      } catch (DateTimeParseException ignore) {
        return start ? text + " 00:00:00" : text + " 23:59:59";
      }
    }

    if (text.length() == 16) {
      text = text + ":00";
    }
    if (text.length() > 19) {
      text = text.substring(0, 19);
    }
    return text;
  }

  private static class FilterSpec {
    private final StringBuilder where = new StringBuilder(" WHERE 1=1");
    private final List<Object> args = new ArrayList<>();
    private boolean hasSearchFilter;

    public void addClause(String sql) {
      where.append(sql);
    }

    public void addArg(Object arg) {
      args.add(arg);
    }

    public String getWhereSql() {
      return where.toString();
    }

    public List<Object> getArgs() {
      return args;
    }

    public boolean hasSearchFilter() {
      return hasSearchFilter;
    }

    public void setHasSearchFilter(boolean hasSearchFilter) {
      this.hasSearchFilter = hasSearchFilter;
    }
  }
}
