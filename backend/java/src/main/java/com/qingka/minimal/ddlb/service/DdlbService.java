package com.qingka.minimal.ddlb.service;

import java.util.List;
import java.util.Map;

public interface DdlbService {
  List<Map<String, Object>> classOptions(Integer currentUid);

  Map<String, Object> orderList(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> statusOrder(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> batchSync(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> batchResubmit(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> batchDelete(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> syncOrderManual(Integer currentUid, Integer oid);

  Map<String, Object> syncOrder(Integer currentUid, Integer oid);

  Map<String, Object> resubmitOrderManual(Integer currentUid, Integer oid);

  Map<String, Object> resubmitOrder(Integer currentUid, Integer oid);

  Map<String, Object> stopOrder(Integer currentUid, Integer oid);

  Map<String, Object> priorityOrder(Integer currentUid, Integer oid);

  Map<String, Object> feedback(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> changePassword(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> redock(Integer currentUid, Integer oid);

  Map<String, Object> runLog(Integer currentUid, Integer oid);

  Map<String, Object> orderTrace(Integer currentUid, Integer oid);

  Map<String, Object> zhsLog(Integer currentUid, Integer oid);

  Map<String, Object> yjyStudyLog(Integer currentUid, Integer oid);

  Map<String, Object> submitTicket(Integer currentUid, Map<String, Object> payload);

  Map<String, Object> getProjectOptions(Integer currentUid, Integer oid);

  Map<String, Object> switchProject(Integer currentUid, Map<String, Object> payload);
}
