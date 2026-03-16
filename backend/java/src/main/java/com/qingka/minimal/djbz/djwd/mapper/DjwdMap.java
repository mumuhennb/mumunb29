package com.qingka.minimal.djbz.djwd.mapper;

import com.qingka.minimal.djbz.djwd.entity.DjwdEnt;
import com.qingka.minimal.djbz.djwd.entity.DjwdParamEnt;
import com.qingka.minimal.djbz.djwd.vo.DjwdCatVo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Repository;

@Repository("djbzDjwdMap")
public class DjwdMap {
  private final List<DjwdEnt> store = new CopyOnWriteArrayList<>();

  public DjwdMap() {
    store.addAll(seedDocs());
  }

  public List<DjwdCatVo> categories() {
    Map<String, DjwdCatVo> grouped = new LinkedHashMap<>();
    for (DjwdEnt row : store) {
      String code = text(row.getCategoryCode());
      String name = text(row.getCategoryName());
      if (code.isEmpty()) {
        continue;
      }
      DjwdCatVo cat = grouped.get(code);
      if (cat == null) {
        cat = new DjwdCatVo(code, name, 0);
        grouped.put(code, cat);
      }
      cat.setCount((cat.getCount() == null ? 0 : cat.getCount()) + 1);
    }
    return new ArrayList<>(grouped.values());
  }

  public List<DjwdEnt> list(String category, String keyword) {
    String safeCategory = trim(category);
    String safeKeyword = trim(keyword);

    List<DjwdEnt> out = new ArrayList<>();
    for (DjwdEnt row : store) {
      if (safeCategory != null && !safeCategory.equalsIgnoreCase(text(row.getCategoryCode()))) {
        continue;
      }
      if (safeKeyword != null && !matchesKeyword(row, safeKeyword)) {
        continue;
      }
      out.add(copy(row));
    }
    out.sort(
      Comparator.comparingInt((DjwdEnt row) -> row.getSort() == null ? 0 : row.getSort()).reversed().thenComparing(DjwdEnt::getCode)
    );
    return out;
  }

  public DjwdEnt detail(String code) {
    String safeCode = trim(code);
    if (safeCode == null) {
      return null;
    }
    for (DjwdEnt row : store) {
      if (safeCode.equalsIgnoreCase(text(row.getCode()))) {
        return copy(row);
      }
    }
    return null;
  }

  public synchronized String save(DjwdEnt payload) {
    if (payload == null) {
      return "";
    }
    String code = buildCode(payload);
    if (code.isEmpty()) {
      return "";
    }

    DjwdEnt next = copy(payload);
    next.setCode(code);
    if (next.getSort() == null || next.getSort() <= 0) {
      next.setSort(nextSort());
    }

    for (int i = 0; i < store.size(); i++) {
      if (code.equalsIgnoreCase(text(store.get(i).getCode()))) {
        DjwdEnt merged = merge(store.get(i), next);
        store.set(i, merged);
        return code;
      }
    }
    store.add(next);
    return code;
  }

  public synchronized boolean remove(List<String> codes) {
    if (codes == null || codes.isEmpty()) {
      return false;
    }
    Set<String> codeSet = new LinkedHashSet<>();
    for (String code : codes) {
      String safe = trim(code);
      if (safe != null) {
        codeSet.add(safe.toLowerCase(Locale.ROOT));
      }
    }
    if (codeSet.isEmpty()) {
      return false;
    }
    return store.removeIf((row) -> codeSet.contains(text(row.getCode()).toLowerCase(Locale.ROOT)));
  }

  private boolean matchesKeyword(DjwdEnt row, String keyword) {
    String lower = keyword.toLowerCase(Locale.ROOT);
    if (text(row.getTitle()).toLowerCase(Locale.ROOT).contains(lower)) {
      return true;
    }
    if (text(row.getAct()).toLowerCase(Locale.ROOT).contains(lower)) {
      return true;
    }
    if (text(row.getDescription()).toLowerCase(Locale.ROOT).contains(lower)) {
      return true;
    }
    if (text(row.getCode()).toLowerCase(Locale.ROOT).contains(lower)) {
      return true;
    }
    for (DjwdParamEnt param : row.getParams()) {
      if (text(param.getName()).toLowerCase(Locale.ROOT).contains(lower)) {
        return true;
      }
      if (text(param.getDescription()).toLowerCase(Locale.ROOT).contains(lower)) {
        return true;
      }
    }
    return false;
  }

  private DjwdEnt merge(DjwdEnt oldRow, DjwdEnt next) {
    DjwdEnt merged = copy(next);
    if (trim(merged.getTitle()) == null) {
      merged.setTitle(oldRow.getTitle());
    }
    if (trim(merged.getCategoryCode()) == null) {
      merged.setCategoryCode(oldRow.getCategoryCode());
    }
    if (trim(merged.getCategoryName()) == null) {
      merged.setCategoryName(oldRow.getCategoryName());
    }
    if (trim(merged.getAct()) == null) {
      merged.setAct(oldRow.getAct());
    }
    if (trim(merged.getMethod()) == null) {
      merged.setMethod(oldRow.getMethod());
    }
    if (trim(merged.getDescription()) == null) {
      merged.setDescription(oldRow.getDescription());
    }
    if (trim(merged.getStatus()) == null) {
      merged.setStatus(oldRow.getStatus());
    }
    if (trim(merged.getSampleCode()) == null) {
      merged.setSampleCode(oldRow.getSampleCode());
    }
    if (merged.getSort() == null || merged.getSort() <= 0) {
      merged.setSort(oldRow.getSort());
    }
    if (merged.getParams().isEmpty()) {
      merged.setParams(copyParams(oldRow.getParams()));
    }
    return merged;
  }

  private String buildCode(DjwdEnt row) {
    String code = normalizeCode(row.getCode());
    if (!code.isEmpty()) {
      return code;
    }
    String act = normalizeCode(row.getAct());
    if (!act.isEmpty()) {
      return act;
    }
    return "";
  }

  private int nextSort() {
    int max = 0;
    for (DjwdEnt row : store) {
      int value = row.getSort() == null ? 0 : row.getSort();
      if (value > max) {
        max = value;
      }
    }
    return max + 1;
  }

  private String normalizeCode(String value) {
    String safe = trim(value);
    if (safe == null) {
      return "";
    }
    return safe.replaceAll("[^a-zA-Z0-9_-]", "").toLowerCase(Locale.ROOT);
  }

  private DjwdEnt copy(DjwdEnt source) {
    DjwdEnt out = new DjwdEnt();
    out.setCode(text(source.getCode()));
    out.setTitle(text(source.getTitle()));
    out.setCategoryCode(text(source.getCategoryCode()));
    out.setCategoryName(text(source.getCategoryName()));
    out.setAct(text(source.getAct()));
    out.setMethod(text(source.getMethod()));
    out.setDescription(text(source.getDescription()));
    out.setStatus(text(source.getStatus()));
    out.setSampleCode(text(source.getSampleCode()));
    out.setSort(source.getSort());
    out.setParams(copyParams(source.getParams()));
    return out;
  }

  private List<DjwdParamEnt> copyParams(List<DjwdParamEnt> params) {
    List<DjwdParamEnt> out = new ArrayList<>();
    if (params == null) {
      return out;
    }
    for (DjwdParamEnt param : params) {
      DjwdParamEnt next = new DjwdParamEnt();
      next.setName(text(param.getName()));
      next.setRequired(param.isRequired());
      next.setDescription(text(param.getDescription()));
      next.setDefaultValue(text(param.getDefaultValue()));
      out.add(next);
    }
    return out;
  }

  private List<DjwdEnt> seedDocs() {
    List<DjwdEnt> rows = new ArrayList<>();
    rows.add(
      doc(
        40,
        "add",
        "下单 API",
        "order",
        "下单对接",
        "add",
        "POST",
        "提交课程订单。",
        "ready",
        """
        else if ($type == "courserX") {
          $data = array("uid" => $a["user"], "key" => $a["pass"], "platform" => $noun, "school" => $school, "user" => $user, "pass" => $pass, "kcname" => $kcname, "kcid" => $kcid);
          $dx_url = "$dx_rl/api.php?act=add";
          $result = get_url($dx_url, $data);
          $result = json_decode($result, true);
          return $result;
        }
        """,
        List.of(
          param("uid", true, "登录验证 uid", ""),
          param("key", true, "登录验证 key", ""),
          param("platform", true, "平台 ID", ""),
          param("school", true, "学校全称", ""),
          param("user", true, "学生账号", ""),
          param("pass", true, "学生密码", ""),
          param("kcname", true, "课程名称", ""),
          param("kcid", true, "课程 ID", "")
        )
      )
    );
    rows.add(
      doc(
        30,
        "get",
        "查课 API",
        "query",
        "查课对接",
        "get",
        "POST",
        "查询课程信息。",
        "ready",
        """
        if ($type == "courserX") {
          $data = array("uid" => $a["user"], "key" => $a["pass"], "school" => $school, "user" => $user, "pass" => $pass, "platform" => $noun, "kcid" => $kcid);
          $dx_url = "$dx_rl/api.php?act=get";
          $result = get_url($dx_url, $data);
          $result = json_decode($result, true);
          return $result;
        }
        """,
        List.of(
          param("uid", true, "登录验证 uid", ""),
          param("key", true, "登录验证 key", ""),
          param("school", true, "学校全称", ""),
          param("user", true, "学生账号", ""),
          param("pass", true, "学生密码", ""),
          param("platform", true, "平台 ID", ""),
          param("kcid", false, "课程 ID（可选）", "")
        )
      )
    );
    rows.add(
      doc(
        20,
        "chadan",
        "进度 API",
        "progress",
        "进度查询",
        "chadan",
        "POST",
        "查询订单进度。",
        "ready",
        """
        else if ($type == "courserX") {
          $dx_url = "$dx_rl/api.php?act=chadan";
          $data = array("yid" => $yid, "username" => $user); // 二选一
          $result = get_url($dx_url, $data);
          $result = json_decode($result, true);
          return $result;
        }
        """,
        List.of(
          param("yid", false, "上游订单号（与 username 二选一）", ""),
          param("username", false, "学生账号（与 yid 二选一）", "")
        )
      )
    );
    rows.add(
      doc(
        10,
        "budan",
        "补单 API",
        "repair",
        "补单处理",
        "budan",
        "POST",
        "对指定订单执行补单。",
        "ready",
        """
        if ($type == "courserX") {
          $data = array("uid" => $a["user"], "key" => $a["pass"], "id" => $yid);
          $dx_url = "$dx_rl/api.php?act=budan";
          $result = get_url($dx_url, $data);
          $result = json_decode($result, true);
          return $result;
        }
        """,
        List.of(
          param("uid", true, "登录验证 uid", ""),
          param("key", true, "登录验证 key", ""),
          param("id", true, "订单 ID", "")
        )
      )
    );
    return rows;
  }

  private DjwdEnt doc(
    int sort,
    String code,
    String title,
    String categoryCode,
    String categoryName,
    String act,
    String method,
    String description,
    String status,
    String sampleCode,
    List<DjwdParamEnt> params
  ) {
    DjwdEnt out = new DjwdEnt();
    out.setSort(sort);
    out.setCode(code);
    out.setTitle(title);
    out.setCategoryCode(categoryCode);
    out.setCategoryName(categoryName);
    out.setAct(act);
    out.setMethod(method);
    out.setDescription(description);
    out.setStatus(status);
    out.setSampleCode(sampleCode);
    out.setParams(copyParams(params));
    return out;
  }

  private DjwdParamEnt param(String name, boolean required, String description, String defaultValue) {
    DjwdParamEnt out = new DjwdParamEnt();
    out.setName(name);
    out.setRequired(required);
    out.setDescription(description);
    out.setDefaultValue(defaultValue);
    return out;
  }

  private String trim(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String text(String value) {
    return value == null ? "" : value.trim();
  }
}
