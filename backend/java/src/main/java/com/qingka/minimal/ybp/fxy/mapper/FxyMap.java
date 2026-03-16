package com.qingka.minimal.ybp.fxy.mapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Repository
public class FxyMap {
    private static final String ORD_BASE = "replace(trim(ifnull(o.addtime, '')), '/', '-')";
    private static final String ORD_TIME = "coalesce("
            + "str_to_date(left(" + ORD_BASE + ", 19), '%Y-%m-%d %H:%i:%s'),"
            + "str_to_date(left(" + ORD_BASE + ", 19), '%Y-%c-%e %H:%i:%s'),"
            + "str_to_date(left(" + ORD_BASE + ", 10), '%Y-%m-%d'),"
            + "str_to_date(left(" + ORD_BASE + ", 10), '%Y-%c-%e')"
            + ")";
    private static final String LOG_BASE = "replace(trim(ifnull(l.addtime, '')), '/', '-')";
    private static final String LOG_TIME = "coalesce("
            + "str_to_date(left(" + LOG_BASE + ", 19), '%Y-%m-%d %H:%i:%s'),"
            + "str_to_date(left(" + LOG_BASE + ", 19), '%Y-%c-%e %H:%i:%s'),"
            + "str_to_date(left(" + LOG_BASE + ", 10), '%Y-%m-%d'),"
            + "str_to_date(left(" + LOG_BASE + ", 10), '%Y-%c-%e')"
            + ")";

    private final JdbcTemplate jdbcTemplate;

    public FxyMap(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Integer> childUids(Integer parentUid) {
        if (parentUid == null || parentUid <= 0) {
            return Collections.emptyList();
        }
        String sql = "select uid from qingka_wangke_user where uuid = ?";
        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getInt("uid"), parentUid);
    }

    public Map<String, Object> selectTodayCards(List<Integer> scopedUids, String todayStart, String nextDayStart) {
        StringBuilder sql = new StringBuilder("""
                select
                  sum(case when ifnull(l.type, '') = '查课' then 1 else 0 end) as today_check,
                  sum(case when ifnull(l.type, '') = '添加任务' then 1 else 0 end) as today_addtask
                from qingka_wangke_log l
                where __LOG_TIME__ >= ?
                  and __LOG_TIME__ < ?
                """.replace("__LOG_TIME__", LOG_TIME));

        List<Object> args = new ArrayList<>();
        args.add(todayStart);
        args.add(nextDayStart);
        appendUidFilter(sql, args, "l", scopedUids);
        return firstRow(sql, args);
    }

    public Map<String, Object> selectOrderCards(
            List<Integer> scopedUids,
            String todayStart,
            String nextDayStart,
            String weekStart,
            String nextWeekStart,
            String monthStart,
            String nextMonthStart
    ) {
        StringBuilder sql = new StringBuilder("""
                select
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then 1 else 0 end) as week_orders,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then 1 else 0 end) as month_orders,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as today_fee,
                  sum(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as total_fee,
                  count(*) as total,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME));

        List<Object> args = new ArrayList<>();
        args.add(weekStart);
        args.add(nextWeekStart);
        args.add(monthStart);
        args.add(nextMonthStart);
        args.add(todayStart);
        args.add(nextDayStart);
        appendUidFilter(sql, args, "o", scopedUids);
        return firstRow(sql, args);
    }

    public List<Map<String, Object>> selectWeekLogs(List<Integer> scopedUids, String weekStart, String nextWeekStart) {
        StringBuilder sql = new StringBuilder("""
                select
                  weekday(__LOG_TIME__) as wd,
                  sum(case when ifnull(l.type, '') = '查课' then 1 else 0 end) as ck,
                  sum(case when ifnull(l.type, '') = '添加任务' then 1 else 0 end) as ad
                from qingka_wangke_log l
                where __LOG_TIME__ >= ?
                  and __LOG_TIME__ < ?
                """.replace("__LOG_TIME__", LOG_TIME));

        List<Object> args = new ArrayList<>();
        args.add(weekStart);
        args.add(nextWeekStart);
        appendUidFilter(sql, args, "l", scopedUids);
        sql.append(" group by wd ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectMonthOrderSeries(
            List<Integer> scopedUids,
            String monthStart,
            String nextMonthStart
    ) {
        StringBuilder sql = new StringBuilder("""
                select
                  day(__ORD_TIME__) as dd,
                  count(*) as c
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));

        List<Object> args = new ArrayList<>();
        args.add(monthStart);
        args.add(nextMonthStart);
        appendUidFilter(sql, args, "o", scopedUids);
        sql.append(" group by dd ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectMonthAgentSeries(
            List<Integer> scopedUids,
            String monthStart,
            String nextMonthStart
    ) {
        StringBuilder sql = new StringBuilder("""
                select
                  day(__LOG_TIME__) as dd,
                  count(*) as c
                from qingka_wangke_log l
                where ifnull(l.type, '') in ('邀请注册', '添加商户')
                  and __LOG_TIME__ >= ?
                  and __LOG_TIME__ < ?
                """.replace("__LOG_TIME__", LOG_TIME));

        List<Object> args = new ArrayList<>();
        args.add(monthStart);
        args.add(nextMonthStart);
        appendUidFilter(sql, args, "l", scopedUids);
        sql.append(" group by dd ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectHotOrders(List<Integer> scopedUids, String startTime, int limit) {
        final String hotNameExpr = "coalesce(nullif(o.ptname, ''), concat('CID#', ifnull(o.cid, 0)))";
        StringBuilder sql = new StringBuilder("""
                select
                  t.name as name,
                  count(*) as c
                from (
                  select
                    __HOT_NAME__ as name
                  from qingka_wangke_order o
                  where __ORD_TIME__ >= ?
                """.replace("__ORD_TIME__", ORD_TIME).replace("__HOT_NAME__", hotNameExpr));

        List<Object> args = new ArrayList<>();
        args.add(startTime);
        appendUidFilter(sql, args, "o", scopedUids);
        sql.append(") t group by t.name order by c desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectCityAgg(List<Integer> scopedUids, String startTime, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  ifnull(l.city, '') as city,
                  count(*) as c
                from qingka_wangke_log l
                where __LOG_TIME__ >= ?
                  and ifnull(l.city, '') <> ''
                  and ifnull(l.city, '') <> '内网'
                """.replace("__LOG_TIME__", LOG_TIME));

        List<Object> args = new ArrayList<>();
        args.add(startTime);
        appendUidFilter(sql, args, "l", scopedUids);
        sql.append(" group by l.city order by c desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    private Map<String, Object> firstRow(StringBuilder sql, List<Object> args) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        if (rows.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> row = rows.get(0);
        return row == null ? Map.of() : row;
    }

    private void appendUidFilter(StringBuilder sql, List<Object> args, String alias, List<Integer> scopedUids) {
        if (scopedUids == null || scopedUids.isEmpty()) {
            return;
        }
        sql.append(" and ").append(alias).append(".uid in (");
        for (int i = 0; i < scopedUids.size(); i += 1) {
            if (i > 0) {
                sql.append(",");
            }
            sql.append("?");
            args.add(scopedUids.get(i));
        }
        sql.append(") ");
    }
}
