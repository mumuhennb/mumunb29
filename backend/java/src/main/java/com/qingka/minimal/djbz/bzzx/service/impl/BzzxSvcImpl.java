package com.qingka.minimal.djbz.bzzx.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.djbz.bzzx.dto.BzzxLbReq;
import com.qingka.minimal.djbz.bzzx.dto.BzzxSgReq;
import com.qingka.minimal.djbz.bzzx.entity.BzzxEnt;
import com.qingka.minimal.djbz.bzzx.exception.BzzxBizEx;
import com.qingka.minimal.djbz.bzzx.mapper.BzzxMap;
import com.qingka.minimal.djbz.bzzx.service.BzzxSvc;
import com.qingka.minimal.djbz.bzzx.vo.BzzxItemVo;
import com.qingka.minimal.djbz.bzzx.vo.BzzxPgVo;
import com.qingka.minimal.security.AdminRoleSupport;
import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service("djbzBzzxSvc")
public class BzzxSvcImpl implements BzzxSvc {
  private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final BzzxMap bzzxMap;
  @Resource
  private AdminRoleSupport adminRoleSupport;

  public BzzxSvcImpl(BzzxMap bzzxMap) {
    this.bzzxMap = bzzxMap;
  }

  @Override
  @Transactional
  public BzzxPgVo<BzzxItemVo> list(Integer uid, BzzxLbReq req) {
    ensureAuthenticated(uid);

    int current = req == null ? 1 : pos(firstPositive(req.getCurrent(), req.getPage()), 1);
    int size = req == null ? 25 : pos(req.getSize(), 25);
    int offset = (current - 1) * size;
    String filter = req == null ? null : firstNotBlank(req.getStatus(), req.getType());
    boolean onlyVisible = "1".equals(trimToEmpty(filter));

    bzzxMap.appendReadUid(uid);
    List<BzzxEnt> rows = bzzxMap.listPage(offset, size, onlyVisible);
    if (rows == null) {
      rows = new ArrayList<>();
    }
    long total = bzzxMap.countList(onlyVisible);
    List<BzzxItemVo> records = rows.stream().map(this::toVo).collect(Collectors.toList());
    return new BzzxPgVo<>(records, (int) total, current, size);
  }

  @Override
  @Transactional
  public BzzxItemVo detail(Integer uid, Integer id) {
    ensureAuthenticated(uid);
    int safeId = pos(id, 0);
    if (safeId <= 0) {
      throw new BzzxBizEx(400, "invalid id");
    }

    bzzxMap.appendReadUid(uid);
    BzzxEnt row = bzzxMap.byId(safeId);
    if (row == null) {
      throw new BzzxBizEx(404, "help doc not found");
    }
    if (!isAdmin(uid) && "0".equals(trimToEmpty(row.getStatus()))) {
      throw new BzzxBizEx(404, "help doc not found");
    }
    return toVo(row);
  }

  @Override
  @Transactional
  public Integer save(Integer uid, BzzxSgReq req, String clientIp) {
    if (req == null) {
      throw new BzzxBizEx(400, "request body is required");
    }
    if (req.id != null && req.id > 0) {
      xg(uid, req.id, req);
      return req.id;
    }
    return xz(uid, req, clientIp);
  }

  @Override
  @Transactional
  public boolean remove(Integer uid, List<Integer> ids) {
    return sc(uid, ids);
  }

  @Override
  @Transactional
  public PageData<BzzxItemVo> listLegacy(Integer uid, Integer page, Integer size, String type) {
    BzzxLbReq req = new BzzxLbReq();
    req.setPage(page);
    req.setSize(size);
    req.setType(type);
    BzzxPgVo<BzzxItemVo> result = list(uid, req);
    return PageData.of(
      result.getRecords(),
      result.getTotal() == null ? 0L : result.getTotal(),
      result.getCurrent() == null ? 1 : result.getCurrent(),
      result.getSize() == null ? 25 : result.getSize()
    );
  }

  @Override
  @Transactional
  public Integer xz(Integer uid, BzzxSgReq req, String clientIp) {
    ensureAdmin(uid);
    if (req == null) {
      throw new BzzxBizEx(400, "request body is required");
    }
    String title = trimToNull(req.title);
    String content = trimToNull(req.content);
    if (!StringUtils.hasText(title)) {
      throw new BzzxBizEx(400, "title is required");
    }
    if (!StringUtils.hasText(content)) {
      throw new BzzxBizEx(400, "content is required");
    }

    Integer maxId = bzzxMap.maxId();
    int nextSort = (maxId == null ? 0 : maxId) + 1;
    String now = now();

    BzzxEnt ent = new BzzxEnt();
    ent.setSort(String.valueOf(nextSort));
    ent.setTitle(title);
    ent.setContent(content);
    ent.setStatus(normalizeStatus(req.status));
    ent.setIp(trimToEmpty(clientIp));
    ent.setAddTime(now);
    ent.setUpTime(now);
    ent.setReadUIDS("");
    Integer id = bzzxMap.insert(ent);
    if (id == null || id <= 0) {
      throw new BzzxBizEx(500, "create failed");
    }
    return id;
  }

  @Override
  @Transactional
  public boolean xg(Integer uid, Integer id, BzzxSgReq req) {
    ensureAdmin(uid);
    int safeId = pos(id, 0);
    if (safeId <= 0) {
      throw new BzzxBizEx(400, "invalid id");
    }
    if (req == null) {
      throw new BzzxBizEx(400, "request body is required");
    }

    BzzxEnt row = bzzxMap.byId(safeId);
    if (row == null) {
      throw new BzzxBizEx(404, "help doc not found");
    }

    boolean changed = false;
    if (req.title != null) {
      String title = trimToNull(req.title);
      if (!StringUtils.hasText(title)) {
        throw new BzzxBizEx(400, "title cannot be empty");
      }
      row.setTitle(title);
      changed = true;
    }
    if (req.content != null) {
      String content = trimToNull(req.content);
      if (!StringUtils.hasText(content)) {
        throw new BzzxBizEx(400, "content cannot be empty");
      }
      row.setContent(content);
      changed = true;
    }
    if (req.status != null) {
      row.setStatus(normalizeStatus(req.status));
      changed = true;
    }

    if (!changed) {
      throw new BzzxBizEx(400, "no fields to update");
    }

    row.setUpTime(now());
    return bzzxMap.updateById(row) > 0;
  }

  @Override
  @Transactional
  public boolean px(Integer uid, Integer id, String type) {
    ensureAdmin(uid);
    int safeId = pos(id, 0);
    if (safeId <= 0) {
      throw new BzzxBizEx(400, "invalid id");
    }

    String action = trimToNull(type);
    if (!"up".equalsIgnoreCase(action) && !"down".equalsIgnoreCase(action)) {
      throw new BzzxBizEx(400, "sort type must be up or down");
    }

    List<BzzxEnt> rows = bzzxMap.listForSort();
    if (rows == null || rows.isEmpty()) {
      throw new BzzxBizEx(404, "help doc not found");
    }

    normalizeSortRows(rows);

    int currentIndex = -1;
    for (int i = 0; i < rows.size(); i++) {
      if (rows.get(i).getId() != null && rows.get(i).getId().equals(safeId)) {
        currentIndex = i;
        break;
      }
    }
    if (currentIndex < 0) {
      throw new BzzxBizEx(404, "help doc not found");
    }

    int targetIndex = "up".equalsIgnoreCase(action) ? currentIndex - 1 : currentIndex + 1;
    if (targetIndex < 0 || targetIndex >= rows.size()) {
      return true;
    }

    BzzxEnt current = rows.get(currentIndex);
    BzzxEnt target = rows.get(targetIndex);

    String currentSort = safeSortValue(current.getSort(), rows.size() - currentIndex);
    String targetSort = safeSortValue(target.getSort(), rows.size() - targetIndex);

    bzzxMap.updateSortById(current.getId(), targetSort);
    bzzxMap.updateSortById(target.getId(), currentSort);
    return true;
  }

  @Override
  @Transactional
  public boolean sc(Integer uid, List<Integer> ids) {
    ensureAdmin(uid);
    List<Integer> safeIds = normalizeIds(ids);
    if (safeIds.isEmpty()) {
      throw new BzzxBizEx(400, "ids is required");
    }
    bzzxMap.deleteByIds(safeIds);
    return true;
  }

  private boolean isAdmin(Integer uid) {
    return adminRoleSupport.isAdminOrSuper(uid);
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BzzxBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!isAdmin(uid)) {
      throw new BzzxBizEx(403, "No permission");
    }
  }

  private BzzxItemVo toVo(BzzxEnt row) {
    BzzxItemVo item = new BzzxItemVo();
    item.setId(row.getId());
    item.setTitle(defaultString(row.getTitle()));
    item.setContent(defaultString(row.getContent()));
    item.setStatus(defaultString(row.getStatus()));
    item.setReadCount(countReadUsers(row.getReadUIDS()));
    item.setAddTime(defaultString(row.getAddTime()));
    item.setUpTime(defaultString(row.getUpTime()));
    item.setSort(defaultString(row.getSort()));
    item.setIp(defaultString(row.getIp()));
    return item;
  }

  private int countReadUsers(String readUIDS) {
    String value = trimToNull(readUIDS);
    if (value == null) {
      return 0;
    }
    String[] parts = value.split(",");
    int count = 0;
    for (String part : parts) {
      if (trimToNull(part) != null) {
        count++;
      }
    }
    return count;
  }

  private void normalizeSortRows(List<BzzxEnt> rows) {
    int sortValue = rows.size();
    for (BzzxEnt row : rows) {
      String expected = String.valueOf(sortValue--);
      if (!expected.equals(trimToEmpty(row.getSort()))) {
        bzzxMap.updateSortById(row.getId(), expected);
        row.setSort(expected);
      }
    }
  }

  private List<Integer> normalizeIds(List<Integer> ids) {
    if (ids == null || ids.isEmpty()) {
      return new ArrayList<>();
    }
    Set<Integer> set = new LinkedHashSet<>();
    for (Integer id : ids) {
      if (id != null && id > 0) {
        set.add(id);
      }
    }
    return new ArrayList<>(set);
  }

  private String normalizeStatus(Integer status) {
    if (status == null) {
      return "1";
    }
    return status == 0 ? "0" : "1";
  }

  private int firstPositive(Integer first, Integer second) {
    if (first != null && first > 0) {
      return first;
    }
    return second == null ? 0 : second;
  }

  private String firstNotBlank(String first, String second) {
    String a = trimToNull(first);
    if (a != null) {
      return a;
    }
    return trimToNull(second);
  }

  private String safeSortValue(String sort, int fallback) {
    String safe = trimToNull(sort);
    if (safe == null) {
      return String.valueOf(fallback);
    }
    return safe;
  }

  private String now() {
    return LocalDateTime.now().format(DATE_TIME_FORMATTER);
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String trimToEmpty(String value) {
    return value == null ? "" : value.trim();
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private int pos(Integer value, int dft) {
    if (value == null || value <= 0) {
      return dft;
    }
    return value;
  }
}
