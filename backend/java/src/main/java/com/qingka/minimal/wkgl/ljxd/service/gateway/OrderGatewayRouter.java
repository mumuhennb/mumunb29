package com.qingka.minimal.wkgl.ljxd.service.gateway;

import com.qingka.minimal.wkgl.ljxd.service.gateway.impl.GenericApiGateway;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderGatewayRouter {
  private final List<OrderGateway> gateways;
  private final GenericApiGateway fallbackGateway;

  public OrderGatewayRouter(List<OrderGateway> gateways, GenericApiGateway fallbackGateway) {
    this.gateways = gateways;
    this.fallbackGateway = fallbackGateway;
  }

  public OrderGateway resolve(String providerType) {
    String pt = OrderValueUtils.str(providerType);
    for (OrderGateway gateway : gateways) {
      if (gateway == fallbackGateway) {
        continue;
      }
      if (gateway.supports(pt)) {
        return gateway;
      }
    }
    return fallbackGateway;
  }
}

