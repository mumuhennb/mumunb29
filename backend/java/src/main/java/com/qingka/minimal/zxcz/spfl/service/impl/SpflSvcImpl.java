package com.qingka.minimal.zxcz.spfl.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.zxcz.spfl.dto.SpflBatchIncreaseReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflBatchStatusReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflRestoreReq;
import com.qingka.minimal.zxcz.spfl.dto.SpflSaveReq;
import com.qingka.minimal.zxcz.spfl.mapper.SpflMap;
import com.qingka.minimal.zxcz.spfl.service.SpflSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpflSvcImpl implements SpflSvc {
  private final SpflMap spflMap;

  public SpflSvcImpl(SpflMap spflMap) {
    this.spflMap = spflMap;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Object> categories(Integer uid) {
    requireUser(uid);
    List<Map<String, Object>> rows = spflMap.queryForList(
      """
      SELECT id, name, sort
      FROM qingka_wangke_fenlei
      WHERE COALESCE(status, '1') <> '0'
      ORDER BY COALESCE(sort, 999999) ASC, id ASC
      """
    );
    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", toInt(row.get("id"), 0));
      item.put("name", txt(row.get("name")));
      item.put("sort", toInt(row.get("sort"), 999999));
      list.add(item);
    }
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("list", list);
    return out;
  }

  @Override
  @Transactional(readOnly = true)
  public Map<String, Object> list(Integer uid, Integer page, Integer size, String keyword, String fenlei, Integer status) {
    Map<String, Object> user = requireUser(uid);
    BigDecimal addRate = decimal(user.get("addprice"));

    int safePage = Math.max(page == null ? 1 : page, 1);
    int safeSize = Math.min(Math.max(size == null ? 15 : size, 1), 100);
    int offset = (safePage - 1) * safeSize;

    String kw = trim(keyword);
    String fenleiVal = trim(fenlei);
    Integer statusVal = (status == null || (status != 0 && status != 1)) ? null : status;

    StringBuilder where = new StringBuilder(" WHERE c.status = 1 ");
    List<Object> args = new ArrayList<>();
    args.add(uid);

    if (kw != null) {
      where.append(" AND (CAST(c.cid AS CHAR) LIKE ? OR c.name LIKE ? OR COALESCE(sg.title,'') LIKE ?) ");
      String like = "%" + kw + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
    if (fenleiVal != null) {
      where.append(" AND CAST(c.fenlei AS CHAR) = ? ");
      args.add(fenleiVal);
    }
    if (statusVal != null) {
      if (statusVal == 1) {
        where.append(" AND sg.id IS NOT NULL AND COALESCE(CAST(sg.status AS SIGNED), 0) = 1 ");
      } else {
        where.append(" AND (sg.id IS NULL OR COALESCE(CAST(sg.status AS SIGNED), 0) = 0) ");
      }
    }

    String fromSql = """
      FROM qingka_wangke_class c
      LEFT JOIN qingka_wangke_shop_goods sg ON sg.id = (
        SELECT s2.id
        FROM qingka_wangke_shop_goods s2
        WHERE s2.uid = ? AND s2.cid = c.cid
        ORDER BY s2.id DESC
        LIMIT 1
      )
      LEFT JOIN qingka_wangke_fenlei f ON f.id = c.fenlei
      """;

    Long totalRaw = spflMap.queryForObject("SELECT COUNT(*) " + fromSql + where, Long.class, args.toArray());
    long total = totalRaw == null ? 0L : totalRaw;

    List<Map<String, Object>> rows = new ArrayList<>();
    if (total > 0) {
      List<Object> pageArgs = new ArrayList<>(args);
      pageArgs.add(offset);
      pageArgs.add(safeSize);
      rows = spflMap.queryForList(
        """
        SELECT
          c.cid,
          c.name AS base_name,
          c.price AS base_price,
          c.sort AS base_sort,
          c.fenlei AS fenlei_id,
          COALESCE(f.name, '') AS fenlei_name,
          sg.id AS shop_id,
          sg.title AS shop_title,
          sg.price AS shop_price,
          sg.cost_price AS shop_cost_price,
          sg.sort AS shop_sort,
          sg.status AS shop_status,
          CASE WHEN COALESCE(CAST(sg.status AS SIGNED), 0) = 1 THEN 1 ELSE 0 END AS effective_status,
          sg.updated_at AS shop_updated_at
        """
          + fromSql
          + where
          + " ORDER BY COALESCE(sg.sort, c.sort, 999999) ASC, c.cid DESC LIMIT ?, ?",
        pageArgs.toArray()
      );
    }

    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      BigDecimal basePrice = decimal(row.get("base_price"));
      BigDecimal costPrice = calcCostPrice(basePrice, addRate);

      boolean customized = row.get("shop_id") != null;
      BigDecimal salePrice = customized ? decimal(row.get("shop_price")) : calcDefaultSale(basePrice, addRate);
      int effectiveStatus = customized ? (toInt(row.get("effective_status"), 0) == 1 ? 1 : 0) : 0;
      int effectiveSort = customized ? toInt(row.get("shop_sort"), toInt(row.get("base_sort"), 999999)) : toInt(row.get("base_sort"), 999999);
      String title = customized ? txt(row.get("shop_title")) : txt(row.get("base_name"));
      if (title.isBlank()) {
        title = txt(row.get("base_name"));
      }

      Map<String, Object> item = new LinkedHashMap<>();
      item.put("cid", toInt(row.get("cid"), 0));
      item.put("fenleiId", txt(row.get("fenlei_id")));
      item.put("fenleiName", txt(row.get("fenlei_name")));
      item.put("baseName", txt(row.get("base_name")));
      item.put("title", title);
      item.put("basePrice", basePrice);
      item.put("costPrice", costPrice);
      item.put("salePrice", salePrice);
      item.put("sort", effectiveSort);
      item.put("status", effectiveStatus);
      item.put("customized", customized);
      item.put("updatedAt", txt(row.get("shop_updated_at")));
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
  @Transactional
  public Map<String, Object> saveItem(Integer uid, SpflSaveReq req) {
    Map<String, Object> user = requireUser(uid);
    if (req == null || req.getCid() == null || req.getCid() <= 0) {
      throw new BizException(400, "商品CID不能为空");
    }
    Map<String, Object> cls = getClassByCid(req.getCid());
    BigDecimal addRate = decimal(user.get("addprice"));

    BigDecimal basePrice = decimal(cls.get("price"));
    BigDecimal salePrice = req.getPrice() == null ? calcDefaultSale(basePrice, addRate) : req.getPrice().setScale(2, RoundingMode.HALF_UP);
    if (salePrice.compareTo(BigDecimal.ZERO) < 0) {
      throw new BizException(400, "售价不能小于0");
    }
    int sort = req.getSort() == null ? toInt(cls.get("sort"), 999999) : Math.max(req.getSort(), 0);
    int status = req.getStatus() == null ? 1 : (req.getStatus() == 0 ? 0 : 1);
    String title = trim(req.getTitle());
    if (title == null) {
      title = txt(cls.get("name"));
    }

    int affected = spflMap.update(
      """
      INSERT INTO qingka_wangke_shop_goods
      (uid, cid, fenlei, title, price, cost_price, sort, status, remark, created_at, updated_at)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, '', NOW(), NOW())
      ON DUPLICATE KEY UPDATE
        fenlei = VALUES(fenlei),
        title = VALUES(title),
        price = VALUES(price),
        cost_price = VALUES(cost_price),
        sort = VALUES(sort),
        status = VALUES(status),
        updated_at = NOW()
      """,
      uid,
      req.getCid(),
      txt(cls.get("fenlei")),
      title,
      salePrice,
      calcCostPrice(basePrice, addRate),
      sort,
      status
    );
    if (affected <= 0) {
      throw new BizException(500, "保存失败");
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "保存成功");
    out.put("cid", req.getCid());
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> batchStatus(Integer uid, SpflBatchStatusReq req) {
    Map<String, Object> user = requireUser(uid);
    if (req == null || req.getCids() == null || req.getCids().isEmpty()) {
      throw new BizException(400, "请选择商品");
    }
    int status = req.getStatus() != null && req.getStatus() == 0 ? 0 : 1;
    BigDecimal addRate = decimal(user.get("addprice"));

    List<Integer> cids = req.getCids().stream().filter(Objects::nonNull).filter(i -> i > 0).distinct().toList();
    if (cids.isEmpty()) {
      throw new BizException(400, "请选择有效商品");
    }

    List<Map<String, Object>> classes = queryClassListByCids(cids);
    if (classes.isEmpty()) {
      throw new BizException(404, "商品不存在");
    }

    int affected = 0;
    for (Map<String, Object> cls : classes) {
      Integer cid = toInt(cls.get("cid"), 0);
      BigDecimal basePrice = decimal(cls.get("price"));
      BigDecimal defaultSale = calcDefaultSale(basePrice, addRate);
      int sort = toInt(cls.get("sort"), 999999);
      String name = txt(cls.get("name"));
      String fenlei = txt(cls.get("fenlei"));
      int updated = spflMap.update(
        "UPDATE qingka_wangke_shop_goods SET status = ?, updated_at = NOW() WHERE uid = ? AND cid = ?",
        status,
        uid,
        cid
      );
      if (updated > 0) {
        affected += updated;
        continue;
      }
      affected += spflMap.update(
        """
        INSERT INTO qingka_wangke_shop_goods
        (uid, cid, fenlei, title, price, cost_price, sort, status, remark, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, '', NOW(), NOW())
        """,
        uid,
        cid,
        fenlei,
        name,
        defaultSale,
        calcCostPrice(basePrice, addRate),
        sort,
        status
      );
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", status == 1 ? "批量上架成功" : "批量下架成功");
    out.put("affected", affected);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> batchIncrease(Integer uid, SpflBatchIncreaseReq req) {
    Map<String, Object> user = requireUser(uid);
    if (req == null || req.getCids() == null || req.getCids().isEmpty()) {
      throw new BizException(400, "请选择商品");
    }
    if (req.getValue() == null) {
      throw new BizException(400, "加价值不能为空");
    }

    String mode = trim(req.getMode());
    if (!"fixed".equalsIgnoreCase(mode) && !"percent".equalsIgnoreCase(mode)) {
      throw new BizException(400, "加价模式错误");
    }
    BigDecimal value = req.getValue().setScale(2, RoundingMode.HALF_UP);
    if (value.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "加价值必须大于0");
    }

    List<Integer> cids = req.getCids().stream().filter(Objects::nonNull).filter(i -> i > 0).distinct().toList();
    if (cids.isEmpty()) {
      throw new BizException(400, "请选择有效商品");
    }

    List<Map<String, Object>> classes = queryClassListByCids(cids);
    if (classes.isEmpty()) {
      throw new BizException(404, "商品不存在");
    }
    Map<Integer, Map<String, Object>> classMap = classes.stream().collect(Collectors.toMap(r -> toInt(r.get("cid"), 0), r -> r));
    Map<Integer, Map<String, Object>> customMap = queryCustomMap(uid, cids);
    BigDecimal addRate = decimal(user.get("addprice"));

    int affected = 0;
    for (Integer cid : cids) {
      Map<String, Object> cls = classMap.get(cid);
      if (cls == null) {
        continue;
      }
      Map<String, Object> custom = customMap.get(cid);
      BigDecimal basePrice = decimal(cls.get("price"));
      BigDecimal current = custom == null ? calcDefaultSale(basePrice, addRate) : decimal(custom.get("price"));
      if (current.compareTo(BigDecimal.ZERO) < 0) {
        current = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
      }

      BigDecimal target;
      if ("percent".equalsIgnoreCase(mode)) {
        target = current.multiply(BigDecimal.ONE.add(value.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP)));
      } else {
        target = current.add(value);
      }
      target = target.setScale(2, RoundingMode.HALF_UP);
      if (target.compareTo(BigDecimal.ZERO) < 0) {
        target = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
      }

      String title = custom == null ? txt(cls.get("name")) : txt(custom.get("title"));
      int sort = custom == null ? toInt(cls.get("sort"), 999999) : toInt(custom.get("sort"), toInt(cls.get("sort"), 999999));
      int status = custom == null ? 1 : toInt(custom.get("status"), 1);
      String fenlei = txt(cls.get("fenlei"));

      affected += spflMap.update(
        """
        INSERT INTO qingka_wangke_shop_goods
        (uid, cid, fenlei, title, price, cost_price, sort, status, remark, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, '', NOW(), NOW())
        ON DUPLICATE KEY UPDATE
          price = VALUES(price),
          updated_at = NOW()
        """,
        uid,
        cid,
        fenlei,
        title,
        target,
        calcCostPrice(basePrice, addRate),
        sort,
        status
      );
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "批量加价成功");
    out.put("affected", affected);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> restoreDefault(Integer uid, SpflRestoreReq req) {
    requireUser(uid);
    int affected;
    if (req == null || req.getCids() == null || req.getCids().isEmpty()) {
      affected = spflMap.update("DELETE FROM qingka_wangke_shop_goods WHERE uid = ?", uid);
    } else {
      List<Integer> cids = req.getCids().stream().filter(Objects::nonNull).filter(i -> i > 0).distinct().toList();
      if (cids.isEmpty()) {
        throw new BizException(400, "请选择有效商品");
      }
      String placeholders = placeholders(cids.size());
      List<Object> args = new ArrayList<>();
      args.add(uid);
      args.addAll(cids);
      affected = spflMap.update("DELETE FROM qingka_wangke_shop_goods WHERE uid = ? AND cid IN (" + placeholders + ")", args.toArray());
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "恢复默认成功");
    out.put("affected", affected);
    return out;
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "Unauthorized");
    }
    Map<String, Object> user = spflMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "用户不存在");
    }
    return user;
  }

  private Map<String, Object> getClassByCid(Integer cid) {
    List<Map<String, Object>> rows = spflMap.queryForList(
      "SELECT cid,name,price,fenlei,sort,status FROM qingka_wangke_class WHERE cid = ? AND status = 1 LIMIT 1",
      cid
    );
    if (rows.isEmpty()) {
      throw new BizException(404, "商品不存在");
    }
    return rows.get(0);
  }

  private List<Map<String, Object>> queryClassListByCids(List<Integer> cids) {
    String placeholders = placeholders(cids.size());
    return spflMap.queryForList(
      "SELECT cid,name,price,fenlei,sort,status FROM qingka_wangke_class WHERE cid IN (" + placeholders + ") AND status = 1",
      cids.toArray()
    );
  }

  private Map<Integer, Map<String, Object>> queryCustomMap(Integer uid, List<Integer> cids) {
    if (cids.isEmpty()) {
      return Map.of();
    }
    String placeholders = placeholders(cids.size());
    List<Object> args = new ArrayList<>();
    args.add(uid);
    args.addAll(cids);
    List<Map<String, Object>> list = spflMap.queryForList(
      "SELECT cid,title,price,sort,status FROM qingka_wangke_shop_goods WHERE uid = ? AND cid IN (" + placeholders + ")",
      args.toArray()
    );
    Map<Integer, Map<String, Object>> map = new HashMap<>();
    for (Map<String, Object> row : list) {
      map.put(toInt(row.get("cid"), 0), row);
    }
    return map;
  }

  private BigDecimal calcDefaultSale(BigDecimal basePrice, BigDecimal addRate) {
    BigDecimal rate = addRate;
    if (rate.compareTo(new BigDecimal("-1")) < 0) {
      rate = BigDecimal.ZERO;
    }
    return basePrice.multiply(BigDecimal.ONE.add(rate)).setScale(2, RoundingMode.HALF_UP);
  }

  private BigDecimal calcCostPrice(BigDecimal basePrice, BigDecimal addRate) {
    BigDecimal price = basePrice.multiply(addRate).setScale(2, RoundingMode.HALF_UP);
    if (price.compareTo(BigDecimal.ZERO) < 0) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    return price;
  }

  private int toInt(Object value, int dft) {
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

  private String placeholders(int size) {
    if (size <= 0) {
      return "";
    }
    return String.join(",", java.util.Collections.nCopies(size, "?"));
  }
}
