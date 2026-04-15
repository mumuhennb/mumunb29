package com.qingka.minimal.ybp.ssgg.service.impl;

import com.qingka.minimal.ybp.ssgg.dto.LbReq;
import com.qingka.minimal.ybp.ssgg.dto.SgReq;
import com.qingka.minimal.ybp.ssgg.entity.SsggEnt;
import com.qingka.minimal.ybp.ssgg.mapper.SsggMap;
import com.qingka.minimal.ybp.ssgg.service.SsggSvc;
import com.qingka.minimal.ybp.ssgg.vo.PgVo;
import com.qingka.minimal.ybp.ssgg.vo.SgVo;
import com.qingka.minimal.security.AdminRoleSupport;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service("ybpSsggSvc")
public class SsggSvcImpl implements SsggSvc {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SsggMap ssggMap;
    @Resource
    private AdminRoleSupport adminRoleSupport;

    public SsggSvcImpl(SsggMap ssggMap) {
        this.ssggMap = ssggMap;
    }

    @Override
    @Transactional
    public List<SgVo> lt(Integer uid, int limit) {
        ensureAuthenticated(uid);
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        ssggMap.appendReadUid(uid);
        List<SsggEnt> rows = ssggMap.listLatest(safeLimit);
        if (rows == null) {
            return new ArrayList<>();
        }
        return rows.stream().map(this::toVo).collect(Collectors.toList());
    }

    @Override
    public PgVo<SgVo> lb(Integer uid, LbReq req) {
        ensureAdmin(uid);
        int page = req == null ? 1 : pos(req.resolvePage(), 1);
        int size = req == null ? 25 : pos(req.size, 25);
        int offset = (page - 1) * size;
        boolean onlyVisible = req != null && "1".equals(trimToEmpty(req.resolveStatus()));

        List<SsggEnt> rows = ssggMap.listPage(offset, size, onlyVisible);
        if (rows == null) {
            rows = new ArrayList<>();
        }
        long total = ssggMap.countList(onlyVisible);
        List<SgVo> list = rows.stream().map(this::toVo).collect(Collectors.toList());
        return new PgVo<>(list, (int) total, page, size);
    }

    @Override
    @Transactional
    public Integer xz(Integer uid, SgReq req) {
        ensureAdmin(uid);
        if (req == null) {
            throw new RuntimeException("request body is required");
        }

        String title = trimToNull(req.title);
        String content = trimToNull(req.content);
        String author = trimToNull(req.author);
        if (!StringUtils.hasText(title)) {
            throw new RuntimeException("title is required");
        }
        if (!StringUtils.hasText(content)) {
            throw new RuntimeException("content is required");
        }
        if (!StringUtils.hasText(author)) {
            throw new RuntimeException("author is required");
        }

        Integer maxId = ssggMap.maxId();
        int nextSort = (maxId == null ? 0 : maxId) + 1;

        SsggEnt row = new SsggEnt();
        row.setSort(String.valueOf(nextSort));
        row.setTitle(title);
        row.setContent(content);
        row.setAuthor(author);
        row.setStatus(normalizeFlag(req.status, 1));
        row.setTop(normalizeFlag(req.top, 0));
        row.setAddtime(now());
        row.setReadUIDS("");
        Integer id = ssggMap.insert(row);
        if (id == null || id <= 0) {
            throw new RuntimeException("create failed");
        }
        return id;
    }

    @Override
    @Transactional
    public boolean xg(Integer uid, Integer id, SgReq req) {
        ensureAdmin(uid);
        int safeId = pos(id, 0);
        if (safeId <= 0) {
            throw new RuntimeException("invalid id");
        }
        if (req == null) {
            throw new RuntimeException("request body is required");
        }

        SsggEnt row = ssggMap.byId(safeId);
        if (row == null) {
            throw new RuntimeException("home notice not found");
        }

        boolean changed = false;
        if (req.title != null) {
            String title = trimToNull(req.title);
            if (!StringUtils.hasText(title)) {
                throw new RuntimeException("title cannot be empty");
            }
            row.setTitle(title);
            changed = true;
        }
        if (req.content != null) {
            String content = trimToNull(req.content);
            if (!StringUtils.hasText(content)) {
                throw new RuntimeException("content cannot be empty");
            }
            row.setContent(content);
            changed = true;
        }
        if (req.author != null) {
            String author = trimToNull(req.author);
            if (!StringUtils.hasText(author)) {
                throw new RuntimeException("author cannot be empty");
            }
            row.setAuthor(author);
            changed = true;
        }
        if (req.status != null) {
            row.setStatus(normalizeFlag(req.status, 1));
            changed = true;
        }
        if (req.top != null) {
            row.setTop(normalizeFlag(req.top, 0));
            changed = true;
        }

        if (!changed) {
            throw new RuntimeException("no fields to update");
        }

        row.setUptime(now());
        boolean updated = ssggMap.updateById(row) > 0;
        return updated;
    }

    @Override
    @Transactional
    public boolean px(Integer uid, Integer id, String type) {
        ensureAdmin(uid);
        int safeId = pos(id, 0);
        if (safeId <= 0) {
            throw new RuntimeException("invalid id");
        }

        String action = trimToNull(type);
        if (!"up".equalsIgnoreCase(action) && !"down".equalsIgnoreCase(action)) {
            throw new RuntimeException("sort type must be up or down");
        }

        List<SsggEnt> rows = ssggMap.listForSort();
        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("home notice not found");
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
            throw new RuntimeException("home notice not found");
        }

        int targetIndex = "up".equalsIgnoreCase(action) ? currentIndex - 1 : currentIndex + 1;
        if (targetIndex < 0 || targetIndex >= rows.size()) {
            return true;
        }

        SsggEnt current = rows.get(currentIndex);
        SsggEnt target = rows.get(targetIndex);

        String currentSort = safeSortValue(current.getSort(), rows.size() - currentIndex);
        String targetSort = safeSortValue(target.getSort(), rows.size() - targetIndex);

        ssggMap.updateSortById(current.getId(), targetSort);
        ssggMap.updateSortById(target.getId(), currentSort);
        return true;
    }

    @Override
    @Transactional
    public boolean sc(Integer uid, List<Integer> ids) {
        ensureAdmin(uid);
        List<Integer> safeIds = normalizeIds(ids);
        if (safeIds.isEmpty()) {
            throw new RuntimeException("ids is required");
        }
        ssggMap.deleteByIds(safeIds);
        return true;
    }

    private void ensureAuthenticated(Integer uid) {
        if (uid == null || uid <= 0) {
            throw new RuntimeException("Unauthorized");
        }
    }

    private void ensureAdmin(Integer uid) {
        ensureAuthenticated(uid);
        if (!adminRoleSupport.isAdminOrSuper(uid)) {
            throw new RuntimeException("No permission");
        }
    }

    private SgVo toVo(SsggEnt row) {
        SgVo item = new SgVo();
        item.setId(row.getId());
        item.setSort(defaultString(row.getSort()));
        item.setStatus(defaultString(row.getStatus()));
        item.setTitle(defaultString(row.getTitle()));
        item.setContent(defaultString(row.getContent()));
        item.setAuthor(defaultString(row.getAuthor()));
        item.setTop(defaultString(row.getTop()));
        item.setAddtime(defaultString(row.getAddtime()));
        item.setUptime(defaultString(row.getUptime()));
        item.setReadCount(countReadUsers(row.getReadUIDS()));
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

    private void normalizeSortRows(List<SsggEnt> rows) {
        int sortValue = rows.size();
        for (SsggEnt row : rows) {
            String expected = String.valueOf(sortValue--);
            if (!expected.equals(trimToEmpty(row.getSort()))) {
                ssggMap.updateSortById(row.getId(), expected);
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

    private String normalizeFlag(Integer rawValue, int defaultValue) {
        if (rawValue == null) {
            return String.valueOf(defaultValue);
        }
        return rawValue == 0 ? "0" : "1";
    }

    private String safeSortValue(String rawSort, int fallback) {
        String sort = trimToNull(rawSort);
        if (sort == null) {
            return String.valueOf(fallback);
        }
        return sort;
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

    private int pos(Integer val, int dft) {
        if (val == null || val <= 0) {
            return dft;
        }
        return val;
    }
}

