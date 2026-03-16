package com.qingka.minimal.controller;

import com.qingka.minimal.common.Resp;
import com.qingka.minimal.dao.UserDao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.util.StringUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class SystemManageCtl {
    private final UserDao userDao;

    public SystemManageCtl(UserDao userDao) {
        this.userDao = userDao;
    }

    @GetMapping("/api/role/list")
    public Resp<Map<String, Object>> roleList(
            @RequestParam(value = "current", required = false) Integer current,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "roleName", required = false) String roleName,
            @RequestParam(value = "roleCode", required = false) String roleCode,
            @RequestParam(value = "enabled", required = false) Boolean enabled
    ) {
        int pageCurrent = normalizeCurrent(current);
        int pageSize = normalizeSize(size);
        int offset = (pageCurrent - 1) * pageSize;

        List<Map<String, Object>> rows = userDao.listRoles(roleName, roleCode, enabled, offset, pageSize);
        long total = userDao.countRoles(roleName, roleCode, enabled);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            Integer roleId = toInt(row.get("role_id"));
            String roleKey = toStringValue(row.get("role_key"));
            item.put("roleId", roleId);
            item.put("roleName", toStringValue(row.get("role_name")));
            item.put("roleCode", roleKey);
            item.put("description", toStringValue(row.get("description")));
            item.put("enabled", toBool(row.get("enabled")));
            item.put("createTime", toStringValue(row.get("create_time")));
            records.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", records);
        data.put("current", pageCurrent);
        data.put("size", pageSize);
        data.put("total", total);
        return Resp.success(data);
    }

    @GetMapping("/api/user/list")
    public Resp<Map<String, Object>> userList(
            @RequestParam(value = "current", required = false) Integer current,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "userName", required = false) String userName,
            @RequestParam(value = "userEmail", required = false) String userEmail,
            @RequestParam(value = "status", required = false) String status
    ) {
        int pageCurrent = normalizeCurrent(current);
        int pageSize = normalizeSize(size);
        int offset = (pageCurrent - 1) * pageSize;

        List<Map<String, Object>> rows = userDao.listUsers(userName, userEmail, status, offset, pageSize);
        long total = userDao.countUsers(userName, userEmail, status);

        List<Map<String, Object>> records = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Integer uid = toInt(row.get("uid"));
            String account = toStringValue(row.get("user"));
            String nickName = toStringValue(row.get("name"));
            String userEmailValue = toStringValue(row.get("email"));
            String qq = toStringValue(row.get("qq"));
            String active = toStringValue(row.get("active"));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", uid);
            item.put("avatar", buildAvatar(account));
            item.put("status", normalizeStatus(active));
            item.put("userName", account);
            item.put("userGender", "未知");
            item.put("nickName", StringUtils.hasText(nickName) ? nickName : account);
            item.put("userPhone", qq);
            item.put("userEmail", userEmailValue);
            item.put("userRoles", userDao.findRoleKeysByUid(uid));
            item.put("createBy", "system");
            item.put("createTime", toStringValue(row.get("addtime")));
            item.put("updateBy", "system");
            item.put("updateTime", toStringValue(row.get("endtime")));
            records.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", records);
        data.put("current", pageCurrent);
        data.put("size", pageSize);
        data.put("total", total);
        return Resp.success(data);
    }

    private int normalizeCurrent(Integer current) {
        return current == null || current <= 0 ? 1 : current;
    }

    private int normalizeSize(Integer size) {
        if (size == null || size <= 0) {
            return 20;
        }
        return Math.min(size, 200);
    }

    private Integer toInt(Object value) {
        if (value == null) return 0;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignore) {
            return 0;
        }
    }

    private boolean toBool(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean b) return b;
        return "1".equals(String.valueOf(value)) || "true".equalsIgnoreCase(String.valueOf(value));
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String normalizeStatus(String active) {
        if (!StringUtils.hasText(active)) {
            return "2";
        }
        return "1".equals(active.trim()) ? "1" : "4";
    }

    private String buildAvatar(String account) {
        if (!StringUtils.hasText(account)) {
            return "";
        }
        return "http://q2.qlogo.cn/headimg_dl?dst_uin="
                + URLEncoder.encode(account, StandardCharsets.UTF_8)
                + "&spec=100";
    }
}
