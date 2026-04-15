/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.fasterxml.jackson.core.type.TypeReference
 *  com.fasterxml.jackson.databind.ObjectMapper
 *  com.qingka.common.exception.BizException
 *  com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway
 *  com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGatewayRouter
 *  com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient
 *  com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils
 *  com.qingka.minimal.wkgl.ljxd.support.ProgressNormalizeUtils
 *  com.qingka.minimal.wkgl.ljxd.support.LjxdLogSvc
 *  org.springframework.jdbc.core.JdbcTemplate
 *  org.springframework.stereotype.Service
 *  org.springframework.transaction.annotation.Transactional
 */
package com.qingka.minimal.ddlb.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.common.exception.BizException;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGatewayRouter;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import com.qingka.minimal.wkgl.ljxd.support.ProgressNormalizeUtils;
import com.qingka.minimal.ddlb.service.DdlbService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DdlbServiceImpl
implements DdlbService {
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new TypeReference<List<Map<String, Object>>>(){};
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<Map<String, Object>>(){};
    private static final List<String> CLASS_SWITCH_FIELDS = List.of(
        "gaimi",
        "zanting",
        "rizhi",
        "fankui",
        "youxian",
        "qiehuanxiangmu",
        "zdyfskg",
        "zdysckg",
        "zdyscfskg",
        "shoudongjiaojuankg",
        "anquanmoshikg",
        "zhsrzkg",
        "kechengzhuanhuankg",
        "shichangxiugaikg",
        "zhouqixiugaikg",
        "yjyxuexijilukg"
    );
    private static final ThreadLocal<Boolean> MANUAL_SYNC_ACTION = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private final JdbcTemplate jdbc;
    private final GatewayHttpClient gatewayHttpClient;
    private final OrderGatewayRouter orderGatewayRouter;
    private final WangkeLogSvc wangkeLogSvc;
    private final ObjectMapper objectMapper;
    private final Map<String, Boolean> classColumnExists = new ConcurrentHashMap<String, Boolean>();
    private volatile Boolean hasRunLogTable;

    public DdlbServiceImpl(JdbcTemplate jdbcTemplate, GatewayHttpClient gatewayHttpClient, OrderGatewayRouter orderGatewayRouter, WangkeLogSvc wangkeLogSvc, ObjectMapper objectMapper) {
        this.jdbc = jdbcTemplate;
        this.gatewayHttpClient = gatewayHttpClient;
        this.orderGatewayRouter = orderGatewayRouter;
        this.wangkeLogSvc = wangkeLogSvc;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<Map<String, Object>> classOptions(Integer n) {
        this.ensureAuthenticated(n);
        return this.jdbc.queryForList("SELECT cid,name FROM qingka_wangke_class WHERE status=1 ORDER BY sort ASC, cid DESC");
    }

    @Override
    public Map<String, Object> orderList(Integer n, Map<String, Object> linkedHashMap) {
        String string;
        Long l;
        this.ensureAuthenticated(n);
        Map<String, Object> linkedHashMap2 = linkedHashMap == null ? new LinkedHashMap<String, Object>() : new LinkedHashMap<String, Object>(linkedHashMap);
        Map<String, Object> map = this.asMap(linkedHashMap2.get("cx"));
        if (map.isEmpty()) {
            map = linkedHashMap2;
        }
        int n2 = Math.max(1, this.intValue(this.firstNonNull(linkedHashMap2.get("page"), map.get("page")), 1));
        int n3 = this.intValue(map.get("limit"), 20);
        if (n3 <= 0) {
            n3 = 20;
        }
        if (n3 > 1000) {
            n3 = 1000;
        }
        int n4 = (n2 - 1) * n3;
        String string2 = this.trimToNull(this.text(map.get("qq")));
        String string3 = this.trimToNull(this.text(map.get("pass")));
        String string4 = this.trimToNull(this.text(this.firstNonNull(map.get("status"), map.get("status_text"))));
        String string5 = this.trimToNull(this.text(map.get("dock")));
        String string6 = this.trimToNull(this.text(map.get("cid")));
        String string7 = this.trimToNull(this.text(map.get("oid")));
        String string8 = this.trimToNull(this.text(map.get("uid")));
        String string9 = this.trimToNull(this.text(this.firstNonNull(map.get("id"), map.get("fenlei"))));
        String string10 = this.trimToNull(this.text(map.get("kcname")));
        String string11 = this.trimToNull(this.text(map.get("ptname")));
        String string12 = this.trimToNull(this.text(map.get("remarks")));
        String string13 = this.trimToNull(this.text(map.get("school")));
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Object> arrayList2 = new ArrayList<Object>();
        arrayList.add("1=1");
        if (!this.isAdmin(n)) {
            arrayList.add("o.uid = ?");
            arrayList2.add(n);
        }
        if (string10 != null) {
            arrayList.add("o.kcname LIKE ?");
            arrayList2.add("%" + string10 + "%");
        }
        if (string6 != null) {
            arrayList.add("o.cid = ?");
            arrayList2.add(this.intValue(string6, 0));
        }
        if (string9 != null) {
            arrayList.add("o.fenlei = ?");
            arrayList2.add(this.intValue(string9, 0));
        }
        if (string2 != null) {
            arrayList.add("o.`user` LIKE ?");
            arrayList2.add("%" + string2 + "%");
        }
        if (string7 != null) {
            arrayList.add("o.oid = ?");
            arrayList2.add(this.intValue(string7, 0));
        }
        if (string8 != null && this.isAdmin(n)) {
            arrayList.add("o.uid = ?");
            arrayList2.add(this.intValue(string8, 0));
        }
        if (string4 != null) {
            arrayList.add("o.status = ?");
            arrayList2.add(string4);
        }
        if (string5 != null) {
            arrayList.add("o.dockstatus = ?");
            arrayList2.add(string5);
        }
        if (string3 != null) {
            arrayList.add("o.`pass` LIKE ?");
            arrayList2.add("%" + string3 + "%");
        }
        if (string12 != null) {
            arrayList.add("o.remarks LIKE ?");
            arrayList2.add("%" + string12 + "%");
        }
        if (string11 != null) {
            arrayList.add("o.ptname LIKE ?");
            arrayList2.add("%" + string11 + "%");
        }
        if (string13 != null) {
            arrayList.add("o.school LIKE ?");
            arrayList2.add("%" + string13 + "%");
        }
        long l2 = (l = (Long)this.jdbc.queryForObject("SELECT COUNT(*) FROM qingka_wangke_order o" + (string = " WHERE " + String.join((CharSequence)" AND ", arrayList)), Long.class, arrayList2.toArray())) == null ? 0L : l;
        long l3 = Math.max(1L, (long)Math.ceil((double)l2 * 1.0 / (double)n3));
        ArrayList<Object> arrayList3 = new ArrayList<Object>(arrayList2);
        arrayList3.add(n4);
        arrayList3.add(n3);
        String string14 = this.buildClassSwitchSelectSql();
        List<Map<String, Object>> list = this.jdbc.queryForList("SELECT o.*,COALESCE(h.pt,'') AS pt" + string14 + " FROM qingka_wangke_order o LEFT JOIN qingka_wangke_class c ON c.cid = o.cid LEFT JOIN qingka_wangke_huoyuan h ON h.hid = o.hid" + string + " ORDER BY o.oid DESC LIMIT ?, ?", arrayList3.toArray());
        ArrayList<LinkedHashMap<String, Object>> arrayList4 = new ArrayList<LinkedHashMap<String, Object>>();
        for (Map<String, Object> map2 : list) {
            LinkedHashMap<String, Object> linkedHashMap3 = new LinkedHashMap<String, Object>(map2);
            this.normalizeOrderResult(linkedHashMap3);
            arrayList4.add(linkedHashMap3);
        }
        LinkedHashMap<String, Object> linkedHashMap4 = new LinkedHashMap<String, Object>();
        linkedHashMap4.put("code", 1);
        linkedHashMap4.put("data", arrayList4);
        linkedHashMap4.put("current_page", n2);
        linkedHashMap4.put("last_page", (int)l3);
        linkedHashMap4.put("uid", n);
        linkedHashMap4.put("count", l2);
        linkedHashMap4.put("total", l2);
        linkedHashMap4.put("pagesize", n3);
        linkedHashMap4.put("size", n3);
        return linkedHashMap4;
    }

    @Override
    @Transactional
    public Map<String, Object> statusOrder(Integer n, Map<String, Object> map) {
        this.ensureAdmin(n);
        String string = this.trimToNull(this.text(map.get("a")));
        Integer n2 = this.intOrNull(map.get("type"));
        List<Integer> list = this.normalizePositiveIds(this.mergeIdLikeList(map.get("sex"), map.get("oids"), map.get("cids")));
        if (string == null || list.isEmpty()) {
            return this.fail("\u7487\u5cf0\u539b\u95ab\u590b\u5ae8\u7481\u3220\u5d1f");
        }
        if (n2 == null || n2 != 1 && n2 != 2) {
            return this.fail("\u9359\u509b\u669f\u95bf\u6b12\ue1e4");
        }
        String string2 = n2 == 1 ? "status" : "dockstatus";
        ArrayList<Object> arrayList = new ArrayList<Object>();
        arrayList.add(string);
        arrayList.addAll(list);
        this.jdbc.update("UPDATE qingka_wangke_order SET " + string2 + "=? WHERE oid IN (" + this.placeholders(list.size()) + ")", arrayList.toArray());
        return this.ok("\u6dc7\ue1bd\u657c\u93b4\u612c\u59db");
    }

    @Override
    @Transactional
    public Map<String, Object> batchSync(Integer n, Map<String, Object> map) {
        this.ensureAdmin(n);
        List<Integer> list = this.normalizePositiveIds(this.mergeIdLikeList(map.get("sex"), map.get("oids"), map.get("cids")));
        if (list.isEmpty()) {
            return this.fail("\u7487\u5cf0\u539b\u95ab\u590b\u5ae8\u7481\u3220\u5d1f");
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET status='\u5f85\u66f4\u65b0' WHERE oid IN (" + this.placeholders(list.size()) + ")", list.toArray());
        this.recordAction(n, "批量同步进度", "批量同步入队成功，共 " + list.size() + " 条");
        return this.ok("\u6279\u91cf\u66f4\u65b0\u72b6\u6001\u5165\u961f\u6210\u529f\uff0c\u5171\u5165\u961f " + list.size() + " \u6761\uff0c\u8bf7\u8010\u5fc3\u7b49\u5f85\u72b6\u6001\u66f4\u65b0");
    }

    @Override
    @Transactional
    public Map<String, Object> batchResubmit(Integer n, Map<String, Object> map) {
        this.ensureAuthenticated(n);
        List<Integer> list = this.normalizePositiveIds(this.mergeIdLikeList(map.get("sex"), map.get("oids"), map.get("cids")));
        if (list.isEmpty()) {
            return this.fail("\u7487\u5cf0\u539b\u95ab\u590b\u5ae8\u7481\u3220\u5d1f");
        }
        int n2 = 0;
        int n3 = 0;
        for (Integer n4 : list) {
            Map<String, Object> map2 = this.resubmitOrder(n, n4);
            if (this.intValue(map2.get("code"), -1) == 1) {
                ++n2;
                continue;
            }
            ++n3;
        }
        if (n2 > 0) {
            return this.ok("\u6279\u91cf\u8865\u5237\u5165\u961f\u6210\u529f\uff0c\u6210\u529f " + n2 + " \u6761\uff0c\u5931\u8d25 " + n3 + " \u6761");
        }
        return this.fail("\u6279\u91cf\u8865\u5237\u5931\u8d25\uff0c\u5931\u8d25 " + n3 + " \u6761");
    }

    @Override
    @Transactional
    public Map<String, Object> batchDelete(Integer n, Map<String, Object> map) {
        this.ensureAdmin(n);
        List<Integer> list = this.normalizePositiveIds(this.mergeIdLikeList(map.get("sex"), map.get("oids"), map.get("cids")));
        if (list.isEmpty()) {
            return this.fail("\u7487\u5cf0\u539b\u95ab\u590b\u5ae8\u7481\u3220\u5d1f");
        }
        this.jdbc.update("DELETE FROM qingka_wangke_order WHERE oid IN (" + this.placeholders(list.size()) + ")", list.toArray());
        return this.ok("\u95ab\u590b\u5ae8\u9428\u52ee\ue179\u9357\u66de\u51e1\u93b5\u5f52\u567a\u9352\u72bb\u6ace");
    }

    @Override
    @Transactional
    public Map<String, Object> syncOrderManual(Integer n, Integer n2) {
        MANUAL_SYNC_ACTION.set(Boolean.TRUE);
        try {
            return this.syncOrder(n, n2);
        }
        finally {
            MANUAL_SYNC_ACTION.remove();
        }
    }

    @Override
    @Transactional
    public Map<String, Object> syncOrder(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        if ("ximeng".equalsIgnoreCase(this.text(map.get("hid")))) {
            return this.fail("\u5f53\u524d\u8ba2\u5355\u63a5\u53e3\u5f02\u5e38\uff0c\u8bf7\u53bb\u67e5\u8be2\u8865\u5355");
        }
        if ("99".equals(this.text(map.get("dockstatus")))) {
            if (this.shouldRecordManualSyncAction()) {
                this.recordAction(n, "同步进度", this.orderSummary(n2, map) + " 手动同步跳过：本地状态订单");
            }
            return this.ok("\u7039\u70b4\u6902\u6769\u6d98\u5bb3\u93c3\u72bb\u6e36\u93c7\u5b58\u67ca");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        OrderGateway orderGateway = this.orderGatewayRouter.resolve(this.text(map2.get("pt")));
        Map<String, Object> map3 = orderGateway.queryProgress(map2, map);
        if (!this.isSuccessCode(map3.get("code"))) {
            return this.fail(this.defaultMsg(map3, "\u935a\u5c7e\ue11e\u6fb6\u8fab\u89e6"));
        }
        Map<String, Object> map4 = this.asMap(map3.get("data"));
        if (map4.isEmpty()) {
            map4 = map3;
        }
        Map<String, Object> map5 = ProgressNormalizeUtils.normalizeForSync(map4, map);
        String string = this.text(map5.get("name"));
        String string2 = this.text(map5.get("yid"));
        String string3 = this.text(map5.get("status_text"));
        String string4 = this.text(map5.get("process"));
        String string5 = this.text(map5.get("remarks"));
        String string6 = this.text(map5.get("courseStartTime"));
        String string7 = this.text(map5.get("courseEndTime"));
        String string8 = this.text(map5.get("examStartTime"));
        String string9 = this.text(map5.get("examEndTime"));
        this.jdbc.update("UPDATE qingka_wangke_order SET `name`=?,`yid`=?,`status`=?,`courseStartTime`=?,`courseEndTime`=?,`examStartTime`=?,`examEndTime`=?,`process`=?,`remarks`=?,`uptime`=? WHERE oid=?", new Object[]{string, string2, string3, string6, string7, string8, string9, string4, string5, this.nowText(), n2});
        if (this.shouldRecordManualSyncAction()) {
            this.recordAction(n, "同步进度", this.orderSummary(n2, map) + " 手动同步成功，状态=" + string3 + "，进度=" + string4);
        }
        return this.ok("\u8ba2\u5355\u72b6\u6001\u540c\u6b65\u6210\u529f");
    }

    @Override
    @Transactional
    public Map<String, Object> resubmitOrderManual(Integer n, Integer n2) {
        return this.resubmitOrder(n, n2);
    }

    @Override
    @Transactional
    public Map<String, Object> resubmitOrder(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        this.recordAction(n, "申请补刷", this.orderSummary(n2, map) + " 提交补刷请求");
        if ("99".equals(this.text(map.get("dockstatus")))) {
            this.jdbc.update("UPDATE qingka_wangke_order SET status='\u8865\u5237\u4e2d',bsnum=CAST(IFNULL(bsnum,0) AS UNSIGNED)+1,bstime=? WHERE oid=?", new Object[]{this.nowText(), n2});
            this.recordAction(n, "申请补刷", this.orderSummary(n2, map) + " 补刷已入队");
            return this.ok("\u93b4\u612c\u59db\u9354\u72b2\u53c6\u7efe\u8de8\u25bc\u951b\u5c7e\u5e13\u95c3\u71bb\u02c9\u9352\u8702\u8151");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        OrderGateway orderGateway = this.orderGatewayRouter.resolve(this.text(map2.get("pt")));
        Map<String, Object> map3 = orderGateway.repairOrder(map2, map);
        if (!this.isSuccessCode(map3.get("code"))) {
            return this.fail(this.defaultMsg(map3, "\u741b\u30e5\u57db\u6fb6\u8fab\u89e6"));
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET status='\u8865\u5237\u4e2d',bsnum=CAST(IFNULL(bsnum,0) AS UNSIGNED)+1,bstime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        this.recordAction(n, "申请补刷", this.orderSummary(n2, map) + " 补刷成功");
        return this.ok(this.defaultMsg(map3, "\u93b4\u612c\u59db\u9354\u72b2\u53c6\u741b\u30e5\u57db\u95c3\u71b7\u57aa"));
    }

    @Override
    @Transactional
    public Map<String, Object> stopOrder(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        if (!this.canStopStatus(this.text(map.get("status")))) {
            return this.fail("\u72b6\u6001\u5fc5\u987b\u662f\u5904\u7406\u4e2d\u3001\u5e73\u65f6\u5206\u6216\u8003\u8bd5\u4e2d\u624d\u80fd\u6682\u505c");
        }
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u7481\u3220\u5d1f\u7f02\u54c4\u76af\u6d93\u5a43\u7236\u7481\u3220\u5d1f\u9359\u51e4\u7d1d\u93c3\u72b3\u7876\u934b\u6ec4\ue11b");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string2 = this.providerType(map2);
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Map<String, Object>> arrayList2 = new ArrayList<Map<String, Object>>();
        if ("axx".equals(string2) || "aixuexi".equals(string2)) {
            arrayList.add("/api/stop");
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
            linkedHashMap.put("id", string);
            linkedHashMap.put("username", this.text(map.get("user")));
            arrayList2.add(linkedHashMap);
        } else if ("xuemei".equals(string2)) {
            arrayList.add("/api.php?act=ikunStop");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else if ("benz".equals(string2)) {
            arrayList.add("/api.php?act=ztdd");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("oid", string);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else if ("skyriver".equals(string2) || "tianhe".equals(string2)) {
            arrayList.add("/api.php?act=zt");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else if ("hzw".equals(string2)) {
            arrayList.add("/api.php?act=stop");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else {
            arrayList.add("/api.php?act=ikunStop");
            arrayList.add("/api.php?act=ztdd");
            arrayList.add("/api.php?act=zt");
            arrayList.add("/api/stop");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            linkedHashMap.put("oid", string);
            arrayList2.add(linkedHashMap);
            LinkedHashMap<String, Object> linkedHashMap2 = new LinkedHashMap<String, Object>();
            linkedHashMap2.put("id", string);
            linkedHashMap2.put("username", this.text(map.get("user")));
            arrayList2.add(linkedHashMap2);
        }
        Map<String, Object> map3 = this.postFirstSuccess(map2, arrayList, arrayList2, false);
        if (!this.isProviderSuccess(map3, false)) {
            return this.fail(this.defaultMsg(map3, "\u934b\u6ec4\ue11b\u6fb6\u8fab\u89e6"));
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET status='\u591c\u95f4\u4f11\u606f\u4e2d',uptime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        this.recordAction(n, "暂停执行", this.orderSummary(n2, map) + " 暂停成功");
        return this.ok(this.defaultMsg(map3, "\u5df2\u505c\u6b62"));
    }

    @Override
    @Transactional
    public Map<String, Object> priorityOrder(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u7487\u30e8\ue179\u9357\u66df\u6e6d\u7035\u89c4\u5e34\u93b4\u612c\u59db\u951b\u5779id \u6d93\u8679\u2516\u951b\u591b\u7d1d\u93c3\u72b3\u7876\u6d7c\u6a3a\u539b\u6d93\u5a42\u5f7f");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string2 = this.providerType(map2);
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Map<String, Object>> arrayList2 = new ArrayList<Map<String, Object>>();
        if ("hzw".equals(string2)) {
            arrayList.add("/api.php?act=priority");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else {
            arrayList.add("/api.php?act=youxian");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("oid", string);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        }
        Map<String, Object> map3 = this.postFirstSuccess(map2, arrayList, arrayList2, false);
        if (!this.isProviderSuccess(map3, false)) {
            return this.fail("\u6d7c\u6a3a\u539b\u6d93\u5a42\u5f7f\u6fb6\u8fab\u89e6: " + this.defaultMsg(map3, "\u6769\u6ec5\ue06c\u6fb6\u52ed\u608a\u6fb6\u8fab\u89e6"));
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET status='\u4f18\u5148\u4e0a\u53f7\u4e2d',uptime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        this.recordAction(n, "优先处理", this.orderSummary(n2, map) + " 优先处理已提交");
        return this.ok(this.defaultMsg(map3, "\u6d7c\u6a3a\u539b\u6d93\u5a42\u5f7f\u93b4\u612c\u59db"));
    }

    @Override
    @Transactional
    public Map<String, Object> feedback(Integer n, Map<String, Object> map) {
        this.ensureAuthenticated(n);
        Integer n2 = this.intOrNull(map.get("oid"));
        String string = this.trimToNull(this.text(map.get("fankui")));
        if (n2 == null || n2 <= 0 || string == null) {
            return this.fail("\u53c2\u6570\u4e0d\u5b8c\u6574");
        }
        Map<String, Object> map2 = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map2, n);
        String string2 = this.trimToNull(this.text(map2.get("yid")));
        if (string2 == null) {
            return this.fail("\u4e0a\u6e38\u8ba2\u5355\u53f7\u4e3a\u7a7a\uff0c\u65e0\u6cd5\u63d0\u4ea4\u53cd\u9988");
        }
        Map<String, Object> map3 = this.requireHuoyuan(map2.get("hid"));
        String string3 = this.providerType(map3);
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Map<String, Object>> arrayList2 = new ArrayList<Map<String, Object>>();
        if ("benz".equals(string3)) {
            arrayList.add("/gd.php?act=gdapi_feedback");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("oid", string2);
            linkedHashMap.put("feedback", string);
            arrayList2.add(linkedHashMap);
        } else if ("hzw".equals(string3)) {
            arrayList.add("/api.php?act=submitWorkOrder");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("id", string2);
            linkedHashMap.put("type", 100);
            linkedHashMap.put("content", string);
            arrayList2.add(linkedHashMap);
        } else if ("skyriver".equals(string3) || "tianhe".equals(string3)) {
            arrayList.add("/api.php?act=feedback");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("yid", string2);
            linkedHashMap.put("question", string);
            arrayList2.add(linkedHashMap);
        } else if ("axx".equals(string3) || "aixuexi".equals(string3)) {
            arrayList.add("/api/submitWork");
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
            linkedHashMap.put("token", this.text(map3.get("pass")));
            linkedHashMap.put("type", "\u8ba2\u5355\u95ee\u9898");
            linkedHashMap.put("id", string2);
            linkedHashMap.put("content", string);
            arrayList2.add(linkedHashMap);
        } else {
            arrayList.add("/api.php?act=shouhou");
            arrayList.add("/gd.php?act=gdapi_feedback");
            arrayList.add("/api.php?act=feedback");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("oid", string2);
            linkedHashMap.put("fankui", string);
            linkedHashMap.put("feedback", string);
            linkedHashMap.put("yid", string2);
            linkedHashMap.put("question", string);
            arrayList2.add(linkedHashMap);
        }
        Map<String, Object> map4 = this.postFirstSuccess(map3, arrayList, arrayList2, false);
        if (!this.isProviderSuccess(map4, false)) {
            return this.fail(this.defaultMsg(map4, "\u9359\u5d89\ue6ed\u6fb6\u8fab\u89e6"));
        }
        this.jdbc.update("INSERT INTO qingka_wangke_gongdan(uid,region,title,content,state,addtime,oid) VALUES(?,?,?,?,?,?,?)", new Object[]{this.intValue(map2.get("uid"), n), "\u7481\u3220\u5d1f\u95c2\ue1c0\ue57d", "\u6d60\uff47\u608a\u9359\u5d89\ue6ed", string, "\u5f85\u5904\u7406", this.nowText(), n2});
        this.recordAction(n, "提交反馈", this.orderSummary(n2, map2) + " 反馈成功");
        return this.ok(this.defaultMsg(map4, "\u5df2\u53cd\u9988"));
    }

    @Override
    @Transactional
    public Map<String, Object> changePassword(Integer n, Map<String, Object> map) {
        this.ensureAuthenticated(n);
        Integer n2 = this.intOrNull(map.get("oid"));
        String string = this.trimToNull(this.text(map.get("newPwd")));
        int n3 = this.intValue(map.get("type"), 0);
        if (n2 == null || n2 <= 0 || string == null) {
            return this.fail("\u9359\u509b\u669f\u6d93\u5d85\u756c\u93c1\u8fbe\u7d30oid \u93b4?newPwd \u6d93\u8679\u2516");
        }
        Map<String, Object> map2 = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map2, n);
        if (n3 != 1) {
            return this.ok("\u786e\u5b9a\u8981\u5c06\u8d26\u53f7\u3010" + this.text(map2.get("user")) + "\u3011\u5bc6\u7801\u4fee\u6539\u4e3a\u3010" + string + "\u3011\u5417\uff1f");
        }
        String string2 = this.trimToNull(this.text(map2.get("yid")));
        if (string2 == null) {
            return this.fail("\u4e0a\u6e38\u8ba2\u5355\u53f7\u4e3a\u7a7a\uff0c\u65e0\u6cd5\u6267\u884c\u6539\u5bc6");
        }
        Map<String, Object> map3 = this.requireHuoyuan(map2.get("hid"));
        String string3 = this.providerType(map3);
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Map<String, Object>> arrayList2 = new ArrayList<Map<String, Object>>();
        if ("axx".equals(string3) || "aixuexi".equals(string3)) {
            arrayList.add("/api/update");
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
            linkedHashMap.put("id", string2);
            linkedHashMap.put("username", this.text(map2.get("user")));
            linkedHashMap.put("pass", string);
            arrayList2.add(linkedHashMap);
        } else if ("benz".equals(string3)) {
            arrayList.add("/api.php?act=xgmm");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("oid", string2);
            linkedHashMap.put("yid", string2);
            linkedHashMap.put("pwd", string);
            linkedHashMap.put("newPwd", string);
            arrayList2.add(linkedHashMap);
        } else if ("hzw".equals(string3)) {
            arrayList.add("/api.php?act=gaimi");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("id", string2);
            linkedHashMap.put("newPwd", string);
            arrayList2.add(linkedHashMap);
        } else if ("skyriver".equals(string3) || "tianhe".equals(string3)) {
            arrayList.add("/api.php?act=xgmm");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("oid", string2);
            linkedHashMap.put("newpass", string);
            arrayList2.add(linkedHashMap);
        } else {
            arrayList.add("/api.php?act=gaimi");
            arrayList.add("/api.php?act=xgmm");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map3);
            linkedHashMap.put("oid", string2);
            linkedHashMap.put("id", string2);
            linkedHashMap.put("pwd", string);
            linkedHashMap.put("newPwd", string);
            linkedHashMap.put("newpass", string);
            arrayList2.add(linkedHashMap);
        }
        Map<String, Object> map4 = this.postFirstSuccess(map3, arrayList, arrayList2, false);
        if (!this.isProviderSuccess(map4, false)) {
            return this.fail("\u6539\u5bc6\u5931\u8d25: " + this.defaultMsg(map4, "\u8fdc\u7aef\u5904\u7406\u5931\u8d25"));
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET `pass`=?,uptime=? WHERE oid=?", new Object[]{string, this.nowText(), n2});
        this.recordAction(n, "修改密码", this.orderSummary(n2, map2) + " 修改密码成功");
        return this.ok(this.defaultMsg(map4, "\u64cd\u4f5c\u6210\u529f\uff08\u672c\u5730\u5bc6\u7801\u5df2\u66f4\u65b0\uff09"));
    }

    @Override
    @Transactional
    public Map<String, Object> redock(Integer n, Integer n2) {
        this.ensureAdmin(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        Map<String, Object> map2 = this.queryOne("SELECT cid,docking,noun,getnoun,name,queryplat FROM qingka_wangke_class WHERE cid=? LIMIT 1", this.intValue(map.get("cid"), 0));
        if (map2.isEmpty()) {
            return this.fail("\u935f\u55d7\u6427\u6d93\u5d85\u74e8\u9366\ue7d2\u7d1d\u93c3\u72b3\u7876\u7035\u89c4\u5e34");
        }
        int n3 = this.intValue(map2.get("docking"), 0);
        if (n3 <= 0) {
            this.jdbc.update("UPDATE qingka_wangke_order SET hid=?,status='\u5df2\u63d0\u4ea4',dockstatus='99',uptime=? WHERE oid=?", new Object[]{0, this.nowText(), n2});
            this.recordAction(n, "对接重试", this.orderSummary(n2, map) + " 对接重试完成，切换为本地状态");
            return this.ok("\u9477\ue047\u60c0\u7481\u3220\u5d1f\u93c3\u72bb\u6e36\u7035\u89c4\u5e34");
        }
        Map<String, Object> map3 = this.requireHuoyuan(n3);
        OrderGateway orderGateway = this.orderGatewayRouter.resolve(this.text(map3.get("pt")));
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>(map);
        linkedHashMap.put("noun", this.firstNonBlank(map.get("noun"), map2.get("noun")));
        this.mergeSubmitToggleFlags(linkedHashMap);
        Map<String, Object> map4 = orderGateway.submitOrder(map3, map2, linkedHashMap);
        int n4 = this.intValue(map4.get("code"), -1);
        String string = this.defaultMsg(map4, "\u7035\u89c4\u5e34\u6fb6\u8fab\u89e6");
        if (this.isSuccessCode(map4.get("code"))) {
            String string2 = this.extractOrderId(map4);
            this.jdbc.update("UPDATE qingka_wangke_order SET hid=?,status='\u5df2\u63d0\u4ea4',dockstatus='1',yid=?,uptime=? WHERE oid=?", new Object[]{n3, string2 == null ? this.text(map.get("yid")) : string2, this.nowText(), n2});
            this.recordAction(n, "对接重试", this.orderSummary(n2, map) + " 对接重试成功");
            Map<String, Object> map5 = this.ok(string);
            map5.put("id", string2);
            return map5;
        }
        if (n4 == 3 || string.contains("\u95b2\u5d85\ue632")) {
            this.jdbc.update("UPDATE qingka_wangke_order SET dockstatus='3',uptime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        } else {
            this.jdbc.update("UPDATE qingka_wangke_order SET dockstatus='2',uptime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        }
        return this.fail(string);
    }

    @Override
    public Map<String, Object> runLog(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u7481\u3220\u5d1f\u7f02\u54c4\u76af\u6d93\u5a43\u7236\u7481\u3220\u5d1f\u9359\u51e4\u7d1d\u93c3\u72b3\u7876\u93cc\u30e8\ue1d7\u93c3\u30e5\u7e54");
        }
        String string2 = this.providerType(map2);
        ArrayList<String> arrayList = new ArrayList<String>();
        ArrayList<Map<String, Object>> arrayList2 = new ArrayList<Map<String, Object>>();
        if ("benz".equals(string2)) {
            arrayList.add("/api.php?act=getOrderLogs");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("oid", string);
            arrayList2.add(linkedHashMap);
        } else if ("hzw".equals(string2)) {
            arrayList.add("/api.php?act=cha_logwk");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        } else {
            arrayList.add("/api.php?act=cha_logwk");
            LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
            linkedHashMap.put("oid", string);
            linkedHashMap.put("id", string);
            arrayList2.add(linkedHashMap);
        }
        Map<String, Object> map3 = this.postFirstSuccess(map2, arrayList, arrayList2, true);
        if (!this.isProviderSuccess(map3, true)) {
            return this.fail(this.defaultMsg(map3, "\u93c6\u509b\u6902\u5a0c\u2103\u6e41\u93c3\u30e5\u7e54"));
        }
        List<Map<String, Object>> list = this.mapList(map3.get("data"));
        ArrayList<Map<String, Object>> arrayList3 = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> map4 : list) {
            String string3 = this.trimToNull(this.text(map4.get("text")));
            if (string3 == null) {
                string3 = this.trimToNull(this.text(map4.get("message")));
            }
            if (string3 == null) {
                String string4 = this.trimToNull(this.text(map4.get("status")));
                String string5 = this.trimToNull(this.text(map4.get("process")));
                String string6 = this.trimToNull(this.text(map4.get("remarks")));
                string3 = this.trimToNull(String.join(" ", new String[]{this.firstNonBlank(string4), this.firstNonBlank(string5), this.firstNonBlank(string6)}).trim());
            }
            if (string3 == null) continue;
            LinkedHashMap<String, Object> linkedHashMap2 = new LinkedHashMap<String, Object>();
            linkedHashMap2.put("text", this.decodeText(string3));
            arrayList3.add(linkedHashMap2);
        }
        this.saveRunLog(n2, map, arrayList3);
        this.recordAction(n, "查看网课日志", this.orderSummary(n2, map) + " 查看网课日志成功");
        LinkedHashMap<String, Object> linkedHashMap3 = new LinkedHashMap<String, Object>();
        linkedHashMap3.put("code", 0);
        linkedHashMap3.put("data", arrayList3);
        linkedHashMap3.put("msg", "success");
        return linkedHashMap3;
    }

        @Override
    public Map<String, Object> orderTrace(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("订单ID不能为空");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        List<Map<String, Object>> list;
        try {
            list = this.jdbc.queryForList(
                "SELECT id,rzid,rwbm,ddid,`status`,order_status,order_process,order_remarks,cjsj " +
                    "FROM qingka_wangke_rw_rzmx WHERE ddid=? AND `status`=1 ORDER BY id DESC LIMIT 300",
                n2
            );
        } catch (Exception ignored) {
            list = this.jdbc.queryForList(
                "SELECT id,rzid,rwbm,ddid,cjsj FROM qingka_wangke_rw_rzmx WHERE ddid=? ORDER BY id DESC LIMIT 300",
                n2
            );
        }
        ArrayList<Map<String, Object>> arrayList = new ArrayList<Map<String, Object>>();
        String string = String.join(" ", this.normalizeTraceField(map.get("school")), this.normalizeTraceField(map.get("user")), this.normalizeTraceField(map.get("pass")));
        for (Map<String, Object> map2 : list) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
            linkedHashMap.put("id", map2.get("id"));
            linkedHashMap.put("rzid", map2.get("rzid"));
            linkedHashMap.put("rwbm", this.text(map2.get("rwbm")));
            linkedHashMap.put("ddid", map2.get("ddid"));
            linkedHashMap.put("displayStatus", this.intValue(map2.get("status"), 0));
            linkedHashMap.put("account", string);
            linkedHashMap.put("status", this.normalizeTraceField(map2.get("order_status")));
            linkedHashMap.put("process", this.normalizeTraceField(map2.get("order_process")));
            linkedHashMap.put("remarks", this.normalizeTraceField(map2.get("order_remarks")));
            linkedHashMap.put("time", this.text(map2.get("cjsj")));
            arrayList.add(linkedHashMap);
        }
        Map<String, Object> map3 = this.ok("success");
        map3.put("data", arrayList);
        return map3;
    }
    @Override
    public Map<String, Object> zhsLog(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("\u7481\u3220\u5d1fID\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u7481\u3220\u5d1f\u7f02\u54c4\u76af\u6d93\u5a43\u7236\u7481\u3220\u5d1f\u9359\u51e4\u7d1d\u93c3\u72b3\u7876\u93cc\u30e8\ue1d7\u93c3\u30e5\u7e54");
        }
        String string2 = this.providerType(map2);
        ArrayList<String> arrayList = new ArrayList<String>();
        if ("hzw".equals(string2)) {
            arrayList.add("/api.php?act=cha_log");
        } else {
            arrayList.add("/api.php?act=cha_zhs_log");
            arrayList.add("/api.php?act=cha_log");
        }
        LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
        linkedHashMap.put("id", string);
        linkedHashMap.put("oid", string);
        Map<String, Object> map3 = this.postFirstSuccess(map2, arrayList, List.of(linkedHashMap), true);
        if (this.isSuccessCode(map3.get("code")) || this.intValue(map3.get("code"), -1) == 0) {
            this.recordAction(n, "查看智慧树日志", this.orderSummary(n2, map) + " 查看智慧树日志成功");
        }
        return map3;
    }

    @Override
    public Map<String, Object> yjyStudyLog(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("oid is required");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u4e0a\u6e38\u8ba2\u5355\u53f7\u4e3a\u7a7a\uff0c\u65e0\u6cd5\u67e5\u8be2\u5b66\u4e60\u8bb0\u5f55");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string2 = this.providerType(map2);
        if (!"hzw".equals(string2)) {
            return this.fail("\u5f53\u524d\u8d27\u6e90\u6682\u4e0d\u652f\u6301\u6613\u6559\u80b2\u5b66\u4e60\u8bb0\u5f55");
        }
        LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
        linkedHashMap.put("id", string);
        linkedHashMap.put("oid", string);
        Map<String, Object> map3 = this.postFirstSuccess(map2, List.of("/api.php?act=get_yjy_study_log"), List.of(linkedHashMap), true);
        if (!this.isProviderSuccess(map3, true)) {
            return this.fail(this.defaultMsg(map3, "\u67e5\u8be2\u6613\u6559\u80b2\u5b66\u4e60\u8bb0\u5f55\u5931\u8d25"));
        }
        this.recordAction(n, "鏌ョ湅鏄撴暀鑲插涔犺褰?", this.orderSummary(n2, map) + " 鏌ョ湅鏄撴暀鑲插涔犺褰曟垚鍔?");
        return map3;
    }

    @Override
    @Transactional
    public Map<String, Object> submitTicket(Integer n, Map<String, Object> map) {
        this.ensureAuthenticated(n);
        String string = this.trimToNull(this.text(map.get("title")));
        String string2 = this.trimToNull(this.text(map.get("region")));
        String string3 = this.trimToNull(this.text(map.get("content")));
        String string4 = this.trimToNull(this.text(map.get("oid")));
        if (string3 == null) {
            return this.fail("\u95c2\ue1c0\ue57d\u93bb\u5fda\u582a\u6d93\u5d88\u5158\u6d93\u8679\u2516");
        }
        if (string == null) {
            string = "\u7481\u3220\u5d1f\u5bb8\u30e5\u5d1f";
        }
        if (string2 == null) {
            string2 = "\u7481\u3220\u5d1f\u95c2\ue1c0\ue57d";
        }
        this.jdbc.update("INSERT INTO qingka_wangke_gongdan(uid,region,title,content,state,addtime,oid) VALUES(?,?,?,?,?,?,?)", new Object[]{n, string2, string, string3, "\u5f85\u5904\u7406", this.nowText(), string4});
        this.recordAction(n, "提交工单", "提交工单成功，订单ID=" + this.text(string4));
        return this.ok("\u5bb8\u30e5\u5d1f\u93bb\u612a\u6c26\u93b4\u612c\u59db");
    }

    @Override
    public Map<String, Object> getProjectOptions(Integer n, Integer n2) {
        this.ensureAuthenticated(n);
        if (n2 == null || n2 <= 0) {
            return this.fail("oid is required");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        String string = this.trimToNull(this.text(map.get("yid")));
        if (string == null) {
            return this.fail("\u4e0a\u6e38\u8ba2\u5355\u53f7\u4e3a\u7a7a\uff0c\u65e0\u6cd5\u5207\u6362\u9879\u76ee");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string2 = this.providerType(map2);
        ArrayList<Map<String, Object>> arrayList = new ArrayList<Map<String, Object>>();
        LinkedHashMap<String, Object> linkedHashMap = this.authForm(map2);
        linkedHashMap.put("id", string);
        linkedHashMap.put("oid", string);
        arrayList.add(linkedHashMap);
        if ("xuemei".equals(string2)) {
            LinkedHashMap<String, Object> linkedHashMap2 = this.authForm(map2);
            linkedHashMap2.put("id", string);
            linkedHashMap2.put("oid", string);
            arrayList.add(linkedHashMap2);
        }
        Map<String, Object> map3 = this.postFirstSuccess(map2, List.of("/api.php?act=getname"), arrayList, false);
        int n3 = this.intValue(map3.get("code"), -1);
        if (!this.isSuccessCode(map3.get("code")) && n3 != 200) {
            return this.fail(this.defaultMsg(map3, "\u83b7\u53d6\u9879\u76ee\u5217\u8868\u5931\u8d25"));
        }
        Map<String, Object> map4 = this.asMap(map3.get("data"));
        List<Map<String, Object>> list = this.mapList(map4.get("runZoneData"));
        if (list.isEmpty()) {
            list = this.mapList(map3.get("data"));
        }
        if (list.isEmpty()) {
            list = this.mapList(map3.get("runZoneData"));
        }
        ArrayList<Map<String, String>> arrayList2 = new ArrayList<Map<String, String>>();
        for (Map<String, Object> map5 : list) {
            String string3 = this.trimToNull(this.text(map5.get("value")));
            String string4 = this.trimToNull(this.text(map5.get("label")));
            if (string3 == null || string4 == null) continue;
            LinkedHashMap<String, String> linkedHashMap3 = new LinkedHashMap<String, String>();
            linkedHashMap3.put("value", string3);
            linkedHashMap3.put("label", string4);
            arrayList2.add(linkedHashMap3);
        }
        Map<String, Object> map6 = this.ok("success");
        map6.put("data", arrayList2);
        map6.put("oid", n2);
        return map6;
    }

    @Override
    @Transactional
    public Map<String, Object> switchProject(Integer n, Map<String, Object> linkedHashMap) {
        this.ensureAuthenticated(n);
        Map<String, Object> linkedHashMap2 = linkedHashMap == null ? new LinkedHashMap<String, Object>() : new LinkedHashMap<String, Object>(linkedHashMap);
        Integer n2 = this.intOrNull(linkedHashMap2.get("oid"));
        String string = this.trimToNull(this.text(linkedHashMap2.get("nameid")));
        if (n2 == null || n2 <= 0 || string == null) {
            return this.fail("oid/nameid is required");
        }
        Map<String, Object> map = this.requireOrder(n2);
        this.ensureOwnedOrAdmin(map, n);
        String string2 = this.trimToNull(this.text(map.get("yid")));
        if (string2 == null) {
            return this.fail("\u4e0a\u6e38\u8ba2\u5355\u53f7\u4e3a\u7a7a\uff0c\u65e0\u6cd5\u5207\u6362\u9879\u76ee");
        }
        Map<String, Object> map2 = this.requireHuoyuan(map.get("hid"));
        String string3 = this.providerType(map2);
        ArrayList<Map<String, Object>> arrayList = new ArrayList<Map<String, Object>>();
        LinkedHashMap<String, Object> linkedHashMap3 = this.authForm(map2);
        linkedHashMap3.put("id", string2);
        linkedHashMap3.put("oid", string2);
        linkedHashMap3.put("nameid", string);
        arrayList.add(linkedHashMap3);
        if ("xuemei".equals(string3)) {
            LinkedHashMap<String, Object> linkedHashMap4 = this.authForm(map2);
            linkedHashMap4.put("id", string2);
            linkedHashMap4.put("nameid", string);
            arrayList.add(linkedHashMap4);
        }
        Map<String, Object> map3 = this.postFirstSuccess(map2, List.of("/api.php?act=editname"), arrayList, false);
        if (!this.isProviderSuccess(map3, false)) {
            return this.fail(this.defaultMsg(map3, "\u5207\u6362\u9879\u76ee\u5931\u8d25"));
        }
        this.jdbc.update("UPDATE qingka_wangke_order SET status='\u5f85\u5904\u7406',uptime=? WHERE oid=?", new Object[]{this.nowText(), n2});
        this.recordAction(n, "切换项目", "订单[" + n2 + "] 切换项目为[" + string + "]");
        return this.ok(this.defaultMsg(map3, "\u5207\u6362\u9879\u76ee\u6210\u529f"));
    }

    private String providerType(Map<String, Object> map) {
        return this.text(map.get("pt")).trim().toLowerCase();
    }

    private LinkedHashMap<String, Object> authForm(Map<String, Object> map) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
        linkedHashMap.put("uid", this.text(map.get("user")));
        linkedHashMap.put("key", this.text(map.get("pass")));
        return linkedHashMap;
    }

    private Map<String, Object> postFirstSuccess(Map<String, Object> map, List<String> list, List<Map<String, Object>> list2, boolean bl) {
        Map<String, Object> map2 = null;
        if (list == null || list.isEmpty() || list2 == null || list2.isEmpty()) {
            return this.fail("provider request not configured");
        }
        for (String string : list) {
            for (Map<String, Object> map3 : list2) {
                Map<String, Object> map4 = this.postByPath(map, string, map3);
                if (this.isProviderSuccess(map4, bl)) {
                    return map4;
                }
                if (map2 != null) continue;
                map2 = map4;
            }
        }
        return map2 == null ? this.fail("upstream request failed") : map2;
    }

    private Map<String, Object> postByPath(Map<String, Object> map, String string, Map<String, Object> map2) {
        String string2 = OrderValueUtils.joinUrl((String)this.text(map.get("url")), (String)string);
        return this.gatewayHttpClient.postForm(string2, map2, null);
    }

    private boolean isProviderSuccess(Map<String, Object> map, boolean bl) {
        if (this.isSuccessCode(map.get("code"))) {
            return true;
        }
        return bl && this.intValue(map.get("code"), -1) == 0;
    }

    private String buildClassSwitchSelectSql() {
        StringBuilder stringBuilder = new StringBuilder();
        for (String string : CLASS_SWITCH_FIELDS) {
            if (this.hasClassColumn(string)) {
                stringBuilder.append(", COALESCE(c.").append(string).append(",0) AS ").append(string);
                continue;
            }
            stringBuilder.append(", 0 AS ").append(string);
        }
        return stringBuilder.toString();
    }

    private boolean hasClassColumn(String string2) {
        return this.classColumnExists.computeIfAbsent(string2, string -> {
            try {
                Integer n = (Integer)this.jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='qingka_wangke_class' AND column_name=?", Integer.class, new Object[]{string});
                return n != null && n > 0;
            }
            catch (Exception exception) {
                return false;
            }
        });
    }    private void recordAction(Integer uid, String type, String text) {
        String actionType = this.sanitizeMessage(type, "订单操作");
        String actionText = this.sanitizeMessage(text, "订单操作日志");
        this.wangkeLogSvc.recordAction(uid, actionType, this.safeLogText(actionText), "0");
    }private boolean shouldRecordManualSyncAction() {
        return Boolean.TRUE.equals(MANUAL_SYNC_ACTION.get());
    }    private String orderSummary(Integer oid, Map<String, Object> order) {
        if (order == null || order.isEmpty()) {
            return "\u8ba2\u5355[" + oid + "]";
        }
        return "\u8ba2\u5355[" + oid + "] \u5546\u54c1[" + this.text(order.get("ptname")) + "] \u8d26\u53f7[" + this.text(order.get("user")) + "]";
    }

    private String safeLogText(String text) {
        String clean = this.text(text).replace("\r", " ").replace("\n", " ").trim();
        if (clean.length() <= 240) {
            return clean;
        }
        return clean.substring(0, 240);
    }

    private void saveRunLog(Integer n, Map<String, Object> map, List<Map<String, Object>> list) {
        if (!this.hasRunLogTable()) {
            return;
        }
        String string = this.toJson(list);
        String string2 = this.nowText();
        Integer n2 = (Integer)this.jdbc.queryForObject("SELECT COUNT(*) FROM qingka_run_log WHERE oid=?", Integer.class, new Object[]{n});
        if (n2 != null && n2 > 0) {
            this.jdbc.update("UPDATE qingka_run_log SET user=?,pass=?,kcname=?,type='网课日志',text=?,addtime=? WHERE oid=?", new Object[]{this.text(map.get("user")), this.text(map.get("pass")), this.text(map.get("kcname")), string, string2, n});
            return;
        }
        this.jdbc.update("INSERT INTO qingka_run_log(oid,user,pass,kcname,type,text,addtime) VALUES(?,?,?,?,?,?,?)", new Object[]{n, this.text(map.get("user")), this.text(map.get("pass")), this.text(map.get("kcname")), "网课日志", string, string2});
    }
    private Map<String, Object> loadOrderSnapshot(Integer n) {
        if (n == null || n <= 0) {
            return new LinkedHashMap<String, Object>();
        }
        return this.queryOne("SELECT oid,status,process,remarks,school,`user`,`pass` FROM qingka_wangke_order WHERE oid=? LIMIT 1", n);
    }

    private String normalizeTraceField(Object object) {
        String string = this.trimToNull(this.text(object));
        return string == null ? "-" : string;
    }

    private boolean hasRunLogTable() {
        Boolean bl = this.hasRunLogTable;
        if (bl != null) {
            return bl;
        }
        boolean bl2 = false;
        try {
            Integer n = (Integer)this.jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='qingka_run_log'", Integer.class);
            bl2 = n != null && n > 0;
        }
        catch (Exception exception) {
            // empty catch block
        }
        this.hasRunLogTable = bl2;
        return bl2;
    }

    private void normalizeOrderResult(Map<String, Object> map) {
        Map<String, Object> map2 = ProgressNormalizeUtils.normalizeForSync(map, map);
        map.put("process", this.text(map2.get("process")));
        map.put("remarks", this.text(map2.get("remarks")));
        map.put("name", this.text(map2.get("name")));
    }

    private void mergeSubmitToggleFlags(Map<String, Object> map) {
        String string = this.trimToNull(this.text(map.get("detailed")));
        if (string == null) {
            return;
        }
        try {
            Map<String, Object> map2 = this.objectMapper.readValue(string, MAP_TYPE);
            String string2 = this.trimToNull(this.text(map2.get("jiaojuan")));
            String string3 = this.trimToNull(this.text(map2.get("anquan")));
            if ("true".equalsIgnoreCase(string2)) {
                map.put("jiaojuan", "true");
            }
            if ("true".equalsIgnoreCase(string3)) {
                map.put("anquan", "true");
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private String extractOrderId(Map<String, Object> map) {
        String string = this.trimToNull(this.text(map.get("id")));
        if (string != null) {
            return string;
        }
        Map<String, Object> map2 = this.asMap(map.get("data"));
        return this.trimToNull(this.text(map2.get("id")));
    }

    private boolean canStopStatus(String string) {
        String string2 = string == null ? "" : string.trim();
        return "\u5904\u7406\u4e2d".equals(string2) || "\u5e73\u65f6\u5206".equals(string2) || "\u8003\u8bd5\u4e2d".equals(string2);
    }

    private Map<String, Object> requireOrder(Integer n) {
        Map<String, Object> map = this.queryOne("SELECT * FROM qingka_wangke_order WHERE oid=? LIMIT 1", n);
        if (map.isEmpty()) {
            throw new BizException(404, "\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        return map;
    }    private void ensureOwnedOrAdmin(Map<String, Object> map, Integer n) {
        if (this.isAdmin(n)) {
            return;
        }
        int n2 = this.intValue(map.get("uid"), 0);
        if (n2 != this.intValue(n, 0)) {
            throw new BizException(403, "无权限操作该订单");
        }
    }

    private Map<String, Object> requireHuoyuan(Object object) {
        Map<String, Object> map = this.queryOne("SELECT * FROM qingka_wangke_huoyuan WHERE hid=? LIMIT 1", this.intValue(object, 0));
        if (map.isEmpty()) {
            throw new BizException(400, "\u8d27\u6e90\u4fe1\u606f\u4e0d\u5b58\u5728");
        }
        return map;
    }

    private Map<String, Object> queryOne(String string, Object ... objectArray) {
        List<Map<String, Object>> list = this.jdbc.queryForList(string, objectArray);
        if (list.isEmpty()) {
            return new LinkedHashMap<String, Object>();
        }
        return new LinkedHashMap<String, Object>(list.get(0));
    }

    private String decodeText(Object object) {
        String string = this.text(object);
        if (string.isBlank()) {
            return "";
        }
        try {
            return (String)this.objectMapper.readValue("\"" + string.replace("\"", "\\\"") + "\"", String.class);
        }
        catch (Exception exception) {
            return string;
        }
    }

    private List<Map<String, Object>> mapList(Object object) {
        if (object == null) {
            return new ArrayList<Map<String, Object>>();
        }
        if (object instanceof List) {
            List<?> list = (List<?>)object;
            ArrayList<Map<String, Object>> arrayList = new ArrayList<Map<String, Object>>();
            for (Object e : list) {
                if (!(e instanceof Map)) continue;
                Map<?, ?> map = (Map<?, ?>)e;
                LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (entry.getKey() == null) continue;
                    linkedHashMap.put(String.valueOf(entry.getKey()), entry.getValue());
                }
                arrayList.add(linkedHashMap);
            }
            return arrayList;
        }
        try {
            return this.objectMapper.readValue(String.valueOf(object), LIST_MAP_TYPE);
        }
        catch (Exception exception) {
            return new ArrayList<Map<String, Object>>();
        }
    }

    private String toJson(Object object) {
        try {
            return this.objectMapper.writeValueAsString(object);
        }
        catch (Exception exception) {
            return "[]";
        }
    }

    private List<Integer> mergeIdLikeList(Object ... objectArray) {
        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        for (Object object : objectArray) {
            arrayList.addAll(this.toIntList(object));
        }
        return arrayList;
    }

    private List<Integer> normalizePositiveIds(List<Integer> list) {
        if (list == null) {
            return new ArrayList<Integer>();
        }
        LinkedHashSet<Integer> linkedHashSet = new LinkedHashSet<Integer>();
        for (Integer n : list) {
            if (n == null || n <= 0) continue;
            linkedHashSet.add(n);
        }
        return new ArrayList<Integer>(linkedHashSet);
    }

    private List<Integer> toIntList(Object object) {
        String[] stringArray;
        if (object == null) {
            return new ArrayList<Integer>();
        }
        LinkedHashSet<Integer> linkedHashSet = new LinkedHashSet<Integer>();
        if (object instanceof Collection) {
            Collection<?> collection = (Collection<?>)object;
            for (Object e : collection) {
                Integer n = this.intOrNull(e);
                if (n == null || n <= 0) continue;
                linkedHashSet.add(n);
            }
            return new ArrayList<Integer>(linkedHashSet);
        }
        String string = String.valueOf(object).trim();
        if (string.isEmpty()) {
            return new ArrayList<Integer>();
        }
        for (String string2 : stringArray = string.split("[,\\s]+")) {
            Integer n = this.intOrNull(string2);
            if (n == null || n <= 0) continue;
            linkedHashSet.add(n);
        }
        return new ArrayList<Integer>(linkedHashSet);
    }

    private Integer intOrNull(Object object) {
        if (object == null) {
            return null;
        }
        if (object instanceof Boolean) {
            Boolean bl = (Boolean)object;
            return bl != false ? 1 : 0;
        }
        if (object instanceof Number) {
            Number number = (Number)object;
            return number.intValue();
        }
        try {
            String string = String.valueOf(object).trim();
            if (string.isEmpty()) {
                return null;
            }
            return (int)Math.round(Double.parseDouble(string));
        }
        catch (Exception exception) {
            return null;
        }
    }

    private int intValue(Object object, int n) {
        Integer n2 = this.intOrNull(object);
        return n2 == null ? n : n2;
    }

    private String text(Object object) {
        return object == null ? "" : String.valueOf(object);
    }

    private String trimToNull(String string) {
        if (string == null) {
            return null;
        }
        String string2 = string.trim();
        return string2.isEmpty() ? null : string2;
    }

    private String firstNonBlank(Object ... objectArray) {
        for (Object object : objectArray) {
            String string = this.trimToNull(this.text(object));
            if (string == null) continue;
            return string;
        }
        return "";
    }

    private Map<String, Object> asMap(Object object) {
        if (object instanceof Map) {
            Map<?, ?> map = (Map<?, ?>)object;
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) continue;
                linkedHashMap.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return linkedHashMap;
        }
        return new LinkedHashMap<String, Object>();
    }

    private String placeholders(int n) {
        if (n <= 0) {
            return "";
        }
        return String.join((CharSequence)",", Collections.nCopies(n, "?"));
    }

    private boolean isSuccessCode(Object object) {
        String string = this.text(object).trim();
        return "0".equals(string) || "1".equals(string) || "200".equals(string) || "true".equalsIgnoreCase(string);
    }    private String defaultMsg(Map<String, Object> map, String string) {
        String string2 = this.trimToNull(this.text(map.get("msg")));
        if (string2 == null) {
            string2 = this.trimToNull(this.text(map.get("message")));
        }
        return this.sanitizeMessage(string2, this.sanitizeMessage(string, "操作失败"));
    }

    private String sanitizeMessage(String message, String fallback) {
        String candidate = this.trimToNull(message);
        if (candidate == null) {
            return fallback;
        }
        if (this.hasInvalidChar(candidate)) {
            return fallback;
        }
        return candidate;
    }

    private boolean hasInvalidChar(String text) {
        if (text == null) {
            return true;
        }
        if (text.indexOf('\ufffd') >= 0) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= '\ue000' && ch <= '\uf8ff') {
                return true;
            }
        }
        return false;
    }

    private Object firstNonNull(Object ... objectArray) {
        if (objectArray == null) {
            return null;
        }
        for (Object object : objectArray) {
            if (object == null) continue;
            return object;
        }
        return null;
    }

    private String nowText() {
        return LocalDateTime.now().format(DATETIME);
    }    private Map<String, Object> ok(String string) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
        linkedHashMap.put("code", 1);
        linkedHashMap.put("msg", this.sanitizeMessage(string, "操作成功"));
        return linkedHashMap;
    }    private Map<String, Object> fail(String string) {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<String, Object>();
        linkedHashMap.put("code", -1);
        linkedHashMap.put("msg", this.sanitizeMessage(string, "操作失败"));
        return linkedHashMap;
    }private void ensureAuthenticated(Integer n) {
        if (n == null || n <= 0) {
            throw new BizException(401, "Unauthorized");
        }
    }

    private void ensureAdmin(Integer n) {
        this.ensureAuthenticated(n);
        if (!this.isAdmin(n)) {
            throw new BizException(403, "No permission");
        }
    }

    private boolean isAdmin(Integer n) {
        return n != null && n == 1;
    }
}






