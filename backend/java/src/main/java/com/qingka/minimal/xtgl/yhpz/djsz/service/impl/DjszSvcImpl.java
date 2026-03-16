package com.qingka.minimal.xtgl.yhpz.djsz.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszSaveReq;
import com.qingka.minimal.xtgl.yhpz.djsz.dto.DjszUpdateReq;
import com.qingka.minimal.xtgl.yhpz.djsz.entity.DjszEnt;
import com.qingka.minimal.xtgl.yhpz.djsz.exception.DjszBizEx;
import com.qingka.minimal.xtgl.yhpz.djsz.mapper.DjszMap;
import com.qingka.minimal.xtgl.yhpz.djsz.service.DjszSvc;
import com.qingka.minimal.xtgl.yhpz.djsz.vo.DjszItemVo;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglYhpzDjszSvc")
public class DjszSvcImpl implements DjszSvc {
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final int MAX_PAGE_SIZE = 200;
  private static final int MAX_LEVEL_NAME_LENGTH = 32;

  private final DjszMap djszMap;

  public DjszSvcImpl(DjszMap djszMap) {
    this.djszMap = djszMap;
  }

  @Override
  public PageData<DjszItemVo> list(Integer uid, int page, int size, String keyword, Integer enabled) {
    ensureAdmin(uid);
    int pageNumber = Math.max(page, 1);
    int pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    int offset = (pageNumber - 1) * pageSize;

    String enabledFlag = null;
    if (enabled != null) {
      if (enabled != 0 && enabled != 1) {
        throw new DjszBizEx(400, "enabled must be 0 or 1");
      }
      enabledFlag = toFlagText(enabled);
    }

    List<DjszEnt> rows = djszMap.listPage(trimToNull(keyword), enabledFlag, offset, pageSize);
    long total = djszMap.countPage(trimToNull(keyword), enabledFlag);

    List<DjszItemVo> records = new ArrayList<>();
    for (DjszEnt row : rows) {
      records.add(toListItem(row));
    }
    return PageData.of(records, total, pageNumber, pageSize);
  }

  @Override
  public DjszItemVo detail(Integer uid, Integer id) {
    ensureAdmin(uid);
    if (id == null || id <= 0) {
      throw new DjszBizEx(400, "invalid id");
    }
    DjszEnt row = djszMap.byId(id);
    if (row == null) {
      throw new DjszBizEx(404, "user level not found");
    }
    return toListItem(row);
  }

  @Override
  @Transactional
  public Integer create(Integer uid, DjszSaveReq request) {
    ensureAdmin(uid);
    if (request == null) {
      throw new DjszBizEx(400, "request body is required");
    }

    DjszEnt row = new DjszEnt();
    row.setSort(normalizeSortOrder(request.getSortOrder()));
    row.setName(normalizeLevelName(request.getLevelName()));
    row.setRate(normalizeRate(request.getLevelRate()));
    row.setMoney(normalizeOpenPrice(request.getOpenPrice()));
    row.setAddkf(toFlagText(normalizeSwitchValue(request.getAddAgentFeeEnabled(), "addAgentFeeEnabled", 1)));
    row.setGjkf(toFlagText(normalizeSwitchValue(request.getPriceChangeFeeEnabled(), "priceChangeFeeEnabled", 1)));
    row.setStatus(toFlagText(normalizeSwitchValue(request.getEnabled(), "enabled", 1)));
    row.setTime(todayText());
    row.setCzAuth("");

    Integer id = djszMap.insert(row);
    if (id == null || id <= 0) {
      throw new DjszBizEx(500, "create user level failed");
    }
    return id;
  }

  @Override
  @Transactional
  public void update(Integer uid, Integer id, DjszUpdateReq request) {
    ensureAdmin(uid);
    if (id == null || id <= 0) {
      throw new DjszBizEx(400, "invalid id");
    }
    if (request == null) {
      throw new DjszBizEx(400, "request body is required");
    }

    DjszEnt row = djszMap.byId(id);
    if (row == null) {
      throw new DjszBizEx(404, "user level not found");
    }

    boolean changed = false;
    if (request.getSortOrder() != null) {
      row.setSort(normalizeSortOrder(request.getSortOrder()));
      changed = true;
    }
    if (request.getLevelName() != null) {
      row.setName(normalizeLevelName(request.getLevelName()));
      changed = true;
    }
    if (request.getLevelRate() != null) {
      row.setRate(normalizeRate(request.getLevelRate()));
      changed = true;
    }
    if (request.getOpenPrice() != null) {
      row.setMoney(normalizeOpenPrice(request.getOpenPrice()));
      changed = true;
    }
    if (request.getAddAgentFeeEnabled() != null) {
      row.setAddkf(toFlagText(normalizeSwitchValue(request.getAddAgentFeeEnabled(), "addAgentFeeEnabled", 1)));
      changed = true;
    }
    if (request.getPriceChangeFeeEnabled() != null) {
      row.setGjkf(
        toFlagText(normalizeSwitchValue(request.getPriceChangeFeeEnabled(), "priceChangeFeeEnabled", 1))
      );
      changed = true;
    }
    if (request.getEnabled() != null) {
      row.setStatus(toFlagText(normalizeSwitchValue(request.getEnabled(), "enabled", 1)));
      changed = true;
    }

    if (!changed) {
      throw new DjszBizEx(400, "no fields to update");
    }

    int affect = djszMap.updateById(row);
    if (affect <= 0) {
      throw new DjszBizEx(500, "update user level failed");
    }
  }

  @Override
  @Transactional
  public void delete(Integer uid, Integer id) {
    ensureAdmin(uid);
    if (id == null || id <= 0) {
      throw new DjszBizEx(400, "invalid id");
    }
    int affect = djszMap.deleteById(id);
    if (affect <= 0) {
      throw new DjszBizEx(404, "user level not found");
    }
  }

  private DjszItemVo toListItem(DjszEnt row) {
    DjszItemVo item = new DjszItemVo();
    item.setId(row.getId());
    item.setSortOrder(row.getSort() == null ? 0 : row.getSort());
    item.setLevelName(defaultString(row.getName()));
    item.setLevelRate(toPlainText(row.getRate()));
    item.setOpenPrice(toPlainText(row.getMoney()));
    item.setAddAgentFeeEnabled(parseFlag(row.getAddkf()));
    item.setPriceChangeFeeEnabled(parseFlag(row.getGjkf()));
    item.setEnabled(parseFlag(row.getStatus()));
    item.setCreatedAt(defaultString(row.getTime()));
    return item;
  }

  private void ensureAdmin(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new DjszBizEx(401, "Unauthorized");
    }
    if (!Objects.equals(uid, 1)) {
      throw new DjszBizEx(403, "No permission");
    }
  }

  private int normalizeSortOrder(Integer sortOrder) {
    if (sortOrder == null) {
      throw new DjszBizEx(400, "sortOrder is required");
    }
    if (sortOrder < 0) {
      throw new DjszBizEx(400, "sortOrder cannot be negative");
    }
    return sortOrder;
  }

  private String normalizeLevelName(String levelName) {
    String normalizedName = trimToNull(levelName);
    if (normalizedName == null) {
      throw new DjszBizEx(400, "levelName is required");
    }
    if (normalizedName.length() > MAX_LEVEL_NAME_LENGTH) {
      throw new DjszBizEx(400, "levelName is too long");
    }
    return normalizedName;
  }

  private BigDecimal normalizeRate(BigDecimal levelRate) {
    if (levelRate == null) {
      throw new DjszBizEx(400, "levelRate is required");
    }
    BigDecimal normalizedRate = levelRate.setScale(2, RoundingMode.HALF_UP);
    if (normalizedRate.compareTo(BigDecimal.ZERO) <= 0) {
      throw new DjszBizEx(400, "levelRate must be greater than 0");
    }
    return normalizedRate;
  }

  private BigDecimal normalizeOpenPrice(BigDecimal openPrice) {
    if (openPrice == null) {
      throw new DjszBizEx(400, "openPrice is required");
    }
    BigDecimal normalizedPrice = openPrice.setScale(2, RoundingMode.HALF_UP);
    if (normalizedPrice.compareTo(BigDecimal.ZERO) < 0) {
      throw new DjszBizEx(400, "openPrice cannot be negative");
    }
    return normalizedPrice;
  }

  private int normalizeSwitchValue(Integer value, String fieldName, int defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    if (value != 0 && value != 1) {
      throw new DjszBizEx(400, fieldName + " must be 0 or 1");
    }
    return value;
  }

  private int parseFlag(String rawValue) {
    return "1".equals(trimToNull(rawValue)) ? 1 : 0;
  }

  private String toFlagText(int flag) {
    return flag == 1 ? "1" : "0";
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private String todayText() {
    return LocalDate.now().format(DATE_FORMATTER);
  }

  private String toPlainText(BigDecimal number) {
    return number == null ? "0.00" : number.setScale(2, RoundingMode.HALF_UP).toPlainString();
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmedValue = value.trim();
    return trimmedValue.isEmpty() ? null : trimmedValue;
  }
}
