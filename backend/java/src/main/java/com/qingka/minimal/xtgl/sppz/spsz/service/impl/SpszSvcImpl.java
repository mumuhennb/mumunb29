package com.qingka.minimal.xtgl.sppz.spsz.service.impl;

import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.xtgl.sppz.spsz.exception.SpszBizEx;
import com.qingka.minimal.xtgl.sppz.spsz.service.SpszSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpszSvcImpl implements SpszSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final JdbcTemplate jdbc;
  private final AdminRoleSupport adminRoleSupport;

  public SpszSvcImpl(JdbcTemplate jdbcTemplate, AdminRoleSupport adminRoleSupport) {
    this.jdbc = jdbcTemplate;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public List<Map<String, Object>> getFenleiOptions(Integer currentUid) {
    ensureAdmin(currentUid);
    return jdbc.queryForList("SELECT id,name FROM qingka_wangke_fenlei ORDER BY `sort` ASC, id ASC");
  }

  @Override
  public List<Map<String, Object>> getHuoyuanOptions(Integer currentUid) {
    ensureAdmin(currentUid);
    return jdbc.queryForList("SELECT hid,name FROM qingka_wangke_huoyuan ORDER BY hid ASC");
  }

  @Override
  public Map<String, Object> classList(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);

    int page = Math.max(1, intValue(firstNonNull(payload.get("page"), payload.get("curr")), 1));
    int pageSize = intValue(firstNonNull(payload.get("pagesize"), payload.get("limit")), 50);
    if (pageSize <= 0) {
      pageSize = 50;
    }
    if (pageSize > 5000) {
      pageSize = 5000;
    }
    int offset = (page - 1) * pageSize;

    String keyword = trimToNull(text(payload.get("keyword")));
    String fenlei = trimToNull(text(payload.get("fenlei")));
    String huoyuan = trimToNull(text(payload.get("huoyuan")));
    String status = trimToNull(text(payload.get("shangjiastatus")));

    List<String> where = new ArrayList<>();
    List<Object> args = new ArrayList<>();
    if (keyword != null) {
      where.add("c.name LIKE ?");
      args.add("%" + keyword + "%");
    }
    if (fenlei != null) {
      where.add("c.fenlei = ?");
      args.add(fenlei);
    }
    if (huoyuan != null) {
      where.add("c.docking = ?");
      args.add(intValue(huoyuan, 0));
    }
    if (status != null) {
      where.add("c.status = ?");
      args.add(intValue(status, 0));
    }
    String whereSql = where.isEmpty() ? "" : (" WHERE " + String.join(" AND ", where));

    Long totalObj = jdbc.queryForObject(
      "SELECT COUNT(*) FROM qingka_wangke_class c" + whereSql,
      Long.class,
      args.toArray()
    );
    long total = totalObj == null ? 0L : totalObj;
    long lastPage = Math.max(1L, (long) Math.ceil(total * 1.0D / pageSize));

    List<Map<String, Object>> data = new ArrayList<>();
    if (total > 0) {
      List<Object> listArgs = new ArrayList<>(args);
      listArgs.add(offset);
      listArgs.add(pageSize);

      String sql =
        "SELECT c.cid,c.sort,c.name,c.price,ROUND(c.price * 0.2, 2) AS price_view,"
          + "c.getnoun,c.noun,c.content,c.queryplat,c.docking,c.yunsuan,c.status,c.fenlei,c.addtime,"
          + "h1.name AS cx_name_raw,h2.name AS add_name_raw "
          + "FROM qingka_wangke_class c "
          + "LEFT JOIN qingka_wangke_huoyuan h1 ON (c.queryplat = h1.hid AND c.queryplat <> 0) "
          + "LEFT JOIN qingka_wangke_huoyuan h2 ON (c.docking = h2.hid AND c.docking <> 0)"
          + whereSql
          + " ORDER BY c.sort ASC, c.cid DESC LIMIT ?, ?";

      List<Map<String, Object>> rows = jdbc.queryForList(sql, listArgs.toArray());
      for (Map<String, Object> row : rows) {
        Map<String, Object> item = new LinkedHashMap<>(row);
        int queryplat = intValue(item.get("queryplat"), 0);
        int docking = intValue(item.get("docking"), 0);
        item.put("cx_name", queryplat == 0 ? "自营" : text(item.get("cx_name_raw")));
        item.put("add_name", docking == 0 ? "自营" : text(item.get("add_name_raw")));
        item.remove("cx_name_raw");
        item.remove("add_name_raw");
        item.put("newPrice", text(item.get("price")));
        item.put("newSort", intValue(item.get("sort"), 0));
        data.add(item);
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("code", 1);
    out.put("msg", "操作成功");
    out.put("data", data);
    out.put("count", total);
    out.put("pagesize", pageSize);
    out.put("current_page", page);
    out.put("last_page", lastPage);
    return out;
  }

  @Override
  @Transactional
  public void deleteClass(Integer currentUid, Integer cid) {
    ensureAdmin(currentUid);
    if (cid == null || cid <= 0) {
      throw new SpszBizEx(400, "invalid cid");
    }
    jdbc.update("DELETE FROM qingka_wangke_class WHERE cid = ?", cid);
  }

  @Override
  @Transactional
  public void batchDeleteClass(Integer currentUid, List<Integer> cids) {
    ensureAdmin(currentUid);
    List<Integer> ids = normalizePositiveIds(cids);
    if (ids.isEmpty()) {
      throw new SpszBizEx(400, "cids is required");
    }
    String placeholders = placeholders(ids.size());
    jdbc.update("DELETE FROM qingka_wangke_class WHERE cid IN (" + placeholders + ")", ids.toArray());
  }

  @Override
  @Transactional
  public void batchUpdateStatus(Integer currentUid, List<Integer> cids, Integer status) {
    ensureAdmin(currentUid);
    List<Integer> ids = normalizePositiveIds(cids);
    if (ids.isEmpty()) {
      throw new SpszBizEx(400, "cids is required");
    }
    int safeStatus = status != null && status == 1 ? 1 : 0;
    List<Object> args = new ArrayList<>();
    args.add(safeStatus);
    args.addAll(ids);
    jdbc.update(
      "UPDATE qingka_wangke_class SET status = ? WHERE cid IN (" + placeholders(ids.size()) + ")",
      args.toArray()
    );
  }

  @Override
  @Transactional
  public void batchUpdatePriceSort(Integer currentUid, List<Map<String, Object>> updates) {
    ensureAdmin(currentUid);
    if (updates == null || updates.isEmpty()) {
      throw new SpszBizEx(400, "updates is required");
    }
    for (Map<String, Object> row : updates) {
      int cid = intValue(row.get("cid"), 0);
      if (cid <= 0) {
        continue;
      }
      int newSort = intValue(row.get("newSort"), 0);
      String newPriceText = text(firstNonNull(row.get("newPrice"), row.get("price")));
      BigDecimal price = numericOrZero(newPriceText);
      jdbc.update(
        "UPDATE qingka_wangke_class SET price = ?, sort = ? WHERE cid = ?",
        formatPrice(price),
        newSort,
        cid
      );
    }
  }
  @Override
  @Transactional
  public void upclass(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);
    if (payload == null) {
      throw new SpszBizEx(400, "payload is required");
    }

    String action = trimToNull(text(payload.get("action")));
    boolean isAdd = "add".equalsIgnoreCase(action);

    int sort = intValue(payload.get("sort"), 10);
    String name = trimToNull(text(payload.get("name")));
    if (name == null) {
      throw new SpszBizEx(400, "name is required");
    }

    String priceText = trimToNull(text(payload.get("price")));
    if (priceText == null || !isNumeric(priceText)) {
      throw new SpszBizEx(400, "price must be numeric");
    }

    String getnoun = text(payload.get("getnoun"));
    String noun = text(payload.get("noun"));
    String content = text(payload.get("content"));
    int queryplat = intValue(payload.get("queryplat"), 0);
    int docking = intValue(payload.get("docking"), 0);
    String yunsuan = "+".equals(text(payload.get("yunsuan"))) ? "+" : "*";
    int status = intValue(payload.get("status"), isAdd ? 1 : 0);
    String fenlei = text(payload.get("fenlei"));

    if (isAdd) {
      List<String> columns = new ArrayList<>(
        List.of("sort", "name", "getnoun", "noun", "price", "queryplat", "docking", "yunsuan", "content", "addtime", "status", "fenlei")
      );
      List<Object> values = new ArrayList<>(
        List.of(
          sort,
          name,
          getnoun,
          noun,
          formatPrice(numericOrZero(priceText)),
          queryplat,
          docking,
          yunsuan,
          content,
          nowText(),
          status,
          fenlei
        )
      );
      String placeHolderText = columns.stream().map(col -> "?").collect(Collectors.joining(","));
      jdbc.update(
        "INSERT INTO qingka_wangke_class (" + String.join(",", columns) + ") VALUES (" + placeHolderText + ")",
        values.toArray()
      );
      return;
    }

    int cid = intValue(payload.get("cid"), 0);
    if (cid <= 0) {
      throw new SpszBizEx(400, "cid is required");
    }

    jdbc.update(
      "UPDATE qingka_wangke_class SET sort=?,name=?,getnoun=?,noun=?,price=?,queryplat=?,docking=?,"
        + "yunsuan=?,content=?,status=?,fenlei=? WHERE cid=? LIMIT 1",
      sort,
      name,
      getnoun,
      noun,
      formatPrice(numericOrZero(priceText)),
      queryplat,
      docking,
      yunsuan,
      content,
      status,
      fenlei,
      cid
    );
  }

  @Override
  @Transactional
  public Map<String, Object> upclassPl(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);

    List<Integer> cids = normalizePositiveIds(
      mergeIdLikeList(payload == null ? null : payload.get("sex"), payload == null ? null : payload.get("cids"))
    );
    if (cids.isEmpty()) {
      throw new SpszBizEx(400, "未选择商品");
    }

    boolean dryRun = intValue(payload == null ? null : payload.get("dry_run"), 0) == 1;
    String coefRaw = trimToNull(text(payload == null ? null : payload.get("price")));
    String yunsuanRaw = trimToNull(text(payload == null ? null : payload.get("yunsuan")));

    Map<String, Object> sets = new LinkedHashMap<>();
    if (payload != null) {
      applyOptionalSet(payload, sets, "fenlei", false);
      applyOptionalSet(payload, sets, "status", true);
      applyOptionalSet(payload, sets, "queryplat", true);
      applyOptionalSet(payload, sets, "docking", true);
    }

    if (dryRun) {
      List<Map<String, Object>> rows = queryClassByCids(cids, "cid,name,price,fenlei,status,queryplat,docking");

      boolean doPrice = coefRaw != null && ("*".equals(yunsuanRaw) || "+".equals(yunsuanRaw)) && isNumeric(coefRaw);
      BigDecimal coef = doPrice ? new BigDecimal(coefRaw) : BigDecimal.ZERO;

      int affected = 0;
      Map<String, Integer> counts = new LinkedHashMap<>();
      counts.put("price", 0);
      counts.put("fenlei", 0);
      counts.put("status", 0);
      counts.put("queryplat", 0);
      counts.put("docking", 0);

      List<Map<String, Object>> preview = new ArrayList<>();

      for (Map<String, Object> row : rows) {
        Map<String, Object> changes = new LinkedHashMap<>();

        if (doPrice) {
          BigDecimal oldPrice = numericOrZero(row.get("price"));
          BigDecimal newPrice = "*".equals(yunsuanRaw) ? oldPrice.multiply(coef) : oldPrice.add(coef);
          newPrice = newPrice.setScale(2, RoundingMode.HALF_UP);
          if (oldPrice.compareTo(newPrice) != 0) {
            changes.put("price", List.of(formatPrice(oldPrice), formatPrice(newPrice)));
            counts.put("price", counts.get("price") + 1);
          }
        }

        for (Map.Entry<String, Object> entry : sets.entrySet()) {
          String key = entry.getKey();
          String oldVal = text(row.get(key));
          String newVal = text(entry.getValue());
          if (!Objects.equals(oldVal, newVal)) {
            changes.put(key, List.of(oldVal, newVal));
            counts.put(key, counts.getOrDefault(key, 0) + 1);
          }
        }

        if (!changes.isEmpty()) {
          affected++;
          if (preview.size() < 8) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("cid", intValue(row.get("cid"), 0));
            item.put("name", text(row.get("name")));
            item.put("changes", changes);
            preview.add(item);
          }
        }
      }

      List<String> parts = new ArrayList<>();
      for (String key : List.of("price", "fenlei", "status", "queryplat", "docking")) {
        int n = counts.getOrDefault(key, 0);
        if (n > 0) {
          parts.add(key + "：" + n + " 条");
        }
      }

      String summary =
        "将对 "
          + rows.size()
          + " 条中 "
          + affected
          + " 条生效"
          + (parts.isEmpty() ? "" : "（" + String.join("，", parts) + "）")
          + "。";

      Map<String, Object> out = new LinkedHashMap<>();
      out.put("affected", affected);
      out.put("preview", preview);
      out.put("summary", summary);
      return out;
    }

    int fail = 0;
    int priceUpdated = 0;

    if (coefRaw != null && ("*".equals(yunsuanRaw) || "+".equals(yunsuanRaw))) {
      if (!isNumeric(coefRaw)) {
        throw new SpszBizEx(400, "价格系数必须为数字");
      }
      BigDecimal coef = new BigDecimal(coefRaw);
      List<Map<String, Object>> rows = queryClassByCids(cids, "cid,price");
      for (Map<String, Object> row : rows) {
        int cid = intValue(row.get("cid"), 0);
        if (cid <= 0) {
          continue;
        }
        BigDecimal oldPrice = numericOrZero(row.get("price"));
        BigDecimal newPrice = "*".equals(yunsuanRaw) ? oldPrice.multiply(coef) : oldPrice.add(coef);
        int updated = jdbc.update(
          "UPDATE qingka_wangke_class SET price=? WHERE cid=?",
          formatPrice(newPrice.setScale(2, RoundingMode.HALF_UP)),
          cid
        );
        if (updated > 0) {
          priceUpdated++;
        } else {
          fail++;
        }
      }
    }

    if (!sets.isEmpty()) {
      List<Object> args = new ArrayList<>();
      List<String> setSql = new ArrayList<>();
      for (Map.Entry<String, Object> entry : sets.entrySet()) {
        setSql.add("`" + entry.getKey() + "` = ?");
        args.add(entry.getValue());
      }
      args.addAll(cids);

      int updated = jdbc.update(
        "UPDATE qingka_wangke_class SET "
          + String.join(",", setSql)
          + " WHERE cid IN ("
          + placeholders(cids.size())
          + ")",
        args.toArray()
      );
      if (updated <= 0) {
        fail += cids.size();
      } else if (updated < cids.size()) {
        fail += (cids.size() - updated);
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("price_updated", priceUpdated);
    out.put("failed", fail);
    return out;
  }
  @Override
  @Transactional
  public Map<String, Object> batchAddSecretPrice(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);

    String mode = trimToNull(text(payload == null ? null : payload.get("mode")));
    int targetUid = intValue(payload == null ? null : payload.get("uid"), 0);
    String priceRaw = trimToNull(text(payload == null ? null : payload.get("price")));
    boolean dryRun = intValue(payload == null ? null : payload.get("dry_run"), 1) == 1;

    if (targetUid <= 0) {
      throw new SpszBizEx(400, "UID 无效");
    }
    if (priceRaw == null || !isNumeric(priceRaw)) {
      throw new SpszBizEx(400, "密价必须为数字");
    }
    String price = formatPrice(new BigDecimal(priceRaw));

    List<Map<String, Object>> target = new ArrayList<>();
    if ("rows".equals(mode)) {
      List<Integer> cids = normalizePositiveIds(toIntList(payload == null ? null : payload.get("cids")));
      if (cids.isEmpty()) {
        throw new SpszBizEx(400, "未选择商品");
      }
      target = queryClassByCids(cids, "cid,name,price");
    } else if ("category".equals(mode)) {
      List<Integer> fenleiIds = normalizePositiveIds(toIntList(payload == null ? null : payload.get("fenlei_ids")));
      if (fenleiIds.isEmpty()) {
        throw new SpszBizEx(400, "请选择分类");
      }
      target = queryClassByFenlei(fenleiIds, "cid,name,price");
      if (target.isEmpty()) {
        throw new SpszBizEx(400, "所选分类下暂无商品");
      }
    } else {
      throw new SpszBizEx(400, "mode 非法");
    }

    if (target.isEmpty()) {
      throw new SpszBizEx(400, "没有符合条件的数据");
    }

    List<Map<String, Object>> preview = new ArrayList<>();
    for (Map<String, Object> row : target) {
      if (preview.size() >= 6) {
        break;
      }
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("cid", intValue(row.get("cid"), 0));
      item.put("name", text(row.get("name")));
      item.put("price", text(row.get("price")));
      item.put("new_secret_price", price);
      preview.add(item);
    }

    String summary = "将为 UID " + targetUid + " 设置 " + target.size() + " 条商品的密价为 " + price + "。";

    if (dryRun) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("total", target.size());
      out.put("summary", summary);
      out.put("preview", preview);
      return out;
    }

    int succ = 0;
    int fail = 0;
    for (Map<String, Object> row : target) {
      int cid = intValue(row.get("cid"), 0);
      if (cid <= 0) {
        fail++;
        continue;
      }
      jdbc.update("DELETE FROM qingka_wangke_mijia WHERE uid=? AND cid=? AND mode='2'", targetUid, cid);
      int inserted = jdbc.update(
        "INSERT INTO qingka_wangke_mijia(uid,cid,mode,price,addtime) VALUES(?,?,2,?,NOW())",
        targetUid,
        cid,
        price
      );
      if (inserted > 0) {
        succ++;
      } else {
        fail++;
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("success", succ);
    out.put("failed", fail);
    out.put("total", target.size());
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> keywordUpdate(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);

    String scope = trimToNull(text(payload == null ? null : payload.get("scope")));
    if (scope == null) {
      scope = "rows";
    }

    String field = trimToNull(text(payload == null ? null : payload.get("field")));
    if (field == null) {
      field = "name";
    }

    Set<String> allowFields = Set.of("name", "getnoun", "noun", "content");
    if (!allowFields.contains(field)) {
      throw new SpszBizEx(400, "field 非法");
    }

    String mode = trimToNull(text(payload == null ? null : payload.get("mode")));
    if (mode == null) {
      mode = "add";
    }
    if (!"add".equals(mode) && !"replace".equals(mode)) {
      throw new SpszBizEx(400, "mode 非法");
    }

    String addWhere = trimToNull(text(payload == null ? null : payload.get("add_where")));
    if (addWhere == null) {
      addWhere = "prefix";
    }

    String addText = text(payload == null ? null : payload.get("add_text"));
    String findText = text(payload == null ? null : payload.get("find_text"));
    String replaceText = text(payload == null ? null : payload.get("replace_text"));

    if ("add".equals(mode)) {
      if (!"prefix".equals(addWhere) && !"suffix".equals(addWhere)) {
        throw new SpszBizEx(400, "add_where 非法");
      }
      if (trimToNull(addText) == null) {
        throw new SpszBizEx(400, "新增文本不能为空");
      }
    } else if (trimToNull(findText) == null) {
      throw new SpszBizEx(400, "查找文本不能为空");
    }

    boolean dryRun = intValue(payload == null ? null : payload.get("dry_run"), 1) == 1;

    List<Map<String, Object>> targets = getTargetsByScope(
      scope,
      toIntList(payload == null ? null : payload.get("cids")),
      toIntList(payload == null ? null : payload.get("fenlei_ids")),
      List.of("cid", field)
    );

    int total = targets.size();
    if (total == 0) {
      throw new SpszBizEx(400, "没有符合条件的数据");
    }

    int hit = 0;
    List<Map<String, Object>> preview = new ArrayList<>();
    List<Map<String, Object>> updates = new ArrayList<>();

    for (Map<String, Object> row : targets) {
      int cid = intValue(row.get("cid"), 0);
      String oldValue = text(row.get(field));
      String newValue;

      if ("add".equals(mode)) {
        newValue = "prefix".equals(addWhere) ? (addText + oldValue) : (oldValue + addText);
      } else {
        newValue = oldValue.replace(findText, replaceText);
      }

      if (!Objects.equals(oldValue, newValue)) {
        hit++;
        Map<String, Object> one = new LinkedHashMap<>();
        one.put("cid", cid);
        one.put("old", oldValue);
        one.put("new", newValue);
        updates.add(one);
        if (preview.size() < 6) {
          preview.add(new LinkedHashMap<>(one));
        }
      }
    }

    String summary =
      "add".equals(mode)
        ? "预览：将对 "
          + hit
          + " / "
          + total
          + " 条记录的「"
          + field
          + "」新增"
          + ("prefix".equals(addWhere) ? "前缀" : "后缀")
          + "「"
          + addText
          + "」。"
        : "预览：将对 "
          + hit
          + " / "
          + total
          + " 条记录把「"
          + field
          + "」中的「"
          + findText
          + "」替换为「"
          + (replaceText.isEmpty() ? "（空，表示删除）" : replaceText)
          + "」。";

    if (dryRun) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("hit", hit);
      out.put("total", total);
      out.put("summary", summary);
      out.put("preview", preview);
      return out;
    }

    if (hit == 0) {
      Map<String, Object> out = new LinkedHashMap<>();
      out.put("success", 0);
      out.put("failed", 0);
      out.put("total", total);
      return out;
    }

    int succ = 0;
    int fail = 0;
    for (Map<String, Object> update : updates) {
      int cid = intValue(update.get("cid"), 0);
      String value = text(update.get("new"));
      int changed = jdbc.update("UPDATE qingka_wangke_class SET `" + field + "`=? WHERE cid=?", value, cid);
      if (changed > 0) {
        succ++;
      } else {
        fail++;
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("success", succ);
    out.put("failed", fail);
    out.put("total", total);
    return out;
  }
  @Override
  @Transactional
  public Map<String, Object> smartSort(Integer currentUid, Map<String, Object> payload) {
    ensureAdmin(currentUid);

    String scope = trimToNull(text(payload == null ? null : payload.get("scope")));
    if (scope == null) {
      scope = "all";
    }

    String key = trimToNull(text(payload == null ? null : payload.get("key")));
    if (key == null || (!"name".equals(key) && !"cid".equals(key) && !"noun".equals(key))) {
      key = "name";
    }

    String dir = trimToNull(text(payload == null ? null : payload.get("dir")));
    if (!"desc".equals(dir)) {
      dir = "asc";
    }

    boolean groupByFenlei = boolValue(payload == null ? null : payload.get("group_by_fenlei"), true);

    int startFrom = intValue(payload == null ? null : payload.get("start_from"), 1);
    if (startFrom < 1) {
      startFrom = 1;
    }

    String groupOrder = trimToNull(text(payload == null ? null : payload.get("group_order")));
    if (groupOrder == null) {
      groupOrder = "fenlei_id_asc";
    }

    List<Integer> fenleiIdsOrder = normalizePositiveIds(
      toIntList(payload == null ? null : payload.get("fenlei_ids_order"))
    );
    boolean dryRun = intValue(payload == null ? null : payload.get("dry_run"), 1) == 1;

    List<Map<String, Object>> targets = getTargetsByScope(
      scope,
      toIntList(payload == null ? null : payload.get("cids")),
      toIntList(payload == null ? null : payload.get("fenlei_ids")),
      List.of("cid", "fenlei", "name", "noun", "sort")
    );
    if (targets.isEmpty()) {
      throw new SpszBizEx(400, "没有符合条件的数据");
    }

    Comparator<Map<String, Object>> comparator = buildComparator(key, dir);
    List<Map<String, Object>> updates = new ArrayList<>();

    if (groupByFenlei) {
      Map<Integer, List<Map<String, Object>>> groups = new HashMap<>();
      for (Map<String, Object> row : targets) {
        int fid = parseFenleiId(row.get("fenlei"));
        groups.computeIfAbsent(fid, k -> new ArrayList<>()).add(row);
      }

      List<Integer> orderKeys = new ArrayList<>(groups.keySet());
      Map<Integer, Integer> counts = new HashMap<>();
      for (Integer fid : orderKeys) {
        counts.put(fid, groups.get(fid).size());
      }

      switch (groupOrder) {
        case "fenlei_id_desc" -> orderKeys.sort(Comparator.reverseOrder());
        case "by_count_desc" -> orderKeys.sort((a, b) -> {
          int ca = counts.getOrDefault(a, 0);
          int cb = counts.getOrDefault(b, 0);
          if (ca == cb) {
            return Integer.compare(a, b);
          }
          return Integer.compare(cb, ca);
        });
        case "custom" -> {
          if (fenleiIdsOrder.isEmpty()) {
            throw new SpszBizEx(400, "自定义顺序为空，请加入分类");
          }
          Map<Integer, Integer> rank = new HashMap<>();
          int r = 0;
          for (Integer fid : fenleiIdsOrder) {
            if (!rank.containsKey(fid)) {
              rank.put(fid, r++);
            }
          }
          orderKeys.sort((a, b) -> {
            boolean ha = rank.containsKey(a);
            boolean hb = rank.containsKey(b);
            if (ha && hb) {
              return Integer.compare(rank.get(a), rank.get(b));
            }
            if (ha) {
              return -1;
            }
            if (hb) {
              return 1;
            }
            return Integer.compare(a, b);
          });
        }
        default -> Collections.sort(orderKeys);
      }

      int cursor = startFrom;
      for (Integer fid : orderKeys) {
        List<Map<String, Object>> groupRows = groups.getOrDefault(fid, new ArrayList<>());
        groupRows.sort(comparator);
        for (Map<String, Object> row : groupRows) {
          updates.add(buildSortUpdate(row, cursor));
          cursor++;
        }
      }
    } else {
      targets.sort(comparator);
      int cursor = startFrom;
      for (Map<String, Object> row : targets) {
        updates.add(buildSortUpdate(row, cursor));
        cursor++;
      }
    }

    if (updates.isEmpty()) {
      throw new SpszBizEx(400, "无可更新记录");
    }

    if (dryRun) {
      List<Map<String, Object>> preview = new ArrayList<>();
      for (Map<String, Object> row : updates) {
        if (preview.size() >= 10) {
          break;
        }
        Map<String, Object> item = new LinkedHashMap<>(row);
        item.put(
          "line",
          text(item.get("name"))
            + "：原："
            + intValue(item.get("old_sort"), 0)
            + " → 新："
            + intValue(item.get("new_sort"), 0)
        );
        preview.add(item);
      }

      Map<String, Object> out = new LinkedHashMap<>();
      out.put("total", updates.size());
      out.put("summary", "将更新 " + updates.size() + " 条排序记录。从 " + startFrom + " 开始连续编号（间隔=1）。");
      out.put("preview", preview);
      return out;
    }

    int succ = 0;
    int fail = 0;
    for (Map<String, Object> row : updates) {
      int cid = intValue(row.get("cid"), 0);
      int sort = intValue(row.get("new_sort"), 0);
      int changed = jdbc.update("UPDATE qingka_wangke_class SET sort=? WHERE cid=?", sort, cid);
      if (changed > 0) {
        succ++;
      } else {
        fail++;
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("success", succ);
    out.put("failed", fail);
    return out;
  }

  private Map<String, Object> buildSortUpdate(Map<String, Object> source, int newSort) {
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("cid", intValue(source.get("cid"), 0));
    row.put("name", text(source.get("name")));
    row.put("old_sort", intValue(source.get("sort"), 0));
    row.put("new_sort", newSort);
    return row;
  }

  private Comparator<Map<String, Object>> buildComparator(String key, String dir) {
    boolean asc = "asc".equals(dir);
    if ("cid".equals(key)) {
      return (a, b) -> compareCid(a, b, asc);
    }
    if ("noun".equals(key)) {
      return (a, b) -> compareNoun(a, b, asc);
    }
    return (a, b) -> compareName(a, b, asc);
  }

  private int compareCid(Map<String, Object> a, Map<String, Object> b, boolean asc) {
    int ca = intValue(a.get("cid"), 0);
    int cb = intValue(b.get("cid"), 0);
    return asc ? Integer.compare(ca, cb) : Integer.compare(cb, ca);
  }

  private int compareNoun(Map<String, Object> a, Map<String, Object> b, boolean asc) {
    String na = trimToNull(text(a.get("noun")));
    String nb = trimToNull(text(b.get("noun")));
    boolean ea = na == null;
    boolean eb = nb == null;
    if (ea && !eb) {
      return 1;
    }
    if (!ea && eb) {
      return -1;
    }
    if (ea) {
      return compareCid(a, b, true);
    }

    int c = na.compareToIgnoreCase(nb);
    if (c == 0) {
      return compareCid(a, b, true);
    }
    return asc ? c : -c;
  }

  private int compareName(Map<String, Object> a, Map<String, Object> b, boolean asc) {
    NameKey ka = extractNameKey(text(a.get("name")), intValue(a.get("cid"), 0));
    NameKey kb = extractNameKey(text(b.get("name")), intValue(b.get("cid"), 0));

    if (ka.cls != kb.cls) {
      return asc ? Integer.compare(ka.cls, kb.cls) : Integer.compare(kb.cls, ka.cls);
    }

    int keyCmp = ka.compareTo(kb);
    if (keyCmp != 0) {
      return asc ? keyCmp : -keyCmp;
    }

    Collator collator = Collator.getInstance(Locale.CHINA);
    int rawCmp = collator.compare(ka.raw, kb.raw);
    if (rawCmp != 0) {
      return asc ? rawCmp : -rawCmp;
    }

    return asc ? Integer.compare(ka.cid, kb.cid) : Integer.compare(kb.cid, ka.cid);
  }
  private NameKey extractNameKey(String name, int cid) {
    String raw = name == null ? "" : name;
    if (raw.isEmpty()) {
      return new NameKey(4, "", raw, cid);
    }

    int len = raw.length();
    for (int i = 0; i < len; i++) {
      char ch = raw.charAt(i);
      if (Character.isDigit(ch)) {
        int j = i;
        StringBuilder digits = new StringBuilder();
        while (j < len && Character.isDigit(raw.charAt(j))) {
          digits.append(raw.charAt(j));
          j++;
        }
        long num;
        try {
          num = Long.parseLong(digits.toString());
        } catch (NumberFormatException ex) {
          num = Long.MAX_VALUE;
        }
        return new NameKey(1, num, raw, cid);
      }

      if (Character.isLetter(ch) && ch < 128) {
        return new NameKey(2, String.valueOf(Character.toLowerCase(ch)), raw, cid);
      }

      if (isChinese(ch)) {
        return new NameKey(3, String.valueOf(ch), raw, cid);
      }

      if (Character.isWhitespace(ch)) {
        continue;
      }
      return new NameKey(4, String.valueOf(ch), raw, cid);
    }

    return new NameKey(4, "", raw, cid);
  }

  private boolean isChinese(char ch) {
    return ch >= '\u4e00' && ch <= '\u9fa5';
  }


  private List<Map<String, Object>> getTargetsByScope(String scope, List<Integer> cids, List<Integer> fenleiIds, List<String> fields) {
    Set<String> allow = Set.of("cid", "fenlei", "name", "noun", "getnoun", "content", "sort", "price", "queryplat", "docking", "yunsuan", "status", "addtime");

    List<String> cols = fields.stream().map(String::trim).filter(allow::contains).distinct().collect(Collectors.toCollection(ArrayList::new));
    if (cols.isEmpty()) {
      cols.add("cid");
    }

    String base = "SELECT " + String.join(",", cols) + " FROM qingka_wangke_class";

    if ("rows".equals(scope)) {
      List<Integer> ids = normalizePositiveIds(cids);
      if (ids.isEmpty()) {
        throw new SpszBizEx(400, "请勾选商品");
      }
      return jdbc.queryForList(base + " WHERE cid IN (" + placeholders(ids.size()) + ")", ids.toArray());
    }

    if ("category".equals(scope)) {
      List<Integer> fids = normalizePositiveIds(fenleiIds);
      if (fids.isEmpty()) {
        throw new SpszBizEx(400, "请选择分类");
      }
      return jdbc.queryForList(base + " WHERE CAST(fenlei AS UNSIGNED) IN (" + placeholders(fids.size()) + ")", fids.toArray());
    }

    return jdbc.queryForList(base);
  }

  private List<Map<String, Object>> queryClassByCids(List<Integer> cids, String columns) {
    List<Integer> ids = normalizePositiveIds(cids);
    if (ids.isEmpty()) {
      return new ArrayList<>();
    }
    return jdbc.queryForList("SELECT " + columns + " FROM qingka_wangke_class WHERE cid IN (" + placeholders(ids.size()) + ")", ids.toArray());
  }

  private List<Map<String, Object>> queryClassByFenlei(List<Integer> fenleiIds, String columns) {
    List<Integer> ids = normalizePositiveIds(fenleiIds);
    if (ids.isEmpty()) {
      return new ArrayList<>();
    }
    return jdbc.queryForList("SELECT " + columns + " FROM qingka_wangke_class WHERE CAST(fenlei AS UNSIGNED) IN (" + placeholders(ids.size()) + ")", ids.toArray());
  }

  private void applyOptionalSet(Map<String, Object> payload, Map<String, Object> sets, String key, boolean numeric) {
    if (!payload.containsKey(key)) return;
    Object raw = payload.get(key);
    if (raw == null) return;
    String val = trimToNull(text(raw));
    if (val == null) return;
    sets.put(key, numeric ? intValue(val, 0) : val);
  }

  private List<Integer> mergeIdLikeList(Object first, Object second) {
    List<Integer> out = new ArrayList<>();
    out.addAll(toIntList(first));
    out.addAll(toIntList(second));
    return out;
  }

  private List<Integer> toIntList(Object raw) {
    if (raw == null) return new ArrayList<>();
    Set<Integer> set = new LinkedHashSet<>();

    if (raw instanceof List<?> list) {
      for (Object item : list) {
        Integer value = intOrNull(item);
        if (value != null && value > 0) set.add(value);
      }
      return new ArrayList<>(set);
    }

    String text = String.valueOf(raw).trim();
    if (text.isEmpty()) return new ArrayList<>();

    for (String part : text.split("[,，;；\\s]+")) {
      Integer value = intOrNull(part);
      if (value != null && value > 0) set.add(value);
    }
    return new ArrayList<>(set);
  }

  private List<Integer> normalizePositiveIds(List<Integer> ids) {
    if (ids == null) return new ArrayList<>();
    Set<Integer> set = new LinkedHashSet<>();
    for (Integer id : ids) {
      if (id != null && id > 0) set.add(id);
    }
    return new ArrayList<>(set);
  }

  private Integer intOrNull(Object value) {
    if (value == null) return null;
    if (value instanceof Number number) return number.intValue();
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) return null;
      return (int) Math.round(Double.parseDouble(text));
    } catch (Exception ignored) {
      return null;
    }
  }

  private int parseFenleiId(Object value) {
    String text = trimToNull(text(value));
    if (text == null) return 0;
    try {
      return Integer.parseInt(text);
    } catch (NumberFormatException ex) {
      return 0;
    }
  }

  private String placeholders(int size) {
    if (size <= 0) return "";
    return String.join(",", Collections.nCopies(size, "?"));
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new SpszBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer currentUid) {
    ensureAuthenticated(currentUid);
    if (!adminRoleSupport.isAdminOrSuper(currentUid)) {
      throw new SpszBizEx(403, "No permission");
    }
  }

  private Object firstNonNull(Object a, Object b) {
    return a != null ? a : b;
  }

  private int intValue(Object value, int fallback) {
    Integer out = intOrNull(value);
    return out == null ? fallback : out;
  }

  private boolean boolValue(Object value, boolean fallback) {
    if (value == null) return fallback;
    if (value instanceof Boolean b) return b;
    if (value instanceof Number number) return number.intValue() != 0;
    String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
    if (text.isEmpty()) return fallback;
    return Set.of("1", "true", "yes", "on").contains(text);
  }

  private String text(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private String trimToNull(String value) {
    if (value == null) return null;
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private boolean isNumeric(String value) {
    if (trimToNull(value) == null) return false;
    try {
      new BigDecimal(value.trim());
      return true;
    } catch (Exception ignored) {
      return false;
    }
  }

  private BigDecimal numericOrZero(Object value) {
    try {
      String text = trimToNull(String.valueOf(value));
      if (text == null) return BigDecimal.ZERO;
      return new BigDecimal(text);
    } catch (Exception ignored) {
      return BigDecimal.ZERO;
    }
  }

  private String formatPrice(BigDecimal value) {
    return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private static final class NameKey {
    private final int cls;
    private final Object key;
    private final String raw;
    private final int cid;

    private NameKey(int cls, Object key, String raw, int cid) {
      this.cls = cls;
      this.key = key;
      this.raw = raw;
      this.cid = cid;
    }

    private int compareTo(NameKey other) {
      if (this.key instanceof Number a && other.key instanceof Number b) {
        return Long.compare(a.longValue(), b.longValue());
      }
      return String.valueOf(this.key).compareTo(String.valueOf(other.key));
    }
  }
}
