package com.qingka.minimal.xtgl.jcpz.wzsz.service.impl;

import com.qingka.minimal.xtgl.jcpz.wzsz.dao.WzszDao;
import com.qingka.minimal.xtgl.jcpz.wzsz.service.WzszSvc;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WzszSvcImpl implements WzszSvc {
  private static final Set<String> BOOLEAN_KEYS = Set.of(
    "sykg",
    "sjqykg",
    "user_yqzc",
    "user_htkh",
    "is_qqpay",
    "is_wxpay",
    "is_alipay",
    "flkg",
    "settings",
    "qgkg",
    "khkg",
    "qiandao_kg",
    "zxczkg",
    "epay_zs_kg",
    "epay_zs_mijia",
    "epay_zs_zhiya",
    "epay_zs_hdkg",
    "tcggkg",
    "online_ktx",
    "online_qykg"
  );
  private static final Map<String, String> LEGACY_KEY_ALIASES = Map.of(
    "shop_unlock_min_balance", "online_zdye",
    "withdraw_fee_rate", "online_txsxf",
    "withdraw_enabled", "online_ktx",
    "shop_open_enabled", "online_qykg",
    "withdraw_min_amount", "online_txzdje",
    "withdraw_max_amount", "online_txzgje"
  );

  private static final Map<String, String> DEFAULTS = buildDefaults();

  private final WzszDao wzszDao;

  public WzszSvcImpl(WzszDao wzszDao) {
    this.wzszDao = wzszDao;
  }

  @Override
  public Map<String, String> getSettings(Integer currentUid) {
    ensureAuthenticated(currentUid);

    Map<String, String> result = new LinkedHashMap<>(DEFAULTS);
    List<Map<String, Object>> rows = wzszDao.selectAll();
    for (Map<String, Object> row : rows) {
      applyCandidate(result, asText(row.get("v")), asText(row.get("k")));
      applyCandidate(result, asText(row.get("k")), asText(row.get("v")));
    }
    return result;
  }

  @Override
  @Transactional
  public void saveSettings(Integer currentUid, Map<String, Object> payload) {
    ensureAuthenticated(currentUid);
    if (payload == null || payload.isEmpty()) {
      throw new IllegalArgumentException("Request payload cannot be empty");
    }

    for (String key : DEFAULTS.keySet()) {
      if (!payload.containsKey(key)) {
        continue;
      }
      String value = normalizeValue(key, payload.get(key));
      wzszDao.upsertByConfigKey(key, value);
    }
  }

  private void ensureAuthenticated(Integer currentUid) {
    if (currentUid == null || currentUid <= 0) {
      throw new IllegalArgumentException("Unauthorized");
    }
  }

  private String asText(Object value) {
    return value == null ? null : String.valueOf(value);
  }

  private void applyCandidate(Map<String, String> target, String maybeKey, String maybeValue) {
    String key = normalizeConfigKey(clean(maybeKey));
    if (key == null || !DEFAULTS.containsKey(key)) {
      return;
    }
    target.put(key, safeText(maybeValue));
  }

  private String normalizeConfigKey(String key) {
    if (key == null) {
      return null;
    }
    return LEGACY_KEY_ALIASES.getOrDefault(key, key);
  }

  private String normalizeValue(String key, Object rawValue) {
    if (BOOLEAN_KEYS.contains(key)) {
      return parseBooleanFlag(rawValue) ? "1" : "0";
    }
    return rawValue == null ? "" : String.valueOf(rawValue);
  }

  private boolean parseBooleanFlag(Object rawValue) {
    if (rawValue == null) {
      return false;
    }
    if (rawValue instanceof Boolean boolValue) {
      return boolValue;
    }
    if (rawValue instanceof Number numberValue) {
      return numberValue.intValue() != 0;
    }

    String text = String.valueOf(rawValue).trim().toLowerCase();
    if (text.isEmpty()) {
      return false;
    }
    return "1".equals(text) || "true".equals(text) || "on".equals(text) || "yes".equals(text);
  }

  private String clean(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private String safeText(String value) {
    return value == null ? "" : value;
  }

  private static Map<String, String> buildDefaults() {
    Map<String, String> defaults = new LinkedHashMap<>();
    defaults.put("sitename", "");
    defaults.put("keywords", "");
    defaults.put("description", "");
    defaults.put("logo", "");
    defaults.put("hlogo", "");
    defaults.put("notice", "");
    defaults.put("tcgonggao", "");
    defaults.put("tcggkg", "1");
    defaults.put("ai_deepseek", "");
    defaults.put("tongzhidizhi", "");
    defaults.put("user_ktmoney", "0");
    defaults.put("epay_api", "");
    defaults.put("epay_pid", "");
    defaults.put("epay_key", "");
    defaults.put("zdpay", "0");
    defaults.put("zxczkg", "1");
    defaults.put("fllx", "0");
    defaults.put("api_proportion", "0");
    defaults.put("api_ck", "0");
    defaults.put("api_xd", "0");
    defaults.put("khyue", "0");
    defaults.put("qiandao_kg", "1");
    defaults.put("qiandao_zdmoney", "0");
    defaults.put("qiandao_zs", "0.10-0.50");
    defaults.put("epay_zs", "[]");
    defaults.put("epay_zs_kg", "0");
    defaults.put("epay_zs_mijia", "0");
    defaults.put("epay_zs_zhiya", "0");
    defaults.put("epay_zs_hdkg", "0");
    defaults.put("epay_zs_hdtime", "4");
    defaults.put("epay_zs_hdmoney", "50");
    defaults.put("epay_zs_hdzs", "20%-40%");
    defaults.put("sykg", "1");
    defaults.put("sjqykg", "0");
    defaults.put("user_yqzc", "1");
    defaults.put("user_htkh", "1");
    defaults.put("is_qqpay", "0");
    defaults.put("is_wxpay", "1");
    defaults.put("is_alipay", "1");
    defaults.put("flkg", "1");
    defaults.put("settings", "1");
    defaults.put("qgkg", "0");
    defaults.put("khkg", "1");
    defaults.put("online_zdye", "10");
    defaults.put("online_txsxf", "0");
    defaults.put("online_ktx", "1");
    defaults.put("online_qykg", "1");
    defaults.put("online_txzdje", "0");
    defaults.put("online_txzgje", "0");
    return defaults;
  }
}
