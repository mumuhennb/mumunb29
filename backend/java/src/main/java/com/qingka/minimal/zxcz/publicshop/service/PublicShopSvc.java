package com.qingka.minimal.zxcz.publicshop.service;

import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCoursesReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopCreateReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopOrderActionReq;
import com.qingka.minimal.zxcz.publicshop.dto.PublicShopRepayReq;
import java.util.Map;

public interface PublicShopSvc {
  Map<String, Object> info(String code, String yqm, Integer uid, String shopToken);

  Map<String, Object> goods(
    String code,
    String yqm,
    Integer uid,
    String shopToken,
    String keyword,
    Integer page,
    Integer size
  );

  Map<String, Object> courses(PublicShopCoursesReq req);

  Map<String, Object> createOrder(PublicShopCreateReq req, String clientIp, String host, String baseUrl);

  Map<String, Object> repay(PublicShopRepayReq req, String clientIp, String host, String baseUrl);

  Map<String, Object> queryOrders(
    String code,
    String yqm,
    Integer uid,
    String shopToken,
    String keyword,
    Integer page,
    Integer size
  );

  Map<String, Object> syncOrder(PublicShopOrderActionReq req);

  Map<String, Object> retryOrder(PublicShopOrderActionReq req);

  Map<String, Object> orderStatus(
    String code,
    String yqm,
    Integer uid,
    String shopToken,
    String queryToken,
    String outTradeNo
  );

  String notifyCallback(Map<String, String> queryParams);

  String returnPage(Map<String, String> queryParams, String fallbackUrl);
}
