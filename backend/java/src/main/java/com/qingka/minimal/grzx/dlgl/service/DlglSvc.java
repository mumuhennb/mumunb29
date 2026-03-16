package com.qingka.minimal.grzx.dlgl.service;

import com.qingka.minimal.grzx.dlgl.dto.DlglActiveReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglAddReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglBatchDeleteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglInviteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglLevelOptionsRes;
import com.qingka.minimal.grzx.dlgl.dto.DlglListQuery;
import com.qingka.minimal.grzx.dlgl.dto.DlglPasswordResetReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglRateReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidMoneyReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidReq;
import java.util.Map;

public interface DlglSvc {
  Map<String, Object> listAgents(Integer currentUid, DlglListQuery query);

  Map<String, Object> agentDetail(Integer currentUid, Integer uid);

  DlglLevelOptionsRes levelOptions(Integer currentUid);

  void addAgent(Integer currentUid, DlglAddReq req, String ip);

  void rechargeAgent(Integer currentUid, DlglUidMoneyReq req, String ip);

  void deductAgent(Integer currentUid, DlglUidMoneyReq req, String ip);

  void crossRecharge(Integer currentUid, DlglUidMoneyReq req, String ip);

  void updateRate(Integer currentUid, DlglRateReq req, String ip);

  void openAgentKey(Integer currentUid, DlglUidReq req, String ip);

  void closeAgentKey(Integer currentUid, DlglUidReq req, String ip);

  void setInviteCode(Integer currentUid, DlglInviteReq req, String ip);

  void toggleOnlineRechargeAuth(Integer currentUid, DlglUidReq req, String ip);

  void resetPassword(Integer currentUid, DlglPasswordResetReq req, String ip);

  void updateActive(Integer currentUid, DlglActiveReq req, String ip);

  void batchDelete(Integer currentUid, DlglBatchDeleteReq req, String ip);

  void deleteOne(Integer currentUid, DlglUidReq req, String ip);
}
