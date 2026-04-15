package com.qingka.minimal.controller;

import com.qingka.minimal.common.Resp;
import com.qingka.minimal.config.AuthGate;
import com.qingka.minimal.dao.UserDao;
import com.qingka.minimal.security.LoginSes;
import com.qingka.minimal.service.MenuSvc;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class MenuCtl {
    private final MenuSvc menuService;
    private final UserDao userDao;

    public MenuCtl(MenuSvc menuService, UserDao userDao) {
        this.menuService = menuService;
        this.userDao = userDao;
    }

    @GetMapping("/api/v3/system/menus")
    public Resp<List<Map<String, Object>>> menus(HttpServletRequest request) {
        LoginSes session = (LoginSes) request.getAttribute(AuthGate.LOGIN_SESSION_ATTR);
        List<Integer> roleIds = userDao.findRoleIdsByUid(session.getUserId());
        List<Map<String, Object>> data = menuService.buildMenus(session.getUserId(), roleIds, session.getRoles());
        return Resp.success(data);
    }
}

