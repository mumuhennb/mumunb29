package com.qingka.minimal.xtgl.jcpz.cdgl.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.common.Code;
import com.qingka.minimal.xtgl.jcpz.cdgl.dao.CdglDao;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuAuthReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuModuleReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.dto.CdglMenuSaveReq;
import com.qingka.minimal.xtgl.jcpz.cdgl.exception.CdglBizEx;
import com.qingka.minimal.xtgl.jcpz.cdgl.service.CdglSvc;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("xtglJcpzCdglSvc")
public class CdglSvcImpl implements CdglSvc {
  private static final String DEFAULT_MENU_TYPE = "menu";
  private static final String DEFAULT_CATALOG_COMPONENT = "/index/index";
  private static final String PERMISSION_MODE_NONE = "none";
  private static final String PERMISSION_MODE_CUSTOM = "custom";

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private final CdglDao cdglDao;

  public CdglSvcImpl(CdglDao cdglDao) {
    this.cdglDao = cdglDao;
  }

  @Override
  public List<Map<String, Object>> listMenuTree(boolean includeDisabled) {
    List<Map<String, Object>> rows = cdglDao.listMenus(includeDisabled);
    if (rows == null || rows.isEmpty()) {
      return new ArrayList<>();
    }

    Map<Integer, Map<String, Object>> nodeMap = new LinkedHashMap<>();
    List<Map<String, Object>> orderedNodes = new ArrayList<>();

    for (Map<String, Object> row : rows) {
      Integer id = parseIntSafe(row.get("id"), 0);
      if (id <= 0) {
        continue;
      }
      Map<String, Object> node = toNode(row);
      nodeMap.put(id, node);
      orderedNodes.add(node);
    }

    List<Map<String, Object>> roots = new ArrayList<>();
    for (Map<String, Object> node : orderedNodes) {
      Integer pid = parseIntSafe(node.get("pid"), 0);
      if (pid != null && pid > 0 && nodeMap.containsKey(pid)) {
        appendChild(nodeMap.get(pid), node);
      } else {
        roots.add(node);
      }
    }

    sortTree(roots);
    return roots;
  }

  @Override
  public Map<String, Object> getMenuDetail(Integer id) {
    Map<String, Object> row = requireMenu(id);
    return toNode(row);
  }

  @Override
  @Transactional
  public Integer createMenu(CdglMenuSaveReq request) {
    CdglMenuSaveReq req = request == null ? new CdglMenuSaveReq() : request;

    String name = trimToNull(req.getName());
    if (name == null) {
      throw new CdglBizEx(Code.ERROR, "menu name is required");
    }

    Integer pid = req.getPid() == null ? 0 : req.getPid();
    validateParentMenu(null, pid);

    String type = normalizeMenuType(req.getType());
    String path = normalizeRouteValue(defaultString(req.getPath()));
    validateMenuUniqueInParent(null, pid, name, path);

    String component = resolveComponentByType(type, req.getComponent());
    Map<String, Object> normalizedMeta = normalizeMenuMeta(req.getMeta());
    String permissionMode = normalizePermissionMode(req.getPermissionMode(), normalizedMeta);

    Integer id = cdglDao.insertMenu(
      pid,
      name,
      type,
      path,
      component,
      trimToNull(req.getRedirect()),
      trimToNull(req.getAuthCode()),
      req.getStatus() == null ? 1 : req.getStatus(),
      req.getSort() == null ? 0 : req.getSort(),
      serializeMeta(normalizedMeta),
      permissionMode
    );

    if (id == null || id <= 0) {
      throw new CdglBizEx(Code.ERROR, "create menu failed");
    }
    return id;
  }

  @Override
  @Transactional
  public void updateMenu(Integer id, CdglMenuSaveReq request) {
    Map<String, Object> current = requireMenu(id);
    CdglMenuSaveReq req = request == null ? new CdglMenuSaveReq() : request;

    Integer pid = req.getPid() != null ? req.getPid() : parseIntSafe(current.get("pid"), 0);
    validateParentMenu(id, pid);

    String name =
      req.getName() != null ? trimToNull(req.getName()) : trimToNull(stringValue(current.get("name")));
    if (name == null) {
      throw new CdglBizEx(Code.ERROR, "menu name is required");
    }

    String type =
      req.getType() != null
        ? normalizeMenuType(req.getType())
        : normalizeMenuType(stringValue(current.get("type")));

    String path =
      req.getPath() != null
        ? normalizeRouteValue(req.getPath())
        : normalizeRouteValue(stringValue(current.get("path")));

    String component;
    if (req.getComponent() != null) {
      component = trimToNull(normalizeRouteValue(req.getComponent()));
    } else {
      component = trimToNull(normalizeRouteValue(stringValue(current.get("component"))));
    }
    if ("catalog".equals(type) && component == null) {
      component = DEFAULT_CATALOG_COMPONENT;
    }

    String redirect =
      req.getRedirect() != null ? trimToNull(req.getRedirect()) : trimToNull(stringValue(current.get("redirect")));

    String authCode =
      req.getAuthCode() != null ? trimToNull(req.getAuthCode()) : trimToNull(stringValue(current.get("authCode")));

    Integer status = req.getStatus() != null ? req.getStatus() : parseIntSafe(current.get("status"), 1);
    Integer sort = req.getSort() != null ? req.getSort() : parseIntSafe(current.get("sort"), 0);

    Map<String, Object> normalizedMeta =
      req.getMeta() != null
        ? normalizeMenuMeta(req.getMeta())
        : normalizeMenuMeta(parseMetaMap(stringValue(current.get("meta"))));

    validateMenuUniqueInParent(id, pid, name, path);

    String permissionMode;
    if (req.getPermissionMode() != null) {
      permissionMode = normalizePermissionMode(req.getPermissionMode(), normalizedMeta);
    } else {
      permissionMode = normalizePermissionMode(stringValue(current.get("permissionMode")), normalizedMeta);
    }

    cdglDao.updateMenu(
      id,
      pid,
      name,
      type,
      path,
      component,
      redirect,
      authCode,
      status,
      sort,
      serializeMeta(normalizedMeta),
      permissionMode
    );
  }

  @Override
  @Transactional
  public void deleteMenu(Integer id) {
    requireMenu(id);
    List<Integer> allMenuIds = collectSubMenuIds(id);
    if (allMenuIds.isEmpty()) {
      return;
    }
    cdglDao.deleteRoleMenuAuthByMenuIds(allMenuIds);
    cdglDao.deleteMenusByIds(allMenuIds);
  }

  @Override
  @Transactional
  public void addMenuAuth(Integer menuId, CdglMenuAuthReq request) {
    Map<String, Object> menu = requireMenu(menuId);
    CdglMenuAuthReq req = request == null ? new CdglMenuAuthReq() : request;

    String authMark = trimToNull(req.getAuthMark());
    if (authMark == null) {
      throw new CdglBizEx(Code.ERROR, "authMark is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    for (Map<String, Object> button : buttons) {
      if (authMark.equalsIgnoreCase(stringValue(button.get("authMark")))) {
        throw new CdglBizEx(Code.ERROR, "authMark already exists");
      }
    }

    Map<String, Object> button = new LinkedHashMap<>();
    button.put("authMark", authMark);
    button.put("title", resolveAuthName(req));
    button.put("sort", req.getAuthSort() == null ? buttons.size() + 1 : req.getAuthSort());
    button.put("status", req.getStatus() == null ? 1 : req.getStatus());
    buttons.add(button);

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  @Override
  @Transactional
  public void updateMenuAuth(Integer menuId, String oldMark, CdglMenuAuthReq request) {
    Map<String, Object> menu = requireMenu(menuId);
    CdglMenuAuthReq req = request == null ? new CdglMenuAuthReq() : request;

    String currentMark = trimToNull(oldMark);
    if (currentMark == null) {
      currentMark = trimToNull(req.getOldMark());
    }
    if (currentMark == null) {
      currentMark = trimToNull(req.getAuthMark());
    }
    if (currentMark == null) {
      throw new CdglBizEx(Code.ERROR, "authMark is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    int targetIndex = -1;
    for (int i = 0; i < buttons.size(); i++) {
      if (currentMark.equalsIgnoreCase(stringValue(buttons.get(i).get("authMark")))) {
        targetIndex = i;
        break;
      }
    }
    if (targetIndex < 0) {
      throw new CdglBizEx(404, "auth not found");
    }

    String newMark = trimToNull(req.getAuthMark());
    if (newMark != null && !newMark.equalsIgnoreCase(currentMark)) {
      for (Map<String, Object> button : buttons) {
        if (newMark.equalsIgnoreCase(stringValue(button.get("authMark")))) {
          throw new CdglBizEx(Code.ERROR, "new authMark already exists");
        }
      }
    }

    Map<String, Object> currentButton = new LinkedHashMap<>(buttons.get(targetIndex));
    if (newMark != null) {
      currentButton.put("authMark", newMark);
    }
    if (req.getAuthName() != null) {
      currentButton.put("title", resolveAuthName(req));
    }
    if (req.getAuthSort() != null) {
      currentButton.put("sort", req.getAuthSort());
    }
    if (req.getStatus() != null) {
      currentButton.put("status", req.getStatus());
    }
    buttons.set(targetIndex, currentButton);

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  @Override
  @Transactional
  public void deleteMenuAuth(Integer menuId, String authMark) {
    Map<String, Object> menu = requireMenu(menuId);
    String currentMark = trimToNull(authMark);
    if (currentMark == null) {
      throw new CdglBizEx(Code.ERROR, "authMark is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    int before = buttons.size();
    buttons.removeIf(item -> currentMark.equalsIgnoreCase(stringValue(item.get("authMark"))));
    if (before == buttons.size()) {
      throw new CdglBizEx(404, "auth not found");
    }

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  @Override
  @Transactional
  public void addMenuModule(Integer menuId, CdglMenuModuleReq request) {
    Map<String, Object> menu = requireMenu(menuId);
    CdglMenuModuleReq req = request == null ? new CdglMenuModuleReq() : request;

    String moduleKey = trimToNull(req.getModuleKey());
    if (moduleKey == null) {
      throw new CdglBizEx(Code.ERROR, "moduleKey is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    for (Map<String, Object> module : modules) {
      if (moduleKey.equalsIgnoreCase(stringValue(module.get("moduleKey")))) {
        throw new CdglBizEx(Code.ERROR, "moduleKey already exists");
      }
    }

    Map<String, Object> module = new LinkedHashMap<>();
    module.put("moduleKey", moduleKey);
    module.put("title", resolveModuleName(req));
    module.put("sort", req.getModuleSort() == null ? modules.size() + 1 : req.getModuleSort());
    module.put("status", req.getStatus() == null ? 1 : req.getStatus());
    modules.add(module);

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  @Override
  @Transactional
  public void updateMenuModule(Integer menuId, String oldKey, CdglMenuModuleReq request) {
    Map<String, Object> menu = requireMenu(menuId);
    CdglMenuModuleReq req = request == null ? new CdglMenuModuleReq() : request;

    String currentKey = trimToNull(oldKey);
    if (currentKey == null) {
      currentKey = trimToNull(req.getOldKey());
    }
    if (currentKey == null) {
      currentKey = trimToNull(req.getModuleKey());
    }
    if (currentKey == null) {
      throw new CdglBizEx(Code.ERROR, "moduleKey is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    int targetIndex = -1;
    for (int i = 0; i < modules.size(); i++) {
      if (currentKey.equalsIgnoreCase(stringValue(modules.get(i).get("moduleKey")))) {
        targetIndex = i;
        break;
      }
    }
    if (targetIndex < 0) {
      throw new CdglBizEx(404, "module not found");
    }

    String newKey = trimToNull(req.getModuleKey());
    if (newKey != null && !newKey.equalsIgnoreCase(currentKey)) {
      for (Map<String, Object> module : modules) {
        if (newKey.equalsIgnoreCase(stringValue(module.get("moduleKey")))) {
          throw new CdglBizEx(Code.ERROR, "new moduleKey already exists");
        }
      }
    }

    Map<String, Object> currentModule = new LinkedHashMap<>(modules.get(targetIndex));
    if (newKey != null) {
      currentModule.put("moduleKey", newKey);
    }
    if (req.getModuleName() != null) {
      currentModule.put("title", resolveModuleName(req));
    }
    if (req.getModuleSort() != null) {
      currentModule.put("sort", req.getModuleSort());
    }
    if (req.getStatus() != null) {
      currentModule.put("status", req.getStatus());
    }
    modules.set(targetIndex, currentModule);

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  @Override
  @Transactional
  public void deleteMenuModule(Integer menuId, String moduleKey) {
    Map<String, Object> menu = requireMenu(menuId);
    String currentKey = trimToNull(moduleKey);
    if (currentKey == null) {
      throw new CdglBizEx(Code.ERROR, "moduleKey is required");
    }

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(menu.get("meta"))));
    List<Map<String, Object>> buttons = getPermissionButtons(meta);
    List<Map<String, Object>> modules = getPermissionModules(meta);

    int before = modules.size();
    modules.removeIf(item -> currentKey.equalsIgnoreCase(stringValue(item.get("moduleKey"))));
    if (before == modules.size()) {
      throw new CdglBizEx(404, "module not found");
    }

    saveMenuPermissions(menuId, meta, buttons, modules);
  }

  private void appendChild(Map<String, Object> parent, Map<String, Object> child) {
    @SuppressWarnings("unchecked")
    List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
    if (children == null) {
      children = new ArrayList<>();
      parent.put("children", children);
    }
    children.add(child);
  }

  private void sortTree(List<Map<String, Object>> nodes) {
    if (nodes == null || nodes.isEmpty()) {
      return;
    }

    nodes.sort(
      Comparator
        .comparingInt((Map<String, Object> node) -> parseIntSafe(node.get("sort"), 0))
        .thenComparingInt(node -> parseIntSafe(node.get("id"), 0))
    );

    for (Map<String, Object> node : nodes) {
      @SuppressWarnings("unchecked")
      List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
      if (children != null && !children.isEmpty()) {
        sortTree(children);
      }
    }
  }

  private Map<String, Object> toNode(Map<String, Object> row) {
    Map<String, Object> node = new LinkedHashMap<>();
    node.put("id", parseIntSafe(row.get("id"), 0));
    node.put("pid", parseIntSafe(row.get("pid"), 0));
    node.put("name", stringValue(row.get("name")));
    node.put("type", stringValue(row.get("type")));
    node.put("path", stringValue(row.get("path")));
    node.put("component", trimToNull(stringValue(row.get("component"))));
    node.put("redirect", trimToNull(stringValue(row.get("redirect"))));
    node.put("authCode", trimToNull(stringValue(row.get("authCode"))));
    node.put("status", parseIntSafe(row.get("status"), 1));
    node.put("sort", parseIntSafe(row.get("sort"), 0));

    Map<String, Object> meta = normalizeMenuMeta(parseMetaMap(stringValue(row.get("meta"))));
    node.put("meta", meta);
    node.put(
      "permissionMode",
      normalizePermissionMode(trimToNull(stringValue(row.get("permissionMode"))), meta)
    );
    return node;
  }

  private Map<String, Object> parseMetaMap(String meta) {
    Map<String, Object> defaultMeta = new LinkedHashMap<>();
    if (meta == null || meta.isBlank()) {
      return defaultMeta;
    }
    try {
      return OBJECT_MAPPER.readValue(meta, new TypeReference<Map<String, Object>>() {});
    } catch (Exception ex) {
      return defaultMeta;
    }
  }

  private String serializeMeta(Map<String, Object> meta) {
    if (meta == null) {
      return null;
    }
    try {
      return OBJECT_MAPPER.writeValueAsString(meta);
    } catch (Exception ex) {
      throw new CdglBizEx(Code.ERROR, "invalid meta format");
    }
  }

  private Map<String, Object> normalizeMenuMeta(Map<String, Object> rawMeta) {
    Map<String, Object> meta = new LinkedHashMap<>();
    if (rawMeta != null) {
      meta.putAll(rawMeta);
    }

    Map<String, Object> permission = asMap(meta.get("permission"));
    Object rawButtons = permission.containsKey("buttons") ? permission.get("buttons") : meta.get("authList");
    Object rawModules = permission.containsKey("modules") ? permission.get("modules") : meta.get("moduleList");

    List<Map<String, Object>> buttons = normalizeButtons(rawButtons);
    List<Map<String, Object>> modules = normalizeModules(rawModules);

    permission.put("buttons", buttons);
    permission.put("modules", modules);
    meta.put("permission", permission);
    meta.put("authList", toLegacyAuthList(buttons));
    meta.put("moduleList", modules);
    return meta;
  }

  private List<Map<String, Object>> getPermissionButtons(Map<String, Object> meta) {
    Map<String, Object> permission = asMap(meta.get("permission"));
    return normalizeButtons(permission.get("buttons"));
  }

  private List<Map<String, Object>> getPermissionModules(Map<String, Object> meta) {
    Map<String, Object> permission = asMap(meta.get("permission"));
    return normalizeModules(permission.get("modules"));
  }

  private List<Map<String, Object>> normalizeButtons(Object rawButtons) {
    if (!(rawButtons instanceof List<?> list)) {
      return new ArrayList<>();
    }

    Map<String, Map<String, Object>> dedupMap = new LinkedHashMap<>();
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> mapItem)) {
        continue;
      }
      String authMark = trimToNull(firstNonBlank(
        stringValue(mapItem.get("authMark")),
        stringValue(mapItem.get("auth_mark"))
      ));
      if (authMark == null) {
        continue;
      }

      int status = parseIntSafe(mapItem.get("status"), 1);
      if (status != 1) {
        continue;
      }

      Map<String, Object> normalized = new LinkedHashMap<>();
      normalized.put("title", firstNonBlank(stringValue(mapItem.get("title")), authMark));
      normalized.put("authMark", authMark);
      normalized.put(
        "sort",
        parseIntSafe(mapItem.get("sort"), parseIntSafe(mapItem.get("authSort"), 1))
      );
      normalized.put("status", status);
      dedupMap.putIfAbsent(authMark.toLowerCase(Locale.ROOT), normalized);
    }

    List<Map<String, Object>> out = new ArrayList<>(dedupMap.values());
    out.sort(Comparator.comparingInt(o -> parseIntSafe(o.get("sort"), 1)));
    return out;
  }

  private List<Map<String, Object>> normalizeModules(Object rawModules) {
    if (!(rawModules instanceof List<?> list)) {
      return new ArrayList<>();
    }

    Map<String, Map<String, Object>> dedupMap = new LinkedHashMap<>();
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> mapItem)) {
        continue;
      }
      String moduleKey = trimToNull(firstNonBlank(
        stringValue(mapItem.get("moduleKey")),
        stringValue(mapItem.get("module_key")),
        stringValue(mapItem.get("authMark"))
      ));
      if (moduleKey == null) {
        continue;
      }

      int status = parseIntSafe(mapItem.get("status"), 1);
      if (status != 1) {
        continue;
      }

      Map<String, Object> normalized = new LinkedHashMap<>();
      normalized.put("title", firstNonBlank(stringValue(mapItem.get("title")), moduleKey));
      normalized.put("moduleKey", moduleKey);
      normalized.put(
        "sort",
        parseIntSafe(mapItem.get("sort"), parseIntSafe(mapItem.get("moduleSort"), 1))
      );
      normalized.put("status", status);
      dedupMap.putIfAbsent(moduleKey.toLowerCase(Locale.ROOT), normalized);
    }

    List<Map<String, Object>> out = new ArrayList<>(dedupMap.values());
    out.sort(Comparator.comparingInt(o -> parseIntSafe(o.get("sort"), 1)));
    return out;
  }

  private List<Map<String, Object>> toLegacyAuthList(List<Map<String, Object>> buttons) {
    List<Map<String, Object>> authList = new ArrayList<>();
    for (Map<String, Object> button : buttons) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("title", stringValue(button.get("title")));
      item.put("authMark", stringValue(button.get("authMark")));
      item.put("authSort", parseIntSafe(button.get("sort"), 1));
      item.put("status", parseIntSafe(button.get("status"), 1));
      authList.add(item);
    }
    return authList;
  }

  private Map<String, Object> asMap(Object value) {
    if (value instanceof Map<?, ?> rawMap) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
        out.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      return out;
    }
    return new LinkedHashMap<>();
  }

  private String normalizePermissionMode(String rawMode, Map<String, Object> meta) {
    String mode = trimToNull(rawMode);
    if (mode != null) {
      String normalized = mode.toLowerCase(Locale.ROOT);
      if (PERMISSION_MODE_NONE.equals(normalized) || PERMISSION_MODE_CUSTOM.equals(normalized)) {
        return normalized;
      }
    }

    Map<String, Object> normalizedMeta = meta == null ? new LinkedHashMap<>() : normalizeMenuMeta(meta);
    Map<String, Object> permission = asMap(normalizedMeta.get("permission"));
    List<Map<String, Object>> buttons = normalizeButtons(permission.get("buttons"));
    List<Map<String, Object>> modules = normalizeModules(permission.get("modules"));
    return (!buttons.isEmpty() || !modules.isEmpty()) ? PERMISSION_MODE_CUSTOM : PERMISSION_MODE_NONE;
  }

  private void saveMenuPermissions(
    Integer menuId,
    Map<String, Object> meta,
    List<Map<String, Object>> buttons,
    List<Map<String, Object>> modules
  ) {
    Map<String, Object> normalizedMeta = normalizeMenuMeta(meta);
    Map<String, Object> permission = asMap(normalizedMeta.get("permission"));
    List<Map<String, Object>> normalizedButtons = normalizeButtons(buttons);
    List<Map<String, Object>> normalizedModules = normalizeModules(modules);

    permission.put("buttons", normalizedButtons);
    permission.put("modules", normalizedModules);
    normalizedMeta.put("permission", permission);
    normalizedMeta.put("authList", toLegacyAuthList(normalizedButtons));
    normalizedMeta.put("moduleList", normalizedModules);

    String permissionMode = normalizePermissionMode(null, normalizedMeta);
    cdglDao.updateMenuMetaAndPermissionMode(menuId, serializeMeta(normalizedMeta), permissionMode);
  }

  private List<Integer> collectSubMenuIds(Integer menuId) {
    List<Map<String, Object>> allMenus = cdglDao.listMenuIdsAndPid();
    Map<Integer, List<Integer>> childrenMap = new HashMap<>();
    for (Map<String, Object> menu : allMenus) {
      Integer childId = parseIntSafe(menu.get("id"), 0);
      Integer pid = parseIntSafe(menu.get("pid"), 0);
      if (childId <= 0 || pid == null) {
        continue;
      }
      childrenMap.computeIfAbsent(pid, key -> new ArrayList<>()).add(childId);
    }

    List<Integer> result = new ArrayList<>();
    Queue<Integer> queue = new ArrayDeque<>();
    queue.offer(menuId);
    while (!queue.isEmpty()) {
      Integer current = queue.poll();
      if (current == null || current <= 0 || result.contains(current)) {
        continue;
      }
      result.add(current);
      List<Integer> children = childrenMap.get(current);
      if (children != null && !children.isEmpty()) {
        queue.addAll(children);
      }
    }
    return result;
  }

  private void validateParentMenu(Integer currentId, Integer pid) {
    if (pid == null || pid == 0) {
      return;
    }
    if (pid < 0) {
      throw new CdglBizEx(Code.ERROR, "invalid parent menu");
    }
    if (currentId != null && Objects.equals(currentId, pid)) {
      throw new CdglBizEx(Code.ERROR, "parent menu cannot be self");
    }

    Map<String, Object> parent = cdglDao.findMenuById(pid);
    if (parent == null) {
      throw new CdglBizEx(Code.ERROR, "parent menu not found");
    }

    if (currentId != null) {
      List<Integer> currentAndDescendants = collectSubMenuIds(currentId);
      if (currentAndDescendants.contains(pid)) {
        throw new CdglBizEx(Code.ERROR, "parent menu cannot be descendant");
      }
    }
  }

  private Map<String, Object> requireMenu(Integer menuId) {
    if (menuId == null || menuId <= 0) {
      throw new CdglBizEx(Code.ERROR, "invalid menuId");
    }
    Map<String, Object> row = cdglDao.findMenuById(menuId);
    if (row == null) {
      throw new CdglBizEx(404, "menu not found");
    }
    return row;
  }

  private String resolveAuthName(CdglMenuAuthReq request) {
    String authName = trimToNull(request.getAuthName());
    if (authName != null) {
      return authName;
    }
    String authMark = trimToNull(request.getAuthMark());
    return authMark == null ? "" : authMark;
  }

  private String resolveModuleName(CdglMenuModuleReq request) {
    String moduleName = trimToNull(request.getModuleName());
    if (moduleName != null) {
      return moduleName;
    }
    String moduleKey = trimToNull(request.getModuleKey());
    return moduleKey == null ? "" : moduleKey;
  }

  private void validateMenuUniqueInParent(Integer currentId, Integer pid, String name, String path) {
    Integer parentId = pid == null ? 0 : pid;
    String normalizedPath = normalizeRouteValue(defaultString(path));
    String normalizedName = trimToNull(name);

    int pathCount = cdglDao.countByPidAndPath(parentId, normalizedPath, currentId);
    if (pathCount > 0) {
      throw new CdglBizEx(Code.ERROR, "same parent route path already exists");
    }

    if (normalizedName == null) {
      return;
    }
    int nameCount = cdglDao.countByPidAndName(parentId, normalizedName, currentId);
    if (nameCount > 0) {
      throw new CdglBizEx(Code.ERROR, "same parent menu code already exists");
    }
  }

  private String normalizeMenuType(String rawType) {
    String value = trimToNull(rawType);
    if (value == null) {
      return DEFAULT_MENU_TYPE;
    }
    String normalized = value.toLowerCase(Locale.ROOT);
    return switch (normalized) {
      case "menu", "catalog", "link", "embedded" -> normalized;
      default -> throw new CdglBizEx(Code.ERROR, "invalid menu type");
    };
  }

  private String normalizeRouteValue(String value) {
    if (value == null) {
      return "";
    }
    return value.trim().replace('\\', '/').replaceAll("/{2,}", "/");
  }

  private String resolveComponentByType(String type, String rawComponent) {
    String component = trimToNull(normalizeRouteValue(rawComponent));
    if (component != null) {
      return component;
    }
    if ("catalog".equals(type)) {
      return DEFAULT_CATALOG_COMPONENT;
    }
    return null;
  }

  private int parseIntSafe(Object value, int defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ex) {
      return defaultValue;
    }
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String stringValue(Object value) {
    return value == null ? "" : String.valueOf(value).trim();
  }

  private String defaultString(String value) {
    return value == null ? "" : value;
  }

  private String firstNonBlank(String... values) {
    if (values == null) {
      return "";
    }
    for (String value : values) {
      String item = trimToNull(value);
      if (item != null) {
        return item;
      }
    }
    return "";
  }
}

