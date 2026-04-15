package com.qingka.minimal.wkgl.ljxd.service;

import com.qingka.minimal.wkgl.ljxd.dto.LegacyResult;
import com.qingka.minimal.wkgl.ljxd.dto.OrderClassListRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderBatchQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderProgressRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderQueryRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderRepairRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderFavoriteToggleRequest;
import com.qingka.minimal.wkgl.ljxd.dto.OrderSubmitRequest;

public interface LjxdService {
  LegacyResult getFenleiList(Integer uid);

  LegacyResult getClassList(Integer uid, OrderClassListRequest request);

  LegacyResult getClassListForBatch(Integer uid);

  LegacyResult getCommonClassList(Integer uid, Integer limit);

  LegacyResult getFavoriteCidList(Integer uid);

  LegacyResult toggleFavorite(Integer uid, OrderFavoriteToggleRequest request);

  LegacyResult queryCourses(Integer uid, OrderQueryRequest request);

  LegacyResult queryCoursesBatch(Integer uid, OrderBatchQueryRequest request);

  LegacyResult aiRevise(Integer uid, String text);

  LegacyResult addOrder(Integer uid, OrderSubmitRequest request);

  LegacyResult queryProgress(Integer uid, OrderProgressRequest request);

  LegacyResult repairOrder(Integer uid, OrderRepairRequest request);
}
