package com.qingka.minimal.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class AdminRoleSupport {
  private final JdbcTemplate jdbcTemplate;

  public AdminRoleSupport(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public boolean isAdminOrSuper(Integer uid) {
    if (uid == null || uid <= 0) {
      return false;
    }
    try {
      Long count =
        jdbcTemplate.queryForObject(
          """
          SELECT COUNT(*)
          FROM qingka_wangke_user_role ur
          INNER JOIN qingka_wangke_role r ON r.id = ur.role_id
          WHERE ur.uid = ?
            AND COALESCE(r.status, 1) = 1
            AND COALESCE(r.enabled, 1) = 1
            AND UPPER(TRIM(IFNULL(r.role_key, ''))) IN ('R_SUPER', 'R_ADMIN', 'SUPER', 'ADMIN')
          """,
          Long.class,
          uid
        );
      return count != null && count > 0L;
    } catch (Exception ignore) {
      return false;
    }
  }
}
