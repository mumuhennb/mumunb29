package com.qingka.minimal.ybp.gzt.service.impl;

import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.ybp.gzt.dto.HdReq;
import com.qingka.minimal.ybp.gzt.dto.RzReq;
import com.qingka.minimal.ybp.gzt.entity.ActEnt;
import com.qingka.minimal.ybp.gzt.entity.LogEnt;
import com.qingka.minimal.ybp.gzt.entity.OrdEnt;
import com.qingka.minimal.ybp.gzt.entity.SgEnt;
import com.qingka.minimal.ybp.gzt.entity.UsrEnt;
import com.qingka.minimal.ybp.gzt.mapper.GztMap;
import com.qingka.minimal.ybp.gzt.service.GztSvc;
import com.qingka.minimal.ybp.gzt.vo.HdVo;
import com.qingka.minimal.ybp.gzt.vo.QdVo;
import com.qingka.minimal.ybp.gzt.vo.RzVo;
import com.qingka.minimal.ybp.gzt.vo.ZbVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class GztSvcImpl implements GztSvc {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final BigDecimal DEFAULT_QD_REWARD_MIN = new BigDecimal("0.10");
    private static final BigDecimal DEFAULT_QD_REWARD_MAX = new BigDecimal("0.50");
    private static final Set<String> OFF_FLAGS = Set.of("0", "false", "off", "close", "no");

    private final GztMap gztMap;
    private final WangkeLogSvc wangkeLogSvc;

    public GztSvcImpl(GztMap gztMap, WangkeLogSvc wangkeLogSvc) {
        this.gztMap = gztMap;
        this.wangkeLogSvc = wangkeLogSvc;
    }

    @Override
    public ZbVo zb(Integer uid) {
        mustUid(uid);

        UsrEnt usr = gztMap.usr(uid);
        if (usr == null) {
            throw new RuntimeException("用户不存在");
        }

        boolean all = isAdmin(uid);
        LocalDate today = LocalDate.now();
        LocalDate trendBase = monthBase(gztMap.ordLatestYm(all, uid), today.withDayOfMonth(1));
        String dayStart = dt(today.atStartOfDay());
        String dayEnd = dt(today.plusDays(1).atStartOfDay());
        String monthStart = dt(today.withDayOfMonth(1).atStartOfDay());
        String monthEnd = dt(today.withDayOfMonth(1).plusMonths(1).atStartOfDay());
        String lastMonthStart = dt(today.withDayOfMonth(1).minusMonths(1).atStartOfDay());
        String yearStart = dt(today.withDayOfYear(1).atStartOfDay());
        String yearEnd = dt(today.withDayOfYear(1).plusYears(1).atStartOfDay());
        String active7Start = dt(today.minusDays(7).atStartOfDay());
        String trendStart = dt(trendBase.minusMonths(11).atStartOfDay());
        String trendEnd = dt(trendBase.plusMonths(1).atStartOfDay());

        Map<String, Object> ordRaw = gztMap.ordStat(all, uid, dayStart, dayEnd);
        long total = toLong(ordRaw.get("total"));
        long todayCnt = toLong(ordRaw.get("today"));
        long done = toLong(ordRaw.get("done"));
        long run = Math.max(total - done, 0L);

        Map<String, Object> ord = new LinkedHashMap<>();
        ord.put("total", total);
        ord.put("today", todayCnt);
        ord.put("completed", done);
        ord.put("processing", run);
        ord.put("completion_rate", total > 0 ? round4(done * 1.0 / total) : 0D);

        Map<String, Object> agt = new LinkedHashMap<>();
        agt.put("total", gztMap.userCnt(all, uid));
        agt.put("active_7d", gztMap.active7Cnt(all, uid, active7Start));

        Map<String, Object> clsPeriod = new LinkedHashMap<>();
        clsPeriod.put("all", gztMap.cls(all, uid, null, null, 8));
        clsPeriod.put("this_month", gztMap.cls(all, uid, monthStart, monthEnd, 8));
        clsPeriod.put("last_month", gztMap.cls(all, uid, lastMonthStart, monthStart, 8));
        clsPeriod.put("this_year", gztMap.cls(all, uid, yearStart, yearEnd, 8));

        Map<String, Long> trendRaw = new LinkedHashMap<>();
        for (int i = 11; i >= 0; i -= 1) {
            LocalDate month = trendBase.minusMonths(i);
            trendRaw.put(month.format(YM), 0L);
        }
        for (Map<String, Object> row : gztMap.ordTrend(all, uid, trendStart, trendEnd)) {
            String ym = txt(row.get("ym"));
            if (trendRaw.containsKey(ym)) {
                trendRaw.put(ym, toLong(row.get("cnt")));
            }
        }
        List<String> trendLabels = new ArrayList<>();
        List<Long> trendValues = new ArrayList<>();
        for (Map.Entry<String, Long> entry : trendRaw.entrySet()) {
            trendLabels.add(entry.getKey());
            trendValues.add(entry.getValue());
        }
        Map<String, Object> trend = new LinkedHashMap<>();
        trend.put("labels", trendLabels);
        trend.put("values", trendValues);

        Map<String, Object> dashboard = new LinkedHashMap<>();
        dashboard.put("orders", ord);
        dashboard.put("agents", agt);
        dashboard.put("class_stats", gztMap.cls(all, uid, null, null, 8));
        dashboard.put("class_stats_period", clsPeriod);
        dashboard.put("order_trend", trend);
        dashboard.put("abnormal_orders", toBad(gztMap.bad(all, uid, 8)));
        dashboard.put("leaderboard", maskLeaderboard(gztMap.top(all, uid, 10)));

        ZbVo vo = new ZbVo();
        vo.setMoney(nz(usr.getMoney()));
        vo.setZcz(nz(usr.getZcz()));
        vo.setLastQdTime(txt(gztMap.lastQd(uid)));
        vo.setDashboard(dashboard);
        return vo;
    }

    @Override
    public List<RzVo> rz(Integer uid, RzReq req) {
        mustUid(uid);

        boolean all = isAdmin(uid);
        String kw = req == null ? "" : txt(req.getKw());
        String type = req == null ? "" : txt(req.getType());
        int page = req == null ? 1 : pos(req.getPage(), 1);
        int limit = req == null ? 20 : clamp(req.getLimit(), 20, 1, 200);
        int offset = (page - 1) * limit;

        List<LogEnt> rows = gztMap.rz(all, uid, type, kw, offset, limit);
        List<RzVo> out = new ArrayList<>();
        for (LogEnt row : rows) {
            RzVo vo = new RzVo();
            vo.setId(row.getId());
            vo.setType(txt(row.getType(), "系统"));
            vo.setText(txt(row.getText(), "-"));
            vo.setTime(txt(row.getAddtime()));
            out.add(vo);
        }
        return out;
    }

    @Override
    public List<HdVo> hd(Integer uid, HdReq req) {
        mustUid(uid);

        int limit = req == null ? 6 : clamp(req.getLimit(), 6, 1, 20);
        List<ActEnt> acts = gztMap.hd(limit);
        if (acts.isEmpty()) {
            acts = defActs(limit);
        }

        LocalDate today = LocalDate.now();
        String dayStart = dt(today.atStartOfDay());
        String dayEnd = dt(today.plusDays(1).atStartOfDay());
        String weekStart = dt(today.with(DayOfWeek.MONDAY).atStartOfDay());
        String weekEnd = dt(today.with(DayOfWeek.MONDAY).plusWeeks(1).atStartOfDay());
        String monthStart = dt(today.withDayOfMonth(1).atStartOfDay());
        String monthEnd = dt(today.withDayOfMonth(1).plusMonths(1).atStartOfDay());

        long inviteCnt = gztMap.subCnt(uid);
        long dayDone = gztMap.doneCnt(uid, dayStart, dayEnd);
        long weekDone = gztMap.doneCnt(uid, weekStart, weekEnd);
        long monthDone = gztMap.doneCnt(uid, monthStart, monthEnd);
        long allDone = gztMap.doneCnt(uid, null, null);
        double monthFee = gztMap.feeSum(uid, monthStart, monthEnd).doubleValue();
        double zcz = gztMap.zcz(uid).doubleValue();

        LocalDateTime now = LocalDateTime.now();
        List<HdVo> out = new ArrayList<>();
        for (ActEnt row : acts) {
            double reqVal = nz(row.getRequireValue()).doubleValue();
            double raw = calcProg(txt(row.getType()), inviteCnt, dayDone, weekDone, monthDone, allDone, monthFee, zcz);
            double pg = reqVal > 0 ? round2(Math.min(100D, raw * 100D / reqVal)) : 0D;
            boolean got = gztMap.hasHdjl(uid, row.getHid());
            boolean inTime = inTime(now, row.getStartTime(), row.getEndTime());

            String status = "进行中";
            if (!inTime) {
                status = "已结束";
            } else if (got) {
                status = "已领取";
            } else if (reqVal > 0 && raw >= reqVal) {
                status = "可领取";
            }

            HdVo vo = new HdVo();
            vo.setId(row.getHid());
            vo.setTitle(txt(row.getTitle()));
            vo.setType(txt(row.getType()));
            vo.setTypeText(typeTxt(row.getType()));
            vo.setProgress(pg);
            vo.setStatus(status);
            vo.setTimeText(timeTxt(row.getStartTime(), row.getEndTime()));
            vo.setReward(rewardTxt(row.getReward()));
            vo.setDesc(txt(row.getContent(), "暂无活动描述"));
            out.add(vo);
        }
        return out;
    }

    private List<ActEnt> defActs(int limit) {
        List<ActEnt> out = new ArrayList<>();
        out.add(mkAct(1, "冲刺日榜", "day", "单日完成订单达到目标可领取奖励", "30", "18", "2026-01-01 00:00:00", "2030-12-31 23:59:59"));
        out.add(mkAct(2, "周榜竞赛", "week", "按周完成量排名发放奖励", "120", "88", "2026-01-01 00:00:00", "2030-12-31 23:59:59"));
        out.add(mkAct(3, "邀请有礼", "invite", "邀请下级代理达标后可领奖", "5", "30", "2026-01-01 00:00:00", "2030-12-31 23:59:59"));
        if (out.size() > limit) {
            return out.subList(0, limit);
        }
        return out;
    }

    private ActEnt mkAct(
            int id,
            String title,
            String type,
            String content,
            String requireValue,
            String reward,
            String start,
            String end
    ) {
        ActEnt ent = new ActEnt();
        ent.setHid(id);
        ent.setTitle(title);
        ent.setType(type);
        ent.setContent(content);
        ent.setRequireValue(new BigDecimal(requireValue));
        ent.setReward(new BigDecimal(reward));
        ent.setStartTime(start);
        ent.setEndTime(end);
        ent.setStatus("1");
        ent.setSort(id);
        return ent;
    }

    @Override
    @Transactional
    public QdVo qd(Integer uid) {
        mustUid(uid);

        UsrEnt usr = gztMap.usr(uid);
        if (usr == null) {
            throw new RuntimeException("用户不存在");
        }

        if (!cfgOn("qiandao_kg", true)) {
            throw new RuntimeException("签到功能已关闭");
        }

        BigDecimal moneyThreshold = parseNonNegativeDecimal(gztMap.cfg("qiandao_zdmoney"), BigDecimal.ZERO);
        BigDecimal userMoney = nz(usr.getMoney());
        if (userMoney.compareTo(moneyThreshold) < 0) {
            throw new RuntimeException("当前余额不足，达到" + moneyThreshold.stripTrailingZeros().toPlainString() + "元后可签到");
        }

        SgEnt old = gztMap.todaySg(uid);
        if (old != null) {
            return new QdVo(true, "今日已签到", txt(old.getDate(), dt(LocalDateTime.now())));
        }

        RewardRange rewardRange = resolveQdRewardRange();
        BigDecimal reward = rndReward(rewardRange.min(), rewardRange.max());
        int ins = gztMap.insSg(uid, reward);
        if (ins <= 0) {
            throw new RuntimeException("签到失败");
        }
        int updated = gztMap.addMoney(uid, reward);
        if (updated <= 0) {
            throw new RuntimeException("签到失败");
        }
        recordQdAction(uid, reward);
        return new QdVo(true, "签到成功，奖励" + reward.stripTrailingZeros().toPlainString() + "元", dt(LocalDateTime.now()));
    }

    private List<Map<String, Object>> toBad(List<OrdEnt> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (OrdEnt row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row.getOid());
            item.put("user", txt(row.getUser()));
            item.put("ptname", txt(row.getPtname(), "未分类"));
            item.put("status", txt(row.getStatus(), sts(row.getDockstatus())));
            item.put("priority", pr(row.getDockstatus()));
            item.put("addtime", txt(row.getAddtime()));
            out.add(item);
        }
        return out;
    }

    private List<Map<String, Object>> maskLeaderboard(List<Map<String, Object>> rows) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return out;
        }
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>(row);
            String name = txt(item.get("name"), item.get("user"));
            item.put("name", maskName(name));
            out.add(item);
        }
        return out;
    }

    private String maskName(String raw) {
        String value = txt(raw);
        if (!StringUtils.hasText(value)) {
            return "";
        }
        int[] cps = value.codePoints().toArray();
        if (cps.length <= 1) {
            return value;
        }
        String first = new String(cps, 0, 1);
        String last = new String(cps, cps.length - 1, 1);
        return first + "*" + last;
    }

    private double calcProg(
            String type,
            long inviteCnt,
            long dayDone,
            long weekDone,
            long monthDone,
            long allDone,
            double monthFee,
            double zcz
    ) {
        String t = txt(type).toLowerCase(Locale.ROOT);
        if (t.contains("invite") || t.contains("邀")) {
            return inviteCnt;
        }
        if (t.contains("recharge") || t.contains("充")) {
            return zcz;
        }
        if (t.contains("fee") || t.contains("spend") || t.contains("消费")) {
            return monthFee;
        }
        if (t.contains("day") || t.contains("日")) {
            return dayDone;
        }
        if (t.contains("week") || t.contains("周")) {
            return weekDone;
        }
        if (t.contains("month") || t.contains("月")) {
            return monthDone;
        }
        return allDone;
    }

    private String typeTxt(String type) {
        String t = txt(type).toLowerCase(Locale.ROOT);
        if (t.contains("day") || t.contains("日")) {
            return "日活动";
        }
        if (t.contains("week") || t.contains("周")) {
            return "周活动";
        }
        if (t.contains("month") || t.contains("月")) {
            return "月活动";
        }
        if (t.contains("invite") || t.contains("邀")) {
            return "邀请活动";
        }
        if (t.contains("recharge") || t.contains("充")) {
            return "充值活动";
        }
        if (t.contains("task") || t.contains("任")) {
            return "任务活动";
        }
        return "活动";
    }

    private String rewardTxt(BigDecimal reward) {
        BigDecimal val = nz(reward);
        return val.stripTrailingZeros().toPlainString() + "元";
    }

    private String timeTxt(String start, String end) {
        String s = txt(start);
        String e = txt(end);
        if (!StringUtils.hasText(s) && !StringUtils.hasText(e)) {
            return "-";
        }
        return (StringUtils.hasText(s) ? s : "不限") + " ~ " + (StringUtils.hasText(e) ? e : "不限");
    }

    private boolean inTime(LocalDateTime now, String start, String end) {
        LocalDateTime st = parseTime(start);
        LocalDateTime et = parseTime(end);
        if (st != null && now.isBefore(st)) {
            return false;
        }
        if (et != null && now.isAfter(et)) {
            return false;
        }
        return true;
    }

    private LocalDateTime parseTime(String raw) {
        String val = txt(raw);
        if (!StringUtils.hasText(val)) {
            return null;
        }
        if (val.length() > 19) {
            val = val.substring(0, 19);
        }
        try {
            return LocalDateTime.parse(val, DT);
        } catch (Exception ignore) {
            return null;
        }
    }

    private boolean isAdmin(Integer uid) {
        return gztMap.hasSuperRole(uid);
    }

    private int pr(String dockstatus) {
        String s = txt(dockstatus);
        if ("2".equals(s) || "4".equals(s)) {
            return 1;
        }
        if ("0".equals(s) || "3".equals(s)) {
            return 2;
        }
        return 3;
    }

    private String sts(String dockstatus) {
        return switch (txt(dockstatus)) {
            case "1" -> "完成";
            case "2" -> "失败";
            case "3" -> "重复";
            case "4" -> "取消";
            default -> "待处理";
        };
    }

    private BigDecimal rndReward(BigDecimal min, BigDecimal max) {
        int mn = min.multiply(BigDecimal.valueOf(100)).intValue();
        int mx = max.multiply(BigDecimal.valueOf(100)).intValue();
        if (mx < mn) {
            int t = mx;
            mx = mn;
            mn = t;
        }
        int val = ThreadLocalRandom.current().nextInt(mn, mx + 1);
        return BigDecimal.valueOf(val).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private void mustUid(Integer uid) {
        if (uid == null || uid <= 0) {
            throw new RuntimeException("未登录");
        }
    }

    private int pos(Integer v, int dft) {
        if (v == null || v <= 0) {
            return dft;
        }
        return v;
    }

    private int clamp(Integer v, int dft, int min, int max) {
        int num = v == null ? dft : v;
        if (num < min) {
            return min;
        }
        return Math.min(num, max);
    }

    private long toLong(Object v) {
        if (v == null) {
            return 0L;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (Exception ignore) {
            return 0L;
        }
    }

    private String txt(Object... values) {
        for (Object value : values) {
            if (value == null) {
                continue;
            }
            String text = String.valueOf(value).trim();
            if (StringUtils.hasText(text)) {
                return text;
            }
        }
        return "";
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private String dt(LocalDateTime time) {
        return time.format(DT);
    }

    private LocalDate monthBase(String ym, LocalDate dft) {
        String raw = txt(ym);
        if (!StringUtils.hasText(raw)) {
            return dft;
        }
        try {
            return LocalDate.parse(raw + "-01", DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (Exception ignore) {
            return dft;
        }
    }

    private double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private double round4(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }

    private boolean cfgOn(String key, boolean dft) {
        String raw = txt(gztMap.cfg(key));
        if (!StringUtils.hasText(raw)) {
            return dft;
        }
        return !OFF_FLAGS.contains(raw.toLowerCase(Locale.ROOT));
    }

    private RewardRange resolveQdRewardRange() {
        String raw = txt(gztMap.cfg("qiandao_zs"));
        if (!StringUtils.hasText(raw)) {
            return new RewardRange(DEFAULT_QD_REWARD_MIN, DEFAULT_QD_REWARD_MAX);
        }

        String cleaned = raw.replace(" ", "");
        String[] parts = cleaned.split("[-~～—–]");
        if (parts.length < 2) {
            return new RewardRange(DEFAULT_QD_REWARD_MIN, DEFAULT_QD_REWARD_MAX);
        }

        BigDecimal min = parseNonNegativeDecimal(parts[0], DEFAULT_QD_REWARD_MIN);
        BigDecimal max = parseNonNegativeDecimal(parts[1], DEFAULT_QD_REWARD_MAX);
        if (max.compareTo(min) < 0) {
            BigDecimal tmp = min;
            min = max;
            max = tmp;
        }
        return new RewardRange(min, max);
    }

    private BigDecimal parseNonNegativeDecimal(String raw, BigDecimal dft) {
        try {
            BigDecimal out = new BigDecimal(txt(raw));
            if (out.compareTo(BigDecimal.ZERO) < 0) {
                return BigDecimal.ZERO;
            }
            return out;
        } catch (Exception ignore) {
            return dft;
        }
    }

    private void recordQdAction(Integer uid, BigDecimal reward) {
        try {
            BigDecimal safeReward = nz(reward).stripTrailingZeros();
            String rewardText = safeReward.toPlainString();
            String moneyText = safeReward.compareTo(BigDecimal.ZERO) > 0 ? "+" + rewardText : rewardText;
            wangkeLogSvc.recordAction(
                    uid == null ? 0 : uid,
                    "每日签到",
                    "每日签到成功，获得奖励 " + rewardText + " 元",
                    moneyText
            );
        } catch (Exception ignore) {
        }
    }

    private record RewardRange(BigDecimal min, BigDecimal max) {
    }
}
