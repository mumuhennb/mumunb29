package com.qingka.minimal.xtgl.sppz.flsz.service;

import com.qingka.minimal.common.PageData;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszListItem;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSaveRequest;
import com.qingka.minimal.xtgl.sppz.flsz.dto.FlszSortRequest;
import java.util.List;

public interface FlszSvc {
  PageData<FlszListItem> list(
    Integer currentUid,
    int page,
    int size,
    String keyword,
    String display,
    String recommend
  );

  Integer create(Integer currentUid, FlszSaveRequest request);

  void update(Integer currentUid, Integer id, FlszSaveRequest request);

  void deleteOne(Integer currentUid, Integer id);

  void deleteBatch(Integer currentUid, List<Integer> ids);

  void bulk(Integer currentUid, String op, List<Integer> ids);

  int saveSort(Integer currentUid, List<FlszSortRequest.SortItem> list);

  List<Integer> hotRecommend(Integer currentUid, int topn);
}

