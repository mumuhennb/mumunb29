package com.qingka.minimal.ybp.gzt.mapper;

import com.qingka.minimal.ybp.gzt.entity.ActEnt;
import com.qingka.minimal.ybp.gzt.entity.LogEnt;
import com.qingka.minimal.ybp.gzt.entity.OrdEnt;
import com.qingka.minimal.ybp.gzt.entity.SgEnt;
import com.qingka.minimal.ybp.gzt.entity.UsrEnt;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class GztMap {
    private final JdbcTemplate jdbcTemplate;
    private static final String ORD_BASE = "replace(trim(ifnull(o.addtime, '')), '/', '-')";
    private static final String ORD_YEAR = "substring_index(" + ORD_BASE + ", '-', 1)";
    private static final String ORD_MONTH = "substring_index(substring_index(" + ORD_BASE + ", '-', 2), '-', -1)";
    private static final String ORD_YM = "case when "
            + ORD_YEAR + " regexp '^[0-9]{4}$' and " + ORD_MONTH + " regexp '^[0-9]{1,2}$'"
            + " then concat(" + ORD_YEAR + ", '-', lpad(" + ORD_MONTH + ", 2, '0'))"
            + " else null end";
    private static final String ORD_YM_SAFE = "coalesce("
            + ORD_YM
            + ", case when left(" + ORD_BASE + ", 7) regexp '^[0-9]{4}-[0-9]{2}$' then left(" + ORD_BASE + ", 7) else null end"
            + ")";
    private static final String ORD_TIME = "coalesce("
            + "str_to_date(left(" + ORD_BASE + ", 19), '%Y-%m-%d %H:%i:%s'),"
            + "str_to_date(left(" + ORD_BASE + ", 19), '%Y-%c-%e %H:%i:%s'),"
            + "str_to_date(left(" + ORD_BASE + ", 10), '%Y-%m-%d'),"
            + "str_to_date(left(" + ORD_BASE + ", 10), '%Y-%c-%e')"
            + ")";

    public GztMap(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UsrEnt usr(Integer uid) {
        String sql = """
                select
                  uid,
                  ifnull(uuid, 0) as uuid,
                  ifnull(user, '') as user,
                  ifnull(name, '') as name,
                  ifnull(money, 0) as money,
                  cast(ifnull(nullif(zcz, ''), '0') as decimal(18,2)) as zcz,
                  ifnull(addtime, '') as addtime
                from qingka_wangke_user
                where uid = ?
                limit 1
                """;
        List<UsrEnt> list = jdbcTemplate.query(sql, (rs, rowNum) -> toUsr(rs), uid);
        return list.isEmpty() ? null : list.get(0);
    }

    public String lastQd(Integer uid) {
        String sql = "select DATE_FORMAT(`date`, '%Y-%m-%d %H:%i:%s') as qd_time from qingka_wangke_sign where uid = ? order by id desc limit 1";
        List<String> list = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("qd_time"), uid);
        return list.isEmpty() ? "" : txt(list.get(0));
    }

    public Map<String, Object> ordStat(boolean all, Integer uid, String dayStart, String dayEnd) {
        StringBuilder sql = new StringBuilder("""
                select
                  count(*) as total,
                  sum(case when __ORD_TIME__ >= ? and __ORD_TIME__ < ? then 1 else 0 end) as today,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as done
                from qingka_wangke_order o
                where 1=1
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        args.add(dayStart);
        args.add(dayEnd);
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        return jdbcTemplate.queryForMap(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> cls(boolean all, Integer uid, String start, String end, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  ifnull(nullif(o.ptname, ''), '未分类') as class_name,
                  count(*) as order_count,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) as completed_count,
                  sum(case when ifnull(o.dockstatus, '0') = '1' then 0 else 1 end) as processing_count,
                  case
                    when count(*) = 0 then 0
                    else round(sum(case when ifnull(o.dockstatus, '0') = '1' then 1 else 0 end) * 1.0 / count(*), 4)
                  end as completion_rate
                from qingka_wangke_order o
                where 1=1
                """);
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        if (StringUtils.hasText(start)) {
            sql.append(" and ").append(ORD_TIME).append(" >= ? ");
            args.add(start);
        }
        if (StringUtils.hasText(end)) {
            sql.append(" and ").append(ORD_TIME).append(" < ? ");
            args.add(end);
        }
        sql.append(" group by class_name order by order_count desc, class_name asc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<OrdEnt> bad(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  o.oid,
                  o.uid,
                  ifnull(o.ptname, '') as ptname,
                  ifnull(o.user, '') as user,
                  ifnull(o.status, '') as status,
                  ifnull(o.dockstatus, '0') as dockstatus,
                  ifnull(date_format(__ORD_TIME__, '%Y-%m-%d %H:%i:%s'), left(ifnull(o.addtime, ''), 19)) as addtime,
                  ifnull(o.fees, '0') as fees
                from qingka_wangke_order o
                where 1=1
                  and ifnull(o.dockstatus, '0') <> '1'
                """.replace("__ORD_TIME__", ORD_TIME));
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        sql.append(" order by ").append(ORD_TIME).append(" desc, o.oid desc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> toOrd(rs), args.toArray());
    }

    public List<Map<String, Object>> top(boolean all, Integer uid, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  o.uid,
                  ifnull(nullif(u.name, ''), u.user) as name,
                  ifnull(u.user, '') as user,
                  count(*) as count
                from qingka_wangke_order o
                left join qingka_wangke_user u on u.uid = o.uid
                where 1=1
                """);
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        sql.append(" group by o.uid, u.name, u.user order by count desc, o.uid asc limit ? ");
        args.add(Math.max(1, limit));
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public List<Map<String, Object>> ordTrend(boolean all, Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select
                  __ORD_YM_SAFE__ as ym,
                  count(*) as cnt
                from qingka_wangke_order o
                where 1=1
                  and __ORD_YM_SAFE__ is not null
                """.replace("__ORD_YM_SAFE__", ORD_YM_SAFE));
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        sql.append(" group by ym order by ym asc ");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public String ordLatestYm(boolean all, Integer uid) {
        StringBuilder sql = new StringBuilder("""
                select max(__ORD_YM_SAFE__)
                from qingka_wangke_order o
                where __ORD_YM_SAFE__ is not null
                """.replace("__ORD_YM_SAFE__", ORD_YM_SAFE));
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and o.uid = ? ");
            args.add(uid);
        }
        List<String> list = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> txt(rs.getString(1)), args.toArray());
        if (list.isEmpty()) {
            return "";
        }
        return txt(list.get(0));
    }

    public long userCnt(boolean all, Integer uid) {
        if (all) {
            return queryLong("select count(*) from qingka_wangke_user");
        }
        return queryLong("select count(*) from qingka_wangke_user where uuid = ?", uid);
    }

    public long active7Cnt(boolean all, Integer uid, String start) {
        if (all) {
            return queryLong("select count(*) from qingka_wangke_user where left(ifnull(addtime, ''), 19) >= ?", start);
        }
        return queryLong(
                "select count(*) from qingka_wangke_user where uuid = ? and left(ifnull(addtime, ''), 19) >= ?",
                uid,
                start
        );
    }

    public List<LogEnt> rz(boolean all, Integer uid, String type, String kw, int offset, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  l.id,
                  l.uid,
                  ifnull(l.type, '系统') as type,
                  ifnull(l.text, '-') as text,
                  DATE_FORMAT(l.addtime, '%Y-%m-%d %H:%i:%s') as addtime
                from qingka_wangke_log l
                where 1=1
                """);
        List<Object> args = new ArrayList<>();
        if (!all) {
            sql.append(" and l.uid = ? ");
            args.add(uid);
        }
        if (StringUtils.hasText(type)) {
            sql.append(" and l.type = ? ");
            args.add(type.trim());
        }
        if (StringUtils.hasText(kw)) {
            sql.append(" and (l.type like ? or l.text like ?) ");
            String like = "%" + kw.trim() + "%";
            args.add(like);
            args.add(like);
        }
        sql.append(" order by l.id desc limit ?, ? ");
        args.add(Math.max(0, offset));
        args.add(Math.max(1, limit));
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> toLog(rs), args.toArray());
    }

    public List<ActEnt> hd(int limit) {
        String sql = """
                select
                  hid,
                  ifnull(title, '') as title,
                  ifnull(type, '') as type,
                  ifnull(content, '') as content,
                  ifnull(require_value, 0) as require_value,
                  ifnull(reward, 0) as reward,
                  ifnull(start_time, '') as start_time,
                  ifnull(end_time, '') as end_time,
                  ifnull(status, '0') as status,
                  ifnull(sort, 0) as sort
                from qingka_wangke_huodongpz
                where status = '1'
                order by sort asc, hid desc
                limit ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> toAct(rs), Math.max(1, limit));
    }

    public boolean hasHdjl(Integer uid, Integer hid) {
        long cnt = queryLong("select count(*) from qingka_wangke_huodong where uid = ? and hid = ?", uid, hid);
        return cnt > 0;
    }

    public long subCnt(Integer uid) {
        return queryLong("select count(*) from qingka_wangke_user where uuid = ?", uid);
    }

    public long doneCnt(Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select count(*)
                from qingka_wangke_order o
                where o.uid = ?
                  and ifnull(o.dockstatus, '0') = '1'
                """);
        List<Object> args = new ArrayList<>();
        args.add(uid);
        if (StringUtils.hasText(start)) {
            sql.append(" and ").append(ORD_TIME).append(" >= ? ");
            args.add(start);
        }
        if (StringUtils.hasText(end)) {
            sql.append(" and ").append(ORD_TIME).append(" < ? ");
            args.add(end);
        }
        return queryLong(sql.toString(), args.toArray());
    }

    public BigDecimal feeSum(Integer uid, String start, String end) {
        StringBuilder sql = new StringBuilder("""
                select ifnull(sum(cast(ifnull(nullif(fees, ''), '0') as decimal(18,2))), 0)
                from qingka_wangke_order o
                where o.uid = ?
                  and ifnull(o.dockstatus, '0') = '1'
                """);
        List<Object> args = new ArrayList<>();
        args.add(uid);
        if (StringUtils.hasText(start)) {
            sql.append(" and ").append(ORD_TIME).append(" >= ? ");
            args.add(start);
        }
        if (StringUtils.hasText(end)) {
            sql.append(" and ").append(ORD_TIME).append(" < ? ");
            args.add(end);
        }
        BigDecimal out = jdbcTemplate.queryForObject(sql.toString(), BigDecimal.class, args.toArray());
        return out == null ? BigDecimal.ZERO : out;
    }

    public BigDecimal zcz(Integer uid) {
        String sql = "select cast(ifnull(nullif(zcz, ''), '0') as decimal(18,2)) from qingka_wangke_user where uid = ? limit 1";
        BigDecimal out = jdbcTemplate.queryForObject(sql, BigDecimal.class, uid);
        return out == null ? BigDecimal.ZERO : out;
    }

    public SgEnt todaySg(Integer uid) {
        String sql = """
                select
                  id,
                  uid,
                  DATE_FORMAT(`date`, '%Y-%m-%d %H:%i:%s') as qd_time,
                  ifnull(reward, 0) as reward
                from qingka_wangke_sign
                where uid = ?
                  and date(`date`) = curdate()
                order by id desc
                limit 1
                """;
        List<SgEnt> list = jdbcTemplate.query(sql, (rs, rowNum) -> toSg(rs), uid);
        return list.isEmpty() ? null : list.get(0);
    }

    public int insSg(Integer uid, BigDecimal reward) {
        String sql = "insert into qingka_wangke_sign(uid, `date`, reward) values (?, now(), ?)";
        return jdbcTemplate.update(sql, uid, reward);
    }

    public int addMoney(Integer uid, BigDecimal reward) {
        String sql = "update qingka_wangke_user set money = ifnull(money, 0) + ? where uid = ?";
        return jdbcTemplate.update(sql, reward, uid);
    }

    public String cfg(String key) {
        String sql = """
                SELECT COALESCE(
                  (SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),
                  (SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1)
                )
                """;
        List<String> list = jdbcTemplate.query(sql, (rs, rowNum) -> txt(rs.getString(1)), key, key);
        if (list.isEmpty()) {
            return "";
        }
        return txt(list.get(0));
    }

    public boolean hasSuperRole(Integer uid) {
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
                      and upper(trim(ifnull(r.role_key, ''))) in ('R_SUPER', 'SUPER')
                    """,
                    Long.class,
                    uid
            );
            return count != null && count > 0;
        } catch (Exception ignore) {
            return false;
        }
    }

    private UsrEnt toUsr(ResultSet rs) throws java.sql.SQLException {
        UsrEnt ent = new UsrEnt();
        ent.setUid(rs.getInt("uid"));
        ent.setUuid(rs.getInt("uuid"));
        ent.setUser(txt(rs.getString("user")));
        ent.setName(txt(rs.getString("name")));
        ent.setMoney(nz(rs.getBigDecimal("money")));
        ent.setZcz(nz(rs.getBigDecimal("zcz")));
        ent.setAddtime(txt(rs.getString("addtime")));
        return ent;
    }

    private OrdEnt toOrd(ResultSet rs) throws java.sql.SQLException {
        OrdEnt ent = new OrdEnt();
        ent.setOid(rs.getInt("oid"));
        ent.setUid(rs.getInt("uid"));
        ent.setPtname(txt(rs.getString("ptname")));
        ent.setUser(txt(rs.getString("user")));
        ent.setStatus(txt(rs.getString("status")));
        ent.setDockstatus(txt(rs.getString("dockstatus")));
        ent.setAddtime(txt(rs.getString("addtime")));
        ent.setFees(txt(rs.getString("fees")));
        return ent;
    }

    private LogEnt toLog(ResultSet rs) throws java.sql.SQLException {
        LogEnt ent = new LogEnt();
        ent.setId(rs.getInt("id"));
        ent.setUid(rs.getInt("uid"));
        ent.setType(txt(rs.getString("type")));
        ent.setText(txt(rs.getString("text")));
        ent.setAddtime(txt(rs.getString("addtime")));
        return ent;
    }

    private ActEnt toAct(ResultSet rs) throws java.sql.SQLException {
        ActEnt ent = new ActEnt();
        ent.setHid(rs.getInt("hid"));
        ent.setTitle(txt(rs.getString("title")));
        ent.setType(txt(rs.getString("type")));
        ent.setContent(txt(rs.getString("content")));
        ent.setRequireValue(nz(rs.getBigDecimal("require_value")));
        ent.setReward(nz(rs.getBigDecimal("reward")));
        ent.setStartTime(txt(rs.getString("start_time")));
        ent.setEndTime(txt(rs.getString("end_time")));
        ent.setStatus(txt(rs.getString("status")));
        ent.setSort(rs.getInt("sort"));
        return ent;
    }

    private SgEnt toSg(ResultSet rs) throws java.sql.SQLException {
        SgEnt ent = new SgEnt();
        ent.setId(rs.getInt("id"));
        ent.setUid(rs.getInt("uid"));
        ent.setDate(txt(rs.getString("qd_time")));
        ent.setReward(nz(rs.getBigDecimal("reward")));
        return ent;
    }

    private long queryLong(String sql, Object... args) {
        Long out = jdbcTemplate.queryForObject(sql, Long.class, args);
        return out == null ? 0L : out;
    }

    private String txt(String v) {
        return v == null ? "" : v.trim();
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
