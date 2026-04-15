package com.qingka.minimal.grzx.dlgl.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.dlgl.dto.DlglActiveReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglAddReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglBatchDeleteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglInviteReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglLevelItem;
import com.qingka.minimal.grzx.dlgl.dto.DlglLevelOptionsRes;
import com.qingka.minimal.grzx.dlgl.dto.DlglListQuery;
import com.qingka.minimal.grzx.dlgl.dto.DlglPasswordResetReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglRateReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidMoneyReq;
import com.qingka.minimal.grzx.dlgl.dto.DlglUidReq;
import com.qingka.minimal.grzx.dlgl.mapper.DlglMap;
import com.qingka.minimal.grzx.dlgl.service.DlglSvc;
import com.qingka.minimal.security.AdminRoleSupport;
import com.qingka.minimal.service.WangkeLogSvc;
import com.qingka.minimal.security.PasswordCodec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DlglSvcImpl implements DlglSvc {
  private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final BigDecimal MIN_AGENT_RATE = new BigDecimal("0.2");
  private static final BigDecimal DEFAULT_KEY_OPEN_FEE = new BigDecimal("5");
  private static final BigDecimal RATE_CHANGE_FEE = new BigDecimal("3");
  private static final String DEFAULT_ADD_PASS = "abc123456";
  private static final int MIN_PASSWORD_LENGTH = 6;
  private static final int MAX_PASSWORD_LENGTH = 32;
  private static final String KEY_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

  private final DlglMap dlglMap;
  private final PasswordCodec passwordCodec;
  private final WangkeLogSvc wangkeLogSvc;
  private final AdminRoleSupport adminRoleSupport;
  private final SecureRandom secureRandom = new SecureRandom();

  public DlglSvcImpl(
    DlglMap dlglMap,
    PasswordCodec passwordCodec,
    WangkeLogSvc wangkeLogSvc,
    AdminRoleSupport adminRoleSupport
  ) {
    this.dlglMap = dlglMap;
    this.passwordCodec = passwordCodec;
    this.wangkeLogSvc = wangkeLogSvc;
    this.adminRoleSupport = adminRoleSupport;
  }

  @Override
  public Map<String, Object> listAgents(Integer currentUid, DlglListQuery query) {
    Map<String, Object> current = requireUser(currentUid);
    int pageNum = Math.max(query == null ? 1 : query.getCurrent(), 1);
    int pageSize = Math.max(query == null ? 20 : query.getSize(), 1);
    if (pageSize > 200) {
      pageSize = 200;
    }

    String keyword = trimToNull(query == null ? null : query.getQq());
    Integer typeValue = query == null ? null : query.getType();
    int type = typeValue == null ? 1 : typeValue;
    String status = trimToNull(query == null ? null : query.getStatus());
    boolean admin = isManager(currentUid, current);

    List<Object> args = new ArrayList<>();
    StringBuilder where = new StringBuilder(" WHERE 1=1");
    if (admin) {
      if (keyword == null) {
        where.append(
          " AND NOT EXISTS (SELECT 1 FROM qingka_wangke_user_role ur "
            + "JOIN qingka_wangke_role r ON r.id = ur.role_id "
            + "WHERE ur.uid = u.uid AND COALESCE(r.status,1)=1 AND COALESCE(r.enabled,1)=1 "
            + "AND UPPER(TRIM(IFNULL(r.role_key,''))) IN ('R_SUPER','R_ADMIN','SUPER','ADMIN'))"
        );
      } else {
        applyTypeFilter(where, args, type, keyword, null);
      }
    } else {
      if (keyword == null) {
        where.append(" AND u.uuid = ?");
        args.add(currentUid);
      } else {
        applyTypeFilter(where, args, type, keyword, currentUid);
      }
    }

    if ("0".equals(status) || "1".equals(status)) {
      where.append(" AND CAST(IFNULL(u.active,'0') AS CHAR) = ?");
      args.add(status);
    }

    int offset = (pageNum - 1) * pageSize;
    long total = dlglMap.countAgents(where.toString(), args);
    List<Map<String, Object>> rows = dlglMap.listAgents(where.toString(), args, offset, pageSize);

    List<Map<String, Object>> records = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      records.add(toListItem(row, admin));
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("records", records);
    out.put("total", total);
    out.put("current", pageNum);
    out.put("size", pageSize);
    return out;
  }

  @Override
  public Map<String, Object> agentDetail(Integer currentUid, Integer uid) {
    Map<String, Object> current = requireUser(currentUid);
    if (uid == null || uid <= 0) {
      throw new BizException(400, "uid不能为空");
    }
    Map<String, Object> target = requireUser(uid);
    ensureOperableTarget(currentUid, current, target);

    boolean admin = isManager(currentUid, current);
    Map<String, Object> detail = dlglMap.selectAgentDetail(uid);
    if (detail == null) {
      throw new BizException(404, "代理不存在");
    }

    Map<String, Object> item = toListItem(detail, admin);
    item.put("parentUser", txt(detail.get("parent_user")));
    item.put("parentName", txt(detail.get("parent_name")));
    return item;
  }

  @Override
  public DlglLevelOptionsRes levelOptions(Integer currentUid) {
    Map<String, Object> current = requireUser(currentUid);
    BigDecimal minRate = safeNum(toDecimal(current.get("addprice")));
    BigDecimal topUserAddprice = getConfigDecimal("agent_top_addprice", BigDecimal.ZERO);
    boolean flatOpenEnabled = configEnabled("agent_flat_open_enabled", false);
    boolean flatOpenAllowed = flatOpenEnabled && minRate.compareTo(topUserAddprice) == 0;
    boolean userHtkhEnabled = !"0".equals(getConfigText("user_htkh", "1"));
    BigDecimal flatOpenExtraFee = getConfigDecimal("agent_flat_open_extra_fee", BigDecimal.ZERO);
    if (flatOpenExtraFee.compareTo(BigDecimal.ZERO) < 0) {
      flatOpenExtraFee = BigDecimal.ZERO;
    }
    List<Map<String, Object>> rows = dlglMap.listLevels(minRate);

    List<DlglLevelItem> levels = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      DlglLevelItem item = new DlglLevelItem();
      item.setSort(toInt(row.get("sort"), 0));
      item.setName(txt(row.get("name")));
      item.setRate(scale2(toDecimal(row.get("rate"))));
      item.setMoney(scale2(toDecimal(row.get("money"))));
      levels.add(item);
    }

    DlglLevelOptionsRes res = new DlglLevelOptionsRes();
    res.setLevels(levels);
    res.setCurrentAddPrice(scale2(minRate));
    res.setUserKtmoney(getConfigDecimal("user_ktmoney", BigDecimal.ZERO));
    res.setDefaultPass(getConfigText("user_pass", DEFAULT_ADD_PASS));
    res.setAdmin(isManager(currentUid, current));
    res.setCrossRechargeEnabled(hasCrossRechargePermission(current));
    res.setUserHtkhEnabled(userHtkhEnabled);
    res.setFlatOpenAllowed(flatOpenAllowed);
    res.setAgentFlatOpenExtraFee(scale2(flatOpenExtraFee));
    res.setApiKeyOpenFee(resolveDlglKeyOpenFee());
    return res;
  }

  @Override
  @Transactional
  public void addAgent(Integer currentUid, DlglAddReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if ("0".equals(getConfigText("user_htkh", "1"))) {
      throw new BizException(400, "当前站点已关闭新增代理");
    }
    if (req == null) {
      throw new BizException(400, "请求参数不能为空");
    }

    String name = trimToNull(req.getName());
    String user = trimToNull(req.getUser());
    String pass = normalizePassword(req.getPass());
    BigDecimal targetRate = scale2(req.getAddprice());
    if (name == null || user == null || pass == null || targetRate.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "请求参数不完整");
    }
    if (!user.matches("^[1-9]\\d{4,10}$")) {
      throw new BizException(400, "账号必须为 QQ 号");
    }
    if (dlglMap.countByUser(user) > 0) {
      throw new BizException(400, "账号已存在");
    }
    if (dlglMap.countByName(name) > 0) {
      throw new BizException(400, "昵称已存在");
    }

    BigDecimal currentRate = safeNum(toDecimal(current.get("addprice")));
    BigDecimal topUserAddprice = getConfigDecimal("agent_top_addprice", BigDecimal.ZERO);
    boolean flatOpen = targetRate.compareTo(currentRate) == 0;
    boolean topUser = currentRate.compareTo(topUserAddprice) == 0;
    boolean flatOpenEnabled = configEnabled("agent_flat_open_enabled", false);
    if (targetRate.compareTo(currentRate) < 0) {
      throw new BizException(400, "下级费率不能低于当前用户费率");
    }
    if (flatOpen && (!flatOpenEnabled || !topUser)) {
      throw new BizException(400, "当前账号不支持平开");
    }
    if (targetRate.compareTo(MIN_AGENT_RATE) < 0) {
      throw new BizException(400, "费率不合法");
    }

    Map<String, Object> level = dlglMap.findLevelByRate(targetRate, "addkf");
    BigDecimal childRecharge = level == null ? BigDecimal.ZERO : safeNum(toDecimal(level.get("money")));
    BigDecimal kochu = calcDeduction(childRecharge, currentRate, targetRate);
    BigDecimal userKtmoney = getConfigDecimal("user_ktmoney", BigDecimal.ZERO);
    BigDecimal flatOpenExtra = flatOpen ? getConfigDecimal("agent_flat_open_extra_fee", BigDecimal.ZERO) : BigDecimal.ZERO;
    if (flatOpenExtra.compareTo(BigDecimal.ZERO) < 0) {
      flatOpenExtra = BigDecimal.ZERO;
    }
    BigDecimal totalDeduction = scale2(kochu.add(userKtmoney).add(flatOpenExtra));

    if (safeNum(toDecimal(current.get("money"))).compareTo(totalDeduction) < 0) {
      throw new BizException(400, "余额不足");
    }

    String inviteCode = generateUniqueInviteCode(5);
    Integer newUid = dlglMap.insertAgent(
      currentUid,
      user,
      passwordCodec.hash(pass),
      name,
      targetRate,
      nowText(),
      inviteCode,
      req
    );
    if (newUid == null || newUid <= 0) {
      throw new BizException(500, "新增代理失败");
    }

    deductMoney(currentUid, totalDeduction);
    if (childRecharge.compareTo(BigDecimal.ZERO) > 0) {
      increaseMoneyAndRecharge(newUid, childRecharge);
      recordAction(
        newUid,
        "上级充值",
        "上级[" + currentDisplayName(current) + "]为您充值 " + childRecharge.toPlainString() + " 元（新增代理赠送）",
        childRecharge
      );
    }
    recordAction(
      currentUid,
      "新增代理",
      "新增代理[" + user + "]成功，扣费 " + totalDeduction.toPlainString() + " 元",
      totalDeduction.negate()
    );
  }

  @Override
  @Transactional
  public void rechargeAgent(Integer currentUid, DlglUidMoneyReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if (req == null || req.getUid() == null || req.getMoney() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    BigDecimal recharge = scale2(req.getMoney());
    if (recharge.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "充值金额不正确");
    }
    if (!isManager(currentUid, current) && recharge.compareTo(new BigDecimal("10")) < 0) {
      throw new BizException(400, "普通代理充值金额需不小于10");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能给自己充值");
    }

    BigDecimal deduction = calcDeduction(
      recharge,
      safeNum(toDecimal(current.get("addprice"))),
      safeNum(toDecimal(target.get("addprice")))
    );
    if (deduction.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "扣费金额不正确");
    }
    if (safeNum(toDecimal(current.get("money"))).compareTo(deduction) < 0) {
      throw new BizException(400, "余额不足");
    }

    deductMoney(currentUid, deduction);
    increaseMoneyAndRecharge(req.getUid(), recharge);

    recordAction(
      currentUid,
      "代理充值",
      "给代理[" + txt(target.get("user")) + "]充值 " + recharge.toPlainString() + " 元，扣除 " + deduction.toPlainString() + " 元",
      deduction.negate()
    );
    recordAction(
      req.getUid(),
      "上级充值",
      "上级[" + currentDisplayName(current) + "]为您充值 " + recharge.toPlainString() + " 元",
      recharge
    );
  }

  @Override
  @Transactional
  public void deductAgent(Integer currentUid, DlglUidMoneyReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureManager(currentUid, current);
    if (req == null || req.getUid() == null || req.getMoney() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    BigDecimal deductAmount = scale2(req.getMoney());
    if (deductAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "扣费金额不正确");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能给自己扣费");
    }

    BigDecimal targetMoney = safeNum(toDecimal(target.get("money")));
    if (targetMoney.compareTo(deductAmount) < 0) {
      throw new BizException(400, "目标用户余额不足");
    }

    deductMoney(req.getUid(), deductAmount);
    increaseMoney(currentUid, deductAmount);

    recordAction(
      currentUid,
      "代理扣费",
      "扣减代理[" + txt(target.get("user")) + "]余额 " + deductAmount.toPlainString() + " 元并转入自己余额",
      deductAmount
    );
    recordAction(
      req.getUid(),
      "余额扣减",
      "管理员[" + currentDisplayName(current) + "]扣减您的余额 " + deductAmount.toPlainString() + " 元",
      deductAmount.negate()
    );
  }

  @Override
  @Transactional
  public void crossRecharge(Integer currentUid, DlglUidMoneyReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureCrossRechargePermission(current);
    if (req == null || req.getUid() == null || req.getMoney() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    BigDecimal recharge = scale2(req.getMoney());
    if (recharge.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "充值金额不正确");
    }

    Map<String, Object> target = requireUser(req.getUid());
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能给自己充值");
    }

    BigDecimal deduction = calcDeduction(
      recharge,
      safeNum(toDecimal(current.get("addprice"))),
      safeNum(toDecimal(target.get("addprice")))
    );
    if (deduction.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "扣费金额不正确");
    }
    if (safeNum(toDecimal(current.get("money"))).compareTo(deduction) < 0) {
      throw new BizException(400, "余额不足");
    }

    deductMoney(currentUid, deduction);
    increaseMoneyAndRecharge(req.getUid(), recharge);

    recordAction(
      currentUid,
      "跨户充值",
      "跨户给用户[" + txt(target.get("user")) + "]充值 " + recharge.toPlainString() + " 元，扣除 " + deduction.toPlainString() + " 元",
      deduction.negate()
    );
    recordAction(
      req.getUid(),
      "跨户充值",
      "用户[" + currentDisplayName(current) + "]为您跨户充值 " + recharge.toPlainString() + " 元",
      recharge
    );
  }

  @Override
  @Transactional
  public void updateRate(Integer currentUid, DlglRateReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if (req == null || req.getUid() == null || req.getAddprice() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    BigDecimal targetRate = scale2(req.getAddprice());
    if (targetRate.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "费率不合法");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能修改自身费率");
    }

    BigDecimal currentRate = safeNum(toDecimal(current.get("addprice")));
    BigDecimal oldRate = safeNum(toDecimal(target.get("addprice")));
    if (currentRate.compareTo(targetRate) > 0) {
      throw new BizException(400, "下级费率不能低于当前用户费率");
    }
    if (targetRate.compareTo(oldRate) == 0) {
      throw new BizException(400, "费率未变化");
    }
    if (!isManager(currentUid, current) && targetRate.compareTo(oldRate) > 0) {
      throw new BizException(400, "仅管理员可上调下级费率");
    }

    BigDecimal oldMoney = safeNum(toDecimal(target.get("money")));
    BigDecimal adjustedMoney = oldRate.compareTo(BigDecimal.ZERO) == 0
      ? oldMoney
      : scale2(oldMoney.multiply(targetRate).divide(oldRate, 6, RoundingMode.HALF_UP));
    BigDecimal moneyDiff = scale2(adjustedMoney.subtract(oldMoney));

    Map<String, Object> level = dlglMap.findLevelByRate(targetRate, "gjkf");
    BigDecimal bonus = level == null ? BigDecimal.ZERO : safeNum(toDecimal(level.get("money")));
    BigDecimal bonusDeduction = calcDeduction(bonus, currentRate, targetRate);
    BigDecimal totalDeduction = scale2(RATE_CHANGE_FEE.add(bonusDeduction));

    if (safeNum(toDecimal(current.get("money"))).compareTo(totalDeduction) < 0) {
      throw new BizException(400, "余额不足，无法修改费率");
    }

    if (dlglMap.updateRateAndMoney(req.getUid(), targetRate, adjustedMoney) <= 0) {
      throw new BizException(500, "修改费率失败");
    }

    deductMoney(currentUid, totalDeduction);
    recordAction(
      currentUid,
      "修改费率",
      "修改代理[" + txt(target.get("user")) + "]费率为 " + targetRate.toPlainString() + "，扣费 " + totalDeduction.toPlainString() + " 元",
      totalDeduction.negate()
    );
    recordAction(
      req.getUid(),
      "修改费率",
      "上级[" + currentDisplayName(current) + "]将您的费率调整为 " + targetRate.toPlainString(),
      moneyDiff
    );

    if (bonus.compareTo(BigDecimal.ZERO) > 0) {
      increaseMoneyAndRecharge(req.getUid(), bonus);
      recordAction(
        currentUid,
        "代理充值",
        "费率调整赠送代理[" + txt(target.get("user")) + "]充值 " + bonus.toPlainString() + " 元，扣费 " + bonusDeduction.toPlainString() + " 元",
        bonusDeduction.negate()
      );
      recordAction(
        req.getUid(),
        "上级充值",
        "上级[" + currentDisplayName(current) + "]为您赠送充值 " + bonus.toPlainString() + " 元",
        bonus
      );
    }
  }

  @Override
  @Transactional
  public void openAgentKey(Integer currentUid, DlglUidReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if (req == null || req.getUid() == null) {
      throw new BizException(400, "uid不能为空");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能为自己开通Key");
    }
    if (!normalizeKey(txt(target.get("api_key"))).isEmpty()) {
      throw new BizException(400, "Key已开通");
    }
    BigDecimal keyOpenFee = resolveDlglKeyOpenFee();
    if (safeNum(toDecimal(current.get("money"))).compareTo(keyOpenFee) < 0) {
      throw new BizException(400, "余额不足");
    }

    String apiKey = randomAlphaNum(16);
    if (dlglMap.updateApiKey(req.getUid(), apiKey) <= 0) {
      throw new BizException(500, "开通Key失败");
    }
    deductMoney(currentUid, keyOpenFee);
    recordAction(
      currentUid,
      "开通Key",
      "为 UID:" + req.getUid() + " 开通 Key，扣费 " + keyOpenFee.toPlainString() + " 元",
      keyOpenFee.negate()
    );
    recordAction(req.getUid(), "开通Key", "上级[" + currentDisplayName(current) + "]已为您开通 Key", BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void closeAgentKey(Integer currentUid, DlglUidReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if (req == null || req.getUid() == null) {
      throw new BizException(400, "uid不能为空");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能关闭自己的Key");
    }
    if (normalizeKey(txt(target.get("api_key"))).isEmpty()) {
      return;
    }

    if (dlglMap.updateApiKey(req.getUid(), "0") <= 0) {
      throw new BizException(500, "关闭Key失败");
    }

    recordAction(currentUid, "关闭Key", "关闭 UID:" + req.getUid() + " 的 Key", BigDecimal.ZERO);
    recordAction(req.getUid(), "关闭Key", "上级[" + currentDisplayName(current) + "]已关闭您的 Key", BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void setInviteCode(Integer currentUid, DlglInviteReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    if (req == null || req.getUid() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);

    String yqm = trimToNull(req.getYqm());
    if (yqm == null) {
      yqm = generateUniqueInviteCode(5);
    } else {
      if (!yqm.matches("^\\d{4,}$")) {
        throw new BizException(400, "邀请码必须为数字且不少于4位");
      }
      if (dlglMap.countInviteCode(yqm, req.getUid()) > 0) {
        throw new BizException(400, "邀请码已被使用");
      }
    }

    if (dlglMap.updateInviteCode(req.getUid(), yqm) <= 0) {
      throw new BizException(500, "设置邀请码失败");
    }

    recordAction(currentUid, "设置邀请码", "设置 UID:" + req.getUid() + " 的邀请码为 " + yqm, BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void toggleOnlineRechargeAuth(Integer currentUid, DlglUidReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureManager(currentUid, current);
    if (req == null || req.getUid() == null) {
      throw new BizException(400, "请求参数不完整");
    }

    Map<String, Object> target = requireUser(req.getUid());
    int currentVal = toInt(target.get("cz_auth"), 0);
    int next = currentVal == 1 ? 0 : 1;

    if (dlglMap.updateCzAuth(req.getUid(), next) <= 0) {
      throw new BizException(500, "切换在线充值权限失败");
    }

    String nextText = next == 1 ? "开启" : "关闭";
    recordAction(currentUid, "在线充值权限", "将 UID:" + req.getUid() + " 的在线充值权限" + nextText, BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void resetPassword(Integer currentUid, DlglPasswordResetReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureManager(currentUid, current);
    if (req == null || req.getUid() == null) {
      throw new BizException(400, "uid不能为空");
    }

    String pass = normalizePassword(req.getPass());
    if (pass == null) {
      throw new BizException(400, "密码长度需在6-32位");
    }

    Map<String, Object> target = requireUser(req.getUid());
    ensureOperableTarget(currentUid, current, target);
    if (toInt(current.get("uid"), 0) == toInt(target.get("uid"), 0)) {
      throw new BizException(400, "不能重置自身密码");
    }

    if (dlglMap.updatePassword(req.getUid(), passwordCodec.hash(pass)) <= 0) {
      throw new BizException(500, "重置密码失败");
    }

    recordAction(currentUid, "重置密码", "重置 UID:" + req.getUid() + " 的登录密码", BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void updateActive(Integer currentUid, DlglActiveReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureManager(currentUid, current);
    if (req == null || req.getUid() == null || req.getActive() == null) {
      throw new BizException(400, "请求参数不完整");
    }
    if (req.getActive() != 0 && req.getActive() != 1) {
      throw new BizException(400, "状态值不正确");
    }

    Map<String, Object> target = requireUser(req.getUid());
    int oldVal = "1".equals(txt(target.get("active"))) ? 1 : 0;
    if (oldVal == req.getActive()) {
      return;
    }

    if (dlglMap.updateActive(req.getUid(), req.getActive()) <= 0) {
      throw new BizException(500, "更新状态失败");
    }

    String actionText = req.getActive() == 1 ? "解封" : "封禁";
    recordAction(currentUid, "账号状态", actionText + " UID:" + req.getUid(), BigDecimal.ZERO);
    recordAction(req.getUid(), "账号状态", "上级[" + currentDisplayName(current) + "]已将您的账号设为" + (req.getActive() == 1 ? "正常" : "封禁"), BigDecimal.ZERO);
  }

  @Override
  @Transactional
  public void batchDelete(Integer currentUid, DlglBatchDeleteReq req, String ip) {
    Map<String, Object> current = requireUser(currentUid);
    ensureManager(currentUid, current);
    if (req == null || req.getUids() == null || req.getUids().isEmpty()) {
      throw new BizException(400, "请先选择要删除的代理");
    }

    Set<Integer> dedup = new HashSet<>();
    for (Integer uid : req.getUids()) {
      if (uid == null || uid <= 1 || uid.equals(currentUid)) {
        continue;
      }
      dedup.add(uid);
    }
    if (dedup.isEmpty()) {
      throw new BizException(400, "请选择有效的代理UID");
    }

    for (Integer uid : dedup) {
      dlglMap.deleteUser(uid);
      recordAction(currentUid, "删除代理", "删除代理 UID:" + uid, BigDecimal.ZERO);
    }
  }

  @Override
  @Transactional
  public void deleteOne(Integer currentUid, DlglUidReq req, String ip) {
    DlglBatchDeleteReq batchReq = new DlglBatchDeleteReq();
    List<Integer> ids = new ArrayList<>();
    if (req != null && req.getUid() != null) {
      ids.add(req.getUid());
    }
    batchReq.setUids(ids);
    batchDelete(currentUid, batchReq, ip);
  }

  private void applyTypeFilter(
    StringBuilder where,
    List<Object> args,
    int type,
    String keyword,
    Integer parentUid
  ) {
    if (parentUid != null) {
      where.append(" AND u.uuid = ?");
      args.add(parentUid);
    }

    switch (type) {
      case 1 -> {
        where.append(" AND u.uid = ?");
        args.add(toInt(keyword, -1));
      }
      case 2 -> {
        where.append(" AND u.user = ?");
        args.add(keyword);
      }
      case 3 -> {
        where.append(" AND u.yqm = ?");
        args.add(keyword);
      }
      case 4 -> {
        where.append(" AND u.name = ?");
        args.add(keyword);
      }
      case 5 -> {
        where.append(" AND CAST(IFNULL(u.addprice,0) AS DECIMAL(12,2)) = ?");
        args.add(safeNum(toDecimal(keyword)));
      }
      case 6 -> {
        where.append(" AND CAST(IFNULL(u.money,0) AS DECIMAL(12,2)) = ?");
        args.add(safeNum(toDecimal(keyword)));
      }
      case 7 -> {
        where.append(" AND IFNULL(u.endtime,'') > ?");
        args.add(keyword);
      }
      default -> {
        where.append(" AND u.user = ?");
        args.add(keyword);
      }
    }
  }

  private Map<String, Object> toListItem(Map<String, Object> row, boolean admin) {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("uid", toInt(row.get("uid"), 0));
    out.put("uuid", toInt(row.get("uuid"), 0));
    out.put("active", "1".equals(txt(row.get("active"))) ? 1 : 0);
    out.put("user", txt(row.get("user")));
    out.put("name", txt(row.get("name")));
    out.put("qq", txt(row.get("qq")));
    out.put("money", scale2(toDecimal(row.get("money"))));
    out.put("addprice", scale2(toDecimal(row.get("addprice"))));
    out.put("dd", toLong(row.get("dd")));
    out.put("dlNum", toLong(row.get("dl_num")));

    String key = normalizeKey(txt(row.get("api_key")));
    if (admin) {
      out.put("key", key);
    } else {
      out.put("key", key.isEmpty() ? "" : "__HIDDEN__");
    }

    out.put("yqm", txt(row.get("yqm")));
    out.put("zcz", scale2(toDecimal(row.get("zcz"))));
    out.put("addtime", txt(row.get("addtime")));
    out.put("endtime", txt(row.get("endtime")));
    out.put("czAuth", toInt(row.get("cz_auth"), 0));
    return out;
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "未登录");
    }
    Map<String, Object> user = dlglMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "用户不存在");
    }
    return user;
  }

  private void ensureOperableTarget(Integer currentUid, Map<String, Object> current, Map<String, Object> target) {
    if (isManager(currentUid, current)) {
      return;
    }
    Integer targetParentUid = toInt(target.get("uuid"), 0);
    Integer operatorUid = toInt(current.get("uid"), 0);
    if (!targetParentUid.equals(operatorUid)) {
      throw new BizException(403, "目标用户不是您的下级代理");
    }
  }

  private void ensureManager(Integer currentUid, Map<String, Object> current) {
    if (!isManager(currentUid, current)) {
      throw new BizException(403, "无权限");
    }
  }

  private void ensureCrossRechargePermission(Map<String, Object> current) {
    if (!hasCrossRechargePermission(current)) {
      throw new BizException(403, "无跨户充值权限");
    }
  }

  private boolean isManager(Integer currentUid, Map<String, Object> user) {
    return adminRoleSupport.isAdminOrSuper(currentUid);
  }

  private boolean hasCrossRechargePermission(Map<String, Object> user) {
    return "1".equals(txt(user.get("kuahu")));
  }

  private void deductMoney(Integer uid, BigDecimal amount) {
    BigDecimal value = scale2(amount);
    if (value.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    if (dlglMap.updateMoneySubtract(uid, value) <= 0) {
      throw new BizException(500, "扣费失败");
    }
  }

  private void increaseMoneyAndRecharge(Integer uid, BigDecimal amount) {
    BigDecimal value = scale2(amount);
    if (value.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    if (dlglMap.updateMoneyAddAndRecharge(uid, value) <= 0) {
      throw new BizException(500, "增加余额失败");
    }
  }

  private void increaseMoney(Integer uid, BigDecimal amount) {
    BigDecimal value = scale2(amount);
    if (value.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    if (dlglMap.updateMoneyAdd(uid, value) <= 0) {
      throw new BizException(500, "增加余额失败");
    }
  }

  private BigDecimal calcDeduction(BigDecimal amount, BigDecimal currentRate, BigDecimal targetRate) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    if (targetRate == null || targetRate.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    return scale2(amount.multiply(safeNum(currentRate)).divide(targetRate, 6, RoundingMode.HALF_UP));
  }

  private String generateUniqueInviteCode(int len) {
    for (int i = 0; i < 8; i++) {
      String code = randomDigits(len);
      if (dlglMap.countInviteCode(code, null) == 0) {
        return code;
      }
    }
    return randomDigits(len + 1);
  }

  private String randomDigits(int len) {
    int safeLen = Math.max(len, 4);
    StringBuilder builder = new StringBuilder(safeLen);
    for (int i = 0; i < safeLen; i++) {
      int min = i == 0 ? 1 : 0;
      builder.append(secureRandom.nextInt(10 - min) + min);
    }
    return builder.toString();
  }

  private String randomAlphaNum(int len) {
    int safeLen = Math.max(len, 8);
    StringBuilder builder = new StringBuilder(safeLen);
    for (int i = 0; i < safeLen; i++) {
      builder.append(KEY_CHARS.charAt(secureRandom.nextInt(KEY_CHARS.length())));
    }
    return builder.toString();
  }

  private String normalizeKey(String key) {
    String value = trimToNull(key);
    if (value == null || "0".equals(value)) {
      return "";
    }
    return value;
  }

  private String normalizePassword(String password) {
    String value = trimToNull(password);
    if (value == null) {
      return null;
    }
    int len = value.length();
    if (len < MIN_PASSWORD_LENGTH || len > MAX_PASSWORD_LENGTH) {
      return null;
    }
    return value;
  }

  private String currentDisplayName(Map<String, Object> user) {
    String name = trimToNull(txt(user.get("name")));
    if (name != null) {
      return name;
    }
    return txt(user.get("user"));
  }

  private BigDecimal resolveDlglKeyOpenFee() {
    BigDecimal value = getConfigDecimal("apikeyfy", DEFAULT_KEY_OPEN_FEE);
    if (value.compareTo(BigDecimal.ZERO) < 0) {
      return BigDecimal.ZERO;
    }
    return scale2(value);
  }

  private String getConfigText(String key, String defaultValue) {
    String value = dlglMap.findConfigValue(key);
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    return value.trim();
  }

  private BigDecimal getConfigDecimal(String key, BigDecimal defaultValue) {
    String value = dlglMap.findConfigValue(key);
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    try {
      return scale2(new BigDecimal(value.trim()));
    } catch (Exception ignore) {
      return defaultValue;
    }
  }

  private boolean configEnabled(String key, boolean defaultValue) {
    String value = dlglMap.findConfigValue(key);
    if (value == null || value.isBlank()) {
      return defaultValue;
    }
    String text = value.trim().toLowerCase();
    return "1".equals(text) || "true".equals(text) || "on".equals(text) || "yes".equals(text);
  }

  private void recordAction(Integer uid, String type, String text, BigDecimal money) {
    String actionType = trimToNull(type);
    if (actionType == null) {
      actionType = "代理管理";
    }

    String actionText = sanitizeLogText(text);
    String moneyText = formatMoney(money);
    wangkeLogSvc.recordAction(uid == null ? 0 : uid, actionType, actionText, moneyText);
  }

  private String sanitizeLogText(String text) {
    String safe = text == null ? "" : text.replaceAll("\\s+", " ").trim();
    if (safe.isEmpty()) {
      return "-";
    }
    return safe.length() <= 200 ? safe : safe.substring(0, 200);
  }

  private String formatMoney(BigDecimal money) {
    BigDecimal value = scale2(safeNum(money));
    if (value.compareTo(BigDecimal.ZERO) == 0) {
      return "0";
    }
    String out = value.toPlainString();
    if (value.compareTo(BigDecimal.ZERO) > 0) {
      return "+" + out;
    }
    return out;
  }

  private String nowText() {
    return LocalDateTime.now().format(DATE_TIME_FMT);
  }

  private String txt(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private Integer toInt(Object value, int defaultValue) {
    if (value == null) {
      return defaultValue;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return defaultValue;
      }
      return Integer.parseInt(text);
    } catch (Exception ignore) {
      return defaultValue;
    }
  }

  private long toLong(Object value) {
    if (value == null) {
      return 0L;
    }
    if (value instanceof Number number) {
      return number.longValue();
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return 0L;
      }
      return Long.parseLong(text);
    } catch (Exception ignore) {
      return 0L;
    }
  }

  private BigDecimal toDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal number) {
      return number;
    }
    if (value instanceof Number number) {
      return BigDecimal.valueOf(number.doubleValue());
    }
    try {
      String text = String.valueOf(value).trim();
      if (text.isEmpty()) {
        return BigDecimal.ZERO;
      }
      return new BigDecimal(text);
    } catch (Exception ignore) {
      return BigDecimal.ZERO;
    }
  }

  private BigDecimal safeNum(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private BigDecimal scale2(BigDecimal value) {
    return safeNum(value).setScale(2, RoundingMode.HALF_UP);
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }
}
