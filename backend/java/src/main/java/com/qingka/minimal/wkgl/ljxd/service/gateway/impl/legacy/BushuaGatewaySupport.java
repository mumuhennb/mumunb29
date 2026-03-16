package com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy;

import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class BushuaGatewaySupport {
  private static final Set<String> SUPPORTED = Set.of(
    "29",
    "xuemei",
    "tom",
    "cy",
    "benz",
    "liunian",
    "yqsl",
    "xg",
    "yl",
    "29oid"
  );

  private final GatewayHttpClient httpClient;

  public BushuaGatewaySupport(GatewayHttpClient httpClient) {
    this.httpClient = httpClient;
  }

  public boolean supports(String providerType) {
    return SUPPORTED.contains(LegacyGatewaySupportUtils.pt(providerType));
  }

  public Map<String, Object> execute(String providerType,
                                     Map<String, Object> huoyuan,
                                     Map<String, Object> localOrder) {
    String pt = LegacyGatewaySupportUtils.pt(providerType);
    return switch (pt) {
      case "29", "xuemei", "tom", "cy", "benz", "liunian", "yqsl", "xg", "29oid" ->
        plainBudan(huoyuan, localOrder);
      case "yl" -> yl(huoyuan, localOrder);
      default -> null;
    };
  }

  private Map<String, Object> plainBudan(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String yid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("yid"));
    if (yid == null) {
      return LegacyGatewaySupportUtils.fail("当前订单缺少上游订单号，无法补刷");
    }
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=budan");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("id", yid);
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> yl(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String yid = LegacyGatewaySupportUtils.trimToNull(localOrder.get("yid"));
    if (yid == null) {
      return LegacyGatewaySupportUtils.fail("当前订单缺少上游订单号，无法补刷");
    }
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/ajax.php?act=order_budan");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("oid", yid);
    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("token", LegacyGatewaySupportUtils.text(huoyuan.get("token")));
    return httpClient.postForm(url, form, headers);
  }
}
