package com.qingka.minimal.zxcz.scjl.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.zxcz.scjl.dto.ScjlOrderReq;
import com.qingka.minimal.zxcz.scjl.mapper.ScjlMap;
import com.qingka.minimal.zxcz.scjl.service.ScjlSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScjlSvcImpl implements ScjlSvc {
  private static final Set<String> ALLOWED_STATUS = Set.of("pending", "paid", "completed", "failed", "closed");
  private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final ScjlMap scjlMap;
  private final AdminRoleSupport adminRoleSupport;

  public ScjlSvcImpl(ScjlMap scjlMap, AdminRoleSupport adminRoleSupport) {
    this.scjlMap = scjlMap;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Object> list(Integer uid, Integer page, Integer size, String keyword, String status) {
    requireLogin(uid);
    boolean admin = isAdmin(uid);

    int safePage = Math.max(page == null ? 1 : page, 1);
    int safeSize = Math.min(Math.max(size == null ? 20 : size, 1), 100);
    int offset = (safePage - 1) * safeSize;

    String kw = trim(keyword);
    String statusVal = trim(status);
    if (statusVal != null) {
      statusVal = statusVal.toLowerCase(Locale.ROOT);
      if (!ALLOWED_STATUS.contains(statusVal)) {
        statusVal = null;
      }
    }

    List<Object> args = new ArrayList<>();
    StringBuilder where = new StringBuilder(" WHERE 1=1 ");
    if (!admin) {
      where.append(" AND so.merchant_uid = ? ");
      args.add(uid);
    }
    if (kw != null) {
      String like = "%" + kw + "%";
      where.append(" AND (so.out_trade_no LIKE ? OR so.buyer_account LIKE ? OR COALESCE(so.course_name,'') LIKE ?) ");
      args.add(like);
      args.add(like);
      args.add(like);
    }
    if (statusVal != null) {
      where.append(" AND so.status = ? ");
      args.add(statusVal);
    }

    String from = " FROM qingka_wangke_shop_order so ";
    Long totalRaw = scjlMap.queryForObject("SELECT COUNT(*) " + from + where, Long.class, args.toArray());
    long total = totalRaw == null ? 0L : totalRaw;

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0L) {
      List<Object> pageArgs = new ArrayList<>(args);
      pageArgs.add(offset);
      pageArgs.add(safeSize);
      rows =
        scjlMap.queryForList(
          """
          SELECT
            so.id,
            so.merchant_uid,
            so.out_trade_no,
            so.trade_no,
            so.pay_order_id,
            so.settle_mode,
            so.pay_type,
            so.buyer_account,
            so.buyer_password,
            so.school,
            so.course_name,
            so.course_count,
            so.pay_amount,
            so.cost_amount,
            so.final_income,
            so.status,
            so.error_msg,
            so.create_time,
            so.pay_time,
            so.complete_time
          """
            + from
            + where
            + " ORDER BY so.create_time DESC, so.id DESC LIMIT ?, ?",
          pageArgs.toArray()
        );
    }

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> payRow = findPayRow(row);
      String statusRaw = lower(row.get("status"), "pending");
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", toInt(row.get("id"), 0));
      item.put("merchantUid", toInt(row.get("merchant_uid"), 0));
      item.put("outTradeNo", txt(row.get("out_trade_no")));
      item.put("tradeNo", txt(row.get("trade_no")));
      item.put("buyerAccount", txt(row.get("buyer_account")));
      item.put("buyerPassword", txt(row.get("buyer_password")));
      item.put("school", txt(row.get("school")));
      item.put("courseName", txt(row.get("course_name")));
      item.put("courseCount", toInt(row.get("course_count"), 1));
      item.put("payAmount", decimal(row.get("pay_amount")));
      item.put("costAmount", decimal(row.get("cost_amount")));
      item.put("finalIncome", decimal(row.get("final_income")));
      item.put("settleMode", normalizeSettleMode(row.get("settle_mode")));
      item.put("settleModeText", settleModeText(row.get("settle_mode")));
      item.put("status", statusRaw);
      item.put("statusText", statusText(statusRaw));
      item.put("errorMsg", txt(row.get("error_msg")));
      item.put("createTime", txt(row.get("create_time")));
      item.put("payTime", txt(row.get("pay_time")));
      item.put("completeTime", txt(row.get("complete_time")));
      item.put("payType", payTypeText(payRow == null ? row.get("pay_type") : payRow.get("type")));
      item.put("payStatus", payStatus(payRow));
      item.put("payTradeNo", txt(payRow == null ? "" : payRow.get("trade_no")));
      item.put("payEndTime", txt(payRow == null ? "" : payRow.get("endtime")));
      item.put("canManual", canManual(statusRaw));
      item.put("canRetry", canRetry(statusRaw));
      list.add(item);
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", total);
    out.put("page", safePage);
    out.put("size", safeSize);
    out.put("list", list);
    return out;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Object> stats(Integer uid) {
    requireLogin(uid);
    boolean admin = isAdmin(uid);

    List<Object> args = new ArrayList<>();
    String where = " WHERE 1=1 ";
    if (!admin) {
      where += " AND merchant_uid = ? ";
      args.add(uid);
    }

    Long totalOrderRaw = scjlMap.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_shop_order " + where,
      Long.class,
      args.toArray()
    );
    Long todayOrderRaw = scjlMap.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_shop_order " + where + " AND DATE(create_time)=CURDATE()",
      Long.class,
      args.toArray()
    );
    BigDecimal totalPay = sumDecimal(
      "SELECT IFNULL(SUM(pay_amount),0) FROM qingka_wangke_shop_order " + where + " AND status='completed'",
      args
    );
    BigDecimal totalIncome = sumDecimal(
      "SELECT IFNULL(SUM(final_income),0) FROM qingka_wangke_shop_order " + where + " AND status='completed'",
      args
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("orderCount", totalOrderRaw == null ? 0L : totalOrderRaw);
    out.put("todayOrders", todayOrderRaw == null ? 0L : todayOrderRaw);
    out.put("totalPayAmount", totalPay);
    out.put("totalIncome", totalIncome);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> manualComplete(Integer uid, ScjlOrderReq req) {
    requireLogin(uid);
    String outTradeNo = readOutTradeNo(req);
    return completeOrder(uid, outTradeNo, "manual");
  }

  @Override
  @Transactional
  public Map<String, Object> retry(Integer uid, ScjlOrderReq req) {
    requireLogin(uid);
    String outTradeNo = readOutTradeNo(req);

    Map<String, Object> order = lockOrderByOutTradeNo(uid, outTradeNo);
    String status = lower(order.get("status"), "pending");
    if ("completed".equals(status)) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("ok", true);
      out.put("msg", "订单已完成，无需重试");
      out.put("outTradeNo", outTradeNo);
      return out;
    }

    Map<String, Object> pay = findPayRow(order);
    int payStatus = payStatus(pay);
    if (payStatus != 1) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("ok", false);
      out.put("msg", "未检测到支付成功记录");
      out.put("outTradeNo", outTradeNo);
      return out;
    }

    return completeOrder(uid, outTradeNo, "retry");
  }

  private Map<String, Object> completeOrder(Integer uid, String outTradeNo, String source) {
    Map<String, Object> order = lockOrderByOutTradeNo(uid, outTradeNo);
    String status = lower(order.get("status"), "pending");
    if ("completed".equals(status)) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("ok", true);
      out.put("msg", "订单已完成，无需重复处理");
      out.put("outTradeNo", outTradeNo);
      return out;
    }
    if ("closed".equals(status)) {
      throw new BizException(400, "订单已关闭，不能手动完成");
    }

    Integer merchantUid = toInt(order.get("merchant_uid"), 0);
    if (merchantUid <= 0) {
      throw new BizException(400, "商户信息异常");
    }

    BigDecimal payAmount = decimal(order.get("pay_amount"));
    BigDecimal costAmount = decimal(order.get("cost_amount"));
    if (payAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "订单金额异常");
    }

    String settleMode = normalizeSettleMode(order.get("settle_mode"));
    if ("merchant".equals(settleMode)) {
      if (costAmount.compareTo(BigDecimal.ZERO) > 0) {
        Map<String, Object> user = lockUser(merchantUid);
        if (user == null) {
          throw new BizException(404, "商户不存在");
        }
        BigDecimal currentMoney = decimal(user.get("money"));
        if (currentMoney.compareTo(costAmount) < 0) {
          markOrderFailed(outTradeNo, "merchant_balance_insufficient");
          throw new BizException(400, "商户余额不足，已标记为失败");
        }
        BigDecimal nextMoney = currentMoney.subtract(costAmount).setScale(2, RoundingMode.HALF_UP);
        scjlMap.update("UPDATE qingka_wangke_user SET money = ? WHERE uid = ?", nextMoney, merchantUid);
      }
      markOrderCompleted(outTradeNo, BigDecimal.ZERO);
    } else {
      ensureWallet(merchantUid);
      scjlMap.update(
        """
        UPDATE qingka_wangke_shop_wallet
        SET withdrawable = withdrawable + ?,
            total_income = total_income + ?,
            updated_at = NOW()
        WHERE uid = ?
        """,
        payAmount,
        payAmount,
        merchantUid
      );
      markOrderCompleted(outTradeNo, payAmount);
    }

    Integer payOrderId = toInt(order.get("pay_order_id"), 0);
    if (payOrderId > 0) {
      scjlMap.update(
        "UPDATE qingka_wangke_pay SET status = 1, endtime = COALESCE(endtime, ?) WHERE oid = ?",
        nowText(),
        payOrderId
      );
    } else {
      scjlMap.update(
        "UPDATE qingka_wangke_pay SET status = 1, endtime = COALESCE(endtime, ?) WHERE out_trade_no = ?",
        nowText(),
        outTradeNo
      );
    }

    try {
      scjlMap.update(
        "UPDATE qingka_wangke_order SET status='待处理', process='等待对接', dockstatus='0' WHERE shop_order_no = ?",
        outTradeNo
      );
    } catch (RuntimeException ignore) {
      // 兼容未加商城关联字段的历史库
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("ok", true);
    out.put("msg", "补单成功");
    out.put("source", source);
    out.put("outTradeNo", outTradeNo);
    return out;
  }

  private Map<String, Object> lockOrderByOutTradeNo(Integer uid, String outTradeNo) {
    boolean admin = isAdmin(uid);
    List<Map<String, Object>> rows;
    if (admin) {
      rows =
        scjlMap.queryForList(
          "SELECT * FROM qingka_wangke_shop_order WHERE out_trade_no = ? LIMIT 1 FOR UPDATE",
          outTradeNo
        );
    } else {
      rows =
        scjlMap.queryForList(
          "SELECT * FROM qingka_wangke_shop_order WHERE merchant_uid = ? AND out_trade_no = ? LIMIT 1 FOR UPDATE",
          uid,
          outTradeNo
        );
    }
    if (rows.isEmpty()) {
      throw new BizException(404, "订单不存在");
    }
    return rows.get(0);
  }

  private Map<String, Object> findPayRow(Map<String, Object> order) {
    Integer payOrderId = toInt(order.get("pay_order_id"), 0);
    if (payOrderId > 0) {
      List<Map<String, Object>> rows =
        scjlMap.queryForList(
          "SELECT oid,out_trade_no,trade_no,type,status,endtime FROM qingka_wangke_pay WHERE oid = ? LIMIT 1",
          payOrderId
        );
      if (!rows.isEmpty()) {
        return rows.get(0);
      }
    }

    String outTradeNo = txt(order.get("out_trade_no"));
    if (outTradeNo.isEmpty()) {
      return null;
    }
    List<Map<String, Object>> rows =
      scjlMap.queryForList(
        "SELECT oid,out_trade_no,trade_no,type,status,endtime FROM qingka_wangke_pay WHERE out_trade_no = ? ORDER BY oid DESC LIMIT 1",
        outTradeNo
      );
    return rows.isEmpty() ? null : rows.get(0);
  }

  private void ensureWallet(Integer uid) {
    scjlMap.update(
      """
      INSERT INTO qingka_wangke_shop_wallet(uid, withdrawable, frozen, total_income, created_at, updated_at)
      VALUES (?, 0, 0, 0, NOW(), NOW())
      ON DUPLICATE KEY UPDATE uid = uid
      """,
      uid
    );
  }

  private Map<String, Object> lockUser(Integer uid) {
    List<Map<String, Object>> rows = scjlMap.queryForList(
      "SELECT uid,money FROM qingka_wangke_user WHERE uid = ? LIMIT 1 FOR UPDATE",
      uid
    );
    return rows.isEmpty() ? null : rows.get(0);
  }

  private void markOrderCompleted(String outTradeNo, BigDecimal finalIncome) {
    scjlMap.update(
      """
      UPDATE qingka_wangke_shop_order
      SET status = 'completed',
          final_income = ?,
          error_msg = '',
          complete_time = NOW(),
          updated_at = NOW()
      WHERE out_trade_no = ?
      """,
      finalIncome,
      outTradeNo
    );
  }

  private void markOrderFailed(String outTradeNo, String errorMsg) {
    scjlMap.update(
      """
      UPDATE qingka_wangke_shop_order
      SET status = 'failed',
          error_msg = ?,
          complete_time = NOW(),
          updated_at = NOW()
      WHERE out_trade_no = ?
      """,
      errorMsg,
      outTradeNo
    );
  }

  private BigDecimal sumDecimal(String sql, List<Object> args) {
    Object val = scjlMap.queryForObject(sql, Object.class, args.toArray());
    return decimal(val);
  }

  private String readOutTradeNo(ScjlOrderReq req) {
    if (req == null) {
      throw new BizException(400, "请求参数不能为空");
    }
    String outTradeNo = trim(req.getOutTradeNo());
    if (outTradeNo == null) {
      outTradeNo = trim(req.getOrderNo());
    }
    if (outTradeNo == null) {
      throw new BizException(400, "订单号不能为空");
    }
    return outTradeNo;
  }

  private void requireLogin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "Unauthorized");
    }
  }

  private boolean isAdmin(Integer uid) {
    return adminRoleSupport.isAdminOrSuper(uid);
  }

  private boolean canManual(String status) {
    return "pending".equals(status) || "failed".equals(status) || "paid".equals(status);
  }

  private boolean canRetry(String status) {
    return "pending".equals(status) || "failed".equals(status) || "paid".equals(status);
  }

  private String settleModeText(Object value) {
    return "merchant".equals(normalizeSettleMode(value)) ? "自收款" : "平台代收";
  }

  private String normalizeSettleMode(Object value) {
    String txt = lower(value, "platform");
    return "merchant".equals(txt) ? "merchant" : "platform";
  }

  private String statusText(String status) {
    return switch (status) {
      case "pending" -> "待支付";
      case "paid" -> "已支付";
      case "completed" -> "已完成";
      case "failed" -> "失败";
      case "closed" -> "关闭";
      default -> "待支付";
    };
  }

  private String payTypeText(Object value) {
    String type = lower(value, "");
    return switch (type) {
      case "alipay" -> "支付宝";
      case "wxpay" -> "微信";
      case "qqpay", "qq" -> "QQ";
      case "usdt", "usdt-trc20" -> "USDT-TRC20";
      case "kami" -> "卡密";
      default -> txt(value);
    };
  }

  private int payStatus(Map<String, Object> payRow) {
    if (payRow == null) {
      return 0;
    }
    return toInt(payRow.get("status"), 0) == 1 ? 1 : 0;
  }

  private Integer toInt(Object value, Integer dft) {
    if (value == null) {
      return dft;
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private String txt(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String lower(Object value, String dft) {
    String text = trim(txt(value));
    if (text == null) {
      return dft;
    }
    return text.toLowerCase(Locale.ROOT);
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String txt = value.trim();
    return txt.isEmpty() ? null : txt;
  }

  private BigDecimal decimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    try {
      return new BigDecimal(String.valueOf(value).trim()).setScale(2, RoundingMode.HALF_UP);
    } catch (Exception ignore) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
  }

  private String nowText() {
    return LocalDateTime.now().format(DATE_TIME_FMT);
  }
}
