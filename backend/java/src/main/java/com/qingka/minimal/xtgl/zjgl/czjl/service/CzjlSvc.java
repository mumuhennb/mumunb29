package com.qingka.minimal.xtgl.zjgl.czjl.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;

public interface CzjlSvc {
  PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String paytype
  );
}
