package com.qingka.minimal.wkgl.ljxd.service.gateway.impl;

import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy.BushuaGatewaySupport;
import com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy.ChakeGatewaySupport;
import com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy.JinduGatewaySupport;
import com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy.XiadanGatewaySupport;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LegacyCompatGateway implements OrderGateway {
  private static final Set<String> SUPPORTED = Set.of(
    "29",
    "xuemei",
    "axx",
    "aixuexi",
    "tom",
    "yqsl",
    "xg",
    "yl",
    "xxtgf",
    "29oid",
    "zjygf",
    "moocgf",
    "zykgf",
    "liunian",
    "benz",
    "cy",
    "hzw",
    "skyriver",
    "tianhe",
    "xy"
  );

  private final GenericApiGateway genericApiGateway;
  private final ChakeGatewaySupport chakeGatewaySupport;
  private final XiadanGatewaySupport xiadanGatewaySupport;
  private final JinduGatewaySupport jinduGatewaySupport;
  private final BushuaGatewaySupport bushuaGatewaySupport;

  public LegacyCompatGateway(GenericApiGateway genericApiGateway,
                             ChakeGatewaySupport chakeGatewaySupport,
                             XiadanGatewaySupport xiadanGatewaySupport,
                             JinduGatewaySupport jinduGatewaySupport,
                             BushuaGatewaySupport bushuaGatewaySupport) {
    this.genericApiGateway = genericApiGateway;
    this.chakeGatewaySupport = chakeGatewaySupport;
    this.xiadanGatewaySupport = xiadanGatewaySupport;
    this.jinduGatewaySupport = jinduGatewaySupport;
    this.bushuaGatewaySupport = bushuaGatewaySupport;
  }

  @Override
  public boolean supports(String providerType) {
    return SUPPORTED.contains(OrderValueUtils.str(providerType).toLowerCase());
  }

  @Override
  public java.util.Map<String, Object> queryCourses(java.util.Map<String, Object> huoyuan,
                                                     java.util.Map<String, Object> classRow,
                                                     String school,
                                                     String username,
                                                     String password) {
    String pt = OrderValueUtils.str(huoyuan.get("pt")).toLowerCase();
    if (chakeGatewaySupport.supports(pt)) {
      java.util.Map<String, Object> ret = chakeGatewaySupport.execute(pt, huoyuan, classRow, school, username, password);
      if (ret != null) {
        return ret;
      }
    }
    return genericApiGateway.queryCourses(huoyuan, classRow, school, username, password);
  }

  @Override
  public java.util.Map<String, Object> submitOrder(java.util.Map<String, Object> huoyuan,
                                                    java.util.Map<String, Object> classRow,
                                                    java.util.Map<String, Object> orderRow) {
    String pt = OrderValueUtils.str(huoyuan.get("pt")).toLowerCase();
    if (xiadanGatewaySupport.supports(pt)) {
      java.util.Map<String, Object> ret = xiadanGatewaySupport.execute(pt, huoyuan, classRow, orderRow);
      if (ret != null) {
        return ret;
      }
    }
    return genericApiGateway.submitOrder(huoyuan, classRow, orderRow);
  }

  @Override
  public java.util.Map<String, Object> queryProgress(java.util.Map<String, Object> huoyuan,
                                                      java.util.Map<String, Object> localOrder) {
    String pt = OrderValueUtils.str(huoyuan.get("pt")).toLowerCase();
    if (jinduGatewaySupport.supports(pt)) {
      java.util.Map<String, Object> ret = jinduGatewaySupport.execute(pt, huoyuan, localOrder);
      if (ret != null) {
        return ret;
      }
    }
    return genericApiGateway.queryProgress(huoyuan, localOrder);
  }

  @Override
  public java.util.Map<String, Object> repairOrder(java.util.Map<String, Object> huoyuan,
                                                    java.util.Map<String, Object> localOrder) {
    String pt = OrderValueUtils.str(huoyuan.get("pt")).toLowerCase();
    if (bushuaGatewaySupport.supports(pt)) {
      java.util.Map<String, Object> ret = bushuaGatewaySupport.execute(pt, huoyuan, localOrder);
      if (ret != null) {
        return ret;
      }
    }
    return genericApiGateway.repairOrder(huoyuan, localOrder);
  }
}
