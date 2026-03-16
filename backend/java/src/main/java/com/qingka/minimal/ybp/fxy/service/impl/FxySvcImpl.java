package com.qingka.minimal.ybp.fxy.service.impl;

import com.qingka.minimal.ybp.fxy.mapper.FxyMap;
import com.qingka.minimal.ybp.fxy.service.FxySvc;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

@Service
public class FxySvcImpl implements FxySvc {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int ANALYSIS_CACHE_TTL = 30;

    private final FxyMap fxyMap;

    public FxySvcImpl(FxyMap fxyMap) {
        this.fxyMap = fxyMap;
    }

    @Override
    public Map<String, Object> analysis(Integer uid) {
        mustUid(uid);

        boolean admin = isAdmin(uid);
        List<Integer> scopedUids = admin ? List.of() : resolveScopedUids(uid);
        if (!admin && scopedUids.isEmpty()) {
            scopedUids = List.of(uid);
        }

        LocalDate today = LocalDate.now();
        String todayStart = dt(today.atStartOfDay());
        String nextDayStart = dt(today.plusDays(1).atStartOfDay());
        String weekStart = dt(today.with(DayOfWeek.MONDAY).atStartOfDay());
        String nextWeekStart = dt(today.with(DayOfWeek.MONDAY).plusWeeks(1).atStartOfDay());
        String monthStart = dt(today.withDayOfMonth(1).atStartOfDay());
        String nextMonthStart = dt(today.withDayOfMonth(1).plusMonths(1).atStartOfDay());
        String days30Start = dt(today.minusDays(30).atStartOfDay());

        Map<String, Object> todayCardsRow = fxyMap.selectTodayCards(scopedUids, todayStart, nextDayStart);
        Map<String, Object> orderCardsRow = fxyMap.selectOrderCards(
                scopedUids,
                todayStart,
                nextDayStart,
                weekStart,
                nextWeekStart,
                monthStart,
                nextMonthStart
        );

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("today_check", toInt(todayCardsRow.get("today_check")));
        cards.put("today_addtask", toInt(todayCardsRow.get("today_addtask")));
        cards.put("week_orders", toInt(orderCardsRow.get("week_orders")));
        cards.put("month_orders", toInt(orderCardsRow.get("month_orders")));
        cards.put("today_fee", round2(toDouble(orderCardsRow.get("today_fee"))));
        cards.put("total_fee", round2(toDouble(orderCardsRow.get("total_fee"))));

        int orderTotal = toInt(orderCardsRow.get("total"));
        int orderCompleted = toInt(orderCardsRow.get("completed"));
        int orderProcessing = Math.max(orderTotal - orderCompleted, 0);
        Map<String, Object> orderPie = new LinkedHashMap<>();
        orderPie.put("total", orderTotal);
        orderPie.put("completed", orderCompleted);
        orderPie.put("processing", orderProcessing);
        orderPie.put("completion_rate", orderTotal > 0 ? round2(orderCompleted * 100.0 / orderTotal) : 0D);

        List<Integer> weekCk = initZeroList(7);
        List<Integer> weekAdd = initZeroList(7);
        List<Map<String, Object>> weekRows = fxyMap.selectWeekLogs(scopedUids, weekStart, nextWeekStart);
        for (Map<String, Object> row : weekRows) {
            int idx = toInt(row.get("wd"));
            if (idx < 0 || idx >= 7) {
                continue;
            }
            weekCk.set(idx, toInt(row.get("ck")));
            weekAdd.set(idx, toInt(row.get("ad")));
        }
        Map<String, Object> weekLogs = new LinkedHashMap<>();
        weekLogs.put("ck", weekCk);
        weekLogs.put("add", weekAdd);

        int daysInMonth = today.lengthOfMonth();
        List<String> monthDays = new ArrayList<>(daysInMonth);
        for (int i = 1; i <= daysInMonth; i += 1) {
            monthDays.add(String.valueOf(i));
        }

        List<Integer> monthOrders = initZeroList(daysInMonth);
        for (Map<String, Object> row : fxyMap.selectMonthOrderSeries(scopedUids, monthStart, nextMonthStart)) {
            int day = toInt(row.get("dd"));
            if (day >= 1 && day <= daysInMonth) {
                monthOrders.set(day - 1, toInt(row.get("c")));
            }
        }

        List<Integer> monthAgents = initZeroList(daysInMonth);
        for (Map<String, Object> row : fxyMap.selectMonthAgentSeries(scopedUids, monthStart, nextMonthStart)) {
            int day = toInt(row.get("dd"));
            if (day >= 1 && day <= daysInMonth) {
                monthAgents.set(day - 1, toInt(row.get("c")));
            }
        }

        Map<String, Object> monthLine = new LinkedHashMap<>();
        monthLine.put("days", monthDays);
        monthLine.put("orders", monthOrders);
        monthLine.put("agents", monthAgents);

        List<Map<String, Object>> hotOrders = new ArrayList<>();
        for (Map<String, Object> row : fxyMap.selectHotOrders(scopedUids, days30Start, 30)) {
            Map<String, Object> item = new LinkedHashMap<>();
            String name = toStr(row.get("name"));
            item.put("name", name.isBlank() ? "-" : name);
            item.put("value", toInt(row.get("c")));
            hotOrders.add(item);
        }

        Map<String, Integer> provinceAgg = new LinkedHashMap<>();
        for (Map<String, Object> row : fxyMap.selectCityAgg(scopedUids, days30Start, 2000)) {
            String province = normalizeProvince(toStr(row.get("city")));
            if (province.isBlank()) {
                continue;
            }
            int count = toInt(row.get("c"));
            provinceAgg.put(province, provinceAgg.getOrDefault(province, 0) + count);
        }

        List<Map.Entry<String, Integer>> sorted = provinceAgg.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .toList();

        List<Map<String, Object>> provinces = new ArrayList<>();
        List<Map<String, Object>> geoTop = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i += 1) {
            Map.Entry<String, Integer> entry = sorted.get(i);

            Map<String, Object> provinceItem = new LinkedHashMap<>();
            provinceItem.put("name", entry.getKey());
            provinceItem.put("value", entry.getValue());
            provinces.add(provinceItem);

            if (i < 6) {
                Map<String, Object> topItem = new LinkedHashMap<>();
                topItem.put("name", entry.getKey());
                topItem.put("count", entry.getValue());
                geoTop.add(topItem);
            }
        }

        Map<String, Object> geo = new LinkedHashMap<>();
        geo.put("provinces", provinces);
        geo.put("top", geoTop);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("hot_range", "last_30_days");
        meta.put("geo_range", "last_30_days");
        meta.put("cache_ttl", ANALYSIS_CACHE_TTL);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cards", cards);
        out.put("order_pie", orderPie);
        out.put("week_logs", weekLogs);
        out.put("month_line", monthLine);
        out.put("hot_orders", hotOrders);
        out.put("geo", geo);
        out.put("meta", meta);
        return out;
    }

    private List<Integer> resolveScopedUids(Integer rootUid) {
        if (rootUid == null || rootUid <= 0) {
            return List.of();
        }

        Set<Integer> scoped = new LinkedHashSet<>();
        Queue<Integer> queue = new ArrayDeque<>();
        scoped.add(rootUid);
        queue.add(rootUid);

        while (!queue.isEmpty()) {
            Integer parentUid = queue.poll();
            if (parentUid == null) {
                continue;
            }
            List<Integer> childUids = fxyMap.childUids(parentUid);
            for (Integer childUid : childUids) {
                if (childUid == null || childUid <= 0) {
                    continue;
                }
                if (scoped.add(childUid)) {
                    queue.add(childUid);
                }
            }
        }
        return new ArrayList<>(scoped);
    }

    private List<Integer> initZeroList(int size) {
        List<Integer> out = new ArrayList<>(Math.max(size, 0));
        for (int i = 0; i < size; i += 1) {
            out.add(0);
        }
        return out;
    }

    private String normalizeProvince(String city) {
        String value = toStr(city);
        if (value.isBlank() || "内网".equals(value)) {
            return "";
        }

        value = value.replaceFirst("^(中国|中华人民共和国)\\s*", "").trim();
        if (value.contains("北京")) return "北京";
        if (value.contains("天津")) return "天津";
        if (value.contains("上海")) return "上海";
        if (value.contains("重庆")) return "重庆";
        if (value.contains("香港")) return "香港";
        if (value.contains("澳门")) return "澳门";

        String[] suffixes = {
                "特别行政区",
                "维吾尔自治区",
                "壮族自治区",
                "回族自治区",
                "自治区",
                "省",
                "市",
                "地区"
        };
        for (String suffix : suffixes) {
            if (value.endsWith(suffix)) {
                value = value.substring(0, value.length() - suffix.length()).trim();
                break;
            }
        }
        return value;
    }

    private void mustUid(Integer uid) {
        if (uid == null || uid <= 0) {
            throw new RuntimeException("未登录");
        }
    }

    private boolean isAdmin(Integer uid) {
        return uid != null && uid == 1;
    }

    private String dt(LocalDateTime time) {
        return time.format(DT);
    }

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private int toInt(Object value) {
        if (value == null) {
            return 0;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignore) {
            return 0;
        }
    }

    private double toDouble(Object value) {
        if (value == null) {
            return 0D;
        }
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception ignore) {
            return 0D;
        }
    }

    private String toStr(Object value) {
        if (value == null) {
            return "";
        }
        return String.valueOf(value).trim();
    }
}
