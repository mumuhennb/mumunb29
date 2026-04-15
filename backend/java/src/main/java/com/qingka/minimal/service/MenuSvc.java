package com.qingka.minimal.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.dao.MenuDao;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MenuSvc {
    private final MenuDao menuDao;
    private final ObjectMapper objectMapper;

    public MenuSvc(MenuDao menuDao, ObjectMapper objectMapper) {
        this.menuDao = menuDao;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> buildMenus(Integer uid, List<Integer> roleIds, List<String> roleKeys) {
        List<Map<String, Object>> allMenus = menuDao.listEnabledMenus();
        boolean superAdmin = hasSuperRole(roleKeys);
        Set<Integer> visibleIds = superAdmin
                ? allMenus.stream().map(row -> toInt(row.get("id"))).collect(Collectors.toSet())
                : menuDao.listVisibleMenuIds(roleIds);
        List<Map<String, Object>> buttonGrantRows = menuDao.listButtonGrants(roleIds);

        Map<Integer, Set<String>> buttonMap = new HashMap<>();
        for (Map<String, Object> row : buttonGrantRows) {
            Integer menuId = ((Number) row.get("menu_id")).intValue();
            String authMark = String.valueOf(row.get("auth_mark"));
            buttonMap.computeIfAbsent(menuId, k -> new HashSet<>()).add(authMark);
        }

        Map<Integer, Map<String, Object>> idMap = new HashMap<>();
        for (Map<String, Object> row : allMenus) {
            Integer id = ((Number) row.get("id")).intValue();
            idMap.put(id, row);
        }

        Set<Integer> keepIds = new HashSet<>(visibleIds);
        for (Integer id : visibleIds) {
            Map<String, Object> row = idMap.get(id);
            if (row == null) {
                continue;
            }
            Integer pid = toInt(row.get("pid"));
            while (pid != null && pid > 0 && idMap.containsKey(pid)) {
                keepIds.add(pid);
                pid = toInt(idMap.get(pid).get("pid"));
            }
        }

        List<Map<String, Object>> filtered = allMenus.stream()
                .filter(row -> keepIds.contains(toInt(row.get("id"))))
                .collect(Collectors.toList());

        List<Map<String, Object>> tree = toTree(filtered, buttonMap);
        if (superAdmin) {
            ensureUpdateCenterMenu(tree);
        }
        ensureUniqueNames(tree, new HashSet<>());
        return tree;
    }

    public List<Map<String, Object>> buildMenus(List<Integer> roleIds) {
        return buildMenus(null, roleIds, null);
    }

    private boolean hasSuperRole(List<String> roleKeys) {
        if (roleKeys == null || roleKeys.isEmpty()) {
            return false;
        }
        for (String roleKey : roleKeys) {
            String normalized = normalizeRoleKey(roleKey);
            if ("R_SUPER".equals(normalized) || "SUPER".equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeRoleKey(String roleKey) {
        if (!StringUtils.hasText(roleKey)) {
            return "";
        }
        return roleKey.trim().toUpperCase(Locale.ROOT);
    }

    private List<Map<String, Object>> toTree(List<Map<String, Object>> menus, Map<Integer, Set<String>> buttonMap) {
        Map<Integer, List<Map<String, Object>>> childMap = new HashMap<>();
        List<Map<String, Object>> roots = new ArrayList<>();

        for (Map<String, Object> row : menus) {
            Integer pid = toInt(row.get("pid"));
            childMap.computeIfAbsent(pid, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> rootRows = childMap.getOrDefault(0, List.of());
        for (Map<String, Object> row : rootRows) {
            roots.add(convertNode(row, childMap, buttonMap));
        }

        return roots;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> convertNode(Map<String, Object> row,
                                            Map<Integer, List<Map<String, Object>>> childMap,
                                            Map<Integer, Set<String>> buttonMap) {
        Integer id = toInt(row.get("id"));
        String name = toStringValue(row.get("auth_code"));
        if (!StringUtils.hasText(name)) {
            name = toStringValue(row.get("name"));
        }

        String path = toStringValue(row.get("path"));
        String component = toStringValue(row.get("component"));
        String redirect = toStringValue(row.get("redirect"));

        Map<String, Object> meta = parseMeta(toStringValue(row.get("meta")));
        if (!meta.containsKey("title")) {
            meta.put("title", toStringValue(row.get("name")));
        }

        List<Map<String, Object>> authList = new ArrayList<>();
        Set<String> grants = buttonMap.getOrDefault(id, Set.of());
        for (String mark : grants) {
            Map<String, Object> item = new HashMap<>();
            item.put("title", mark);
            item.put("authMark", mark);
            authList.add(item);
        }
        meta.put("authList", authList);

        Map<String, Object> node = new LinkedHashMap<>();
        node.put("id", id);
        node.put("name", name);
        node.put("path", path);
        if (StringUtils.hasText(component)) {
            node.put("component", component);
        }
        if (StringUtils.hasText(redirect)) {
            node.put("redirect", redirect);
        }
        node.put("meta", meta);

        List<Map<String, Object>> childrenRows = childMap.getOrDefault(id, List.of());
        if (!childrenRows.isEmpty()) {
            List<Map<String, Object>> children = new ArrayList<>();
            for (Map<String, Object> child : childrenRows) {
                children.add(convertNode(child, childMap, buttonMap));
            }
            node.put("children", children);
        }

        return node;
    }

    @SuppressWarnings("unchecked")
    private void ensureUniqueNames(List<Map<String, Object>> nodes, Set<String> usedNames) {
        for (Map<String, Object> node : nodes) {
            Integer id = toInt(node.get("id"));
            String name = toStringValue(node.get("name"));
            if (!StringUtils.hasText(name)) {
                name = "menu_" + id;
            }
            String uniqueName = name;
            if (usedNames.contains(uniqueName)) {
                uniqueName = name + "_" + id;
            }
            node.put("name", uniqueName);
            usedNames.add(uniqueName);

            Object children = node.get("children");
            if (children instanceof List<?>) {
                ensureUniqueNames((List<Map<String, Object>>) children, usedNames);
            }
        }
    }

    private Map<String, Object> parseMeta(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return 0;
        }
        return ((Number) value).intValue();
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private void ensureUpdateCenterMenu(List<Map<String, Object>> roots) {
        if (containsUpdateCenter(roots)) {
            return;
        }

        Map<String, Object> xtgl = findByAnyPath(roots, "/xtgl", "xtgl");
        if (xtgl == null) {
            xtgl = new LinkedHashMap<>();
            xtgl.put("id", -9001);
            xtgl.put("name", "Xtgl");
            xtgl.put("path", "/xtgl");
            xtgl.put("component", "/index/index");
            xtgl.put("meta", new LinkedHashMap<>(Map.of("title", "System Management", "icon", "ri:settings-3-line")));
            xtgl.put("children", new ArrayList<Map<String, Object>>());
            roots.add(xtgl);
        }

        List<Map<String, Object>> xtglChildren = (List<Map<String, Object>>) xtgl.computeIfAbsent("children", k -> new ArrayList<>());
        Map<String, Object> xtxx = findByAnyPath(xtglChildren, "/xtgl/xtxx", "xtxx");
        if (xtxx == null) {
            xtxx = new LinkedHashMap<>();
            xtxx.put("id", -9002);
            xtxx.put("name", "Xtxx");
            xtxx.put("path", "xtxx");
            xtxx.put("component", "/index/index");
            xtxx.put("meta", new LinkedHashMap<>(Map.of("title", "System Info", "icon", "ri:server-line")));
            xtxx.put("children", new ArrayList<Map<String, Object>>());
            xtglChildren.add(xtxx);
        }

        List<Map<String, Object>> xtxxChildren = (List<Map<String, Object>>) xtxx.computeIfAbsent("children", k -> new ArrayList<>());
        if (findByComponent(xtxxChildren, "/xtgl/xtxx/update-center/index") != null) {
            return;
        }
        Map<String, Object> update = new LinkedHashMap<>();
        update.put("id", -9003);
        update.put("name", "UpdateCenter");
        update.put("path", "update-center");
        update.put("component", "/xtgl/xtxx/update-center/index");
        update.put("meta", new LinkedHashMap<>(Map.of("title", "Update Center", "icon", "ri:refresh-line", "showTextBadge", "NEW")));
        xtxxChildren.add(update);
    }

    @SuppressWarnings("unchecked")
    private boolean containsUpdateCenter(List<Map<String, Object>> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return false;
        }
        for (Map<String, Object> node : nodes) {
            String currentPath = toStringValue(node.get("path"));
            String component = toStringValue(node.get("component"));
            if ("/xtgl/xtxx/update-center".equals(currentPath)
                    || "update-center".equals(currentPath)
                    || "/xtgl/xtxx/update-center/index".equals(component)) {
                return true;
            }
            Object childrenObj = node.get("children");
            if (childrenObj instanceof List<?> children && containsUpdateCenter((List<Map<String, Object>>) children)) {
                return true;
            }
        }
        return false;
    }

    private Map<String, Object> findByAnyPath(List<Map<String, Object>> nodes, String... paths) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }
        Set<String> target = new HashSet<>(Arrays.asList(paths));
        for (Map<String, Object> node : nodes) {
            if (target.contains(toStringValue(node.get("path")))) {
                return node;
            }
        }
        return null;
    }

    private Map<String, Object> findByComponent(List<Map<String, Object>> nodes, String component) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }
        for (Map<String, Object> node : nodes) {
            if (component.equals(toStringValue(node.get("component")))) {
                return node;
            }
        }
        return null;
    }
}


