package com.qingka.minimal.xtgl.zjgl.txsh.service.impl;

import com.qingka.minimal.xtgl.zjgl.txsh.dto.TxshProcessReq;
import com.qingka.minimal.xtgl.zjgl.txsh.exception.TxshBizEx;
import com.qingka.minimal.xtgl.zjgl.txsh.mapper.TxshMap;
import com.qingka.minimal.xtgl.zjgl.txsh.service.TxshSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglZjglTxshSvc")
public class TxshSvcImpl implements TxshSvc {
  private final TxshMap txshMap;

  public TxshSvcImpl(TxshMap txshMap) {
    this.txshMap = txshMap;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Object> list(
    Integer uid,
    int page,
    int size,
    Integer qUid,
    Integer status,
    String type,
    String keyword
  ) {
    ensureAdmin(uid);

    int safePage = Math.max(page, 1);
    int safeSize = Math.min(Math.max(size, 1), 200);
    int offset = (safePage - 1) * safeSize;

    List<Object> args = new ArrayList<>();
    StringBuilder where = new StringBuilder(" WHERE 1=1 ");

    if (qUid != null && qUid > 0) {
      where.append(" AND w.uid = ? ");
      args.add(qUid);
    }
    if (status != null && (status == 0 || status == 1 || status == 2)) {
      where.append(" AND w.status = ? ");
      args.add(status);
    }
    String typeVal = trim(type);
    if (typeVal != null) {
      where.append(" AND w.type = ? ");
      args.add(typeVal);
    }
    String kw = trim(keyword);
    if (kw != null) {
      String like = "%" + kw + "%";
      where.append(" AND (CAST(w.id AS CHAR) LIKE ? OR CAST(w.uid AS CHAR) LIKE ? OR COALESCE(u.user,'') LIKE ? OR COALESCE(u.name,'') LIKE ? OR COALESCE(w.account,'') LIKE ? OR COALESCE(w.remark,'') LIKE ?) ");
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
      args.add(like);
    }

    String from = """
      FROM qingka_wangke_shop_withdraw w
      LEFT JOIN qingka_wangke_user u ON u.uid = w.uid
      LEFT JOIN qingka_wangke_user op ON op.uid = w.operator_uid
      """;
    long total = txshMap.queryForLong("SELECT COUNT(*) " + from + where, args.toArray());

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0L) {
      List<Object> listArgs = new ArrayList<>(args);
      listArgs.add(offset);
      listArgs.add(safeSize);
      rows =
        txshMap.queryForList(
          """
          SELECT
            w.id, w.uid, w.amount, w.fee_rate, w.fee_amount, w.net_amount,
            w.type, w.account, w.status, w.remark, w.operator_uid,
            w.created_at, w.processed_at, w.updated_at,
            COALESCE(u.user,'') AS user_name,
            COALESCE(u.name,'') AS nick_name,
            COALESCE(op.user,'') AS operator_user,
            COALESCE(op.name,'') AS operator_name
          """
            + from
            + where
            + " ORDER BY CASE WHEN w.status=0 THEN 0 ELSE 1 END ASC, w.created_at DESC, w.id DESC LIMIT ?, ?",
          listArgs.toArray()
        );
    }

    List<Map<String, Object>> list = new ArrayList<>(rows.size());
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      int rowStatus = intVal(row.get("status"), 0);
      item.put("id", longVal(row.get("id"), 0L));
      item.put("uid", intVal(row.get("uid"), 0));
      item.put("userName", text(row.get("user_name")));
      item.put("nickName", text(row.get("nick_name")));
      item.put("amount", decimal(row.get("amount")));
      item.put("feeRate", decimal(row.get("fee_rate")));
      item.put("feeAmount", decimal(row.get("fee_amount")));
      item.put("netAmount", decimal(row.get("net_amount")));
      item.put("type", text(row.get("type")));
      item.put("typeText", typeText(row.get("type")));
      item.put("account", text(row.get("account")));
      item.put("status", rowStatus);
      item.put("statusText", statusText(rowStatus));
      item.put("remark", text(row.get("remark")));
      item.put("operatorUid", intVal(row.get("operator_uid"), 0));
      item.put("operatorUser", text(row.get("operator_user")));
      item.put("operatorName", text(row.get("operator_name")));
      item.put("createdAt", text(row.get("created_at")));
      item.put("processedAt", text(row.get("processed_at")));
      item.put("updatedAt", text(row.get("updated_at")));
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
    ensureAdmin(uid);
    Map<String, Object> row = txshMap.queryForList(
      """
      SELECT
        COUNT(*) AS total_count,
        SUM(CASE WHEN status=0 THEN 1 ELSE 0 END) AS pending_count,
        SUM(CASE WHEN status=1 THEN 1 ELSE 0 END) AS approved_count,
        SUM(CASE WHEN status=2 THEN 1 ELSE 0 END) AS rejected_count,
        IFNULL(SUM(CASE WHEN status=0 THEN amount ELSE 0 END),0) AS pending_amount,
        IFNULL(SUM(CASE WHEN status=1 THEN amount ELSE 0 END),0) AS approved_amount,
        IFNULL(SUM(CASE WHEN status=2 THEN amount ELSE 0 END),0) AS rejected_amount
      FROM qingka_wangke_shop_withdraw
      """
    ).stream().findFirst().orElse(new LinkedHashMap<>());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("totalCount", longVal(row.get("total_count"), 0L));
    out.put("pendingCount", longVal(row.get("pending_count"), 0L));
    out.put("approvedCount", longVal(row.get("approved_count"), 0L));
    out.put("rejectedCount", longVal(row.get("rejected_count"), 0L));
    out.put("pendingAmount", decimal(row.get("pending_amount")));
    out.put("approvedAmount", decimal(row.get("approved_amount")));
    out.put("rejectedAmount", decimal(row.get("rejected_amount")));
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> process(Integer uid, TxshProcessReq request) {
    ensureAdmin(uid);
    if (request == null) {
      throw new TxshBizEx(400, "request is required");
    }
    Long id = request.getId();
    if (id == null || id <= 0) {
      throw new TxshBizEx(400, "id is required");
    }
    Integer targetStatus = request.getStatus();
    if (targetStatus == null || (targetStatus != 1 && targetStatus != 2)) {
      throw new TxshBizEx(400, "status must be 1 or 2");
    }
    String remark = trim(request.getRemark());
    if (remark == null) {
      remark = "";
    }
    if (remark.length() > 255) {
      throw new TxshBizEx(400, "remark too long");
    }

    List<Map<String, Object>> withdrawRows = txshMap.queryForList(
      "SELECT id,uid,amount,status FROM qingka_wangke_shop_withdraw WHERE id = ? LIMIT 1 FOR UPDATE",
      id
    );
    if (withdrawRows.isEmpty()) {
      throw new TxshBizEx(404, "withdraw record not found");
    }
    Map<String, Object> withdraw = withdrawRows.get(0);
    int currentStatus = intVal(withdraw.get("status"), 0);
    if (currentStatus != 0) {
      throw new TxshBizEx(400, "record already processed");
    }

    Integer merchantUid = intVal(withdraw.get("uid"), 0);
    BigDecimal amount = decimal(withdraw.get("amount"));
    if (merchantUid <= 0 || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new TxshBizEx(400, "invalid withdraw record");
    }

    txshMap.update(
      """
      INSERT INTO qingka_wangke_shop_wallet(uid, withdrawable, frozen, total_income, created_at, updated_at)
      VALUES (?, 0, 0, 0, NOW(), NOW())
      ON DUPLICATE KEY UPDATE uid = uid
      """,
      merchantUid
    );

    List<Map<String, Object>> walletRows = txshMap.queryForList(
      "SELECT uid,withdrawable,frozen,total_income FROM qingka_wangke_shop_wallet WHERE uid = ? LIMIT 1 FOR UPDATE",
      merchantUid
    );
    if (walletRows.isEmpty()) {
      throw new TxshBizEx(500, "wallet not found");
    }
    Map<String, Object> wallet = walletRows.get(0);
    BigDecimal frozen = decimal(wallet.get("frozen"));
    if (frozen.compareTo(amount) < 0) {
      throw new TxshBizEx(400, "wallet frozen amount insufficient");
    }

    if (Objects.equals(targetStatus, 1)) {
      txshMap.update(
        """
        UPDATE qingka_wangke_shop_wallet
        SET frozen = frozen - ?, updated_at = NOW()
        WHERE uid = ?
        """,
        amount,
        merchantUid
      );
    } else {
      txshMap.update(
        """
        UPDATE qingka_wangke_shop_wallet
        SET frozen = frozen - ?,
            withdrawable = withdrawable + ?,
            updated_at = NOW()
        WHERE uid = ?
        """,
        amount,
        amount,
        merchantUid
      );
    }

    txshMap.update(
      """
      UPDATE qingka_wangke_shop_withdraw
      SET status = ?,
          remark = ?,
          operator_uid = ?,
          processed_at = NOW(),
          updated_at = NOW()
      WHERE id = ?
      """,
      targetStatus,
      remark,
      uid,
      id
    );

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("ok", true);
    out.put("id", id);
    out.put("status", targetStatus);
    out.put("msg", targetStatus == 1 ? "审核通过成功" : "审核拒绝成功");
    return out;
  }

  private String typeText(Object type) {
    String val = text(type);
    if ("alipay".equalsIgnoreCase(val)) {
      return "支付宝";
    }
    if ("local".equalsIgnoreCase(val)) {
      return "站内余额";
    }
    return val;
  }

  private String statusText(int status) {
    if (status == 1) {
      return "已通过";
    }
    if (status == 2) {
      return "已拒绝";
    }
    return "待审核";
  }

  private void ensureAuth(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new TxshBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuth(uid);
    if (Objects.equals(uid, 1)) {
      return;
    }
    long matched =
      txshMap.queryForLong(
        """
        SELECT COUNT(*)
        FROM qingka_wangke_user_role ur
        INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
        WHERE ur.uid = ?
          AND r.status = 1
          AND r.enabled = 1
          AND r.role_key IN ('R_SUPER','R_ADMIN')
        """,
        uid
      );
    if (matched <= 0L) {
      throw new TxshBizEx(403, "No permission");
    }
  }

  private int intVal(Object value, int dft) {
    if (value == null) {
      return dft;
    }
    if (value instanceof Number n) {
      return n.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return dft;
    }
  }

  private long longVal(Object value, long dft) {
    if (value == null) {
      return dft;
    }
    if (value instanceof Number n) {
      return n.longValue();
    }
    try {
      return Long.parseLong(String.valueOf(value).trim());
    } catch (Exception ignored) {
      return dft;
    }
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String text = value.trim();
    return text.isEmpty() ? null : text;
  }

  private BigDecimal decimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    try {
      return new BigDecimal(String.valueOf(value).trim()).setScale(2, RoundingMode.HALF_UP);
    } catch (Exception ignored) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
  }
}
