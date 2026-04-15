package com.qingka.minimal.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class UserDao {
    private final JdbcTemplate jdbcTemplate;
    private final Map<String, Boolean> userColumnExistsCache = new ConcurrentHashMap<>();

    public UserDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> findByUserName(String userName) {
        String sql = "select uid, user, pass, ifnull(email, '') as email from qingka_wangke_user where user = ? limit 1";
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, userName);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    public List<String> findRoleKeysByUid(Integer uid) {
        String sql = "select r.role_key from qingka_wangke_role r join qingka_wangke_user_role ur on ur.role_id = r.id where ur.uid = ? and r.status = 1 and r.enabled = 1";
        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("role_key"), uid);
    }

    public List<Integer> findRoleIdsByUid(Integer uid) {
        String sql = "select role_id from qingka_wangke_user_role where uid = ?";
        List<Integer> roles = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getInt("role_id"), uid);
        if (roles != null && !roles.isEmpty()) {
            return roles;
        }
        Integer userRoleId = findRoleIdByKey("R_USER");
        if (userRoleId != null && userRoleId > 0) {
            return List.of(userRoleId);
        }
        return List.of();
    }

    public Map<String, Object> findDetailByUid(Integer uid) {
        String wxpushExpr = hasUserColumn("wxpush") ? "wxpush" : "NULL AS wxpush";
        String feishuKeyExpr = hasUserColumn("feishukey") ? "feishukey" : "NULL AS feishukey";
        String sql = """
                select
                  uid, uuid, user, name, money, zcz, addprice, `key` as api_key, yqm, yqprice,
                  notice, addtime, endtime, ip, active, qq, wx, wxshowdoc, tg_bot_token, tg_chat_id,
                  dd, %s, %s, kuahu, czAuth, email, user_settings
                from qingka_wangke_user
                where uid = ?
                limit 1
                """.formatted(wxpushExpr, feishuKeyExpr);
        List<Map<String, Object>> list = jdbcTemplate.queryForList(sql, uid);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    public List<Map<String, Object>> listRoles(String roleName, String roleCode, Boolean enabled, int offset, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  id as role_id,
                  role_name,
                  role_key,
                  description,
                  enabled,
                  create_time
                from qingka_wangke_role
                where 1=1
                """);
        List<Object> args = new ArrayList<>();

        if (StringUtils.hasText(roleName)) {
            sql.append(" and role_name like ?");
            args.add("%" + roleName.trim() + "%");
        }
        if (StringUtils.hasText(roleCode)) {
            sql.append(" and role_key like ?");
            args.add("%" + roleCode.trim() + "%");
        }
        if (enabled != null) {
            sql.append(" and enabled = ?");
            args.add(enabled ? 1 : 0);
        }

        sql.append(" order by id desc limit ?, ?");
        args.add(Math.max(offset, 0));
        args.add(Math.max(limit, 1));

        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public long countRoles(String roleName, String roleCode, Boolean enabled) {
        StringBuilder sql = new StringBuilder("""
                select count(1)
                from qingka_wangke_role
                where 1=1
                """);
        List<Object> args = new ArrayList<>();

        if (StringUtils.hasText(roleName)) {
            sql.append(" and role_name like ?");
            args.add("%" + roleName.trim() + "%");
        }
        if (StringUtils.hasText(roleCode)) {
            sql.append(" and role_key like ?");
            args.add("%" + roleCode.trim() + "%");
        }
        if (enabled != null) {
            sql.append(" and enabled = ?");
            args.add(enabled ? 1 : 0);
        }

        Long total = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return total == null ? 0L : total;
    }

    public List<Map<String, Object>> listUsers(String userName, String userEmail, String status, int offset, int limit) {
        StringBuilder sql = new StringBuilder("""
                select
                  uid,
                  user,
                  name,
                  active,
                  qq,
                  email,
                  addtime,
                  endtime
                from qingka_wangke_user
                where 1=1
                """);
        List<Object> args = new ArrayList<>();

        if (StringUtils.hasText(userName)) {
            sql.append(" and user like ?");
            args.add("%" + userName.trim() + "%");
        }
        if (StringUtils.hasText(userEmail)) {
            sql.append(" and email like ?");
            args.add("%" + userEmail.trim() + "%");
        }
        if (StringUtils.hasText(status)) {
            sql.append(" and active = ?");
            args.add(status.trim());
        }

        sql.append(" order by uid desc limit ?, ?");
        args.add(Math.max(offset, 0));
        args.add(Math.max(limit, 1));

        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public long countUsers(String userName, String userEmail, String status) {
        StringBuilder sql = new StringBuilder("""
                select count(1)
                from qingka_wangke_user
                where 1=1
                """);
        List<Object> args = new ArrayList<>();

        if (StringUtils.hasText(userName)) {
            sql.append(" and user like ?");
            args.add("%" + userName.trim() + "%");
        }
        if (StringUtils.hasText(userEmail)) {
            sql.append(" and email like ?");
            args.add("%" + userEmail.trim() + "%");
        }
        if (StringUtils.hasText(status)) {
            sql.append(" and active = ?");
            args.add(status.trim());
        }

        Long total = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return total == null ? 0L : total;
    }

    public long countByUser(String user) {
        Long total = jdbcTemplate.queryForObject(
                "select count(1) from qingka_wangke_user where `user` = ?",
                Long.class,
                user
        );
        return total == null ? 0L : total;
    }

    public long countByName(String name) {
        Long total = jdbcTemplate.queryForObject(
                "select count(1) from qingka_wangke_user where name = ?",
                Long.class,
                name
        );
        return total == null ? 0L : total;
    }

    public String findConfigValue(String key) {
        String sql = """
                SELECT COALESCE(
                  (SELECT `k` FROM qingka_wangke_config WHERE `v` = ? LIMIT 1),
                  (SELECT `v` FROM qingka_wangke_config WHERE `k` = ? LIMIT 1)
                )
                """;
        List<String> rows = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), key, key);
        if (rows.isEmpty()) {
            return null;
        }
        return rows.get(0);
    }

    public Map<String, Object> findByInviteCode(String inviteCode) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select uid, `user`, name, yqprice from qingka_wangke_user where yqm = ? limit 1",
                inviteCode
        );
        if (rows.isEmpty()) {
            return null;
        }
        return rows.get(0);
    }

    public long countLogByTypeAndIpSince(String type, String ip, String dayStart) {
        Long total = jdbcTemplate.queryForObject(
                "select count(1) from qingka_wangke_log where `type` = ? and ip = ? and addtime >= ?",
                Long.class,
                type,
                ip,
                dayStart
        );
        return total == null ? 0L : total;
    }

    public List<Map<String, Object>> listEmailAccounts() {
        return jdbcTemplate.queryForList(
                "select * from qingka_wangke_tzzh where status = 1 and channel_type = 'email' order by weight desc, sort asc, id asc"
        );
    }

    public void markEmailAccountSuccess(Long id, String resetDate) {
        jdbcTemplate.update(
                "update qingka_wangke_tzzh set daily_sent = ifnull(daily_sent, 0) + 1, daily_reset_date = ?, fail_streak = 0, cooldown_until = null, last_used_at = now(), last_success_at = now(), last_error = null, updated_at = now() where id = ?",
                resetDate,
                id
        );
    }

    public void markEmailAccountFail(Long id, int failStreak, String cooldownUntil, String lastError) {
        jdbcTemplate.update(
                "update qingka_wangke_tzzh set fail_streak = ?, cooldown_until = ?, last_error = ?, last_fail_at = now(), last_used_at = now(), updated_at = now() where id = ?",
                failStreak,
                cooldownUntil,
                lastError,
                id
        );
    }

    public Long insertEmailCode(String email, String code, String type, String fromEmail, String title, String addtime) {
        String sql = "insert into qingka_wangke_emails(uid,status,f,f_t,f_c,j,type,addtime) values(?,?,?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int updated = jdbcTemplate.update((PreparedStatementCreator) conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, 0);
            ps.setString(2, "1");
            ps.setString(3, fromEmail);
            ps.setString(4, title);
            ps.setString(5, code);
            ps.setString(6, email);
            ps.setString(7, type);
            ps.setString(8, addtime);
            return ps;
        }, keyHolder);
        if (updated <= 0 || keyHolder.getKey() == null) {
            return null;
        }
        return keyHolder.getKey().longValue();
    }

    public Map<String, Object> findLatestEmailCode(String email, String type) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select eid,f_c,addtime,status from qingka_wangke_emails where j = ? and type = ? order by eid desc limit 1",
                email,
                type
        );
        if (rows.isEmpty()) {
            return null;
        }
        return rows.get(0);
    }

    public int markEmailCodeUsed(Long eid) {
        return jdbcTemplate.update("update qingka_wangke_emails set status = '2' where eid = ?", eid);
    }

    public Integer insertRegisterUser(
            Integer parentUid,
            String user,
            String pass,
            String name,
            BigDecimal rate,
            String inviteCode,
            String email,
            String addtime
    ) {
        List<String> columns = new ArrayList<>();
        List<Object> values = new ArrayList<>();

        columns.add("uuid");
        values.add(parentUid);
        columns.add("`user`");
        values.add(user);
        columns.add("pass");
        values.add(pass);
        columns.add("name");
        values.add(name);
        columns.add("addprice");
        values.add(rate);
        columns.add("yqprice");
        values.add(rate);
        columns.add("addtime");
        values.add(addtime);
        columns.add("qq");
        values.add(user);
        columns.add("wx");
        values.add("");
        columns.add("active");
        values.add("1");
        columns.add("yqm");
        values.add(inviteCode);
        columns.add("money");
        values.add(BigDecimal.ZERO);
        columns.add("zcz");
        values.add(BigDecimal.ZERO);
        columns.add("dd");
        values.add(0);
        if (hasUserColumn("wxpush")) {
            columns.add("wxpush");
            values.add("");
        }
        columns.add("kuahu");
        values.add("0");
        columns.add("`key`");
        values.add("0");
        columns.add("email");
        values.add(email);
        columns.add("`czAuth`");
        values.add("0");

        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                placeholders.append(",");
            }
            placeholders.append("?");
        }

        String sql = "insert into qingka_wangke_user(" + String.join(",", columns) + ") values(" + placeholders + ")";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        int updated = jdbcTemplate.update((PreparedStatementCreator) conn -> {
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < values.size(); i++) {
                ps.setObject(i + 1, values.get(i));
            }
            return ps;
        }, keyHolder);
        if (updated <= 0 || keyHolder.getKey() == null) {
            return null;
        }
        return keyHolder.getKey().intValue();
    }

    public long countInviteCode(String inviteCode) {
        Long total = jdbcTemplate.queryForObject(
                "select count(1) from qingka_wangke_user where yqm = ?",
                Long.class,
                inviteCode
        );
        return total == null ? 0L : total;
    }

    public int updatePasswordByUser(String user, String pass) {
        return jdbcTemplate.update(
                "update qingka_wangke_user set pass = ? where `user` = ? limit 1",
                pass,
                user
        );
    }

    public int updatePasswordByUid(Integer uid, String pass) {
        return jdbcTemplate.update(
                "update qingka_wangke_user set pass = ? where uid = ? limit 1",
                pass,
                uid
        );
    }

    private boolean hasUserColumn(String columnName) {
        if (!StringUtils.hasText(columnName)) {
            return false;
        }
        return userColumnExistsCache.computeIfAbsent(columnName, key -> {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "show columns from qingka_wangke_user like ?",
                    key
            );
            return rows != null && !rows.isEmpty();
        });
    }

    private Integer findRoleIdByKey(String roleKey) {
        if (!StringUtils.hasText(roleKey)) {
            return null;
        }
        try {
            List<Integer> rows = jdbcTemplate.query(
                    "select id from qingka_wangke_role where role_key = ? limit 1",
                    (rs, rowNum) -> rs.getInt("id"),
                    roleKey
            );
            if (rows.isEmpty()) {
                return null;
            }
            return rows.get(0);
        } catch (Exception ignore) {
            return null;
        }
    }
}
