package com.qingka.minimal.djbz.djwd.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.djbz.djwd.dto.DjwdLbReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdScReq;
import com.qingka.minimal.djbz.djwd.dto.DjwdSgReq;
import com.qingka.minimal.djbz.djwd.entity.DjwdEnt;
import com.qingka.minimal.djbz.djwd.entity.DjwdParamEnt;
import com.qingka.minimal.djbz.djwd.mapper.DjwdMap;
import com.qingka.minimal.djbz.djwd.service.DjwdSvc;
import com.qingka.minimal.djbz.djwd.vo.DjwdCatVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdDocVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdExportVo;
import com.qingka.minimal.djbz.djwd.vo.DjwdParamVo;
import com.qingka.minimal.security.AdminRoleSupport;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service("djbzDjwdSvc")
public class DjwdSvcImpl implements DjwdSvc {
  private final DjwdMap djwdMap;
  @Resource
  private AdminRoleSupport adminRoleSupport;

  public DjwdSvcImpl(DjwdMap djwdMap) {
    this.djwdMap = djwdMap;
  }

  @Override
  public List<DjwdCatVo> categories(Integer uid) {
    ensureAuthenticated(uid);
    return djwdMap.categories();
  }

  @Override
  public List<DjwdDocVo> list(Integer uid, DjwdLbReq req) {
    ensureAuthenticated(uid);
    String category = req == null ? null : req.getCategory();
    String keyword = req == null ? null : req.getKeyword();
    List<DjwdEnt> rows = djwdMap.list(category, keyword);
    List<DjwdDocVo> out = new ArrayList<>();
    for (DjwdEnt row : rows) {
      out.add(toVo(row));
    }
    return out;
  }

  @Override
  public DjwdDocVo detail(Integer uid, String code) {
    ensureAuthenticated(uid);
    DjwdEnt row = djwdMap.detail(code);
    if (row == null) {
      throw new BizException(404, "doc not found");
    }
    return toVo(row);
  }

  @Override
  public DjwdExportVo export(Integer uid, String code) {
    DjwdDocVo doc = detail(uid, code);
    String fileName = "djwd-" + safeCode(doc.getCode()) + ".md";
    return new DjwdExportVo(fileName, buildMarkdown(doc));
  }

  @Override
  public String save(Integer uid, DjwdSgReq req) {
    ensureAdmin(uid);
    if (req == null) {
      throw new BizException(400, "request body is required");
    }

    DjwdEnt payload = new DjwdEnt();
    payload.setCode(text(req.code));
    payload.setTitle(text(req.title));
    payload.setCategoryCode(text(req.categoryCode));
    payload.setCategoryName(text(req.categoryName));
    payload.setAct(text(req.act));
    payload.setMethod(normalizeMethod(req.method));
    payload.setDescription(text(req.description));
    payload.setStatus(normalizeStatus(req.status));
    payload.setSampleCode(text(req.sampleCode));
    payload.setParams(toEntParams(req.params));

    String code = djwdMap.save(payload);
    if (code.isBlank()) {
      throw new BizException(400, "save failed");
    }
    return code;
  }

  @Override
  public boolean remove(Integer uid, DjwdScReq req) {
    ensureAdmin(uid);
    if (req == null) {
      throw new BizException(400, "request body is required");
    }
    List<String> codes = new ArrayList<>();
    if (req.codes != null) {
      codes.addAll(req.codes);
    }
    if (trim(req.code) != null) {
      codes.add(req.code);
    }
    Set<String> normalized = new LinkedHashSet<>();
    for (String code : codes) {
      String safe = trim(code);
      if (safe != null) {
        normalized.add(safe);
      }
    }
    if (normalized.isEmpty()) {
      throw new BizException(400, "code is required");
    }
    return djwdMap.remove(new ArrayList<>(normalized));
  }

  private List<DjwdParamEnt> toEntParams(List<DjwdSgReq.DjwdSgParamReq> params) {
    List<DjwdParamEnt> out = new ArrayList<>();
    if (params == null) {
      return out;
    }
    for (DjwdSgReq.DjwdSgParamReq row : params) {
      if (row == null) {
        continue;
      }
      String name = trim(row.name);
      if (name == null) {
        continue;
      }
      DjwdParamEnt item = new DjwdParamEnt();
      item.setName(name);
      item.setRequired(Boolean.TRUE.equals(row.required));
      item.setDescription(text(row.description));
      item.setDefaultValue(text(row.defaultValue));
      out.add(item);
    }
    return out;
  }

  private DjwdDocVo toVo(DjwdEnt row) {
    DjwdDocVo out = new DjwdDocVo();
    out.setCode(text(row.getCode()));
    out.setTitle(text(row.getTitle()));
    out.setCategoryCode(text(row.getCategoryCode()));
    out.setCategoryName(text(row.getCategoryName()));
    out.setAct(text(row.getAct()));
    out.setMethod(normalizeMethod(row.getMethod()));
    out.setDescription(text(row.getDescription()));
    out.setStatus(normalizeStatus(row.getStatus()));
    out.setSampleCode(text(row.getSampleCode()));
    out.setParams(toVoParams(row.getParams()));
    return out;
  }

  private List<DjwdParamVo> toVoParams(List<DjwdParamEnt> params) {
    List<DjwdParamVo> out = new ArrayList<>();
    if (params == null) {
      return out;
    }
    for (DjwdParamEnt row : params) {
      DjwdParamVo item = new DjwdParamVo();
      item.setName(text(row.getName()));
      item.setRequired(row.isRequired());
      item.setDescription(text(row.getDescription()));
      item.setDefaultValue(text(row.getDefaultValue()));
      out.add(item);
    }
    return out;
  }

  private String buildMarkdown(DjwdDocVo doc) {
    StringBuilder out = new StringBuilder(256);
    out.append("# ").append(text(doc.getTitle())).append('\n').append('\n');
    out.append("- 文档编码: ").append(text(doc.getCode())).append('\n');
    out.append("- 文档分类: ").append(text(doc.getCategoryName())).append('\n');
    out.append("- 请求方式: ").append(text(doc.getMethod())).append('\n');
    out.append("- 默认接口: /api.php?act=").append(text(doc.getAct())).append('\n');
    out.append("- 状态: ").append(text(doc.getStatus())).append('\n').append('\n');
    out.append("## 说明").append('\n').append('\n');
    out.append(text(doc.getDescription())).append('\n').append('\n');
    out.append("## 参数说明").append('\n').append('\n');
    out.append("| 参数名 | 必填 | 默认值 | 说明 |").append('\n');
    out.append("| --- | --- | --- | --- |").append('\n');
    for (DjwdParamVo param : doc.getParams()) {
      out
        .append('|')
        .append(' ')
        .append(text(param.getName()))
        .append(' ')
        .append('|')
        .append(' ')
        .append(param.isRequired() ? "是" : "否")
        .append(' ')
        .append('|')
        .append(' ')
        .append(text(param.getDefaultValue()))
        .append(' ')
        .append('|')
        .append(' ')
        .append(text(param.getDescription()))
        .append(' ')
        .append('|')
        .append('\n');
    }
    out.append('\n');
    out.append("## 旧版代码片段").append('\n').append('\n');
    out.append("```php").append('\n');
    out.append(text(doc.getSampleCode())).append('\n');
    out.append("```").append('\n');
    return out.toString();
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!adminRoleSupport.isAdminOrSuper(uid)) {
      throw new BizException(403, "No permission");
    }
  }

  private String normalizeMethod(String value) {
    return "GET".equalsIgnoreCase(trim(value)) ? "GET" : "POST";
  }

  private String normalizeStatus(String value) {
    String safe = trim(value);
    if (safe == null) {
      return "ready";
    }
    String lower = safe.toLowerCase(Locale.ROOT);
    if ("draft".equals(lower) || "deprecated".equals(lower)) {
      return lower;
    }
    return "ready";
  }

  private String safeCode(String code) {
    String safe = trim(code);
    if (safe == null) {
      return "doc";
    }
    String normalized = safe.replaceAll("[^a-zA-Z0-9_-]", "").toLowerCase(Locale.ROOT);
    return normalized.isBlank() ? "doc" : normalized;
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
