package com.qingka.minimal.djbz.xlph.service;

import java.util.Map;

public interface XlphSvc {
  Map<String, Object> list(Integer uid, Map<String, Object> payload);
}
