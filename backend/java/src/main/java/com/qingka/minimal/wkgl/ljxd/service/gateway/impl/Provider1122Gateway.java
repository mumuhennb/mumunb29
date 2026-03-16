package com.qingka.minimal.wkgl.ljxd.service.gateway.impl;

import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class Provider1122Gateway implements OrderGateway {
  private final GatewayHttpClient httpClient;

  public Provider1122Gateway(GatewayHttpClient httpClient) {
    this.httpClient = httpClient;
  }

  @Override
  public boolean supports(String providerType) {
    return "1122".equalsIgnoreCase(OrderValueUtils.str(providerType));
  }

  @Override
  public Map<String, Object> queryCourses(Map<String, Object> huoyuan,
                                          Map<String, Object> classRow,
                                          String school,
                                          String username,
                                          String password) {
    String base = OrderValueUtils.withHttp(OrderValueUtils.str(huoyuan.get("url")));
    String token = url(OrderValueUtils.str(huoyuan.get("token")));
    String url = base + "/Api/kes?account=" + url(username)
      + "&password=" + url(password)
      + "&school=" + url(school)
      + "&token=" + token;
    return httpClient.getJson(url, null);
  }

  @Override
  public Map<String, Object> submitOrder(Map<String, Object> huoyuan,
                                         Map<String, Object> classRow,
                                         Map<String, Object> orderRow) {
    String base = OrderValueUtils.withHttp(OrderValueUtils.str(huoyuan.get("url")));
    int noun = OrderValueUtils.intVal(orderRow.get("noun"));
    StringBuilder sb = new StringBuilder(base)
      .append("/Api/buy?account=").append(url(OrderValueUtils.str(orderRow.get("user"))))
      .append("&password=").append(url(OrderValueUtils.str(orderRow.get("pass"))))
      .append("&school=").append(url(OrderValueUtils.str(orderRow.get("school"))))
      .append("&id=").append(url(OrderValueUtils.str(orderRow.get("kcid"))))
      .append("&token=").append(url(OrderValueUtils.str(huoyuan.get("token"))));

    if (noun == 5) {
      sb.append("&platform=2&alone_exam=2");
    } else if (noun == 4) {
      sb.append("&platform=2");
    } else if (noun == 3) {
      sb.append("&platform=1&alone_exam=1");
    } else if (noun == 2) {
      sb.append("&platform=1&miaoshua=1");
    } else if (noun == 6) {
      sb.append("&platform=1&miaoshua=1&spacex=1");
    } else {
      sb.append("&platform=1");
    }
    return httpClient.getJson(sb.toString(), null);
  }

  @Override
  public Map<String, Object> queryProgress(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    Map<String, Object> ret = new LinkedHashMap<>();
    ret.put("code", -1);
    ret.put("msg", "1122 通道暂无标准查进度接口，请使用上游后台查询");
    return ret;
  }

  @Override
  public Map<String, Object> repairOrder(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String yid = OrderValueUtils.str(localOrder.get("yid"));
    if (OrderValueUtils.isBlank(yid)) {
      return Map.of("code", -1, "msg", "当前订单缺少上游订单号，无法补刷");
    }
    String base = OrderValueUtils.withHttp(OrderValueUtils.str(huoyuan.get("url")));
    String token = url(OrderValueUtils.str(huoyuan.get("token")));
    String url = base + "/Api/reSubmit?id=" + url(yid) + "&token=" + token;
    return httpClient.getJson(url, null);
  }

  private String url(String val) {
    return URLEncoder.encode(OrderValueUtils.str(val), StandardCharsets.UTF_8);
  }
}

