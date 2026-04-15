package com.qingka.minimal.xtgl.jcpz.dsrw.service.impl;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.jcpz.dsrw.dao.DsrwDao;
import com.qingka.minimal.xtgl.jcpz.dsrw.exception.DsrwBizEx;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwManualRunDispatcher;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwSvc;
import com.qingka.minimal.xtgl.jcpz.dsrw.service.DsrwYwService;
import com.qingka.minimal.xtgl.jcpz.dsrw.support.DsrwOrderChangeHelper;
import com.qingka.minimal.xtgl.jcpz.dsrw.worker.DsrwLogCleanupWorker;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("xtglJcpzDsrwSvc")
public class DsrwSvcImpl implements DsrwSvc {
  private static final Set<String> SHARED_JDTB_CONFIG_RWBM = Set.of("pltbbm", "plbsbm");

  private final DsrwDao dsrwDao;
  private final DsrwYwService dsrwYwService;
  private final DsrwManualRunDispatcher manualRunDispatcher;
  private final DsrwLogCleanupWorker logCleanupWorker;

  public DsrwSvcImpl(
    @Qualifier("xtglJcpzDsrwDao") DsrwDao dsrwDao,
    @Qualifier("xtglJcpzDsrwYwService") DsrwYwService dsrwYwService,
    @Qualifier("xtglJcpzDsrwManualRunDispatcher") DsrwManualRunDispatcher manualRunDispatcher,
    DsrwLogCleanupWorker logCleanupWorker
  ) {
    this.dsrwDao = dsrwDao;
    this.dsrwYwService = dsrwYwService;
    this.manualRunDispatcher = manualRunDispatcher;
    this.logCleanupWorker = logCleanupWorker;
  }

  @Override
  public List<Map<String, Object>> listRwPz(Integer uid, String keyword, String rwlx, Integer sfkq) {
    ensureAuth(uid);
    dsrwDao.ensureCoreConfigs(uid);
    List<Map<String, Object>> rows = dsrwDao.listConfigs(trimToNull(keyword), trimToNull(rwlx), sfkq);
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      String rwbm = text(row.get("rwbm"));
      if (SHARED_JDTB_CONFIG_RWBM.contains(rwbm)) {
        continue;
      }
      out.add(normalizeConfigItem(row));
    }
    return out;
  }

  @Override
  public boolean updateRwPzSfkq(Integer uid, String rwbm, Integer sfkq) {
    ensureAuth(uid);
    dsrwDao.ensureCoreConfigs(uid);
    String safeRwbm = normalizeConfigRwbm(rwbm);
    if (safeRwbm == null) {
      throw new DsrwBizEx(400, "任务编码不能为空");
    }
    int safeSfkq = sfkq != null && sfkq == 1 ? 1 : 0;
    int updated = dsrwDao.updateConfigSwitch(safeRwbm, safeSfkq, uid);
    if (updated <= 0) {
      throw new DsrwBizEx(404, "任务配置不存在");
    }
    dsrwYwService.invalidateRwPzCache(safeRwbm);
    return true;
  }

  @Override
  public Long createRwPz(Integer uid, Map<String, Object> payload) {
    ensureAuth(uid);
    dsrwDao.ensureCoreConfigs(uid);
    Map<String, Object> src = payload == null ? Map.of() : payload;

    String rwbm = requiredCode(src.get("rwbm"), "任务编码不能为空");
    if (dsrwDao.findConfigByRwbm(rwbm) != null) {
      throw new DsrwBizEx(400, "任务编码已存在");
    }

    Long id = dsrwDao.createConfig(
      rwbm,
      requiredText(src.get("rwmc"), "任务名称不能为空"),
      requiredText(src.get("rwlx"), "任务类型不能为空"),
      toSwitch(src.get("sfkq"), 1),
      normalizePositiveInt(src.get("zxzq"), 30),
      normalizePositiveInt(src.get("plsl"), 1),
      normalizePositiveInt(src.get("zdcs"), 3),
      toInt(src.get("px"), nextPx()),
      defaultJson(src.get("kzcs")),
      uid
    );
    dsrwYwService.invalidateRwPzCache(rwbm);
    return id;
  }

  @Override
  public boolean updateRwPz(Integer uid, Long id, Map<String, Object> payload) {
    ensureAuth(uid);
    if (id == null || id <= 0) {
      throw new DsrwBizEx(400, "ID不能为空");
    }
    Map<String, Object> current = dsrwDao.findConfigById(id);
    if (current == null) {
      throw new DsrwBizEx(404, "任务配置不存在");
    }
    Map<String, Object> src = payload == null ? Map.of() : payload;

    String rwbm = valueOrDefault(src.get("rwbm"), text(current.get("rwbm")));
    rwbm = requiredCode(rwbm, "任务编码不能为空");
    Map<String, Object> dup = dsrwDao.findConfigByRwbm(rwbm);
    if (dup != null && toLong(dup.get("id")) != id) {
      throw new DsrwBizEx(400, "任务编码已存在");
    }

    int updated = dsrwDao.updateConfig(
      id,
      rwbm,
      valueOrDefault(src.get("rwmc"), text(current.get("rwmc"))),
      valueOrDefault(src.get("rwlx"), text(current.get("rwlx"))),
      toSwitch(src.get("sfkq"), toInt(current.get("sfkq"), 0)),
      normalizePositiveInt(src.get("zxzq"), toInt(current.get("zxzq"), 30)),
      normalizePositiveInt(src.get("plsl"), toInt(current.get("plsl"), 1)),
      normalizePositiveInt(src.get("zdcs"), toInt(current.get("zdcs"), 3)),
      toInt(src.get("px"), toInt(current.get("px"), nextPx())),
      valueOrDefault(src.get("kzcs"), text(current.get("kzcs")).isEmpty() ? "{}" : text(current.get("kzcs"))),
      uid
    );
    if (updated > 0) {
      dsrwYwService.invalidateRwPzCache(text(current.get("rwbm")));
      dsrwYwService.invalidateRwPzCache(rwbm);
    }
    return updated > 0;
  }

  @Override
  public boolean deleteRwPz(Integer uid, List<Long> ids) {
    ensureAuth(uid);
    List<Long> safeIds = new ArrayList<>();
    if (ids != null) {
      for (Long id : ids) {
        if (id != null && id > 0) {
          safeIds.add(id);
        }
      }
    }
    if (safeIds.isEmpty()) {
      throw new DsrwBizEx(400, "请选择要删除的配置");
    }
    return dsrwDao.deleteConfigs(safeIds) > 0;
  }

  @Override
  public boolean sortRwPz(Integer uid, Long id, String type) {
    ensureAuth(uid);
    if (id == null || id <= 0) {
      throw new DsrwBizEx(400, "ID不能为空");
    }
    String safeType = trimToNull(type);
    if (safeType == null || (!"up".equalsIgnoreCase(safeType) && !"down".equalsIgnoreCase(safeType))) {
      throw new DsrwBizEx(400, "排序类型仅支持 up 或 down");
    }
    return dsrwDao.sortConfig(id, safeType);
  }

  @Override
  public List<Map<String, Object>> exportRwPz(Integer uid, String keyword, String rwlx, Integer sfkq) {
    return listRwPz(uid, keyword, rwlx, sfkq);
  }

  @Override
  public Map<String, Object> importRwPz(Integer uid, List<Map<String, Object>> rows) {
    ensureAuth(uid);
    dsrwDao.ensureCoreConfigs(uid);
    int total = rows == null ? 0 : rows.size();
    int success = 0;
    int failed = 0;
    List<String> errors = new ArrayList<>();
    if (rows != null) {
      for (int i = 0; i < rows.size(); i++) {
        Map<String, Object> row = rows.get(i);
        try {
          importOne(uid, row == null ? Map.of() : row);
          success++;
        } catch (Exception ex) {
          failed++;
          errors.add("第" + (i + 1) + "行：" + ex.getMessage());
        }
      }
    }
    if (total > 0) {
      dsrwYwService.invalidateAllRwPzCache();
    }
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("total", total);
    out.put("success", success);
    out.put("failed", failed);
    out.put("errors", errors);
    return out;
  }

  @Override
  public boolean runTask(Integer uid, String rwbm) {
    ensureAuth(uid);
    dsrwDao.ensureCoreConfigs(uid);

    String rawRwbm = trimToNull(rwbm);
    if (rawRwbm == null) {
      throw new DsrwBizEx(400, "任务编码不能为空");
    }
    String configRwbm = normalizeConfigRwbm(rawRwbm);
    Map<String, Object> config = dsrwDao.findConfigByRwbm(configRwbm);
    if (config == null) {
      throw new DsrwBizEx(404, "任务配置不存在");
    }
    if (toInt(config.get("sfkq"), 0) != 1) {
      throw new DsrwBizEx(400, "任务未开启，无法执行");
    }

    boolean triggered = manualRunDispatcher.dispatch(rawRwbm);
    if (!triggered && !rawRwbm.equals(configRwbm)) {
      triggered = manualRunDispatcher.dispatch(configRwbm);
    }
    if (!triggered) {
      throw new DsrwBizEx(400, "当前任务暂不支持手动触发");
    }
    return true;
  }

  @Override
  public Map<String, Object> runLogCleanup(Integer uid) {
    ensureAuth(uid);
    DsrwLogCleanupWorker.CleanupStats result = logCleanupWorker.runManualWithStats();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("executed", result.executed());
    out.put("skipped", result.skipped());
    out.put("reason", result.reason());
    out.put("retentionDays", result.retentionDays());
    out.put("batchSize", result.batchSize());
    out.put("rounds", result.rounds());
    out.put("deletedLogs", result.deletedLogs());
    out.put("deletedDetails", result.deletedDetails());
    return out;
  }

  @Override
  public Map<String, Object> getDlzt(Integer uid) {
    ensureAuth(uid);
    Map<String, Integer> row = dsrwYwService.getDlzt();
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("tjdl", toInt(row.get("tjdl"), 0));
    out.put("tbdl", toInt(row.get("tbdl"), 0));
    out.put("pldl", toInt(row.get("pldl"), 0));
    return out;
  }

  @Override
  public PageData<Map<String, Object>> pageRwRz(
    Integer uid,
    Integer page,
    Integer size,
    String rwbm,
    String rwlx,
    String zt,
    String kssj,
    String jssj
  ) {
    ensureAuth(uid);
    int safePage = normalizeInt(page, 1, 1, 100000);
    int safeSize = normalizeInt(size, 20, 1, 200);
    long total = dsrwDao.countLogs(trimToNull(rwbm), trimToNull(rwlx), trimToNull(zt), trimToNull(kssj), trimToNull(jssj));
    List<Map<String, Object>> rows = dsrwDao.listLogs(
      trimToNull(rwbm),
      trimToNull(rwlx),
      trimToNull(zt),
      trimToNull(kssj),
      trimToNull(jssj),
      safePage,
      safeSize
    );
    List<Map<String, Object>> out = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", toLong(row.get("id")));
      item.put("rwbm", text(row.get("rwbm")));
      item.put("rwmc", text(row.get("rwmc")));
      item.put("rwlx", text(row.get("rwlx")));
      item.put("zt", text(row.get("zt")));
      item.put("clsl", toInt(row.get("clsl"), 0));
      item.put("cgsl", toInt(row.get("cgsl"), 0));
      item.put("sbsl", toInt(row.get("sbsl"), 0));
      item.put("hsms", toLong(row.get("hsms")));
      item.put("zxxx", normalizeLegacyText(text(row.get("zxxx"))));
      item.put("tjdl", toInt(row.get("tjdl"), 0));
      item.put("tbdl", toInt(row.get("tbdl"), 0));
      item.put("pldl", toInt(row.get("pldl"), 0));
      item.put("cfsj", text(row.get("cfsj")));
      item.put("jssj", text(row.get("jssj")));
      item.put("cflx", text(row.get("cflx")));
      out.add(item);
    }
    return PageData.of(out, total, safePage, safeSize);
  }

  @Override
  public Map<String, Object> getRwRzmx(
    Integer uid,
    Long rzid,
    String mxzt,
    Integer showChanged,
    Integer page,
    Integer size
  ) {
    ensureAuth(uid);
    if (rzid == null || rzid <= 0) {
      throw new DsrwBizEx(400, "日志ID不能为空");
    }
    Map<String, Object> log = dsrwDao.findLogById(rzid);
    if (log == null) {
      throw new DsrwBizEx(404, "运行日志不存在");
    }

    Map<String, Object> countRow = dsrwDao.countLogDetails(rzid);
    int qbsl = toInt(countRow.get("qbsl"), 0);
    int cgmxsl = toInt(countRow.get("cgmxsl"), 0);
    int sbmxsl = toInt(countRow.get("sbmxsl"), 0);
    int hzmxsl = toInt(countRow.get("hzmxsl"), 0);

    boolean onlyChanged = showChanged != null && showChanged == 1;
    boolean hasChangedColumns = dsrwDao.hasChangedColumns();
    int safePage = normalizeInt(page, 1, 1, 100000);
    int safeSize = normalizeInt(size, 200, 1, 1000);
    long detailTotal = dsrwDao.countLogDetailsByFilter(rzid, mxzt, onlyChanged);

    List<Map<String, Object>> rows = dsrwDao.listLogDetails(
      rzid,
      mxzt,
      onlyChanged,
      safePage,
      safeSize
    );
    List<Map<String, Object>> list = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> item = new LinkedHashMap<>();
      item.put("id", toLong(row.get("id")));
      item.put("rzid", toLong(row.get("rzid")));
      item.put("rwbm", text(row.get("rwbm")));
      item.put("ddid", toIntObj(row.get("ddid")));
      item.put("mxzt", text(row.get("mxzt")));
      item.put("mxlx", text(row.get("mxlx")));
      item.put("nr", normalizeLegacyText(text(row.get("nr"))));
      item.put("xqjson", text(row.get("xqjson")));
      item.put("cjsj", text(row.get("cjsj")));

      Map<String, Object> parsed = DsrwOrderChangeHelper.parse(text(row.get("xqjson")), text(row.get("nr")));
      int showFlag = hasChangedColumns
        ? toInt(row.get("status"), DsrwOrderChangeHelper.normalizeShowFlag(parsed.get("showFlag"), text(row.get("nr"))))
        : DsrwOrderChangeHelper.normalizeShowFlag(parsed.get("showFlag"), text(row.get("nr")));

      item.put("status", showFlag);
      item.put("showFlag", showFlag);

      String orderStatus = hasChangedColumns ? text(row.get("orderStatus")) : "";
      String orderProcess = hasChangedColumns ? text(row.get("orderProcess")) : "";
      String orderRemarks = hasChangedColumns ? text(row.get("orderRemarks")) : "";

      if (orderStatus.isEmpty()) {
        orderStatus = DsrwOrderChangeHelper.normalizeAfter(parsed.get("statusAfter"));
      } else {
        orderStatus = textOrDash(orderStatus);
      }
      if (orderProcess.isEmpty()) {
        orderProcess = DsrwOrderChangeHelper.normalizeAfter(parsed.get("processAfter"));
      } else {
        orderProcess = textOrDash(orderProcess);
      }
      if (orderRemarks.isEmpty()) {
        orderRemarks = DsrwOrderChangeHelper.normalizeAfter(parsed.get("remarksAfter"));
      } else {
        orderRemarks = textOrDash(orderRemarks);
      }

      item.put("orderStatus", orderStatus);
      item.put("orderProcess", orderProcess);
      item.put("orderRemarks", orderRemarks);
      item.put("statusBefore", textOrDash(parsed.get("statusBefore")));
      item.put("statusAfter", textOrDash(parsed.get("statusAfter")));
      item.put("processBefore", textOrDash(parsed.get("processBefore")));
      item.put("processAfter", textOrDash(parsed.get("processAfter")));
      item.put("remarksBefore", textOrDash(parsed.get("remarksBefore")));
      item.put("remarksAfter", textOrDash(parsed.get("remarksAfter")));

      if (!onlyChanged || showFlag == 1) {
        list.add(item);
      }
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("rzid", toLong(log.get("id")));
    out.put("rwbm", text(log.get("rwbm")));
    out.put("rwmc", text(log.get("rwmc")));
    out.put("rwlx", text(log.get("rwlx")));
    out.put("zt", text(log.get("zt")));
    out.put("clsl", toInt(log.get("clsl"), 0));
    out.put("cgsl", toInt(log.get("cgsl"), 0));
    out.put("sbsl", toInt(log.get("sbsl"), 0));
    out.put("hsms", toLong(log.get("hsms")));
    out.put("zxxx", normalizeLegacyText(text(log.get("zxxx"))));
    out.put("cfsj", text(log.get("cfsj")));
    out.put("jssj", text(log.get("jssj")));
    out.put("qbsl", qbsl);
    out.put("cgmxsl", cgmxsl);
    out.put("sbmxsl", sbmxsl);
    out.put("hzmxsl", hzmxsl);
    out.put("detailPage", safePage);
    out.put("detailSize", safeSize);
    out.put("detailTotal", detailTotal);
    out.put("list", list);
    return out;
  }

  private void importOne(Integer uid, Map<String, Object> row) {
    String rwbm = requiredCode(row.get("rwbm"), "任务编码不能为空");
    Map<String, Object> exist = dsrwDao.findConfigByRwbm(rwbm);
    if (exist == null) {
      dsrwDao.createConfig(
        rwbm,
        requiredText(row.get("rwmc"), "任务名称不能为空"),
        requiredText(row.get("rwlx"), "任务类型不能为空"),
        toSwitch(row.get("sfkq"), 1),
        normalizePositiveInt(row.get("zxzq"), 30),
        normalizePositiveInt(row.get("plsl"), 1),
        normalizePositiveInt(row.get("zdcs"), 3),
        toInt(row.get("px"), nextPx()),
        defaultJson(row.get("kzcs")),
        uid
      );
      return;
    }
    dsrwDao.updateConfig(
      toLong(exist.get("id")),
      rwbm,
      valueOrDefault(row.get("rwmc"), text(exist.get("rwmc"))),
      valueOrDefault(row.get("rwlx"), text(exist.get("rwlx"))),
      toSwitch(row.get("sfkq"), toInt(exist.get("sfkq"), 0)),
      normalizePositiveInt(row.get("zxzq"), toInt(exist.get("zxzq"), 30)),
      normalizePositiveInt(row.get("plsl"), toInt(exist.get("plsl"), 1)),
      normalizePositiveInt(row.get("zdcs"), toInt(exist.get("zdcs"), 3)),
      toInt(row.get("px"), toInt(exist.get("px"), nextPx())),
      valueOrDefault(row.get("kzcs"), text(exist.get("kzcs")).isEmpty() ? "{}" : text(exist.get("kzcs"))),
      uid
    );
  }

  private Map<String, Object> normalizeConfigItem(Map<String, Object> row) {
    Map<String, Object> item = new LinkedHashMap<>();
    item.put("id", toLong(row.get("id")));
    item.put("rwbm", text(row.get("rwbm")));
    item.put("rwmc", text(row.get("rwmc")));
    item.put("rwlx", text(row.get("rwlx")));
    item.put("sfkq", toInt(row.get("sfkq"), 0));
    item.put("zxzq", toInt(row.get("zxzq"), 0));
    item.put("plsl", toInt(row.get("plsl"), 0));
    item.put("zdcs", toInt(row.get("zdcs"), 0));
    item.put("px", toInt(row.get("px"), 0));
    item.put("kzcs", text(row.get("kzcs")));
    item.put("gxsj", text(row.get("gxsj")));
    return item;
  }

  private void ensureAuth(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new DsrwBizEx(401, "未登录或登录已失效");
    }
  }

  private int normalizeInt(Integer value, int fallback, int min, int max) {
    int v = value == null ? fallback : value;
    if (v < min) {
      v = min;
    }
    if (v > max) {
      v = max;
    }
    return v;
  }

  private int normalizePositiveInt(Object raw, int fallback) {
    int v = toInt(raw, fallback);
    return v <= 0 ? fallback : v;
  }

  private String normalizeConfigRwbm(String rwbm) {
    String safeRwbm = trimToNull(rwbm);
    if (safeRwbm == null) {
      return null;
    }
    if (SHARED_JDTB_CONFIG_RWBM.contains(safeRwbm)) {
      return "jdtbbm";
    }
    return safeRwbm;
  }

  private int nextPx() {
    List<Map<String, Object>> rows = dsrwDao.listConfigs(null, null, null);
    if (rows.isEmpty()) {
      return 100;
    }
    int max = 0;
    for (Map<String, Object> row : rows) {
      max = Math.max(max, toInt(row.get("px"), 0));
    }
    return max + 10;
  }

  private String requiredCode(Object raw, String message) {
    String code = trimToNull(raw == null ? null : String.valueOf(raw));
    if (code == null) {
      throw new DsrwBizEx(400, message);
    }
    if (!code.matches("^[a-zA-Z0-9_-]{2,64}$")) {
      throw new DsrwBizEx(400, "任务编码格式不正确");
    }
    return code;
  }

  private String requiredText(Object raw, String message) {
    String value = trimToNull(raw == null ? null : String.valueOf(raw));
    if (value == null) {
      throw new DsrwBizEx(400, message);
    }
    return value;
  }

  private int toSwitch(Object raw, int fallback) {
    int v = toInt(raw, fallback);
    return v == 1 ? 1 : 0;
  }

  private String defaultJson(Object raw) {
    String value = trimToNull(raw == null ? null : String.valueOf(raw));
    return value == null ? "{}" : value;
  }

  private String valueOrDefault(Object raw, String fallback) {
    String value = trimToNull(raw == null ? null : String.valueOf(raw));
    return value == null ? fallback : value;
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String t = value.trim();
    return t.isEmpty() ? null : t;
  }

  private String text(Object raw) {
    return raw == null ? "" : String.valueOf(raw).trim();
  }

  private String textOrDash(Object raw) {
    String text = normalizeLegacyText(this.text(raw));
    return text.isEmpty() ? "-" : text;
  }

  private String normalizeLegacyText(String raw) {
    String text = raw == null ? "" : raw.trim();
    if (text.isEmpty()) {
      return "";
    }
    String key = text.toLowerCase();
    if (key.startsWith("auto-")) {
      return "自动-" + text.substring(5);
    }
    if (key.startsWith("manual-")) {
      return "手动-" + text.substring(7);
    }
    return switch (key) {
      case "done", "completed" -> "已完成";
      case "process done" -> "流程完成";
      case "task finished", "manual run completed" -> "任务执行完成";
      case "manual-trigger", "manual trigger" -> "手动触发";
      case "auto", "auto-trigger", "auto trigger" -> "自动触发";
      default -> text;
    };
  }

  private Integer toIntObj(Object raw) {
    if (raw == null) {
      return null;
    }
    return toInt(raw, 0);
  }

  private int toInt(Object raw, int fallback) {
    if (raw == null) {
      return fallback;
    }
    if (raw instanceof Boolean bool) {
      return bool ? 1 : 0;
    }
    if (raw instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) {
        return fallback;
      }
      if ("true".equalsIgnoreCase(text)) {
        return 1;
      }
      if ("false".equalsIgnoreCase(text)) {
        return 0;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return fallback;
    }
  }

  private long toLong(Object raw) {
    if (raw == null) {
      return 0L;
    }
    if (raw instanceof Number number) {
      return number.longValue();
    }
    try {
      String text = String.valueOf(raw).trim();
      if (text.isEmpty()) {
        return 0L;
      }
      return Long.parseLong(text);
    } catch (Exception ignore) {
      return 0L;
    }
  }
}

