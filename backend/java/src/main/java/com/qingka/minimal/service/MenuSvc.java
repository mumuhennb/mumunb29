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

    public List<Map<String, Object>> buildMenus(List<Integer> roleIds) {
        List<Map<String, Object>> allMenus = menuDao.listEnabledMenus();
        Set<Integer> visibleIds = menuDao.listVisibleMenuIds(roleIds);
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
        ensureUniqueNames(tree, new HashSet<>());
        return tree;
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
}

