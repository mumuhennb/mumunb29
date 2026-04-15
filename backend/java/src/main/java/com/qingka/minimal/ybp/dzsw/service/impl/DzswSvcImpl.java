package com.qingka.minimal.ybp.dzsw.service.impl;

import com.qingka.minimal.ybp.dzsw.mapper.DzswMap;
import com.qingka.minimal.ybp.dzsw.service.DzswSvc;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DzswSvcImpl implements DzswSvc {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIMELINE = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final DzswMap dzswMap;

    public DzswSvcImpl(DzswMap dzswMap) {
        this.dzswMap = dzswMap;
    }

    @Override
    public Map<String, Object> zb(Integer uid) {
        mustUid(uid);
        if (!dzswMap.existsUser(uid)) {
            throw new RuntimeException("用户不存在");
        }

        boolean all = dzswMap.isManager(uid);
        LocalDate today = LocalDate.now();
        String todayStart = dt(today.atStartOfDay());
        String nextDayStart = dt(today.plusDays(1).atStartOfDay());
        String yesterdayStart = dt(today.minusDays(1).atStartOfDay());
        String weekStart = dt(today.with(DayOfWeek.MONDAY).atStartOfDay());
        String nextWeekStart = dt(today.with(DayOfWeek.MONDAY).plusWeeks(1).atStartOfDay());
        String prevWeekStart = dt(today.with(DayOfWeek.MONDAY).minusWeeks(1).atStartOfDay());
        String monthStart = dt(today.withDayOfMonth(1).atStartOfDay());
        String nextMonthStart = dt(today.withDayOfMonth(1).plusMonths(1).atStartOfDay());
        String lastMonthStart = dt(today.withDayOfMonth(1).minusMonths(1).atStartOfDay());
        String yearStart = dt(today.withDayOfYear(1).atStartOfDay());
        String nextYearStart = dt(today.withDayOfYear(1).plusYears(1).atStartOfDay());
        String days30Start = dt(today.minusDays(30).atStartOfDay());

        Map<String, Object> agg = dzswMap.selectOrderAgg(
                all,
                uid,
                todayStart,
                nextDayStart,
                yesterdayStart,
                monthStart,
                nextMonthStart,
                lastMonthStart,
                yearStart,
                nextYearStart
        );

        int totalOrders = toInt(agg.get("total_orders"));
        int completedOrders = toInt(agg.get("completed_orders"));
        int pendingOrders = toInt(agg.get("pending_orders"));
        int failedOrders = toInt(agg.get("failed_orders"));
        int processingOrders = Math.max(totalOrders - completedOrders - pendingOrders - failedOrders, 0);

        double totalFee = round2(toDouble(agg.get("total_fee")));
        double completedFee = round2(toDouble(agg.get("completed_fee")));
        double todayFee = round2(toDouble(agg.get("today_fee")));
        double yesterdayFee = round2(toDouble(agg.get("yesterday_fee")));
        double monthFee = round2(toDouble(agg.get("month_fee")));
        double lastMonthFee = round2(toDouble(agg.get("last_month_fee")));
        double yearCompletedFee = round2(toDouble(agg.get("year_completed_fee")));
        double yearProcessingFee = round2(toDouble(agg.get("year_processing_fee")));

        double todaySalesChangePercent = round2(calcChangePercent(todayFee, yesterdayFee));
        double monthGrowthPercent = round2(calcChangePercent(monthFee, lastMonthFee));

        int totalProducts = dzswMap.selectTotalProductsInRange(all, uid, days30Start, nextDayStart);
        List<Integer> totalProductTrend = new ArrayList<>();
        for (int i = 5; i >= 0; i -= 1) {
            LocalDate monthDate = today.minusMonths(i).withDayOfMonth(1);
            String start = dt(monthDate.atStartOfDay());
            String end = dt(monthDate.plusMonths(1).atStartOfDay());
            totalProductTrend.add(dzswMap.selectTotalProductsInRange(all, uid, start, end));
        }

        List<Integer> trendPositive = new ArrayList<>();
        List<Integer> trendNegative = new ArrayList<>();
        List<String> trendXAxis = new ArrayList<>();
        int trendMax = 0;
        for (int i = 4; i >= 0; i -= 1) {
            LocalDate monthDate = today.minusMonths(i).withDayOfMonth(1);
            String rangeStart = dt(monthDate.atStartOfDay());
            String rangeEnd = dt(monthDate.plusMonths(1).atStartOfDay());
            Map<String, Object> monthStat = dzswMap.selectMonthOrderStats(all, uid, rangeStart, rangeEnd);
            int total = toInt(monthStat.get("total"));
            int completed = toInt(monthStat.get("completed"));
            trendPositive.add(total);
            trendNegative.add(completed);
            trendXAxis.add(monthDate.getMonthValue() + "月");
            trendMax = Math.max(trendMax, Math.max(total, completed));
        }
        int yAxisMax = Math.max(100, ((trendMax + 9) / 10) * 10);
        int yAxisMin = -yAxisMax;

        List<Map<String, Object>> classRows = dzswMap.selectTopClasses(all, uid, 3);
        List<Map<String, Object>> salesClassRing = new ArrayList<>();
        for (Map<String, Object> row : classRows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", toStr(row.get("name"), "-"));
            item.put("value", toInt(row.get("c")));
            salesClassRing.add(item);
        }

        List<Integer> dayOrderSeries = new ArrayList<>();
        List<Double> dayFeeSeries = new ArrayList<>();
        List<Double> dayCompletionRateSeries = new ArrayList<>();
        for (int i = 6; i >= 0; i -= 1) {
            LocalDate day = today.minusDays(i);
            String start = dt(day.atStartOfDay());
            String end = dt(day.plusDays(1).atStartOfDay());
            int dayOrders = dzswMap.countOrders(all, uid, start, end);
            double dayFee = dzswMap.sumFees(all, uid, start, end);
            Map<String, Object> completion = dzswMap.selectCompletionStats(all, uid, start, end);
            int dayTotal = toInt(completion.get("total"));
            int dayDone = toInt(completion.get("completed"));
            double rate = dayTotal > 0 ? round2((double) dayDone / dayTotal * 100D) : 0D;
            dayOrderSeries.add(dayOrders);
            dayFeeSeries.add(round2(dayFee));
            dayCompletionRateSeries.add(rate);
        }

        int daysInMonth = today.getDayOfMonth();
        List<Double> monthCompletionRateSeries = initZeroDoubleList(daysInMonth);
        for (Map<String, Object> row : dzswMap.selectDailyCompletionSeries(all, uid, monthStart, nextMonthStart)) {
            int day = toInt(row.get("dd"));
            int total = toInt(row.get("total"));
            int completed = toInt(row.get("completed"));
            double rate = total > 0 ? round2((double) completed / total * 100D) : 0D;
            if (day >= 1 && day <= daysInMonth) {
                monthCompletionRateSeries.set(day - 1, rate);
            }
        }

        Map<String, Object> todayStatus = dzswMap.selectStatusStats(all, uid, todayStart, nextDayStart);
        int todayOrders = toInt(todayStatus.get("total"));
        int todayCompleted = toInt(todayStatus.get("completed"));
        int todayPending = toInt(todayStatus.get("pending"));
        int todayFailed = toInt(todayStatus.get("failed"));
        double todayCompletionRate = todayOrders > 0 ? round2((double) todayCompleted / todayOrders * 100D) : 0D;

        int weekOrders = dzswMap.countOrders(all, uid, weekStart, nextWeekStart);
        double weekFee = round2(dzswMap.sumFees(all, uid, weekStart, nextWeekStart));
        double prevWeekFee = round2(dzswMap.sumFees(all, uid, prevWeekStart, weekStart));
        double salesGrowthPercent = round2(calcChangePercent(weekFee, prevWeekFee));

        Map<String, Object> monthCompletion = dzswMap.selectCompletionStats(all, uid, monthStart, nextMonthStart);
        Map<String, Object> prevMonthCompletion = dzswMap.selectCompletionStats(all, uid, lastMonthStart, monthStart);
        int monthCompleted = toInt(monthCompletion.get("completed"));
        int monthTotal = toInt(monthCompletion.get("total"));
        int prevMonthCompleted = toInt(prevMonthCompletion.get("completed"));
        int prevMonthTotal = toInt(prevMonthCompletion.get("total"));
        double monthCompletionRate = monthTotal > 0 ? round2((double) monthCompleted / monthTotal * 100D) : 0D;
        double prevMonthCompletionRate = prevMonthTotal > 0 ? round2((double) prevMonthCompleted / prevMonthTotal * 100D) : 0D;
        double monthCompletionRateDiff = round2(monthCompletionRate - prevMonthCompletionRate);

        List<Map<String, Object>> hotCommodityRows = dzswMap.selectHotCommodity(all, uid, weekStart, nextWeekStart, 3);
        List<Map<String, Object>> hotCommodityList = new ArrayList<>();
        for (Map<String, Object> row : hotCommodityRows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", toStr(row.get("title"), "-"));
            item.put("subtitle", toStr(row.get("subtitle"), "-"));
            item.put("value", toInt(row.get("c")) + "单");
            hotCommodityList.add(item);
        }

        List<Double> annualBars = initZeroDoubleList(12);
        List<Double> annualCompletedBars = initZeroDoubleList(12);
        List<Map<String, Object>> annualRows = dzswMap.selectAnnualFeeCompare(all, uid, yearStart, nextYearStart);
        for (Map<String, Object> row : annualRows) {
            int month = toInt(row.get("mm"));
            if (month >= 1 && month <= 12) {
                annualBars.set(month - 1, round2(toDouble(row.get("total_fee"))));
                annualCompletedBars.set(month - 1, round2(toDouble(row.get("completed_fee"))));
            }
        }
        List<String> annualMonths = new ArrayList<>();
        List<Double> annualTotalRecent = new ArrayList<>();
        List<Double> annualCompletedRecent = new ArrayList<>();
        List<Double> annualProcessingRecent = new ArrayList<>();
        for (int i = 5; i >= 0; i -= 1) {
            LocalDate monthDate = today.minusMonths(i).withDayOfMonth(1);
            int monthIndex = monthDate.getMonthValue() - 1;
            double total = annualBars.get(monthIndex);
            double completed = annualCompletedBars.get(monthIndex);
            annualMonths.add(monthDate.getMonthValue() + "月");
            annualTotalRecent.add(total);
            annualCompletedRecent.add(completed);
            annualProcessingRecent.add(round2(Math.max(total - completed, 0D)));
        }

        List<Map<String, Object>> txLogs = dzswMap.selectRecentLogs(all, uid, 5);
        List<Map<String, Object>> transactionList = new ArrayList<>();
        for (Map<String, Object> row : txLogs) {
            String type = toStr(row.get("type"), "-");
            String[] visual = mapLogVisual(type);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", abbreviate(toStr(row.get("text"), type), 32));
            item.put("status", type);
            item.put("time", formatRelativeTime(toStr(row.get("addtime"))));
            item.put("className", visual[0]);
            item.put("icon", visual[1]);
            transactionList.add(item);
        }

        List<Map<String, Object>> recentOrderRows = dzswMap.selectRecentOrders(all, uid, 6);
        List<Map<String, Object>> recentTransaction = new ArrayList<>();
        for (Map<String, Object> row : recentOrderRows) {
            String courseName = abbreviate(toStr(row.get("kcname")), 18);
            String account = maskAccount(toStr(row.get("user")));
            String fee = "¥" + format2(toDouble(row.get("fees")));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("time", formatTimelineTime(toStr(row.get("addtime"))));
            item.put("status", mapOrderStatusColor(toStr(row.get("dockstatus")), toStr(row.get("status"))));
            item.put("content", courseName + " | " + account + " | " + fee);
            item.put("code", "");
            recentTransaction.add(item);
        }

        List<Map<String, Object>> hotProductRows = dzswMap.selectHotProducts(all, uid, days30Start, nextDayStart, 6);
        int maxHotSales = 0;
        for (Map<String, Object> row : hotProductRows) {
            maxHotSales = Math.max(maxHotSales, toInt(row.get("sales_count")));
        }
        String[] hotProductColors = new String[]{
                "var(--art-primary)",
                "var(--art-success)",
                "var(--art-warning)",
                "var(--art-error)",
                "var(--art-info)",
                "var(--art-secondary)"
        };
        List<Map<String, Object>> hotProductsList = new ArrayList<>();
        for (int i = 0; i < hotProductRows.size(); i += 1) {
            Map<String, Object> row = hotProductRows.get(i);
            int sales = toInt(row.get("sales_count"));
            int completed = toInt(row.get("completed_count"));
            int processing = toInt(row.get("processing_count"));
            int completionRate = sales > 0 ? clampInt((int) Math.round((double) completed / sales * 100D), 0, 100) : 0;
            int percentage = maxHotSales > 0 ? (int) Math.round((double) sales / maxHotSales * 100D) : 0;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", toStr(row.get("name"), "-"));
            item.put("category", toStr(row.get("category"), "-"));
            item.put("price", round2(toDouble(row.get("avg_price"))));
            item.put("stock", completionRate);
            item.put("sales", sales);
            item.put("completed", completed);
            item.put("processing", processing);
            item.put("percentage", clampInt(percentage, 0, 100));
            item.put("color", hotProductColors[i % hotProductColors.length]);
            hotProductsList.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();

        Map<String, Object> banner = new LinkedHashMap<>();
        banner.put("todaySales", todayFee);
        banner.put("todaySalesChangePercent", todaySalesChangePercent);
        banner.put("todayOrders", todayOrders);
        banner.put("todayCompleted", todayCompleted);
        banner.put("todayCompletionRate", todayCompletionRate);
        banner.put("scopeLabel", all ? "全站数据" : "我的数据");
        data.put("banner", banner);

        Map<String, Object> totalOrderVolume = new LinkedHashMap<>();
        totalOrderVolume.put("total", totalOrders);
        totalOrderVolume.put("monthGrowthPercent", monthGrowthPercent);
        totalOrderVolume.put("failed", failedOrders);
        totalOrderVolume.put("todayPending", todayPending);
        totalOrderVolume.put("todayFailed", todayFailed);
        List<Map<String, Object>> orderRing = new ArrayList<>();
        orderRing.add(nameValue("已完成", completedOrders));
        orderRing.add(nameValue("进行中", processingOrders));
        orderRing.add(nameValue("待处理", pendingOrders));
        orderRing.add(nameValue("异常/取消", failedOrders));
        totalOrderVolume.put("ring", orderRing);
        data.put("totalOrderVolume", totalOrderVolume);

        Map<String, Object> totalProductsData = new LinkedHashMap<>();
        totalProductsData.put("total", totalProducts);
        totalProductsData.put("trend", totalProductTrend);
        totalProductsData.put("label", "近30天活跃课程");
        data.put("totalProducts", totalProductsData);

        Map<String, Object> salesTrend = new LinkedHashMap<>();
        salesTrend.put("positive", trendPositive);
        salesTrend.put("negative", trendNegative);
        salesTrend.put("xAxis", trendXAxis);
        salesTrend.put("yAxisMin", yAxisMin);
        salesTrend.put("yAxisMax", yAxisMax);
        data.put("salesTrend", salesTrend);

        Map<String, Object> salesClassification = new LinkedHashMap<>();
        salesClassification.put("ring", salesClassRing);
        salesClassification.put("centerText", "¥" + formatThousands(totalFee));
        salesClassification.put("totalRevenue", totalFee);
        salesClassification.put("netProfit", completedFee);
        data.put("salesClassification", salesClassification);

        Map<String, Object> productSales = new LinkedHashMap<>();
        productSales.put("value", weekOrders);
        productSales.put("trend", dayOrderSeries);
        data.put("productSales", productSales);

        Map<String, Object> salesGrowth = new LinkedHashMap<>();
        salesGrowth.put("percent", salesGrowthPercent);
        salesGrowth.put("trend", dayFeeSeries);
        data.put("salesGrowth", salesGrowth);

        Map<String, Object> cartConversionRate = new LinkedHashMap<>();
        cartConversionRate.put("value", monthCompletionRate);
        cartConversionRate.put("percentage", monthCompletionRateDiff);
        cartConversionRate.put("chartData", monthCompletionRateSeries);
        data.put("cartConversionRate", cartConversionRate);

        Map<String, Object> hotCommodity = new LinkedHashMap<>();
        hotCommodity.put("trend", dayOrderSeries);
        hotCommodity.put("list", hotCommodityList);
        data.put("hotCommodity", hotCommodity);

        Map<String, Object> annualSales = new LinkedHashMap<>();
        annualSales.put("bars", annualTotalRecent);
        annualSales.put("months", annualMonths);
        annualSales.put("totalBars", annualTotalRecent);
        annualSales.put("completedBars", annualCompletedRecent);
        annualSales.put("processingBars", annualProcessingRecent);
        annualSales.put("onlineSales", yearCompletedFee);
        annualSales.put("offlineSales", yearProcessingFee);
        data.put("annualSales", annualSales);

        Map<String, Object> txWrap = new LinkedHashMap<>();
        txWrap.put("list", transactionList);
        data.put("transactionList", txWrap);

        Map<String, Object> recentTxWrap = new LinkedHashMap<>();
        recentTxWrap.put("list", recentTransaction);
        data.put("recentTransaction", recentTxWrap);

        Map<String, Object> hotProductsWrap = new LinkedHashMap<>();
        hotProductsWrap.put("list", hotProductsList);
        data.put("hotProductsList", hotProductsWrap);

        Map<String, Object> scope = new LinkedHashMap<>();
        scope.put("adminView", all);
        scope.put("uid", uid);
        data.put("scope", scope);

        return data;
    }

    private List<Double> initZeroDoubleList(int size) {
        List<Double> out = new ArrayList<>(Math.max(size, 0));
        for (int i = 0; i < size; i += 1) {
            out.add(0D);
        }
        return out;
    }

    private Map<String, Object> nameValue(String name, int value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private String[] mapLogVisual(String type) {
        String value = toStr(type).toLowerCase();
        if (value.contains("支付") || value.contains("充值")) {
            return new String[]{"bg-success/12 text-success", "ri:money-cny-circle-line"};
        }
        if (value.contains("任务") || value.contains("下单")) {
            return new String[]{"bg-primary/12 text-primary", "ri:shopping-cart-2-line"};
        }
        if (value.contains("异常") || value.contains("失败")) {
            return new String[]{"bg-error/12 text-error", "ri:error-warning-line"};
        }
        return new String[]{"bg-info/12 text-info", "ri:notification-3-line"};
    }

    private String mapOrderStatusColor(String dockstatus, String status) {
        String ds = toStr(dockstatus);
        if ("1".equals(ds)) {
            return "rgb(24, 160, 88)";
        }
        if ("2".equals(ds) || "4".equals(ds) || toStr(status).contains("失败")) {
            return "rgb(245, 108, 108)";
        }
        return "rgb(54, 158, 255)";
    }

    private String formatRelativeTime(String raw) {
        LocalDateTime time = parseTime(raw);
        if (time == null) {
            return toStr(raw, "-");
        }
        Duration diff = Duration.between(time, LocalDateTime.now());
        long minutes = Math.max(0, diff.toMinutes());
        if (minutes < 1) return "刚刚";
        if (minutes < 60) return minutes + "分钟前";
        long hours = minutes / 60;
        if (hours < 24) return hours + "小时前";
        return dt(time);
    }

    private String formatTimelineTime(String raw) {
        LocalDateTime time = parseTime(raw);
        if (time == null) {
            return toStr(raw, "-");
        }
        return time.format(TIMELINE);
    }

    private LocalDateTime parseTime(String raw) {
        String value = toStr(raw);
        if (value.isBlank()) {
            return null;
        }
        if (value.length() > 19) {
            value = value.substring(0, 19);
        }
        try {
            return LocalDateTime.parse(value, DT);
        } catch (Exception ignore) {
            return null;
        }
    }

    private String maskAccount(String account) {
        String value = toStr(account);
        if (value.length() <= 3) return value;
        if (value.length() <= 6) {
            return value.substring(0, 2) + "***";
        }
        return value.substring(0, 3) + "***" + value.substring(value.length() - 2);
    }

    private String abbreviate(String text, int maxLen) {
        String value = toStr(text);
        if (value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, Math.max(0, maxLen - 1)) + "…";
    }

    private double calcChangePercent(double current, double previous) {
        if (Math.abs(previous) < 0.000001) {
            return current > 0 ? 100D : 0D;
        }
        return (current - previous) / previous * 100D;
    }

    private String format2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String formatThousands(double value) {
        BigDecimal num = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        String raw = num.toPlainString();
        String[] parts = raw.split("\\.");
        String intPart = parts[0];
        StringBuilder sb = new StringBuilder(intPart);
        for (int i = sb.length() - 3; i > 0; i -= 3) {
            sb.insert(i, ",");
        }
        if (parts.length > 1) {
            sb.append(".").append(parts[1]);
        }
        return sb.toString();
    }

    private int clampInt(int value, int min, int max) {
        if (value < min) return min;
        return Math.min(value, max);
    }

    private String dt(LocalDateTime time) {
        return time.format(DT);
    }

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private int toInt(Object value) {
        if (value == null) return 0;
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
        if (value == null) return 0D;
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
        return toStr(value, "");
    }

    private String toStr(Object value, String fallback) {
        if (value == null) return fallback;
        String out = String.valueOf(value).trim();
        return out.isEmpty() ? fallback : out;
    }

    private void mustUid(Integer uid) {
        if (uid == null || uid <= 0) {
            throw new RuntimeException("未登录");
        }
    }
}
