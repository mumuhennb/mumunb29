/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.fasterxml.jackson.core.type.TypeReference
 *  com.fasterxml.jackson.databind.ObjectMapper
 *  org.springframework.stereotype.Service
 *  org.springframework.transaction.annotation.Transactional
 *  org.springframework.util.DigestUtils
 */
package com.qingka.minimal.zxcz.publicshop.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.common.exception.BizException;
import com.qingka.minimal.wkgl.ljxd.dto.LegacyResult;
import com.qingka.minimal.wkgl.ljxd.dto.OrderProgressRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderRepairRequest;
import com.qingka.minimal.wkgl.ljxd.service.LjxdService;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCourseReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCoursesReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCreateReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopOrderActionReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopRepayReq;
import com.qingka.minimal.zxcz.publicshop.mapper.PublicShopMap;
import com.qingka.minimal.zxcz.publicshop.service.PublicShopSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

@Service
public class PublicShopSvcImpl
implements PublicShopSvc {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Duration HTTP_CONNECT_TIMEOUT = Duration.ofSeconds(8L);
    private static final Duration HTTP_READ_TIMEOUT = Duration.ofSeconds(10L);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<Map<String, Object>>(){};
    private static final Set<String> ALLOWED_PAY_TYPES = Set.of("wxpay", "alipay", "qqpay", "usdt");
    private static final String SHOP_TOKEN_TYPE = "shop";
    private static final String QUERY_TOKEN_TYPE = "query";
    private static final String HMAC_ALG = "HmacSHA256";
    private final PublicShopMap publicShopMap;
    private final LjxdService ljxdService;
    private final ObjectMapper objectMapper;

    public PublicShopSvcImpl(PublicShopMap publicShopMap, LjxdService ljxdService, ObjectMapper objectMapper) {
        this.publicShopMap = publicShopMap;
        this.ljxdService = ljxdService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly=true)
    public Map<String, Object> info(String code, String yqm, Integer uid, String shopToken) {
        MerchantCtx merchant = this.resolveMerchantForInfo(code, yqm, uid, shopToken, true);
        Map<String, Object> goodsPage = this.loadGoodsForPublic(merchant.uid, null, 1, 100);
        PayCfg payCfg = this.resolvePayConfig(merchant.setting);
        TokenIssueResult tokenIssue = this.issueShopToken(merchant.uid, this.txt(merchant.setting.get("yqm")));
        LinkedHashMap<String, Object> shop = new LinkedHashMap<String, Object>();
        shop.put("uid", merchant.uid);
        shop.put("yqm", this.txt(merchant.setting.get("yqm")));
        shop.put("shopName", this.blankTo(this.txt(merchant.setting.get("shop_name")), "\u5728\u7ebf\u5546\u57ce"));
        shop.put("shopNotice", this.txt(merchant.setting.get("shop_notice")));
        shop.put("template", this.toInt(merchant.setting.get("template"), 1));
        shop.put("openStatus", this.toInt(merchant.setting.get("open_status"), 1));
        shop.put("settleMode", this.normalizeSettleMode(merchant.setting.get("settle_mode")));
        shop.put("accessCode", merchant.accessCode == null ? "" : merchant.accessCode);
        shop.put("accessId", merchant.accessId == null ? 0L : merchant.accessId);
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("shop", shop);
        out.put("goods", goodsPage.get("list"));
        out.put("goodsTotal", this.toLong(goodsPage.get("total"), 0L));
        out.put("goodsPage", this.toInt(goodsPage.get("page"), 1));
        out.put("goodsSize", this.toInt(goodsPage.get("size"), 100));
        out.put("goodsHasMore", this.bool(goodsPage.get("hasMore")));
        out.put("paymentMethods", payCfg.methods);
        out.put("defaultPayMethod", payCfg.methods.isEmpty() ? "" : payCfg.methods.get(0));
        out.put("shopToken", tokenIssue.token);
        out.put("shopTokenExpireAt", tokenIssue.expireAt);
        return out;
    }

    @Override
    @Transactional(readOnly=true)
    public Map<String, Object> goods(String code, String yqm, Integer uid, String shopToken, String keyword, Integer page, Integer size) {
        MerchantCtx merchant = this.resolveMerchantForInfo(code, yqm, uid, shopToken, true);
        return this.loadGoodsForPublic(merchant.uid, keyword, page, size);
    }

    @Override
    @Transactional(readOnly=true)
    public Map<String, Object> courses(PublicShopCoursesReq req) {
        if (req == null) {
            throw new BizException(400, "\u8bf7\u6c42\u53c2\u6570\u4e0d\u80fd\u4e3a\u7a7a");
        }
        MerchantCtx merchant = this.resolveMerchantByShopTokenRequired(req.getShopToken(), true);
        Integer cid = req.getCid();
        if (cid == null || cid <= 0) {
            throw new BizException(400, "\u5546\u54c1CID\u4e0d\u80fd\u4e3a\u7a7a");
        }
        String account = this.trim(req.getAccount());
        String password = this.trim(req.getPassword());
        if (account == null || password == null) {
            throw new BizException(400, "\u8d26\u53f7\u5bc6\u7801\u4e0d\u80fd\u4e3a\u7a7a");
        }
        String school = this.trim(req.getSchool());
        String userinfo = (String)(school == null ? "" : school + " ") + account + " " + password;
        OrderQueryRequest queryRequest = new OrderQueryRequest();
        queryRequest.setCid(cid);
        queryRequest.setUserinfo(userinfo);
        LegacyResult result = this.ljxdService.queryCourses(merchant.uid, queryRequest);
        if (result == null || result.getCode() != 1) {
            throw new BizException(400, result == null ? "\u67e5\u8be2\u8bfe\u7a0b\u5931\u8d25" : this.blankTo(result.getMsg(), "\u67e5\u8be2\u8bfe\u7a0b\u5931\u8d25"));
        }
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("courses", this.normalizeCourseRows(result.getData()));
        out.put("raw", result.getData());
        out.put("msg", this.blankTo(result.getMsg(), "\u67e5\u8be2\u6210\u529f"));
        return out;
    }

    @Override
    @Transactional
    public Map<String, Object> createOrder(PublicShopCreateReq req, String clientIp, String host, String baseUrl) {
        if (req == null) {
            throw new BizException(400, "\u8bf7\u6c42\u53c2\u6570\u4e0d\u80fd\u4e3a\u7a7a");
        }
        MerchantCtx merchant = this.resolveMerchantByShopTokenRequired(req.getShopToken(), true);
        GoodsMeta goodsMeta = this.resolveGoodsMeta(merchant.uid, req.getCid());
        List<Map<String, Object>> courses = this.normalizeCourseRequest(req.getCourses());
        if (courses.isEmpty()) {
            throw new BizException(400, "\u8bf7\u9009\u62e9\u81f3\u5c11\u4e00\u95e8\u8bfe\u7a0b");
        }
        String account = this.trim(req.getAccount());
        String password = this.trim(req.getPassword());
        if (account == null || password == null) {
            throw new BizException(400, "\u8d26\u53f7\u5bc6\u7801\u4e0d\u80fd\u4e3a\u7a7a");
        }
        String school = this.trim(req.getSchool());
        if (school == null) {
            school = "\u81ea\u52a8\u8bc6\u522b";
        }
        String settleMode = this.normalizeSettleMode(merchant.setting.get("settle_mode"));
        PayCfg payCfg = this.resolvePayConfig(merchant.setting);
        String payType = this.normalizePayType(req.getPaymentMethod(), payCfg.methods);
        int count = courses.size();
        BigDecimal payAmount = goodsMeta.salePrice.multiply(BigDecimal.valueOf(count)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal costAmount = goodsMeta.costPrice.multiply(BigDecimal.valueOf(count)).setScale(2, RoundingMode.HALF_UP);
        String outTradeNo = this.outNo();
        String now = this.now();
        String payload = this.toJson(Map.of("cid", req.getCid(), "school", school, "account", account, "password", password, "courses", courses));
        int shopInserted = this.publicShopMap.update("INSERT INTO qingka_wangke_shop_order\n(merchant_uid, access_id, access_code, out_trade_no, pay_cfg_uid, settle_mode, pay_type,\n buyer_account, buyer_password, school, cid, course_name, course_count, pay_amount, cost_amount,\n final_income, status, error_msg, raw_payload, create_time, updated_at)\nVALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 'pending', '', ?, NOW(), NOW())\n", merchant.uid, merchant.accessId == null ? null : merchant.accessId, merchant.accessCode == null ? null : merchant.accessCode, outTradeNo, payCfg.cfgUid, settleMode, payType, account, password, school, req.getCid(), goodsMeta.title, count, payAmount, costAmount, payload);
        if (shopInserted <= 0) {
            throw new BizException(500, "\u521b\u5efa\u5546\u57ce\u8ba2\u5355\u5931\u8d25");
        }
        int payInserted = this.publicShopMap.update("INSERT INTO qingka_wangke_pay\n(out_trade_no, trade_no, type, uid, num, addtime, endtime, name, money, ip, domain, status, money2, payUser,\n biz_type, biz_order_no, merchant_uid, shop_access_id, shop_goods_id, pay_cfg_uid, remarks)\nVALUES (?, '', ?, ?, ?, ?, NULL, ?, ?, ?, ?, 0, '0.00', ?, 'shop', ?, ?, ?, ?, ?, 'shop_create')\n", outTradeNo, payType, merchant.uid, count, now, "\u5728\u7ebf\u5546\u57ce-" + goodsMeta.title, this.money(payAmount), this.safe(clientIp), this.safe(host), account, outTradeNo, merchant.uid, merchant.accessId == null ? null : merchant.accessId, goodsMeta.shopGoodsId == null ? null : goodsMeta.shopGoodsId, payCfg.cfgUid);
        if (payInserted <= 0) {
            throw new BizException(500, "\u521b\u5efa\u652f\u4ed8\u8ba2\u5355\u5931\u8d25");
        }
        Integer payOrderId = this.loadLatestPayOid(outTradeNo, merchant.uid);
        if (payOrderId == null || payOrderId <= 0) {
            throw new BizException(500, "\u521b\u5efa\u652f\u4ed8\u8ba2\u5355\u5931\u8d25");
        }
        this.publicShopMap.update("UPDATE qingka_wangke_shop_order SET pay_order_id = ?, updated_at = NOW() WHERE out_trade_no = ?", payOrderId, outTradeNo);
        PaySubmit submit = this.buildPaySubmit(payCfg, payType, outTradeNo, this.money(payAmount), "\u5728\u7ebf\u5546\u57ce-" + goodsMeta.title, baseUrl, host);
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("outTradeNo", outTradeNo);
        out.put("payAmount", this.money(payAmount));
        out.put("payType", payType);
        out.put("submitUrl", submit.submitUrl);
        out.put("payUrl", submit.payUrl);
        out.put("formData", submit.formData);
        TokenIssueResult queryToken = this.issueQueryToken(merchant.uid, outTradeNo);
        out.put("queryToken", queryToken.token);
        out.put("queryTokenExpireAt", queryToken.expireAt);
        return out;
    }

    @Override
    @Transactional
    public Map<String, Object> repay(PublicShopRepayReq req, String clientIp, String host, String baseUrl) {
        Map<String, Object> setting = null;
        if (req == null) {
            throw new BizException(400, "\u8bf7\u6c42\u53c2\u6570\u4e0d\u80fd\u4e3a\u7a7a");
        }
        MerchantCtx merchant = this.resolveMerchantByShopTokenRequired(req.getShopToken(), true);
        String outTradeNo = this.trim(req.getOutTradeNo());
        if (outTradeNo == null) {
            throw new BizException(400, "\u8ba2\u5355\u53f7\u4e0d\u80fd\u4e3a\u7a7a");
        }
        Map<String, Object> order = this.lockShopOrder(merchant.uid, outTradeNo);
        String status = this.lower(order.get("status"), "pending");
        if ("completed".equals(status)) {
            throw new BizException(400, "\u8ba2\u5355\u5df2\u5b8c\u6210\uff0c\u65e0\u9700\u91cd\u65b0\u652f\u4ed8");
        }
        String settleMode = this.normalizeSettleMode(order.get("settle_mode"));
        Integer payCfgUid = this.toInt(order.get("pay_cfg_uid"), 0);
        if ("merchant".equals(settleMode) && payCfgUid == merchant.uid) {
            setting = merchant.setting;
        } else {
            setting = this.loadShopSetting(payCfgUid <= 0 ? merchant.uid : payCfgUid);
            if (setting == null) {
                setting = merchant.setting;
            }
        }
        PayCfg payCfg = this.resolvePayConfig(setting);
        String payType = this.normalizePayType(req.getPaymentMethod(), payCfg.methods);
        BigDecimal payAmount = this.decimal(order.get("pay_amount"));
        if (payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(400, "\u8ba2\u5355\u91d1\u989d\u5f02\u5e38");
        }
        int inserted = this.publicShopMap.update("INSERT INTO qingka_wangke_pay\n(out_trade_no, trade_no, type, uid, num, addtime, endtime, name, money, ip, domain, status, money2, payUser,\n biz_type, biz_order_no, merchant_uid, shop_access_id, shop_goods_id, pay_cfg_uid, remarks)\nVALUES (?, '', ?, ?, ?, ?, NULL, ?, ?, ?, ?, 0, '0.00', ?, 'shop', ?, ?, ?, ?, ?, 'shop_repay')\n", outTradeNo, payType, merchant.uid, this.toInt(order.get("course_count"), 1), this.now(), "\u5728\u7ebf\u5546\u57ce-" + this.txt(order.get("course_name")), this.money(payAmount), this.safe(clientIp), this.safe(host), this.txt(order.get("buyer_account")), outTradeNo, merchant.uid, this.toLong(order.get("access_id"), 0L), null, payCfg.cfgUid);
        if (inserted <= 0) {
            throw new BizException(500, "\u91cd\u5efa\u652f\u4ed8\u8ba2\u5355\u5931\u8d25");
        }
        Integer payOrderId = this.loadLatestPayOid(outTradeNo, merchant.uid);
        if (payOrderId == null || payOrderId <= 0) {
            throw new BizException(500, "\u91cd\u5efa\u652f\u4ed8\u8ba2\u5355\u5931\u8d25");
        }
        this.publicShopMap.update("UPDATE qingka_wangke_shop_order SET pay_order_id = ?, pay_type = ?, status = 'pending', updated_at = NOW() WHERE out_trade_no = ?", payOrderId, payType, outTradeNo);
        PaySubmit submit = this.buildPaySubmit(payCfg, payType, outTradeNo, this.money(payAmount), "\u5728\u7ebf\u5546\u57ce-" + this.txt(order.get("course_name")), baseUrl, host);
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("outTradeNo", outTradeNo);
        out.put("payAmount", this.money(payAmount));
        out.put("payType", payType);
        out.put("submitUrl", submit.submitUrl);
        out.put("payUrl", submit.payUrl);
        out.put("formData", submit.formData);
        TokenIssueResult queryToken = this.issueQueryToken(merchant.uid, outTradeNo);
        out.put("queryToken", queryToken.token);
        out.put("queryTokenExpireAt", queryToken.expireAt);
        return out;
    }

    @Override
    @Transactional(readOnly=true)
    public Map<String, Object> queryOrders(String code, String yqm, Integer uid, String shopToken, String keyword, Integer page, Integer size) {
        Long totalRaw;
        MerchantCtx merchant = this.resolveMerchantByShopTokenRequired(shopToken, false);
        int safePage = Math.max(page == null ? 1 : page, 1);
        int safeSize = Math.min(Math.max(size == null ? 20 : size, 1), 50);
        int offset = (safePage - 1) * safeSize;
        String kw = this.trim(keyword);
        if (kw == null || kw.length() < 2) {
            throw new BizException(400, "\u8bf7\u8f93\u5165\u81f3\u5c11 2 \u4f4d\u5173\u952e\u5b57");
        }
        StringBuilder where = new StringBuilder(" WHERE merchant_uid = ? ");
        ArrayList<Object> args = new ArrayList<Object>();
        args.add(merchant.uid);
        String like = "%" + kw + "%";
        where.append(" AND (out_trade_no LIKE ? OR buyer_account LIKE ? OR COALESCE(course_name,'') LIKE ?) ");
        args.add(like);
        args.add(like);
        args.add(like);
        long total = (totalRaw = this.publicShopMap.queryForObject("SELECT COUNT(*) FROM qingka_wangke_shop_order " + String.valueOf(where), Long.class, args.toArray())) == null ? 0L : totalRaw;
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        if (total > 0L) {
            ArrayList<Object> pageArgs = new ArrayList<Object>(args);
            pageArgs.add(offset);
            pageArgs.add(safeSize);
            rows = this.publicShopMap.queryForList("SELECT id, out_trade_no, buyer_account, school, course_name, course_count, pay_amount,\n       settle_mode, pay_type, status, error_msg, create_time, pay_time, complete_time\nFROM qingka_wangke_shop_order\n" + String.valueOf(where) + " ORDER BY id DESC LIMIT ?, ?", pageArgs.toArray());
        }
        ArrayList<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows) {
            String outTradeNo = this.txt(row.get("out_trade_no"));
            List<Map<String, Object>> linkedOrders = this.mapLinkedOrders(this.findLinkedOrders(merchant.uid, outTradeNo));
            Map<String, Object> linkedLatest = linkedOrders.isEmpty() ? null : linkedOrders.get(0);
            String statusText = this.orderStatusText(this.lower(row.get("status"), "pending"));
            LinkedHashMap<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", this.toInt(row.get("id"), 0));
            item.put("outTradeNo", outTradeNo);
            item.put("buyerAccount", this.txt(row.get("buyer_account")));
            item.put("school", this.txt(row.get("school")));
            item.put("courseName", this.txt(row.get("course_name")));
            item.put("courseCount", this.toInt(row.get("course_count"), 1));
            item.put("payAmount", this.decimal(row.get("pay_amount")));
            item.put("settleMode", this.normalizeSettleMode(row.get("settle_mode")));
            item.put("payType", this.normalizePayType(this.txt(row.get("pay_type")), Collections.emptyList()));
            item.put("status", this.lower(row.get("status"), "pending"));
            item.put("statusText", statusText);
            item.put("errorMsg", this.txt(row.get("error_msg")));
            item.put("createTime", this.txt(row.get("create_time")));
            item.put("payTime", this.txt(row.get("pay_time")));
            item.put("completeTime", this.txt(row.get("complete_time")));
            item.put("linkedCount", linkedOrders.size());
            item.put("linkedOrders", linkedOrders);
            item.put("linkedStatus", linkedLatest == null ? "" : this.txt(linkedLatest.get("status")));
            item.put("linkedProcess", linkedLatest == null ? "" : this.txt(linkedLatest.get("process")));
            item.put("linkedRemarks", linkedLatest == null ? "" : this.txt(linkedLatest.get("remarks")));
            item.put("linkedAccount", linkedLatest == null ? "" : this.txt(linkedLatest.get("account")));
            item.put("linkedUpdateTime", linkedLatest == null ? "" : this.txt(linkedLatest.get("updateTime")));
            list.add(item);
        }
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("total", total);
        out.put("page", safePage);
        out.put("size", safeSize);
        out.put("list", list);
        return out;
    }

    @Override
    @Transactional
    public Map<String, Object> syncOrder(PublicShopOrderActionReq req) {
        throw new BizException(403, "\u6e38\u5ba2\u4e0d\u652f\u6301\u8be5\u64cd\u4f5c\uff0c\u8bf7\u767b\u5f55\u7ba1\u7406\u540e\u53f0");
    }

    @Override
    @Transactional
    public Map<String, Object> retryOrder(PublicShopOrderActionReq req) {
        throw new BizException(403, "\u6e38\u5ba2\u4e0d\u652f\u6301\u8be5\u64cd\u4f5c\uff0c\u8bf7\u767b\u5f55\u7ba1\u7406\u540e\u53f0");
    }

    @Override
    @Transactional
    public Map<String, Object> orderStatus(String code, String yqm, Integer uid, String shopToken, String queryToken, String outTradeNo) {
        String no = this.trim(outTradeNo);
        if (no == null) {
            throw new BizException(400, "\u8ba2\u5355\u53f7\u4e0d\u80fd\u4e3a\u7a7a");
        }
        Integer merchantUid = this.resolveMerchantUidForOrderStatus(shopToken, queryToken, no);
        if (merchantUid == null || merchantUid <= 0) {
            throw new BizException(401, "\u67e5\u5355\u51ed\u8bc1\u65e0\u6548\uff0c\u8bf7\u4ece\u5546\u57ce\u9875\u9762\u91cd\u8bd5");
        }
        Map<String, Object> order = this.findShopOrder(merchantUid, no, false);
        if (order == null) {
            throw new BizException(404, "\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        Map<String, Object> pay = this.findPayRow(order, false);
        this.trySyncPayment(order, pay);
        order = this.findShopOrder(merchantUid, no, false);
        pay = this.findPayRow(order, false);
        String status = this.lower(order.get("status"), "pending");
        int payStatus = pay == null ? 0 : this.toInt(pay.get("status"), 0);
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("outTradeNo", no);
        out.put("status", status);
        out.put("statusText", this.orderStatusText(status));
        out.put("paid", payStatus == 1);
        out.put("payStatus", payStatus);
        out.put("payType", this.normalizePayType(pay == null ? this.txt(order.get("pay_type")) : this.txt(pay.get("type")), Collections.emptyList()));
        out.put("payTradeNo", pay == null ? "" : this.txt(pay.get("trade_no")));
        out.put("payEndTime", pay == null ? "" : this.txt(pay.get("endtime")));
        out.put("payAmount", this.decimal(order.get("pay_amount")));
        out.put("errorMsg", this.txt(order.get("error_msg")));
        out.put("canSync", false);
        out.put("canRetry", false);
        out.put("message", "completed".equals(status) ? "\u8ba2\u5355\u5df2\u5b8c\u6210" : (payStatus == 1 ? "\u5df2\u652f\u4ed8\uff0c\u5904\u7406\u4e2d" : "\u5f85\u652f\u4ed8"));
        out.put("queryToken", this.safeIssueQueryToken(order, no));
        return out;
    }

    @Override
    @Transactional
    public String notifyCallback(Map<String, String> queryParams) {
        CallbackResult result = this.processCallback(queryParams);
        return result.ok ? "success" : "fail";
    }

    @Override
    @Transactional
    public String returnPage(Map<String, String> queryParams, String fallbackUrl) {
        Map<String, String> params = queryParams == null ? Collections.emptyMap() : queryParams;
        CallbackResult result = this.processCallback(params);
        String target = this.buildReturnTarget(result, fallbackUrl, params);
        String title = result.ok ? "\u652f\u4ed8\u7ed3\u679c" : "\u652f\u4ed8\u5931\u8d25";
        String actionText = "\u8fd4\u56de\u5546\u57ce";
        String msg = this.escapeHtml(result.message);
        return "<!DOCTYPE html>\n<html lang=\"zh-CN\">\n<head>\n  <meta charset=\"utf-8\" />\n  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\" />\n  <title>%s</title>\n  <style>\n    body{font-family:-apple-system,BlinkMacSystemFont,Segoe UI,Roboto,Helvetica,Arial,sans-serif;background:#f6f8fb;color:#111827;margin:0;padding:32px}\n    .card{max-width:560px;margin:6vh auto;background:#fff;border:1px solid #e5e7eb;border-radius:12px;padding:24px;box-shadow:0 8px 24px rgba(15,23,42,.06)}\n    h2{margin:0 0 12px;font-size:20px}\n    p{margin:0 0 18px;color:#475569;line-height:1.7}\n    a{display:inline-block;background:#2563eb;color:#fff;text-decoration:none;padding:10px 14px;border-radius:8px}\n  </style>\n</head>\n<body>\n  <div class=\"card\">\n    <h2>%s</h2>\n    <p>%s</p>\n    <a href=\"%s\">%s</a>\n  </div>\n  <script>setTimeout(function(){location.replace(%s);},900);</script>\n</body>\n</html>\n".formatted(this.escapeHtml(title), this.escapeHtml(title), msg, this.escapeHtml(target), this.escapeHtml(actionText), this.toJsString(target));
    }

    private Map<String, Object> runOrderAction(PublicShopOrderActionReq req, boolean sync) {
        if (req == null) {
            throw new BizException(400, "\u8bf7\u6c42\u53c2\u6570\u4e0d\u80fd\u4e3a\u7a7a");
        }
        MerchantCtx merchant = this.resolveMerchant(req.getCode(), req.getYqm(), req.getUid(), false);
        Integer oid = req.getOid();
        if (oid == null || oid <= 0) {
            throw new BizException(400, "\u5546\u57ce\u8ba2\u5355ID\u4e0d\u80fd\u4e3a\u7a7a");
        }
        Map<String, Object> shopOrder = this.findShopOrderById(merchant.uid, oid, true);
        if (shopOrder == null) {
            throw new BizException(404, "\u5546\u57ce\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        String outTradeNo = this.txt(shopOrder.get("out_trade_no"));
        List<Map<String, Object>> rows = this.findLinkedOrders(merchant.uid, outTradeNo);
        if (rows.isEmpty()) {
            throw new BizException(404, "\u672a\u627e\u5230\u5173\u8054\u4e1a\u52a1\u8ba2\u5355");
        }
        ArrayList<Map<String, Object>> results = new ArrayList<Map<String, Object>>();
        int successCount = 0;
        for (Map<String, Object> row : rows) {
            LegacyResult one;
            Integer innerOid = this.toInt(row.get("oid"), 0);
            if (innerOid == null || innerOid <= 0) continue;
            if (sync) {
                OrderProgressRequest request = new OrderProgressRequest();
                request.setOid(innerOid);
                one = this.ljxdService.queryProgress(merchant.uid, request);
            } else {
                OrderRepairRequest request = new OrderRepairRequest();
                request.setOid(innerOid);
                one = this.ljxdService.repairOrder(merchant.uid, request);
            }
            LinkedHashMap<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("oid", innerOid);
            item.put("code", one == null ? -1 : one.getCode());
            item.put("msg", one == null ? "\u5904\u7406\u5931\u8d25" : this.blankTo(one.getMsg(), "\u5904\u7406\u5b8c\u6210"));
            item.put("data", one == null ? null : one.getData());
            item.put("courseName", this.txt(row.get("kcname")));
            results.add(item);
            if (one == null || one.getCode() != 1) continue;
            ++successCount;
        }
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("ok", true);
        out.put("action", sync ? "sync" : "retry");
        out.put("outTradeNo", outTradeNo);
        out.put("total", rows.size());
        out.put("successCount", successCount);
        out.put("results", results);
        return out;
    }

    private CallbackResult processCallback(Map<String, String> queryParams) {
        Object message;
        BigDecimal orderAmount;
        PayCfg payCfg;
        Map<String, String> params = queryParams == null ? Collections.emptyMap() : queryParams;
        String outTradeNo = this.trim((String)params.get("out_trade_no"));
        if (outTradeNo == null) {
            return CallbackResult.fail("\u7f3a\u5c11\u8ba2\u5355\u53f7", "", "", "");
        }
        Map<String, Object> order = this.findShopOrderAny(outTradeNo, true);
        if (order == null) {
            return CallbackResult.fail("\u8ba2\u5355\u4e0d\u5b58\u5728", outTradeNo, "", "");
        }
        String queryToken = this.safeIssueQueryToken(order, outTradeNo);
        Map<String, Object> payRow = this.findPayRow(order, true);
        if (payRow == null) {
            return CallbackResult.fail("\u652f\u4ed8\u8ba2\u5355\u4e0d\u5b58\u5728", outTradeNo, "", queryToken);
        }
        try {
            payCfg = this.resolvePayConfigForOrder(order);
        }
        catch (RuntimeException ex) {
            return CallbackResult.fail("\u652f\u4ed8\u914d\u7f6e\u5f02\u5e38", outTradeNo, this.loadMerchantYqm(order), queryToken);
        }
        String sign = this.trim((String)params.get("sign"));
        if (sign == null || !this.verifySign(params, sign, payCfg.key)) {
            return CallbackResult.fail("\u9a8c\u7b7e\u5931\u8d25", outTradeNo, this.loadMerchantYqm(order), queryToken);
        }
        String tradeStatus = this.upper((String)params.get("trade_status"));
        if (!"TRADE_SUCCESS".equals(tradeStatus) && !"TRADE_FINISHED".equals(tradeStatus)) {
            return CallbackResult.fail("\u4ea4\u6613\u72b6\u6001\u672a\u6210\u529f", outTradeNo, this.loadMerchantYqm(order), queryToken);
        }
        BigDecimal paidAmount = this.decimal(params.get("money"));
        if (paidAmount.compareTo(orderAmount = this.decimal(order.get("pay_amount"))) != 0) {
            return CallbackResult.fail("\u91d1\u989d\u6821\u9a8c\u5931\u8d25", outTradeNo, this.loadMerchantYqm(order), queryToken);
        }
        String tradeNo = this.trim((String)params.get("trade_no"));
        String payType = this.normalizePayType((String)params.get("type"), Collections.emptyList());
        String now = this.now();
        this.publicShopMap.update("UPDATE qingka_wangke_pay SET status=1,endtime=?,trade_no=?,type=?,remarks='shop_notify' WHERE oid=?", now, this.safe(tradeNo), payType, this.toInt(payRow.get("oid"), 0));
        try {
            this.settlePaidOrder(order, tradeNo, payType, now);
            message = "\u652f\u4ed8\u6210\u529f\uff0c\u8ba2\u5355\u5df2\u63d0\u4ea4";
        }
        catch (BizException ex) {
            message = "\u652f\u4ed8\u6210\u529f\uff0c\u8ba2\u5355\u5904\u7406\u5931\u8d25\uff1a" + ex.getMessage();
        }
        catch (RuntimeException ex) {
            message = "\u652f\u4ed8\u6210\u529f\uff0c\u8ba2\u5355\u5904\u7406\u4e2d";
        }
        return CallbackResult.ok((String)message, outTradeNo, this.loadMerchantYqm(order), queryToken);
    }

    private void settlePaidOrder(Map<String, Object> order, String tradeNo, String payType, String now) {
        String status = this.lower(order.get("status"), "pending");
        if ("completed".equals(status)) {
            return;
        }
        if ("closed".equals(status)) {
            throw new BizException(400, "\u8ba2\u5355\u5df2\u5173\u95ed");
        }
        Integer merchantUid = this.toInt(order.get("merchant_uid"), 0);
        if (merchantUid == null || merchantUid <= 0) {
            throw new BizException(400, "\u5546\u6237\u5f02\u5e38");
        }
        BigDecimal payAmount = this.decimal(order.get("pay_amount"));
        Map<String, Object> user = this.lockUser(merchantUid);
        if (user == null) {
            this.markShopOrderFailed(this.txt(order.get("out_trade_no")), "\u5546\u6237\u4e0d\u5b58\u5728");
            throw new BizException(404, "\u5546\u6237\u4e0d\u5b58\u5728");
        }
        BigDecimal addRate = this.decimal(user.get("addprice"));
        BigDecimal costAmount = this.resolveOrderCostAmount(order, addRate);
        String settleMode = this.normalizeSettleMode(order.get("settle_mode"));
        BigDecimal finalIncome = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (costAmount.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal money = this.decimal(user.get("money"));
            if (money.compareTo(costAmount) < 0) {
                this.markShopOrderFailed(this.txt(order.get("out_trade_no")), "\u5546\u6237\u4f59\u989d\u4e0d\u8db3");
                throw new BizException(400, "\u5546\u6237\u4f59\u989d\u4e0d\u8db3");
            }
            BigDecimal next = money.subtract(costAmount).setScale(3, RoundingMode.HALF_UP);
            this.publicShopMap.update("UPDATE qingka_wangke_user SET money=? WHERE uid=?", next, merchantUid);
        }
        if ("platform".equals(settleMode)) {
            this.ensureWallet(merchantUid);
            this.publicShopMap.update("UPDATE qingka_wangke_shop_wallet\nSET withdrawable = withdrawable + ?,\n    total_income = total_income + ?,\n    updated_at = NOW()\nWHERE uid = ?\n", payAmount, payAmount, merchantUid);
            finalIncome = payAmount;
        }
        this.ensureInternalOrders(order, now);
        this.publicShopMap.update("UPDATE qingka_wangke_shop_order\nSET status='completed',\n    trade_no = ?,\n    pay_type = ?,\n    pay_time = COALESCE(pay_time, ?),\n    complete_time = ?,\n    cost_amount = ?,\n    final_income = ?,\n    error_msg = '',\n    updated_at = NOW()\nWHERE id = ?\n", this.safe(tradeNo), payType, now, now, costAmount, finalIncome, this.toInt(order.get("id"), 0));
    }

    private BigDecimal resolveOrderCostAmount(Map<String, Object> order, BigDecimal addRate) {
        Integer cid = this.toInt(order.get("cid"), 0);
        int courseCount = Math.max(this.toInt(order.get("course_count"), 1), 1);
        if (cid != null && cid > 0) {
            List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT price FROM qingka_wangke_class WHERE cid=? LIMIT 1", cid);
            if (!rows.isEmpty()) {
                BigDecimal basePrice = this.decimal(rows.get(0).get("price"));
                return this.calcCostPrice(basePrice, addRate).multiply(BigDecimal.valueOf(courseCount)).setScale(2, RoundingMode.HALF_UP);
            }
        }
        BigDecimal fallback = this.decimal(order.get("cost_amount"));
        if (fallback.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return fallback;
    }

    private void ensureInternalOrders(Map<String, Object> shopOrder, String now) {
        String password;
        String account;
        String outTradeNo = this.txt(shopOrder.get("out_trade_no"));
        Integer merchantUid = this.toInt(shopOrder.get("merchant_uid"), 0);
        if (merchantUid == null || merchantUid <= 0) {
            throw new BizException(400, "\u5546\u6237\u5f02\u5e38");
        }
        Long existed = this.publicShopMap.queryForObject("SELECT COUNT(*) FROM qingka_wangke_order WHERE uid=? AND shop_order_no=?", Long.class, merchantUid, outTradeNo);
        if (existed != null && existed > 0L) {
            return;
        }
        Map<String, Object> payload = this.parseJsonMap(this.txt(shopOrder.get("raw_payload")));
        Integer cid = this.toInt(payload.get("cid"), this.toInt(shopOrder.get("cid"), 0));
        if (cid == null || cid <= 0) {
            throw new BizException(400, "\u8bfe\u7a0b\u5e73\u53f0\u4fe1\u606f\u7f3a\u5931");
        }
        String school = this.trim(this.txt(payload.get("school")));
        if (school == null) {
            school = this.trim(this.txt(shopOrder.get("school")));
        }
        if (school == null) {
            school = "\u81ea\u52a8\u8bc6\u522b";
        }
        if ((account = this.trim(this.txt(payload.get("account")))) == null) {
            account = this.trim(this.txt(shopOrder.get("buyer_account")));
        }
        if ((password = this.trim(this.txt(payload.get("password")))) == null) {
            password = this.trim(this.txt(shopOrder.get("buyer_password")));
        }
        if (account == null || password == null) {
            throw new BizException(400, "\u8d26\u53f7\u4fe1\u606f\u7f3a\u5931");
        }
        String studentName = this.firstNonBlank(payload, List.of("name", "studentName", "realName", "xm", "xingming"));
        if (studentName == null) {
            studentName = "\u81ea\u52a8\u8bc6\u522b";
        }
        GoodsMeta goodsMeta = this.resolveGoodsMeta(merchantUid, cid);
        String platformName = this.blankTo(this.trim(this.txt(goodsMeta.classRow.get("base_name"))), goodsMeta.title);
        List<Map<String, Object>> courses = this.normalizeCourseRows(payload.get("courses"));
        if (courses.isEmpty()) {
            String courseName = this.trim(this.txt(shopOrder.get("course_name")));
            if (courseName == null) {
                throw new BizException(400, "\u8bfe\u7a0b\u4fe1\u606f\u7f3a\u5931");
            }
            LinkedHashMap<String, Object> one = new LinkedHashMap<String, Object>();
            one.put("id", courseName);
            one.put("name", courseName);
            one.put("kcjs", "");
            courses = List.of(one);
        }
        Integer accessId = this.toInt(shopOrder.get("access_id"), 0);
        for (Map<String, Object> course : courses) {
            String courseId = this.trim(this.txt(course.get("id")));
            String courseName = this.trim(this.txt(course.get("name")));
            String courseDesc = this.trim(this.txt(course.get("kcjs")));
            if (courseId == null || courseName == null) continue;
            int docking = this.toInt(goodsMeta.classRow.get("docking"), 0);
            String dockStatus = docking == 0 ? "99" : "0";
            String wuchake = this.toInt(goodsMeta.classRow.get("nocheck"), 0) == 1 ? "1" : "0";
            Object[] objectArray = new Object[49];
            objectArray[0] = merchantUid;
            objectArray[1] = cid;
            objectArray[2] = this.toInt(goodsMeta.classRow.get("fenlei"), 0);
            objectArray[3] = docking;
            objectArray[4] = "";
            objectArray[5] = this.txt(goodsMeta.classRow.get("noun"));
            objectArray[6] = platformName;
            objectArray[7] = school;
            objectArray[8] = studentName;
            objectArray[9] = account;
            objectArray[10] = password;
            objectArray[11] = "";
            objectArray[12] = courseName;
            objectArray[13] = courseId;
            objectArray[14] = "pending";
            objectArray[15] = dockStatus;
            objectArray[16] = "";
            objectArray[17] = "";
            objectArray[18] = "";
            objectArray[19] = this.money(goodsMeta.costPrice);
            objectArray[20] = now;
            objectArray[21] = now;
            objectArray[22] = "0";
            objectArray[23] = "";
            objectArray[24] = "";
            objectArray[25] = 0;
            objectArray[26] = "";
            objectArray[27] = "";
            objectArray[28] = courseDesc == null ? "" : courseDesc;
            objectArray[29] = "";
            objectArray[30] = "";
            objectArray[31] = "";
            objectArray[32] = "";
            objectArray[33] = "";
            objectArray[34] = "";
            objectArray[35] = "";
            objectArray[36] = "";
            objectArray[37] = "";
            objectArray[38] = "";
            objectArray[39] = wuchake;
            objectArray[40] = "";
            objectArray[41] = "0";
            objectArray[42] = "";
            objectArray[43] = "0";
            objectArray[44] = outTradeNo;
            objectArray[45] = 1;
            objectArray[46] = merchantUid;
            objectArray[47] = accessId == null || accessId <= 0 ? null : accessId;
            Object object = objectArray[48] = goodsMeta.shopGoodsId == null || goodsMeta.shopGoodsId <= 0L ? null : goodsMeta.shopGoodsId;
            int inserted = this.publicShopMap.update("INSERT INTO qingka_wangke_order\n(uid,cid,fenlei,hid,yid,noun,ptname,school,name,user,pass,phone,kcname,kcid,status,dockstatus,process,remarks,jindutiao,fees,\n addtime,uptime,bsnum,shichang,score,xiuxi,ip,courseStartTime,courseEndTime,examStartTime,chapterCount,unfinishedChapterCount,cookie,examEndTime,dlip,dakatime,leixing,jiaojuan,anquan,wuchake,\n pushEmail,pushEmailStatus,showdoc_push_url,pushShowdocStatus,\n shop_order_no,shop_source,shop_merchant_uid,shop_access_id,shop_goods_id)\nVALUES\n(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)\n", objectArray);
            if (inserted > 0) continue;
            throw new BizException(500, "\u521b\u5efa\u4e1a\u52a1\u8ba2\u5355\u5931\u8d25");
        }
    }

    private void trySyncPayment(Map<String, Object> order, Map<String, Object> pay) {
        if (pay == null || this.toInt(pay.get("status"), 0) == 1) {
            return;
        }
        String gatewayOrderId = this.parseGatewayTradeNo(this.txt(pay.get("trade_no")));
        if (gatewayOrderId == null) {
            return;
        }
        PayCfg payCfg = this.resolvePayConfigForOrder(order);
        String origin = this.apiOrigin(payCfg.apiUrl);
        if (origin == null) {
            return;
        }
        Map<String, Object> body = this.postGatewayJson(origin + "/api/order/status", Map.of("order_id", gatewayOrderId));
        Map<String, Object> data = this.mapObj(body.get("data"));
        int gatewayStatus = this.toInt(data.get("status"), 0);
        if (!this.isGatewayPaid(gatewayStatus, data)) {
            return;
        }
        String now = this.now();
        this.publicShopMap.update("UPDATE qingka_wangke_pay SET status=1,endtime=?,trade_no=COALESCE(NULLIF(trade_no,''),?) WHERE oid=?", now, gatewayOrderId, this.toInt(pay.get("oid"), 0));
        this.settlePaidOrder(order, gatewayOrderId, this.txt(pay.get("type")), now);
    }

    private String loadMerchantYqm(Map<String, Object> order) {
        Integer uid = this.toInt(order.get("merchant_uid"), 0);
        if (uid == null || uid <= 0) {
            return "";
        }
        Map<String, Object> setting = this.loadShopSetting(uid);
        return setting == null ? "" : this.txt(setting.get("yqm"));
    }

    private String safeIssueQueryToken(Map<String, Object> order, String outTradeNo) {
        try {
            Integer uid = this.toInt(order == null ? Integer.valueOf(0) : order.get("merchant_uid"), Integer.valueOf(0));
            if (uid == null || uid <= 0) {
                return "";
            }
            return this.issueQueryToken(uid, outTradeNo).token;
        }
        catch (RuntimeException ex) {
            return "";
        }
    }

    private void markShopOrderFailed(String outTradeNo, String errorMsg) {
        this.publicShopMap.update("UPDATE qingka_wangke_shop_order\nSET status='failed', error_msg=?, complete_time=NOW(), updated_at=NOW()\nWHERE out_trade_no=?\n", this.safe(errorMsg), outTradeNo);
    }

    private Map<String, Object> findShopOrder(Integer merchantUid, String outTradeNo, boolean forUpdate) {
        String sql = "SELECT * FROM qingka_wangke_shop_order WHERE merchant_uid=? AND out_trade_no=? LIMIT 1" + (forUpdate ? " FOR UPDATE" : "");
        List<Map<String, Object>> rows = this.publicShopMap.queryForList(sql, merchantUid, outTradeNo);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> findShopOrderAny(String outTradeNo, boolean forUpdate) {
        String sql = "SELECT * FROM qingka_wangke_shop_order WHERE out_trade_no=? LIMIT 1" + (forUpdate ? " FOR UPDATE" : "");
        List<Map<String, Object>> rows = this.publicShopMap.queryForList(sql, outTradeNo);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> findShopOrderById(Integer merchantUid, Integer id, boolean forUpdate) {
        String sql = "SELECT * FROM qingka_wangke_shop_order WHERE merchant_uid=? AND id=? LIMIT 1" + (forUpdate ? " FOR UPDATE" : "");
        List<Map<String, Object>> rows = this.publicShopMap.queryForList(sql, merchantUid, id);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> lockShopOrder(Integer merchantUid, String outTradeNo) {
        Map<String, Object> row = this.findShopOrder(merchantUid, outTradeNo, true);
        if (row == null) {
            throw new BizException(404, "\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        return row;
    }

    private Map<String, Object> findPayRow(Map<String, Object> order, boolean forUpdate) {
        String sql;
        List<Map<String, Object>> rows;
        Integer payOrderId = this.toInt(order.get("pay_order_id"), 0);
        if (payOrderId != null && payOrderId > 0 && !(rows = this.publicShopMap.queryForList(sql = "SELECT * FROM qingka_wangke_pay WHERE oid=? LIMIT 1" + (forUpdate ? " FOR UPDATE" : ""), payOrderId)).isEmpty()) {
            return rows.get(0);
        }
        String outTradeNo = this.txt(order.get("out_trade_no"));
        if (outTradeNo.isBlank()) {
            return null;
        }
        String sql2 = "SELECT * FROM qingka_wangke_pay WHERE out_trade_no=? ORDER BY oid DESC LIMIT 1" + (forUpdate ? " FOR UPDATE" : "");
        List<Map<String, Object>> rows2 = this.publicShopMap.queryForList(sql2, outTradeNo);
        return rows2.isEmpty() ? null : rows2.get(0);
    }

    private Integer loadLatestPayOid(String outTradeNo, Integer uid) {
        List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT oid FROM qingka_wangke_pay WHERE out_trade_no=? AND uid=? ORDER BY oid DESC LIMIT 1", outTradeNo, uid);
        if (rows.isEmpty()) {
            return null;
        }
        return this.toInt(rows.get(0).get("oid"), 0);
    }

    private List<Map<String, Object>> findLinkedOrders(Integer uid, String outTradeNo) {
        try {
            return this.publicShopMap.queryForList("SELECT oid, kcname, status, dockstatus, process, remarks, uptime,\n       user, school, ptname, addtime\nFROM qingka_wangke_order\nWHERE uid=? AND shop_order_no=?\nORDER BY oid DESC\n", uid, outTradeNo);
        }
        catch (RuntimeException ignored) {
            return Collections.emptyList();
        }
    }

    private List<Map<String, Object>> mapLinkedOrders(List<Map<String, Object>> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows) {
            LinkedHashMap<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("oid", this.toInt(row.get("oid"), 0));
            item.put("courseName", this.txt(row.get("kcname")));
            item.put("status", this.txt(row.get("status")));
            item.put("dockStatus", this.txt(row.get("dockstatus")));
            item.put("process", this.txt(row.get("process")));
            item.put("remarks", this.txt(row.get("remarks")));
            item.put("account", this.txt(row.get("user")));
            item.put("school", this.txt(row.get("school")));
            item.put("platform", this.txt(row.get("ptname")));
            item.put("createTime", this.txt(row.get("addtime")));
            item.put("updateTime", this.txt(row.get("uptime")));
            out.add(item);
        }
        return out;
    }

    private Map<String, Object> lockUser(Integer uid) {
        List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT uid,money,addprice FROM qingka_wangke_user WHERE uid=? LIMIT 1 FOR UPDATE", uid);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void ensureWallet(Integer uid) {
        this.publicShopMap.update("INSERT INTO qingka_wangke_shop_wallet(uid,withdrawable,frozen,total_income,created_at,updated_at)\nVALUES (?,0,0,0,NOW(),NOW())\nON DUPLICATE KEY UPDATE uid=uid\n", uid);
    }

    private MerchantCtx resolveMerchantForInfo(String code, String yqm, Integer uid, String shopToken, boolean requireOpen) {
        MerchantCtx byToken = this.tryResolveMerchantByShopToken(shopToken, requireOpen);
        if (byToken != null) {
            return byToken;
        }
        return this.resolveMerchant(code, yqm, uid, requireOpen);
    }

    private MerchantCtx resolveMerchantByShopTokenRequired(String shopToken, boolean requireOpen) {
        MerchantCtx ctx = this.tryResolveMerchantByShopToken(shopToken, requireOpen);
        if (ctx == null) {
            throw new BizException(401, "\u5546\u57ce\u8bbf\u95ee\u51ed\u8bc1\u65e0\u6548\uff0c\u8bf7\u5237\u65b0\u9875\u9762\u540e\u91cd\u8bd5");
        }
        return ctx;
    }

    private Integer resolveMerchantUidForOrderStatus(String shopToken, String queryToken, String outTradeNo) {
        TokenClaims queryClaims = this.parseToken(queryToken, QUERY_TOKEN_TYPE);
        if (queryClaims != null) {
            String no = this.trim(queryClaims.outTradeNo);
            if (no != null && no.equals(this.trim(outTradeNo))) {
                return queryClaims.uid;
            }
        }
        MerchantCtx byShopToken = this.tryResolveMerchantByShopToken(shopToken, false);
        if (byShopToken != null) {
            return byShopToken.uid;
        }
        return null;
    }

    private MerchantCtx tryResolveMerchantByShopToken(String shopToken, boolean requireOpen) {
        TokenClaims claims = this.parseToken(shopToken, SHOP_TOKEN_TYPE);
        if (claims == null || claims.uid == null || claims.uid <= 0) {
            return null;
        }
        MerchantCtx ctx = this.resolveMerchantFromUid(claims.uid, null, claims.yqm, requireOpen);
        if (ctx == null) {
            return null;
        }
        return ctx;
    }

    private MerchantCtx resolveMerchant(String code, String yqm, Integer uid, boolean requireOpen) {
        String onlineOpen = this.conf("online_qykg", null);
        if (onlineOpen == null || onlineOpen.isBlank()) {
            onlineOpen = this.conf("shop_open_enabled", "1");
        }
        if (this.toInt(onlineOpen, 1) != 1) {
            throw new BizException(403, "\u5728\u7ebf\u5546\u57ce\u5df2\u5173\u95ed");
        }
        Integer merchantUid = null;
        Long accessId = null;
        String accessCode = null;
        String key = this.trim(code);
        if (key == null) {
            key = this.trim(yqm);
        }
        if (key == null) {
            throw new BizException(400, "\u7f3a\u5c11 yqm \u6216 code");
        }
        try {
            List<Map<String, Object>> accessRows = this.publicShopMap.queryForList("SELECT id,uid,access_code FROM qingka_wangke_shop_access WHERE access_code=? AND status=1 AND (expire_at IS NULL OR expire_at>NOW()) LIMIT 1", key);
            if (!accessRows.isEmpty()) {
                Map<String, Object> access = accessRows.get(0);
                merchantUid = this.toInt(access.get("uid"), 0);
                accessId = this.toLong(access.get("id"), 0L);
                accessCode = this.txt(access.get("access_code"));
            }
        }
        catch (RuntimeException ignored) {
            // ignore
        }
        if (merchantUid == null || merchantUid <= 0) {
            List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT uid FROM qingka_wangke_shop_shezhi WHERE yqm=? LIMIT 1", key);
            if (rows.isEmpty()) {
                throw new BizException(404, "\u9080\u8bf7\u7801\u65e0\u6548");
            }
            merchantUid = this.toInt(rows.get(0).get("uid"), 0);
        }
        MerchantCtx ctx = this.resolveMerchantFromUid(merchantUid, accessId, accessCode, requireOpen);
        if (ctx == null) {
            throw new BizException(404, "\u5546\u6237\u4e0d\u5b58\u5728");
        }
        if (ctx.accessCode == null && key != null && key.equals(this.txt(ctx.setting.get("yqm")))) {
            ctx.accessCode = key;
        }
        return ctx;
    }

    private MerchantCtx resolveMerchantFromUid(Integer merchantUid, Long accessId, String accessCode, boolean requireOpen) {
        if (merchantUid == null || merchantUid <= 0) {
            return null;
        }
        Map<String, Object> setting = this.loadShopSetting(merchantUid);
        if (setting == null) {
            throw new BizException(404, "\u5546\u6237\u672a\u5f00\u901a\u5728\u7ebf\u5546\u57ce");
        }
        if (requireOpen && this.toInt(setting.get("open_status"), 1) != 1) {
            throw new BizException(403, "\u5546\u57ce\u5df2\u5173\u95ed");
        }
        if (accessCode != null) {
            String yqm = this.trim(this.txt(setting.get("yqm")));
            if (yqm != null && !yqm.equals(accessCode)) {
                List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT id FROM qingka_wangke_shop_access WHERE uid=? AND access_code=? AND status=1 AND (expire_at IS NULL OR expire_at>NOW()) LIMIT 1", merchantUid, accessCode);
                if (rows.isEmpty()) {
                    throw new BizException(401, "\u5546\u57ce\u8bbf\u95ee\u51ed\u8bc1\u65e0\u6548");
                }
            }
        }
        Map<String, Object> user = this.loadUser(merchantUid);
        if (user == null) {
            throw new BizException(404, "\u5546\u6237\u4e0d\u5b58\u5728");
        }
        MerchantCtx ctx = new MerchantCtx();
        ctx.uid = merchantUid;
        ctx.accessId = accessId;
        ctx.accessCode = accessCode;
        ctx.setting = setting;
        ctx.user = user;
        return ctx;
    }

    private Map<String, Object> loadShopSetting(Integer uid) {
        if (uid == null || uid <= 0) {
            return null;
        }
        List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT uid,yqm,shop_name,shop_notice,template,open_status,settle_mode,tx_account,\n       pay_api_url,pay_pid,pay_key,pay_methods,remark\nFROM qingka_wangke_shop_shezhi\nWHERE uid=?\nLIMIT 1\n", uid);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> loadUser(Integer uid) {
        if (uid == null || uid <= 0) {
            return null;
        }
        List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT uid,user,name,addprice,money,yqm FROM qingka_wangke_user WHERE uid=? LIMIT 1", uid);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Map<String, Object> loadGoodsForPublic(Integer uid, String keyword, Integer page, Integer size) {
        Long totalRaw;
        Map<String, Object> user = this.loadUser(uid);
        BigDecimal addRate = this.decimal(user == null ? Integer.valueOf(0) : user.get("addprice"));
        int safePage = Math.max(page == null ? 1 : page, 1);
        int safeSize = Math.min(Math.max(size == null ? 100 : size, 1), 200);
        int offset = (safePage - 1) * safeSize;
        String kw = this.trim(keyword);
        StringBuilder from = new StringBuilder("FROM qingka_wangke_class c\nINNER JOIN qingka_wangke_shop_goods sg ON sg.uid=? AND sg.cid=c.cid AND sg.status=1\nLEFT JOIN qingka_wangke_fenlei f ON f.id=c.fenlei\nWHERE c.status=1\n  AND COALESCE(f.status,'1') <> '0'\n");
        ArrayList<Object> args = new ArrayList<Object>();
        args.add(uid);
        if (kw != null) {
            String like = "%" + kw + "%";
            from.append(" AND (c.name LIKE ? OR sg.title LIKE ? OR CAST(c.cid AS CHAR) LIKE ?) ");
            args.add(like);
            args.add(like);
            args.add(like);
        }
        long total = (totalRaw = this.publicShopMap.queryForObject("SELECT COUNT(*) " + String.valueOf(from), Long.class, args.toArray())) == null ? 0L : totalRaw;
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        if (total > 0L) {
            ArrayList<Object> pageArgs = new ArrayList<Object>(args);
            pageArgs.add(offset);
            pageArgs.add(safeSize);
            rows = this.publicShopMap.queryForList("SELECT\n  c.cid,\n  c.name AS base_name,\n  c.content,\n  c.price AS base_price,\n  c.fenlei,\n  c.sort AS base_sort,\n  c.nocheck,\n  sg.id AS shop_id,\n  sg.title AS shop_title,\n  sg.price AS shop_price,\n  sg.cost_price AS shop_cost_price,\n  sg.status AS shop_status,\n  sg.sort AS shop_sort,\n  f.name AS fenlei_name\n" + String.valueOf(from) + " ORDER BY COALESCE(sg.sort,c.sort,999999) ASC, c.cid DESC LIMIT ?, ?", pageArgs.toArray());
        }
        ArrayList<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : rows) {
            BigDecimal basePrice = this.decimal(row.get("base_price"));
            BigDecimal salePrice = this.decimal(row.get("shop_price"));
            if (salePrice.compareTo(BigDecimal.ZERO) < 0) {
                salePrice = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            LinkedHashMap<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", this.toInt(row.get("shop_id"), 0));
            item.put("cid", this.toInt(row.get("cid"), 0));
            item.put("title", this.blankTo(this.trim(this.txt(row.get("shop_title"))), this.txt(row.get("base_name"))));
            item.put("price", salePrice);
            item.put("basePrice", basePrice);
            item.put("costPrice", this.calcCostPrice(basePrice, addRate));
            item.put("content", this.txt(row.get("content")));
            item.put("noCheck", this.toInt(row.get("nocheck"), 0) == 1 ? 1 : 0);
            item.put("fenleiId", this.toInt(row.get("fenlei"), 0));
            item.put("fenleiName", this.txt(row.get("fenlei_name")));
            item.put("sort", this.toInt(row.get("shop_sort"), this.toInt(row.get("base_sort"), 999999)));
            list.add(item);
        }
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("list", list);
        out.put("total", total);
        out.put("page", safePage);
        out.put("size", safeSize);
        out.put("hasMore", (long)safePage * (long)safeSize < total);
        return out;
    }

    private GoodsMeta resolveGoodsMeta(Integer uid, Integer cid) {
        if (cid == null || cid <= 0) {
            throw new BizException(400, "\u5546\u54c1CID\u4e0d\u80fd\u4e3a\u7a7a");
        }
        Map<String, Object> user = this.loadUser(uid);
        BigDecimal addRate = this.decimal(user == null ? Integer.valueOf(0) : user.get("addprice"));
        List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT\n  c.cid,\n  c.name AS base_name,\n  c.content,\n  c.price AS base_price,\n  c.fenlei,\n  c.sort AS base_sort,\n  c.docking,\n  c.noun,\n  c.nocheck,\n  sg.id AS shop_id,\n  sg.title AS shop_title,\n  sg.price AS shop_price,\n  sg.cost_price AS shop_cost_price,\n  sg.status AS shop_status,\n  sg.sort AS shop_sort,\n  f.name AS fenlei_name\nFROM qingka_wangke_class c\nINNER JOIN qingka_wangke_shop_goods sg ON sg.uid=? AND sg.cid=c.cid AND sg.status=1\nLEFT JOIN qingka_wangke_fenlei f ON f.id=c.fenlei\nWHERE c.status=1 AND c.cid=? AND COALESCE(f.status,'1') <> '0'\nLIMIT 1\n", uid, cid);
        if (rows.isEmpty()) {
            throw new BizException(404, "\u5546\u54c1\u672a\u4e0a\u67b6\u6216\u4e0d\u5b58\u5728");
        }
        Map<String, Object> row = rows.get(0);
        BigDecimal basePrice = this.decimal(row.get("base_price"));
        BigDecimal salePrice = this.decimal(row.get("shop_price"));
        BigDecimal costPrice = this.calcCostPrice(basePrice, addRate);
        if (salePrice.compareTo(BigDecimal.ZERO) < 0) {
            salePrice = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        GoodsMeta meta = new GoodsMeta();
        meta.cid = cid;
        meta.title = this.blankTo(this.trim(this.txt(row.get("shop_title"))), this.txt(row.get("base_name")));
        meta.salePrice = salePrice;
        meta.costPrice = costPrice;
        meta.content = this.txt(row.get("content"));
        meta.fenleiName = this.txt(row.get("fenlei_name"));
        meta.shopGoodsId = this.toLong(row.get("shop_id"), 0L);
        meta.classRow = row;
        return meta;
    }

    private PayCfg resolvePayConfig(Map<String, Object> setting) {
        return this.resolvePayConfig(setting, true);
    }

    private PayCfg resolvePayConfig(Map<String, Object> setting, boolean strict) {
        String settleMode = this.normalizeSettleMode(setting == null ? "platform" : setting.get("settle_mode"));
        if ("platform".equals(settleMode)) {
            return this.resolvePlatformPayCfg(strict);
        }
        return this.resolveMerchantPayCfg(setting, strict);
    }

    private PayCfg resolvePayConfigForOrder(Map<String, Object> order) {
        String settleMode = this.normalizeSettleMode(order.get("settle_mode"));
        Integer payCfgUid = this.toInt(order.get("pay_cfg_uid"), 0);
        Integer merchantUid = this.toInt(order.get("merchant_uid"), 0);
        if ("platform".equals(settleMode)) {
            return this.resolvePlatformPayCfg(true);
        }
        Map<String, Object> setting = this.loadShopSetting(payCfgUid != null && payCfgUid > 0 ? payCfgUid : merchantUid);
        return this.resolveMerchantPayCfg(setting, true);
    }

    private PayCfg resolvePlatformPayCfg(boolean strict) {
        Map<String, Object> adminSetting;
        String apiUrl = this.trim(this.conf("platform_pay_apiurl", ""));
        String pid = this.trim(this.conf("platform_pay_pid", ""));
        String key = this.trim(this.conf("platform_pay_key", ""));
        String methodsRaw = this.trim(this.conf("platform_payment_methods", "wxpay,alipay"));
        if ((apiUrl == null || pid == null || key == null) && strict && (adminSetting = this.loadShopSetting(1)) != null) {
            if (apiUrl == null) {
                apiUrl = this.trim(this.txt(adminSetting.get("pay_api_url")));
            }
            if (pid == null) {
                pid = this.trim(this.txt(adminSetting.get("pay_pid")));
            }
            if (key == null) {
                key = this.trim(this.txt(adminSetting.get("pay_key")));
            }
            if (methodsRaw == null) {
                methodsRaw = this.trim(this.txt(adminSetting.get("pay_methods")));
            }
        }
        List<String> methods = this.parsePayMethods(methodsRaw);
        if (strict && (apiUrl == null || pid == null || key == null)) {
            throw new BizException(400, "\u5e73\u53f0\u652f\u4ed8\u914d\u7f6e\u4e0d\u5b8c\u6574");
        }
        PayCfg cfg = new PayCfg();
        cfg.cfgUid = 1;
        cfg.apiUrl = apiUrl == null ? "" : apiUrl;
        cfg.pid = pid == null ? "" : pid;
        cfg.key = key == null ? "" : key;
        cfg.methods = methods;
        return cfg;
    }

    private PayCfg resolveMerchantPayCfg(Map<String, Object> setting, boolean strict) {
        if (setting == null) {
            throw new BizException(404, "\u5546\u6237\u652f\u4ed8\u914d\u7f6e\u4e0d\u5b58\u5728");
        }
        Integer uid = this.toInt(setting.get("uid"), 0);
        String apiUrl = this.trim(this.txt(setting.get("pay_api_url")));
        String pid = this.trim(this.txt(setting.get("pay_pid")));
        String key = this.trim(this.txt(setting.get("pay_key")));
        List<String> methods = this.parsePayMethods(this.txt(setting.get("pay_methods")));
        if (strict && (apiUrl == null || pid == null || key == null)) {
            throw new BizException(400, "\u5546\u6237\u652f\u4ed8\u914d\u7f6e\u4e0d\u5b8c\u6574");
        }
        PayCfg cfg = new PayCfg();
        cfg.cfgUid = uid == null || uid <= 0 ? 0 : uid;
        cfg.apiUrl = apiUrl == null ? "" : apiUrl;
        cfg.pid = pid == null ? "" : pid;
        cfg.key = key == null ? "" : key;
        cfg.methods = methods;
        return cfg;
    }

    private List<String> parsePayMethods(String raw) {
        String val = this.trim(raw);
        if (val == null) {
            return List.of("wxpay", "alipay");
        }
        ArrayList<String> list = new ArrayList<String>();
        for (String item : val.split(",")) {
            String type = this.normalizePayType(item, Collections.emptyList());
            if (type.isEmpty() || !ALLOWED_PAY_TYPES.contains(type) || list.contains(type)) continue;
            list.add(type);
        }
        if (list.isEmpty()) {
            return List.of("wxpay", "alipay");
        }
        return list;
    }

    private String conf(String key, String dft) {
        try {
            List<Map<String, Object>> rows = this.publicShopMap.queryForList("SELECT k,v FROM qingka_wangke_config WHERE v=? OR k=? LIMIT 1", key, key);
            if (rows.isEmpty()) {
                return dft;
            }
            Map<String, Object> row = rows.get(0);
            String k = this.trim(this.txt(row.get("k")));
            String v = this.trim(this.txt(row.get("v")));
            if (key.equals(v)) {
                return k == null ? dft : k;
            }
            if (key.equals(k)) {
                return v == null ? dft : v;
            }
            return k == null ? dft : k;
        }
        catch (RuntimeException ex) {
            return dft;
        }
    }

    private TokenIssueResult issueShopToken(Integer uid, String yqm) {
        return this.issueToken(SHOP_TOKEN_TYPE, uid, yqm, null, this.shopTokenTtlSeconds());
    }

    private TokenIssueResult issueQueryToken(Integer uid, String outTradeNo) {
        return this.issueToken(QUERY_TOKEN_TYPE, uid, null, outTradeNo, this.queryTokenTtlSeconds());
    }

    private TokenIssueResult issueToken(String type, Integer uid, String yqm, String outTradeNo, long ttlSeconds) {
        long now = Instant.now().getEpochSecond();
        long expireAt = now + Math.max(ttlSeconds, 60L);
        LinkedHashMap<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("typ", type);
        payload.put("uid", uid == null ? 0 : uid);
        payload.put("yqm", this.trim(yqm) == null ? "" : this.trim(yqm));
        payload.put("outTradeNo", this.trim(outTradeNo) == null ? "" : this.trim(outTradeNo));
        payload.put("exp", expireAt);
        payload.put("nonce", ThreadLocalRandom.current().nextInt(10000000, 99999999));
        String token = this.signToken(payload);
        return TokenIssueResult.of(token, expireAt);
    }

    private String signToken(Map<String, Object> payload) {
        String json = this.toJson(payload);
        String payloadPart = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        byte[] sign = this.hmac(payloadPart.getBytes(StandardCharsets.UTF_8), this.tokenSecret().getBytes(StandardCharsets.UTF_8));
        String signPart = Base64.getUrlEncoder().withoutPadding().encodeToString(sign);
        return payloadPart + "." + signPart;
    }

    private TokenClaims parseToken(String token, String expectType) {
        String raw = this.trim(token);
        if (raw == null) {
            return null;
        }
        int split = raw.indexOf(46);
        if (split <= 0 || split >= raw.length() - 1) {
            return null;
        }
        String payloadPart = raw.substring(0, split);
        String signPart = raw.substring(split + 1);
        byte[] actualSign;
        try {
            actualSign = Base64.getUrlDecoder().decode(signPart);
        }
        catch (Exception ex) {
            return null;
        }
        byte[] expectSign = this.hmac(payloadPart.getBytes(StandardCharsets.UTF_8), this.tokenSecret().getBytes(StandardCharsets.UTF_8));
        if (!MessageDigest.isEqual(actualSign, expectSign)) {
            return null;
        }
        String payloadJson;
        try {
            payloadJson = new String(Base64.getUrlDecoder().decode(payloadPart), StandardCharsets.UTF_8);
        }
        catch (Exception ex) {
            return null;
        }
        Map<String, Object> payload = this.parseJsonMap(payloadJson);
        String type = this.trim(this.txt(payload.get("typ")));
        if (type == null || !type.equals(expectType)) {
            return null;
        }
        long expireAt = this.toLong(payload.get("exp"), 0L);
        if (expireAt <= Instant.now().getEpochSecond()) {
            return null;
        }
        Integer uid = this.toInt(payload.get("uid"), 0);
        if (uid == null || uid <= 0) {
            return null;
        }
        TokenClaims claims = new TokenClaims();
        claims.typ = type;
        claims.uid = uid;
        claims.yqm = this.trim(this.txt(payload.get("yqm")));
        claims.outTradeNo = this.trim(this.txt(payload.get("outTradeNo")));
        claims.expireAt = expireAt;
        return claims;
    }

    private byte[] hmac(byte[] body, byte[] key) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(key, HMAC_ALG));
            return mac.doFinal(body);
        }
        catch (Exception ex) {
            throw new BizException(500, "\u4ee4\u724c\u7b7e\u540d\u8ba1\u7b97\u5931\u8d25");
        }
    }

    private String tokenSecret() {
        String secret = this.trim(this.conf("public_shop_token_secret", ""));
        if (secret == null || secret.length() < 16) {
            throw new BizException(500, "\u5546\u57ce\u4ee4\u724c\u79d8\u94a5\u672a\u914d\u7f6e");
        }
        return secret;
    }

    private long shopTokenTtlSeconds() {
        long ttl = this.toLong(this.conf("public_shop_token_ttl_sec", "7200"), 7200L);
        return Math.max(ttl, 600L);
    }

    private long queryTokenTtlSeconds() {
        long ttl = this.toLong(this.conf("public_query_token_ttl_sec", "259200"), 259200L);
        return Math.max(ttl, 1800L);
    }

    private PaySubmit buildPaySubmit(PayCfg payCfg, String payType, String outTradeNo, String amount, String orderName, String baseUrl, String host) {
        String submitUrl = this.normalizeSubmitUrl(payCfg.apiUrl);
        if (submitUrl.isEmpty()) {
            throw new BizException(400, "\u652f\u4ed8\u7f51\u5173\u5730\u5740\u672a\u914d\u7f6e");
        }
        TreeMap<String, String> signPayload = new TreeMap<String, String>();
        signPayload.put("pid", payCfg.pid);
        signPayload.put("type", payType);
        signPayload.put("out_trade_no", outTradeNo);
        signPayload.put("notify_url", this.appendPath(baseUrl, "/api/zxcz/public/notify_url.php"));
        signPayload.put("return_url", this.appendPath(baseUrl, "/api/zxcz/public/return_url.php"));
        signPayload.put("name", orderName);
        signPayload.put("money", amount);
        signPayload.put("sitename", this.blankTo(this.trim(host), "online-shop"));
        LinkedHashMap<String, String> formData = new LinkedHashMap<String, String>();
        formData.put("pid", payCfg.pid);
        formData.put("type", payType);
        formData.put("out_trade_no", outTradeNo);
        formData.put("notify_url", this.appendPath(baseUrl, "/api/zxcz/public/notify_url.php"));
        formData.put("return_url", this.appendPath(baseUrl, "/api/zxcz/public/return_url.php"));
        formData.put("name", orderName);
        formData.put("money", amount);
        formData.put("sitename", this.blankTo(this.trim(host), "online-shop"));
        formData.put("sign", this.md5Sign(signPayload, payCfg.key));
        formData.put("sign_type", "MD5");
        String join = submitUrl.contains("?") ? "&" : "?";
        PaySubmit submit = new PaySubmit();
        submit.submitUrl = submitUrl;
        submit.formData = formData;
        submit.payUrl = submitUrl + join + this.buildQuery(formData);
        return submit;
    }

    private String normalizeSubmitUrl(String raw) {
        String lower;
        Object url = this.trim(raw);
        if (url == null) {
            return "";
        }
        if (!((String)url).startsWith("http://") && !((String)url).startsWith("https://")) {
            url = "http://" + (String)url;
        }
        if (!(lower = ((String)url).toLowerCase(Locale.ROOT)).contains("submit.php")) {
            if (!((String)url).endsWith("/")) {
                url = (String)url + "/";
            }
            url = (String)url + "submit.php";
        }
        if (!((String)url).contains("_input_charset=")) {
            url = (String)url + (((String)url).contains("?") ? "&" : "?") + "_input_charset=utf-8";
        }
        return (String)url;
    }

    private String appendPath(String baseUrl, String path) {
        String base = this.trim(baseUrl);
        if (base == null) {
            return path;
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    private List<Map<String, Object>> normalizeCourseRequest(List<PublicShopCourseReq> reqCourses) {
        if (reqCourses == null || reqCourses.isEmpty()) {
            return Collections.emptyList();
        }
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        LinkedHashSet<String> uniq = new LinkedHashSet<String>();
        for (PublicShopCourseReq item : reqCourses) {
            String key;
            if (item == null) continue;
            String id = this.trim(item.getId());
            String name = this.trim(item.getName());
            if (id == null || name == null || !uniq.add(key = id + "|" + name)) continue;
            LinkedHashMap<String, Object> one = new LinkedHashMap<String, Object>();
            one.put("id", id);
            one.put("name", name);
            one.put("kcjs", this.trim(item.getKcjs()) == null ? "" : this.trim(item.getKcjs()));
            out.add(one);
        }
        return out;
    }

    private List<Map<String, Object>> normalizeCourseRows(Object source) {
        ArrayList<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        LinkedHashSet<String> uniq = new LinkedHashSet<String>();
        this.consumeCourseSource(source, out, uniq);
        return out;
    }

    private void consumeCourseSource(Object source, List<Map<String, Object>> out, Set<String> uniq) {
        if (source == null) {
            return;
        }
        if (source instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    Map<String, Object> normalized = this.normalizeCourseMap(this.mapObj(map));
                    if (normalized == null) {
                        this.consumeCourseSource(item, out, uniq);
                        continue;
                    }
                    String key = this.txt(normalized.get("id")) + "|" + this.txt(normalized.get("name"));
                    if (!uniq.add(key)) continue;
                    out.add(normalized);
                    continue;
                }
                this.consumeCourseSource(item, out, uniq);
            }
            return;
        }
        if (source instanceof Map<?, ?> map) {
            String key;
            Map<String, Object> normalized = this.normalizeCourseMap(this.mapObj(map));
            if (normalized != null && uniq.add(key = this.txt(normalized.get("id")) + "|" + this.txt(normalized.get("name")))) {
                out.add(normalized);
            }
            Map<String, Object> src = this.mapObj(map);
            for (String key2 : List.of("courses", "list", "data", "result", "rows")) {
                Object nested = src.get(key2);
                if (nested == null || nested == source) continue;
                this.consumeCourseSource(nested, out, uniq);
            }
        }
    }

    private Map<String, Object> normalizeCourseMap(Map<String, Object> src) {
        if (src == null || src.isEmpty()) {
            return null;
        }
        String id = this.firstNonBlank(src, List.of("id", "kcid", "courseId", "value", "cid"));
        String name = this.firstNonBlank(src, List.of("name", "kcname", "courseName", "title", "label"));
        if (id == null || name == null) {
            return null;
        }
        String kcjs = this.firstNonBlank(src, List.of("kcjs", "courseEndTime", "endTime", "remarks"));
        LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("id", id);
        out.put("name", name);
        out.put("kcjs", kcjs == null ? "" : kcjs);
        return out;
    }

    private String firstNonBlank(Map<String, Object> src, List<String> keys) {
        for (String key : keys) {
            String value = this.trim(this.txt(src.get(key)));
            if (value == null) continue;
            return value;
        }
        return null;
    }

    private Map<String, Object> parseJsonMap(String json) {
        String raw = this.trim(json);
        if (raw == null) {
            return new LinkedHashMap<String, Object>();
        }
        try {
            return this.objectMapper.readValue(raw, MAP_TYPE);
        }
        catch (Exception ex) {
            return new LinkedHashMap<String, Object>();
        }
    }

    private String toJson(Object value) {
        try {
            return this.objectMapper.writeValueAsString(value);
        }
        catch (Exception ex) {
            return "{}";
        }
    }

    private Map<String, Object> postGatewayJson(String url, Map<String, Object> payload) {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(HTTP_CONNECT_TIMEOUT).build();
            String body = this.objectMapper.writeValueAsString(payload);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(HTTP_READ_TIMEOUT).header("Content-Type", "application/json").header("Accept", "application/json").POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 400) {
                throw new BizException(502, "\u652f\u4ed8\u5e73\u53f0\u54cd\u5e94\u5f02\u5e38");
            }
            Map<String, Object> parsed = this.objectMapper.readValue(resp.body(), MAP_TYPE);
            int code = this.toInt(parsed.get("code"), -1);
            if (code != 0 && code != 200) {
                throw new BizException(502, this.blankTo(this.trim(this.txt(parsed.get("message"))), "\u652f\u4ed8\u5e73\u53f0\u72b6\u6001\u5f02\u5e38"));
            }
            return parsed;
        }
        catch (BizException ex) {
            throw ex;
        }
        catch (Exception ex) {
            throw new BizException(502, "\u67e5\u8be2\u652f\u4ed8\u72b6\u6001\u5931\u8d25");
        }
    }

    private boolean isGatewayPaid(int status, Map<String, Object> data) {
        if (status == 2 || status == 4) {
            return true;
        }
        String tradeStatus = this.trim(this.txt(data.get("trade_status")));
        if ("TRADE_SUCCESS".equalsIgnoreCase(tradeStatus) || "TRADE_FINISHED".equalsIgnoreCase(tradeStatus)) {
            return true;
        }
        return this.bool(data.get("paid")) || this.bool(data.get("is_paid")) || this.bool(data.get("pay_success"));
    }

    private String apiOrigin(String apiUrl) {
        String normalized = this.normalizeSubmitUrl(apiUrl);
        if (normalized.isBlank()) {
            return null;
        }
        try {
            String scheme;
            URI uri = URI.create(normalized);
            String string = scheme = uri.getScheme() == null ? "http" : uri.getScheme();
            if (uri.getHost() == null) {
                return null;
            }
            int port = uri.getPort();
            if (port > 0) {
                return scheme + "://" + uri.getHost() + ":" + port;
            }
            return scheme + "://" + uri.getHost();
        }
        catch (Exception ex) {
            return null;
        }
    }

    private boolean verifySign(Map<String, String> src, String sign, String key) {
        TreeMap<String, String> filtered = new TreeMap<String, String>();
        for (Map.Entry<String, String> entry : src.entrySet()) {
            String k = entry.getKey();
            String v = this.trim(entry.getValue());
            if (k == null || v == null || "sign".equals(k) || "sign_type".equals(k)) continue;
            filtered.put(k, v);
        }
        return this.md5Sign(filtered, key).equalsIgnoreCase(sign);
    }

    private String md5Sign(Map<String, String> params, String key) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String value = this.trim(entry.getValue());
            if (value == null) continue;
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(value);
        }
        return DigestUtils.md5DigestAsHex((byte[])(String.valueOf(sb) + this.safe(key)).getBytes(StandardCharsets.UTF_8));
    }

    private String buildQuery(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String value = this.trim(entry.getValue());
            if (value == null) continue;
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey()).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private String normalizePayType(String raw, List<String> allowed) {
        String value = this.trim(raw);
        if (value == null) {
            if (allowed != null && !allowed.isEmpty()) {
                return allowed.get(0);
            }
            return "";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        String type = "wechat".equals(lower) || "wx".equals(lower) || "\u5fae\u4fe1".equals(value) || "\u5fae\u4fe1\u652f\u4ed8".equals(value) ? "wxpay" : ("\u652f\u4ed8\u5b9d".equals(value) || "alipay".equals(lower) ? "alipay" : ("qq".equals(lower) || "qqpay".equals(lower) ? "qqpay" : ("usdt".equals(lower) || "usdt-trc20".equals(lower) ? "usdt" : lower)));
        if (allowed != null && !allowed.isEmpty() && !allowed.contains(type)) {
            throw new BizException(400, "\u5f53\u524d\u652f\u4ed8\u65b9\u5f0f\u4e0d\u53ef\u7528");
        }
        if (!ALLOWED_PAY_TYPES.contains(type)) {
            if (allowed != null && !allowed.isEmpty()) {
                return allowed.get(0);
            }
            throw new BizException(400, "\u652f\u4ed8\u65b9\u5f0f\u9519\u8bef");
        }
        return type;
    }

    private String parseGatewayTradeNo(String tradeNo) {
        String raw = this.trim(tradeNo);
        if (raw == null) {
            return null;
        }
        if (raw.startsWith("GW:")) {
            return this.trim(raw.substring(3));
        }
        if (raw.matches("^[A-Za-z0-9]{8,}$")) {
            return raw;
        }
        return null;
    }

    private String buildReturnTarget(CallbackResult result, String fallbackUrl, Map<String, String> rawParams) {
        String outTradeNo;
        String queryToken;
        String yqm;
        String fallback = this.trim(fallbackUrl);
        if (fallback == null) {
            fallback = "/shop/";
        }
        if ((yqm = this.trim(result.yqm)) == null) {
            yqm = this.trim(rawParams == null ? null : rawParams.get("yqm"));
        }
        if ((outTradeNo = this.trim(result.outTradeNo)) == null) {
            outTradeNo = this.trim(rawParams == null ? null : rawParams.get("out_trade_no"));
        }
        if ((queryToken = this.trim(result.queryToken)) == null) {
            queryToken = this.trim(rawParams == null ? null : rawParams.get("queryToken"));
        }
        ArrayList<String> params = new ArrayList<String>();
        if (yqm != null) {
            params.add("yqm=" + URLEncoder.encode(yqm, StandardCharsets.UTF_8));
        }
        if (outTradeNo != null) {
            params.add("outTradeNo=" + URLEncoder.encode(outTradeNo, StandardCharsets.UTF_8));
        }
        if (queryToken != null) {
            params.add("queryToken=" + URLEncoder.encode(queryToken, StandardCharsets.UTF_8));
        }
        params.add("paid=" + (result.ok ? "1" : "0"));
        params.add("panel=query");
        if (params.isEmpty()) {
            return fallback;
        }
        return fallback + (fallback.contains("?") ? "&" : "?") + String.join("&", params);
    }

    private String orderStatusText(String status) {
        return switch (status) {
            case "paid" -> "\u5df2\u652f\u4ed8";
            case "completed" -> "\u5df2\u5b8c\u6210";
            case "failed" -> "\u5931\u8d25";
            case "closed" -> "\u5df2\u5173\u95ed";
            default -> "\u5f85\u652f\u4ed8";
        };
    }

    private String normalizeSettleMode(Object value) {
        String mode = this.lower(value, "platform");
        return "merchant".equals(mode) ? "merchant" : "platform";
    }

    private BigDecimal calcDefaultSale(BigDecimal basePrice, BigDecimal addRate) {
        BigDecimal rate = addRate;
        if (rate.compareTo(new BigDecimal("-1")) < 0) {
            rate = BigDecimal.ZERO;
        }
        return basePrice.multiply(BigDecimal.ONE.add(rate)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcCostPrice(BigDecimal basePrice, BigDecimal addRate) {
        BigDecimal cost = basePrice.multiply(addRate).setScale(2, RoundingMode.HALF_UP);
        if (cost.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return cost;
    }

    private String blankTo(String value, String dft) {
        return value == null || value.isBlank() ? dft : value;
    }

    private String now() {
        return LocalDateTime.now(ZONE).format(TS);
    }

    private String outNo() {
        return LocalDateTime.now(ZONE).format(NO) + ThreadLocalRandom.current().nextInt(10000000, 99999999);
    }

    private String money(BigDecimal value) {
        return this.decimal(value).toPlainString();
    }

    private int toInt(Object value, int dft) {
        if (value == null) {
            return dft;
        }
        if (value instanceof Number) {
            Number number = (Number)value;
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        }
        catch (Exception ex) {
            return dft;
        }
    }

    private Integer toInt(Object value, Integer dft) {
        if (value == null) {
            return dft;
        }
        if (value instanceof Number) {
            Number number = (Number)value;
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        }
        catch (Exception ex) {
            return dft;
        }
    }

    private Long toLong(Object value, Long dft) {
        if (value == null) {
            return dft;
        }
        if (value instanceof Number) {
            Number number = (Number)value;
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        }
        catch (Exception ex) {
            return dft;
        }
    }

    private BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value instanceof BigDecimal) {
            BigDecimal bigDecimal = (BigDecimal)value;
            return bigDecimal.setScale(2, RoundingMode.HALF_UP);
        }
        try {
            return new BigDecimal(String.valueOf(value).trim()).setScale(2, RoundingMode.HALF_UP);
        }
        catch (Exception ex) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
    }

    private String txt(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String trim(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        return text.isEmpty() ? null : text;
    }

    private String lower(Object value, String dft) {
        String text = this.trim(this.txt(value));
        return text == null ? dft : text.toLowerCase(Locale.ROOT);
    }

    private String upper(String value) {
        String text = this.trim(value);
        return text == null ? "" : text.toUpperCase(Locale.ROOT);
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean) {
            Boolean b = (Boolean)value;
            return b;
        }
        String text = this.txt(value);
        return "1".equals(text) || "true".equalsIgnoreCase(text);
    }

    private String safe(String text) {
        return text == null ? "" : text.trim();
    }

    private String escapeHtml(String text) {
        String val = text == null ? "" : text;
        return val.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private String toJsString(String text) {
        String val = text == null ? "" : text;
        return "'" + val.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"") + "'";
    }

    private Map<String, Object> mapObj(Object value) {
        if (value instanceof Map<?, ?> map) {
            LinkedHashMap<String, Object> out = new LinkedHashMap<String, Object>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) continue;
                out.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return out;
        }
        return new LinkedHashMap<String, Object>();
    }

    private static final class TokenIssueResult {
        private String token;
        private long expireAt;

        private static TokenIssueResult of(String token, long expireAt) {
            TokenIssueResult out = new TokenIssueResult();
            out.token = token;
            out.expireAt = expireAt;
            return out;
        }
    }

    private static final class TokenClaims {
        private String typ;
        private Integer uid;
        private String yqm;
        private String outTradeNo;
        private long expireAt;
    }

    private static final class MerchantCtx {
        private Integer uid;
        private Long accessId;
        private String accessCode;
        private Map<String, Object> setting;
        private Map<String, Object> user;

        private MerchantCtx() {
        }
    }

    private static final class PayCfg {
        private Integer cfgUid;
        private String apiUrl;
        private String pid;
        private String key;
        private List<String> methods;

        private PayCfg() {
        }
    }

    private static final class GoodsMeta {
        private Integer cid;
        private String title;
        private BigDecimal salePrice;
        private BigDecimal costPrice;
        private String content;
        private String fenleiName;
        private Long shopGoodsId;
        private Map<String, Object> classRow;

        private GoodsMeta() {
        }
    }

    private static final class PaySubmit {
        private String submitUrl;
        private String payUrl;
        private Map<String, String> formData;

        private PaySubmit() {
        }
    }

    private static final class CallbackResult {
        private boolean ok;
        private String message;
        private String outTradeNo;
        private String yqm;
        private String queryToken;

        private CallbackResult() {
        }

        private static CallbackResult ok(String message, String outTradeNo, String yqm, String queryToken) {
            CallbackResult result = new CallbackResult();
            result.ok = true;
            result.message = message;
            result.outTradeNo = outTradeNo;
            result.yqm = yqm;
            result.queryToken = queryToken;
            return result;
        }

        private static CallbackResult fail(String message, String outTradeNo, String yqm, String queryToken) {
            CallbackResult result = new CallbackResult();
            result.ok = false;
            result.message = message;
            result.outTradeNo = outTradeNo;
            result.yqm = yqm;
            result.queryToken = queryToken;
            return result;
        }
    }
}
