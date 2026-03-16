package com.qingka.minimal.wkgl.ljxd.service.gateway;

import java.util.Map;

public interface OrderGateway {

  boolean supports(String providerType);

  Map<String, Object> queryCourses(Map<String, Object> huoyuan,
                                   Map<String, Object> classRow,
                                   String school,
                                   String username,
                                   String password);

  Map<String, Object> submitOrder(Map<String, Object> huoyuan,
                                  Map<String, Object> classRow,
                                  Map<String, Object> orderRow);

  Map<String, Object> queryProgress(Map<String, Object> huoyuan, Map<String, Object> localOrder);

  Map<String, Object> repairOrder(Map<String, Object> huoyuan, Map<String, Object> localOrder);
}

