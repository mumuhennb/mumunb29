package com.qingka.minimal.wkgl.ljxd.service.gateway.impl;

import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class YyzhsGateway implements OrderGateway {
  private final GatewayHttpClient httpClient;

  public YyzhsGateway(GatewayHttpClient httpClient) {
    this.httpClient = httpClient;
  }

  @Override
  public boolean supports(String providerType) {
    return "yyzhs".equalsIgnoreCase(OrderValueUtils.str(providerType));
  }

  @Override
  public Map<String, Object> queryCourses(Map<String, Object> huoyuan,
                                          Map<String, Object> classRow,
                                          String school,
                                          String username,
                                          String password) {
    String url = OrderValueUtils.joinUrl(OrderValueUtils.str(huoyuan.get("url")),
      "/api/OrderManagement/GetCourses");
    List<Map<String, Object>> body = new ArrayList<>();
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("platformID", OrderValueUtils.str(classRow.get("getnoun")));
    row.put("school", school);
    row.put("username", username);
    row.put("password", password);
    body.add(row);

    Map<String, Object> resp = httpClient.postJson(url, body, Map.of("token", OrderValueUtils.str(huoyuan.get("token"))));
    if (resp.get("obj") instanceof List<?> objList && !objList.isEmpty() && objList.get(0) instanceof Map<?, ?> obj) {
      Object data = ((Map<?, ?>) obj).get("data");
      if (data instanceof List<?> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object item : list) {
          if (item instanceof Map<?, ?> map) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", OrderValueUtils.str(map.get("id")));
            m.put("name", OrderValueUtils.str(map.get("title")));
            out.add(m);
          }
        }
        return Map.of("code", 1, "msg", "查询成功", "data", out);
      }
      return Map.of("code", -1, "msg", OrderValueUtils.str(((Map<?, ?>) obj).get("msg")));
    }
    return resp;
  }

  @Override
  public Map<String, Object> submitOrder(Map<String, Object> huoyuan,
                                         Map<String, Object> classRow,
                                         Map<String, Object> orderRow) {
    String url = OrderValueUtils.joinUrl(OrderValueUtils.str(huoyuan.get("url")),
      "/api/OrderManagement/SubmitOrder");
    List<Map<String, Object>> body = new ArrayList<>();
    Map<String, Object> row = new LinkedHashMap<>();
    row.put("platformID", OrderValueUtils.str(orderRow.get("noun")));
    row.put("school", OrderValueUtils.str(orderRow.get("school")));
    row.put("username", OrderValueUtils.str(orderRow.get("user")));
    row.put("password", OrderValueUtils.str(orderRow.get("pass")));
    row.put("list", List.of(OrderValueUtils.str(orderRow.get("kcname"))));
    body.add(row);
    return httpClient.postJson(url, body, Map.of("token", OrderValueUtils.str(huoyuan.get("token"))));
  }

  @Override
  public Map<String, Object> queryProgress(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    return Map.of("code", -1, "msg", "yyzhs 通道暂无标准查进度接口，请使用上游后台查询");
  }

  @Override
  public Map<String, Object> repairOrder(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String yid = OrderValueUtils.str(localOrder.get("yid"));
    if (OrderValueUtils.isBlank(yid)) {
      return Map.of("code", -1, "msg", "当前订单缺少上游订单号，无法补刷");
    }
    String url = OrderValueUtils.joinUrl(OrderValueUtils.str(huoyuan.get("url")),
      "/api/OrderManagement/FreshCourse");
    List<String> body = List.of(yid);
    return httpClient.postJson(url, body, Map.of("token", OrderValueUtils.str(huoyuan.get("token"))));
  }
}

