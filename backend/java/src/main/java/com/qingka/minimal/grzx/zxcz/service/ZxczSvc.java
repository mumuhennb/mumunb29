package com.qingka.minimal.grzx.zxcz.service;

import java.math.BigDecimal;
import java.util.Map;

public interface ZxczSvc {
  Map<String, Object> overview(Integer uid);

  Map<String, Object> listOrders(
    Integer uid,
    Integer page,
    Integer size,
    Integer status,
    String keyword,
    String uidKeyword,
    String startAt,
    String endAt
  );

  Map<String, Object> exportOrders(
    Integer uid,
    Integer status,
    String keyword,
    String uidKeyword,
    String startAt,
    String endAt
  );

  Map<String, Object> createOrder(Integer uid, BigDecimal money, String clientIp, String host);

  Map<String, Object> submitPay(Integer uid, String outTradeNo, String type, String baseUrl, String host);

  Map<String, Object> qrcode(Integer uid, String outTradeNo, String type, String baseUrl, String host);

  Map<String, Object> queryStatus(Integer uid, String outTradeNo);

  Map<String, Object> repairOrder(Integer uid, String outTradeNo, String reason);

  Map<String, Object> verifyKami(Integer uid, String kamiCode);

  Map<String, Object> redeemKami(Integer uid, String kamiCode, String clientIp, String host);

  String notifyCallback(Map<String, String> queryParams);

  String returnPage(Map<String, String> queryParams, String payPageUrl);
}
