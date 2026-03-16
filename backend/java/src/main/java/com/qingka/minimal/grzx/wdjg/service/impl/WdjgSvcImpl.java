package com.qingka.minimal.grzx.wdjg.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.wdjg.mapper.WdjgMap;
import com.qingka.minimal.grzx.wdjg.service.WdjgSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class WdjgSvcImpl implements WdjgSvc {
  private final WdjgMap wdjgMap;

  public WdjgSvcImpl(WdjgMap wdjgMap) {
    this.wdjgMap = wdjgMap;
  }

  @Override
  public Map<String, Object> list(Integer uid, Map<String, Object> payload) {
    Map<String, Object> user = requireUser(uid);
    BigDecimal addPrice = toDecimal(user.get("addprice"));
    if (addPrice.compareTo(BigDecimal.ZERO) <= 0) {
      addPrice = BigDecimal.ONE;
    }

    int page = Math.max(1, toInt(firstNonNull(payload.get("page"), payload.get("curr")), 1));
    int limit = toInt(firstNonNull(firstNonNull(payload.get("limit"), payload.get("pageSize")), payload.get("pagesize")), 20);
    if (limit <= 0) {
      limit = 20;
    }
    if (limit > 1000) {
      limit = 1000;
    }
    int offset = (page - 1) * limit;

    String fenleiId = trim(text(firstNonNull(payload.get("fenleiId"), firstNonNull(payload.get("cid"), mapGet(payload, "cx", "cid")))));
    String status = trim(text(firstNonNull(payload.get("status"), mapGet(payload, "cx", "status"))));
    String name = trim(text(firstNonNull(payload.get("name"), mapGet(payload, "cx", "name"))));

    StringBuilder where = new StringBuilder(" WHERE 1=1");
    List<Object> args = new ArrayList<>();
    if (name != null) {
      where.append(" AND qkc.name LIKE ?");
      args.add("%" + name + "%");
    }
    if (fenleiId != null) {
      where.append(" AND qkc.fenlei = ?");
      args.add(fenleiId);
    }
    if ("1".equals(status) || "0".equals(status)) {
      where.append(" AND qkc.status = ?");
      args.add(status);
    }

    long count = wdjgMap.countClasses(where.toString(), args);
    List<Map<String, Object>> rows = wdjgMap.selectClassPricePage(where.toString(), args, offset, limit);

    List<Map<String, Object>> data = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("sort", nvl(text(row.get("sort")), "0"));
      item.put("cid", nvl(text(row.get("cid")), "0"));
      item.put("fenlei", nvl(text(row.get("fenlei")), "0"));
      item.put("fenlei_name", nvl(trim(text(row.get("fenlei_name"))), "-"));
      item.put("name", nvl(trim(text(row.get("name"))), "-"));
      item.put("content", nvl(text(row.get("content")), ""));
      int rowStatus = toInt(row.get("status"), 0);
      item.put("status", rowStatus);
      item.put("status_text", rowStatus == 1 ? "\u4E0A\u67B6" : "\u4E0B\u67B6");

      BigDecimal basePrice = toDecimal(row.get("price"));
      item.put("top_price", basePrice.multiply(new BigDecimal("0.2")).setScale(2, RoundingMode.HALF_UP));
      item.put("user_price", basePrice.multiply(addPrice).setScale(2, RoundingMode.HALF_UP));
      item.put("addtime", nvl(text(row.get("addtime")), ""));
      data.add(item);
    }

    Map<String, Object> result = new LinkedHashMap<>();
    result.put("count", count);
    result.put("data", data);
    result.put("page", page);
    result.put("limit", limit);
    return result;
  }

  @Override
  public List<Map<String, Object>> fenleiOptions(Integer uid) {
    requireUser(uid);
    return wdjgMap.selectFenleiOptions();
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "\u672A\u767B\u5F55");
    }
    Map<String, Object> user = wdjgMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "\u7528\u6237\u4E0D\u5B58\u5728");
    }
    return user;
  }

  private Object firstNonNull(Object first, Object second) {
    return first == null ? second : first;
  }

  @SuppressWarnings("unchecked")
  private Object mapGet(Map<String, Object> source, String key, String field) {
    if (source == null) {
      return null;
    }
    Object value = source.get(key);
    if (!(value instanceof Map<?, ?> nested)) {
      return null;
    }
    return ((Map<String, Object>) nested).get(field);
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
    } catch (Exception ex) {
      return defaultValue;
    }
  }

  private BigDecimal toDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal number) {
      return number;
    }
    if (value instanceof Number number) {
      return BigDecimal.valueOf(number.doubleValue());
    }
    try {
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ex) {
      return BigDecimal.ZERO;
    }
  }

  private String text(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String nvl(String value, String defaultValue) {
    return value == null ? defaultValue : value;
  }
}
