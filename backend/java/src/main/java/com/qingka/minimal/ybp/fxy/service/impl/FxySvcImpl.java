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

        boolean admin = fxyMap.isManager(uid);
        List<Integer> scopedUids = admin ? List.of() : resolveScopedUids(uid);
        if (!admin && scopedUids.isEmpty()) {
            scopedUids = List.of(uid);
        }

        LocalDate today = LocalDate.now();
        String todayStart = dt(today.atStartOfDay());
        String nextDayStart = dt(today.plusDays(1).atStartOfDay());
        String yesterdayStart = dt(today.minusDays(1).atStartOfDay());
        String weekStart = dt(today.with(DayOfWeek.MONDAY).atStartOfDay());
        String nextWeekStart = dt(today.with(DayOfWeek.MONDAY).plusWeeks(1).atStartOfDay());
        String monthStart = dt(today.withDayOfMonth(1).atStartOfDay());
        String nextMonthStart = dt(today.withDayOfMonth(1).plusMonths(1).atStartOfDay());
        String lastMonthStart = dt(today.withDayOfMonth(1).minusMonths(1).atStartOfDay());
        String days30Start = dt(today.minusDays(30).atStartOfDay());
        String nextYearStart = dt(today.withDayOfYear(1).plusYears(1).atStartOfDay());

        Map<String, Object> todayCardsRow = fxyMap.selectTodayCards(scopedUids, todayStart, nextDayStart, yesterdayStart);
        Map<String, Object> orderCardsRow = fxyMap.selectOrderCards(
                scopedUids,
                todayStart,
                nextDayStart,
                yesterdayStart,
                weekStart,
                nextWeekStart,
                monthStart,
                nextMonthStart,
                lastMonthStart
        );

        Map<String, Object> cards = new LinkedHashMap<>();
        cards.put("today_orders", toInt(orderCardsRow.get("today_orders")));
        cards.put("yesterday_orders", toInt(orderCardsRow.get("yesterday_orders")));
        cards.put("today_check", toInt(todayCardsRow.get("today_check")));
        cards.put("yesterday_check", toInt(todayCardsRow.get("yesterday_check")));
        cards.put("today_addtask", toInt(todayCardsRow.get("today_addtask")));
        cards.put("yesterday_addtask", toInt(todayCardsRow.get("yesterday_addtask")));
        cards.put("today_invite", toInt(todayCardsRow.get("today_invite")));
        cards.put("yesterday_invite", toInt(todayCardsRow.get("yesterday_invite")));
        cards.put("week_orders", toInt(orderCardsRow.get("week_orders")));
        cards.put("month_orders", toInt(orderCardsRow.get("month_orders")));
        cards.put("today_fee", round2(toDouble(orderCardsRow.get("today_fee"))));
        cards.put("yesterday_fee", round2(toDouble(orderCardsRow.get("yesterday_fee"))));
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

        List<Integer> weekOrders = initZeroList(7);
        List<Double> weekFees = initZeroDoubleList(7);
        for (Map<String, Object> row : fxyMap.selectWeekOrderSeries(scopedUids, weekStart, nextWeekStart)) {
            int idx = toInt(row.get("wd"));
            if (idx < 0 || idx >= 7) {
                continue;
            }
            weekOrders.set(idx, toInt(row.get("order_count")));
            weekFees.set(idx, round2(toDouble(row.get("fee"))));
        }

        List<Integer> weekInvites = initZeroList(7);
        for (Map<String, Object> row : fxyMap.selectWeekInviteSeries(scopedUids, weekStart, nextWeekStart)) {
            int idx = toInt(row.get("wd"));
            if (idx < 0 || idx >= 7) {
                continue;
            }
            weekInvites.set(idx, toInt(row.get("c")));
        }

        List<Double> weekCompletionRate = initZeroDoubleList(7);
        List<Double> weekFailureRate = initZeroDoubleList(7);
        for (Map<String, Object> row : fxyMap.selectWeekOrderQuality(scopedUids, weekStart, nextWeekStart)) {
            int idx = toInt(row.get("wd"));
            if (idx < 0 || idx >= 7) {
                continue;
            }
            int total = toInt(row.get("total_count"));
            int completed = toInt(row.get("completed_count"));
            int failed = toInt(row.get("failed_count"));
            double completionRate = total > 0 ? round2((double) completed / total * 100D) : 0D;
            double failureRate = total > 0 ? round2((double) failed / total * 100D) : 0D;
            weekCompletionRate.set(idx, completionRate);
            weekFailureRate.set(idx, failureRate);
        }

        List<String> weekDays = List.of("周一", "周二", "周三", "周四", "周五", "周六", "周日");
        Map<String, Object> weekSummary = new LinkedHashMap<>();
        weekSummary.put("days", weekDays);
        weekSummary.put("orders", weekOrders);
        weekSummary.put("invites", weekInvites);
        weekSummary.put("fees", weekFees);

        Map<String, Object> weekQuality = new LinkedHashMap<>();
        weekQuality.put("days", weekDays);
        weekQuality.put("completion_rate", weekCompletionRate);
        weekQuality.put("failure_rate", weekFailureRate);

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

        List<String> monthTrendAxis = new ArrayList<>();
        List<Integer> monthTrendOrders = new ArrayList<>();
        List<Integer> monthTrendInvites = new ArrayList<>();
        for (int i = 11; i >= 0; i -= 1) {
            LocalDate monthDate = today.minusMonths(i).withDayOfMonth(1);
            String start = dt(monthDate.atStartOfDay());
            String end = dt(monthDate.plusMonths(1).atStartOfDay());
            monthTrendAxis.add(monthDate.getMonthValue() + "月");
            monthTrendOrders.add(fxyMap.countOrdersInRange(scopedUids, start, end));
            monthTrendInvites.add(fxyMap.countInviteInRange(scopedUids, start, end));
        }
        Map<String, Object> monthTrend = new LinkedHashMap<>();
        monthTrend.put("months", monthTrendAxis);
        monthTrend.put("orders", monthTrendOrders);
        monthTrend.put("invites", monthTrendInvites);

        int monthOrdersCount = toInt(orderCardsRow.get("month_orders"));
        int monthCompletedCount = toInt(orderCardsRow.get("month_completed"));
        int lastMonthOrdersCount = toInt(orderCardsRow.get("last_month_orders"));
        int lastMonthCompletedCount = toInt(orderCardsRow.get("last_month_completed"));
        double monthCompletionRate = monthOrdersCount > 0
                ? round2((double) monthCompletedCount / monthOrdersCount * 100D)
                : 0D;
        double lastMonthCompletionRate = lastMonthOrdersCount > 0
                ? round2((double) lastMonthCompletedCount / lastMonthOrdersCount * 100D)
                : 0D;
        Map<String, Object> monthCompare = new LinkedHashMap<>();
        monthCompare.put("month_orders", monthOrdersCount);
        monthCompare.put("last_month_orders", lastMonthOrdersCount);
        monthCompare.put("month_completion_rate", monthCompletionRate);
        monthCompare.put("last_month_completion_rate", lastMonthCompletionRate);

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
        meta.put("invite_log_types", List.of("邀请注册", "邀请码注册商户"));
        meta.put("invite_log_owner", "邀请码所属用户(uid)");
        meta.put("scope", admin ? "all" : "self_with_children");
        meta.put("year_start", today.withDayOfYear(1).toString());
        meta.put("year_end", LocalDateTime.parse(nextYearStart, DT).toLocalDate().minusDays(1).toString());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cards", cards);
        out.put("order_pie", orderPie);
        out.put("week_logs", weekLogs);
        out.put("week_summary", weekSummary);
        out.put("week_quality", weekQuality);
        out.put("month_line", monthLine);
        out.put("month_trend", monthTrend);
        out.put("month_compare", monthCompare);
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

    private List<Double> initZeroDoubleList(int size) {
        List<Double> out = new ArrayList<>(Math.max(size, 0));
        for (int i = 0; i < size; i += 1) {
            out.add(0D);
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
