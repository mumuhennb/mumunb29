package com.qingka.minimal.xtpz;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CfSvc {
    private final CfDao cfDao;

    public CfSvc(CfDao cfDao) {
        this.cfDao = cfDao;
    }

    public Map<String, String> all() {
        return toMap(cfDao.findAll());
    }

    public Map<String, String> byKeys(String keys) {
        if (!StringUtils.hasText(keys)) {
            return all();
        }
        List<String> keyList = Arrays.stream(keys.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (keyList.isEmpty()) {
            return all();
        }
        return toMap(cfDao.findByKeys(keyList));
    }

    public Map<String, String> publicBranding() {
        Map<String, String> data = toMap(cfDao.findByKeys(List.of(
                "sitename",
                "logo",
                "ico",
                "register_need_vercode",
                "login_slider_verify_enabled",
                "login_digit_verify_enabled"
        )));
        Map<String, String> out = new LinkedHashMap<>();
        out.put("sitename", textOrDefault(data.get("sitename"), "Art Design Pro"));
        out.put("logo", textOrDefault(data.get("logo"), ""));
        out.put("ico", textOrDefault(data.get("ico"), ""));
        out.put("register_need_vercode", textOrDefault(data.get("register_need_vercode"), "1"));
        out.put("login_slider_verify_enabled", textOrDefault(data.get("login_slider_verify_enabled"), "1"));
        out.put("login_digit_verify_enabled", textOrDefault(data.get("login_digit_verify_enabled"), "0"));
        return out;
    }

    private Map<String, String> toMap(List<Map<String, Object>> rows) {
        Map<String, String> data = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object keyObj = row.get("v");
            if (keyObj == null) {
                continue;
            }
            String key = String.valueOf(keyObj);
            Object valueObj = row.get("k");
            data.put(key, valueObj == null ? "" : String.valueOf(valueObj));
        }
        return data;
    }

    private String textOrDefault(String value, String defaultValue) {
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return value.trim();
    }
}
