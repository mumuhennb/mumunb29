package com.qingka.minimal.xtgl.sjtj.phb.service;

import java.util.Map;

public interface PhbSvc {
  Map<String, Object> getOverview(Integer currentUid, String period, String dateText);
}
