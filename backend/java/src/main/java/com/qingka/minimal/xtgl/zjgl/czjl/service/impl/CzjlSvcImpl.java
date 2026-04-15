package com.qingka.minimal.xtgl.zjgl.czjl.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.zjgl.czjl.exception.CzjlBizEx;
import com.qingka.minimal.xtgl.zjgl.czjl.mapper.CzjlMap;
import com.qingka.minimal.xtgl.zjgl.czjl.service.CzjlSvc;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("xtglZjglCzjlSvc")
public class CzjlSvcImpl implements CzjlSvc {
  private static final String CN_PAID = "\u5df2\u652f\u4ed8";
  private static final String CN_UNPAID = "\u672a\u652f\u4ed8";
  private static final String CN_ALIPAY = "\u652f\u4ed8\u5b9d";
  private static final String CN_WECHAT = "\u5fae\u4fe1";
  private static final String CN_KAMI = "\u5361\u5bc6";
  private static final String CN_UNKNOWN = "\u672a\u77e5";
  private static final String CN_NOT_PAID = "\u652f\u4ed8\u672a\u5b8c\u6210";

  private final CzjlMap czjlMap;
  private final AdminRoleSupport adminRoleSupport;

  public CzjlSvcImpl(CzjlMap czjlMap, AdminRoleSupport adminRoleSupport) {
    this.czjlMap = czjlMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String paytype
  ) {
    ensureAuthenticated(uid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 100);
    int offset = (safePage - 1) * safeSize;

    SqlFilter sqlFilter = buildSqlFilter(uid, keyword, status, paytype);

    long total = czjlMap.queryForLong(
      "SELECT COUNT(*) FROM qingka_wangke_pay" + sqlFilter.whereClause(),
      sqlFilter.arguments().toArray()
    );

    List<Map<String, Object>> rawRows = new ArrayList<>();
    if (total > 0) {
      List<Object> listArgs = new ArrayList<>(sqlFilter.arguments());
      listArgs.add(offset);
      listArgs.add(safeSize);
      rawRows =
        czjlMap.queryForList(
          "SELECT oid,payUser,out_trade_no,trade_no,addtime,type,uid,endtime,name,money,money2,status,ip "
            + "FROM qingka_wangke_pay"
            + sqlFilter.whereClause()
            + " ORDER BY oid DESC LIMIT ?, ?",
          listArgs.toArray()
        );
    }

    List<Map<String, Object>> result = new ArrayList<>(rawRows.size());
    for (Map<String, Object> row : rawRows) {
      Map<String, Object> item = new LinkedHashMap<>();
      String normalizedStatus = normalizeStatus(row.get("status"));
      item.put("oid", intValue(row.get("oid"), 0));
      item.put("payUser", text(row.get("payUser")));
      item.put("out_trade_no", text(row.get("out_trade_no")));
      item.put("trade_no", text(row.get("trade_no")));
      item.put("addtime", text(row.get("addtime")));
      item.put("type", normalizePayType(row.get("type")));
      item.put("uid", intValue(row.get("uid"), 0));
      item.put("endtime", normalizeEndtime(row.get("endtime")));
      item.put("name", text(row.get("name")));
      item.put("money", text(row.get("money")));
      item.put("money2", text(row.get("money2")));
      item.put("status", normalizedStatus);
      item.put("statusText", "1".equals(normalizedStatus) ? CN_PAID : CN_UNPAID);
      item.put("ip", text(row.get("ip")));
      result.add(item);
    }

    return PageData.of(result, total, safePage, safeSize);
  }

  private SqlFilter buildSqlFilter(Integer uid, String keyword, String status, String paytype) {
    List<String> whereParts = new ArrayList<>();
    List<Object> args = new ArrayList<>();

    if (!adminRoleSupport.isAdminOrSuper(uid)) {
      whereParts.add("uid = ?");
      args.add(uid);
    }

    String keywordValue = trimToNull(keyword);
    if (keywordValue != null) {
      String likeValue = "%" + keywordValue + "%";
      whereParts.add("(out_trade_no LIKE ? OR name LIKE ? OR ip LIKE ? OR CAST(uid AS CHAR) LIKE ?)");
      args.add(likeValue);
      args.add(likeValue);
      args.add(likeValue);
      args.add(likeValue);
    }

    String statusValue = trimToNull(status);
    if ("0".equals(statusValue) || "1".equals(statusValue)) {
      whereParts.add("status = ?");
      args.add(statusValue);
    }

    String payTypeValue = trimToNull(paytype);
    if (payTypeValue != null) {
      appendPayTypeFilter(whereParts, args, payTypeValue);
    }

    if (whereParts.isEmpty()) {
      return new SqlFilter("", args);
    }
    return new SqlFilter(" WHERE " + String.join(" AND ", whereParts), args);
  }

  private void appendPayTypeFilter(List<String> whereParts, List<Object> args, String payTypeValue) {
    if ("alipay".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(LOWER(type)=? OR type=?)");
      args.add("alipay");
      args.add(CN_ALIPAY);
      return;
    }
    if ("wxpay".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(LOWER(type)=? OR type=?)");
      args.add("wxpay");
      args.add(CN_WECHAT);
      return;
    }
    if ("qqpay".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(LOWER(type)=? OR type=? OR type=?)");
      args.add("qqpay");
      args.add("qq");
      args.add("QQ");
      return;
    }
    if ("usdt".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(LOWER(type)=? OR UPPER(type)=?)");
      args.add("usdt");
      args.add("USDT-TRC20");
      return;
    }
    if ("kami".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(LOWER(type)=? OR type=?)");
      args.add("kami");
      args.add(CN_KAMI);
      return;
    }
    if ("unknown".equalsIgnoreCase(payTypeValue)) {
      whereParts.add("(type IS NULL OR TRIM(type)='')");
      return;
    }

    whereParts.add("type = ?");
    args.add(payTypeValue);
  }

  private String normalizeStatus(Object value) {
    String status = trimToNull(text(value));
    if (CN_PAID.equals(status)) {
      return "1";
    }
    if (CN_UNPAID.equals(status)) {
      return "0";
    }
    if ("1".equals(status) || "0".equals(status)) {
      return status;
    }
    return "0";
  }

  private String normalizePayType(Object value) {
    String type = trimToNull(text(value));
    if (type == null) {
      return CN_UNKNOWN;
    }
    String normalized = type.toLowerCase();
    if ("alipay".equals(normalized) || CN_ALIPAY.equals(type)) {
      return CN_ALIPAY;
    }
    if ("wxpay".equals(normalized) || CN_WECHAT.equals(type)) {
      return CN_WECHAT;
    }
    if ("qqpay".equals(normalized) || "qq".equals(normalized) || "QQ".equals(type)) {
      return "QQ";
    }
    if ("usdt".equals(normalized) || "usdt-trc20".equals(normalized)) {
      return "USDT-TRC20";
    }
    if ("kami".equals(normalized) || CN_KAMI.equals(type)) {
      return CN_KAMI;
    }
    return type;
  }

  private String normalizeEndtime(Object value) {
    String endtime = trimToNull(text(value));
    return endtime == null ? CN_NOT_PAID : endtime;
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
      throw new CzjlBizEx(401, "Unauthorized");
    }
  }

  private record SqlFilter(String whereClause, List<Object> arguments) {}
}
