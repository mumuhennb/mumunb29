package com.qingka.minimal.ybp.dzsw.mapper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class DzswMap {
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
    private static final String CLASS_EXPR = "coalesce(nullif(o.ptname, ''), '未分类')";
    private static final String PRODUCT_NAME_EXPR = "coalesce(nullif(o.kcname, ''), nullif(o.ptname, ''), '未知课程')";
    private static final String PRODUCT_CATEGORY_EXPR = "coalesce(nullif(o.ptname, ''), '-')";

    public DzswMap(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsUser(Integer uid) {
        if (uid == null || uid <= 0) {
            return false;
        }
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from qingka_wangke_user where uid = ?",
                Long.class,
                uid
        );
        return count != null && count > 0;
    }

    public boolean isManager(Integer uid) {
        if (uid == null || uid <= 0) {
            return false;
        }
        try {
            Long count = jdbcTemplate.queryForObject(
                    """
                    select count(1)
                    from qingka_wangke_user_role ur
                    join qingka_wangke_role r on r.id = ur.role_id
                    where ur.uid = ?
                      and r.status = 1
                      and r.enabled = 1
                      and upper(ifnull(r.role_key, '')) in ('R_SUPER', 'R_ADMIN', 'SUPER', 'ADMIN')
                    """,
                    Long.class,
                    uid
            );
            return count != null && count > 0;
        } catch (Exception ignore) {
            return false;
        }
    }

    public Map<String, Object> selectOrderAgg(
            boolean all,
            Integer uid,
            String todayStart,
            String nextDayStart,
            String yesterdayStart,
            String monthStart,
            String nextMonthStart,
            String lastMonthStart,
            String yearStart,
            String nextYearStart
    ) {
        StringBuilder sql = new StringBuilder("""
                select
                  count(*) as total_orders,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed_orders,
                  sum(case when ifnull(o.dockstatus, '0') = '0' then 1 else 0 end) as pending_orders,
                  sum(case when ifnull(o.dockstatus, '0') in ('2', '4') or ifnull(o.status, '') like '%失败%' then 1 else 0 end) as failed_orders,
                  sum(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as total_fee,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as completed_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as today_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as yesterday_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as month_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as last_month_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? and ifnull(o.dockstatus, '0') = '1' then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as year_completed_fee,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? and ifnull(o.dockstatus, '0') <> '1' then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2)) else 0 end) as year_processing_fee
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME));

        List<Object> args = new ArrayList<>();
        args.add(todayStart);
        args.add(nextDayStart);
        args.add(yesterdayStart);
        args.add(todayStart);
        args.add(monthStart);
        args.add(nextMonthStart);
        args.add(lastMonthStart);
        args.add(monthStart);
        args.add(yearStart);
        args.add(nextYearStart);
        args.add(yearStart);
        args.add(nextYearStart);
        appendUidFilter(sql, args, all, uid, "o");
        return firstRow(sql.toString(), args);
    }

    public int selectTotalProducts(boolean all, Integer uid) {
        StringBuilder sql = new StringBuilder("""
                select count(distinct __PRODUCT_NAME__) as c
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME).replace("__PRODUCT_NAME__", PRODUCT_NAME_EXPR));
        List<Object> args = new ArrayList<>();
        appendUidFilter(sql, args, all, uid, "o");
        return toInt(firstRow(sql.toString(), args).get("c"));
    }

    public int selectTotalProductsInRange(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select count(distinct __PRODUCT_NAME__) as c
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME).replace("__PRODUCT_NAME__", PRODUCT_NAME_EXPR));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return toInt(firstRow(sql.toString(), args).get("c"));
    }

    public List<Integer> selectTopProductTrend(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select count(*) as c
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by ").append(PRODUCT_NAME_EXPR).append(" order by c desc limit ? ");
        args.add(Math.max(1, limit));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        List<Integer> out = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            out.add(toInt(row.get("c")));
        }
        return out;
    }

    public Map<String, Object> selectMonthOrderStats(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  count(*) as total,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return firstRow(sql.toString(), args);
    }

    public List<Map<String, Object>> selectTopClasses(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  __CLASS_EXPR__ as name,
                  count(*) as c
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME).replace("__CLASS_EXPR__", CLASS_EXPR));
        List<Object> args = new ArrayList<>();
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by ").append(CLASS_EXPR).append(" order by c desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public int countOrders(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select count(*) as c
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return toInt(firstRow(sql.toString(), args).get("c"));
    }

    public double sumFees(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select sum(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as fee
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return toDouble(firstRow(sql.toString(), args).get("fee"));
    }

    public Map<String, Object> selectCompletionStats(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  count(*) as total,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return firstRow(sql.toString(), args);
    }

    public Map<String, Object> selectStatusStats(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  count(*) as total,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed,
                  sum(case when ifnull(o.dockstatus, '0') = '0' then 1 else 0 end) as pending,
                  sum(case when ifnull(o.dockstatus, '0') in ('2', '4') or ifnull(o.status, '') like '%失败%' then 1 else 0 end) as failed
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        return firstRow(sql.toString(), args);
    }

    public List<Map<String, Object>> selectHotCommodity(boolean all, Integer uid, String start, String end, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  __PRODUCT_NAME__ as title,
                  __PRODUCT_CATEGORY__ as subtitle,
                  count(*) as c
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME)
                .replace("__PRODUCT_NAME__", PRODUCT_NAME_EXPR)
                .replace("__PRODUCT_CATEGORY__", PRODUCT_CATEGORY_EXPR));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by ").append(PRODUCT_NAME_EXPR).append(", ").append(PRODUCT_CATEGORY_EXPR)
                .append(" order by c desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectAnnualFeeSeries(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  month(__ORD_TIME__) as mm,
                  sum(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as fee
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by mm order by mm asc ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectAnnualFeeCompare(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  month(__ORD_TIME__) as mm,
                  sum(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as total_fee,
                  sum(case when ifnull(o.dockstatus, '0') = '1'
                           then cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))
                           else 0 end) as completed_fee
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by mm order by mm asc ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectDailyCompletionSeries(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  day(__ORD_TIME__) as dd,
                  count(*) as total,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by dd order by dd asc ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectRecentLogs(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  ifnull(l.type, '') as type,
                  ifnull(l.text, '') as text,
                  date_format(__LOG_TIME__, '%Y-%m-%d %H:%i:%s') as addtime
                from qingka_wangke_log l
                where __LOG_TIME__ is not null
                """.replace("__LOG_TIME__", LOG_TIME));
        List<Object> args = new ArrayList<>();
        appendUidFilter(sql, args, all, uid, "l");
        sql.append(" order by __LOG_TIME__ desc, l.id desc limit ? ".replace("__LOG_TIME__", LOG_TIME));
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectRecentOrders(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  ifnull(o.oid, 0) as oid,
                  ifnull(o.dockstatus, '0') as dockstatus,
                  ifnull(o.status, '') as status,
                  ifnull(o.kcname, '') as kcname,
                  ifnull(o.user, '') as user,
                  ifnull(o.fees, '0') as fees,
                  date_format(__ORD_TIME__, '%Y-%m-%d %H:%i:%s') as addtime
                from qingka_wangke_order o
                where __ORD_TIME__ is not null
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" order by __ORD_TIME__ desc, o.oid desc limit ? ".replace("__ORD_TIME__", ORD_TIME));
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> selectHotProducts(boolean all, Integer uid, String start, String end, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  __PRODUCT_NAME__ as name,
                  __PRODUCT_CATEGORY__ as category,
                  avg(cast(ifnull(nullif(o.fees, ''), '0') as decimal(18,2))) as avg_price,
                  count(*) as sales_count,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed_count,
                  sum(case when ifnull(o.dockstatus, '0') <> '1' then 1 else 0 end) as processing_count
                from qingka_wangke_order o
                where __ORD_TIME__ >= ?
                  and __ORD_TIME__ < ?
                """.replace("__ORD_TIME__", ORD_TIME)
                .replace("__PRODUCT_NAME__", PRODUCT_NAME_EXPR)
                .replace("__PRODUCT_CATEGORY__", PRODUCT_CATEGORY_EXPR));
        List<Object> args = new ArrayList<>();
        args.add(start);
        args.add(end);
        appendUidFilter(sql, args, all, uid, "o");
        sql.append(" group by ").append(PRODUCT_NAME_EXPR).append(", ").append(PRODUCT_CATEGORY_EXPR)
                .append(" order by sales_count desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    private Map<String, Object> firstRow(String sql, List<Object> args) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, args.toArray());
        if (rows.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> row = rows.get(0);
        return row == null ? Map.of() : row;
    }

    private void appendUidFilter(StringBuilder sql, List<Object> args, boolean all, Integer uid, String alias) {
        if (all) {
            return;
        }
        sql.append(" and ").append(alias).append(".uid = ? ");
        args.add(uid == null ? -1 : uid);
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
}
