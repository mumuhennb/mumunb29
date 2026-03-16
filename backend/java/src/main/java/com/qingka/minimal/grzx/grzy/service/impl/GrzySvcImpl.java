package com.qingka.minimal.grzx.grzy.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.grzx.grzy.dto.GrzyInviteCodeRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyKeyActionRes;
import com.qingka.minimal.grzx.grzy.dto.GrzyParentMigrateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyPasswordUpdateReq;
import com.qingka.minimal.grzx.grzy.dto.GrzyProfileUpdateReq;
import com.qingka.minimal.grzx.grzy.mapper.GrzyMap;
import com.qingka.minimal.grzx.grzy.service.GrzySvc;
import com.qingka.minimal.service.WangkeLogSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrzySvcImpl implements GrzySvc {
  private static final BigDecimal KEY_OPEN_THRESHOLD = new BigDecimal("300");
  private static final BigDecimal KEY_OPEN_FEE = new BigDecimal("10");
  private static final String KEY_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

  private final GrzyMap grzyMap;
  private final WangkeLogSvc wangkeLogSvc;
  private final SecureRandom secureRandom = new SecureRandom();

  public GrzySvcImpl(GrzyMap grzyMap, WangkeLogSvc wangkeLogSvc) {
    this.grzyMap = grzyMap;
    this.wangkeLogSvc = wangkeLogSvc;
  }

  @Override
  public Map<String, Object> info(Integer uid) {
    Map<String, Object> raw = requireUser(uid);
    return grzyMap.normalizeInfoPayload(raw);
  }

  @Override
  @Transactional
  public void updateProfile(Integer uid, GrzyProfileUpdateReq req) {
    Map<String, Object> current = requireUser(uid);
    if (req == null) {
      throw new BizException(400, "\u8BF7\u6C42\u53C2\u6570\u4E0D\u80FD\u4E3A\u7A7A");
    }

    BigDecimal incomingYqprice = req.getYqprice();
    if (incomingYqprice != null && !isAdmin(uid)) {
      BigDecimal currentRate = toBigDecimal(current.get("addprice"));
      if (incomingYqprice.compareTo(currentRate) < 0 || incomingYqprice.compareTo(BigDecimal.ZERO) < 0) {
        throw new BizException(400, "\u9080\u8BF7\u8D39\u7387\u4E0D\u80FD\u4F4E\u4E8E\u5F53\u524D\u8D39\u7387");
      }
    }

    Map<String, Object> updates = new LinkedHashMap<>();
    if (req.getName() != null) {
      updates.put("name", req.getName().trim());
    }
    if (req.getPass() != null) {
      updates.put("pass", req.getPass().trim());
    }
    if (incomingYqprice != null) {
      updates.put("yqprice", scale2(incomingYqprice));
    }
    if (req.getQq() != null) {
      updates.put("qq", req.getQq().trim());
    }
    if (req.getWx() != null) {
      updates.put("wx", req.getWx().trim());
    }
    if (req.getTgBotToken() != null) {
      updates.put("tg_bot_token", req.getTgBotToken().trim());
    }
    if (req.getTgChatId() != null) {
      updates.put("tg_chat_id", req.getTgChatId().trim());
    }
    if (req.getNotice() != null) {
      updates.put("notice", req.getNotice().trim());
    }
    if (req.getEmail() != null) {
      updates.put("email", req.getEmail().trim());
    }
    if (req.getWxshowdoc() != null) {
      updates.put("wxshowdoc", req.getWxshowdoc().trim());
    }

    if (updates.isEmpty()) {
      throw new BizException(400, "\u6CA1\u6709\u53EF\u66F4\u65B0\u7684\u5B57\u6BB5");
    }

    if (grzyMap.updateProfileByUid(uid, updates) <= 0) {
      throw new BizException(500, "\u4FDD\u5B58\u5931\u8D25");
    }
  }

  @Override
  @Transactional
  public void updatePassword(Integer uid, GrzyPasswordUpdateReq req) {
    requireUser(uid);
    if (req == null) {
      throw new BizException(400, "\u8BF7\u6C42\u53C2\u6570\u4E0D\u80FD\u4E3A\u7A7A");
    }

    String oldPassword = trimToNull(req.getOldPassword());
    String newPassword = trimToNull(req.getNewPassword());
    String confirmPassword = trimToNull(req.getConfirmPassword());
    if (oldPassword == null || newPassword == null || confirmPassword == null) {
      throw new BizException(400, "\u8BF7\u586B\u5199\u5B8C\u6574\u5BC6\u7801\u4FE1\u606F");
    }

    String currentPassword = defaultText(grzyMap.selectPasswordByUid(uid));
    if (!oldPassword.equals(currentPassword)) {
      throw new BizException(400, "\u539F\u59CB\u5BC6\u7801\u9519\u8BEF");
    }
    if (!newPassword.equals(confirmPassword)) {
      throw new BizException(400, "\u4E24\u6B21\u8F93\u5165\u7684\u65B0\u5BC6\u7801\u4E0D\u4E00\u81F4");
    }
    if (newPassword.length() < 6) {
      throw new BizException(400, "\u65B0\u5BC6\u7801\u957F\u5EA6\u4E0D\u80FD\u5C0F\u4E8E 6 \u4F4D");
    }

    if (grzyMap.updatePasswordByUid(uid, newPassword) <= 0) {
      throw new BizException(500, "\u4FEE\u6539\u5BC6\u7801\u5931\u8D25");
    }
    recordActionSafe(uid, "\u4FEE\u6539\u5BC6\u7801", "\u4FEE\u6539\u767B\u5F55\u5BC6\u7801\u6210\u529F");
  }

  @Override
  @Transactional
  public Map<String, Object> migrateParent(Integer uid, GrzyParentMigrateReq req) {
    Map<String, Object> current = requireUser(uid);
    if (req == null) {
      throw new BizException(400, "\u8BF7\u6C42\u53C2\u6570\u4E0D\u80FD\u4E3A\u7A7A");
    }

    String enableFlag = trimToNull(grzyMap.selectConfigValue("sjqykg"));
    if (!"1".equals(enableFlag)) {
      throw new BizException(403, "\u4E0A\u7EA7\u8FC1\u79FB\u529F\u80FD\u5DF2\u5173\u95ED");
    }

    Integer targetParentUid = req.getParentUid();
    String inviteCode = trimToNull(req.getInviteCode());
    if (targetParentUid == null || targetParentUid <= 0) {
      throw new BizException(400, "\u8BF7\u586B\u5199\u6B63\u786E\u7684\u4E0A\u7EA7UID");
    }
    if (inviteCode == null) {
      throw new BizException(400, "\u8BF7\u586B\u5199\u9080\u8BF7\u7801");
    }
    if (targetParentUid.equals(uid)) {
      throw new BizException(400, "\u4E0A\u7EA7UID\u4E0D\u80FD\u4E3A\u5F53\u524D\u7528\u6237");
    }

    Integer oldParentUid = toInteger(current.get("uuid"));
    if (oldParentUid != null && oldParentUid.equals(targetParentUid)) {
      throw new BizException(400, "\u5F53\u524D\u4E0A\u7EA7\u672A\u53D1\u751F\u53D8\u5316");
    }

    Map<String, Object> targetParent = requireUser(targetParentUid);
    String targetInviteCode = trimToNull(toText(targetParent.get("yqm")));
    if (targetInviteCode == null || !targetInviteCode.equals(inviteCode)) {
      throw new BizException(400, "\u9080\u8BF7\u7801\u9519\u8BEF\u6216\u4E0A\u7EA7\u8D26\u53F7\u4E0D\u5339\u914D");
    }

    if (grzyMap.updateParentUidByUid(uid, targetParentUid) <= 0) {
      throw new BizException(500, "\u4E0A\u7EA7\u8FC1\u79FB\u5931\u8D25");
    }

    String oldParentText = oldParentUid == null ? "0" : String.valueOf(oldParentUid);
    recordActionSafe(
      uid,
      "\u4E0A\u7EA7\u8FC1\u79FB",
      "\u4E0A\u7EA7\u8FC1\u79FB\u6210\u529F\uff1A\u539F\u4E0A\u7EA7UID=" + oldParentText + "\uFF0C\u65B0\u4E0A\u7EA7UID=" + targetParentUid
    );

    if (oldParentUid != null && oldParentUid > 0 && !oldParentUid.equals(targetParentUid)) {
      recordActionSafe(
        oldParentUid,
        "\u4E0B\u7EA7\u8FC1\u79FB",
        "\u4E0B\u7EA7UID=" + uid + "\u5DF2\u8FC1\u79FB\u81F3UID=" + targetParentUid
      );
    }

    recordActionSafe(
      targetParentUid,
      "\u63A5\u6536\u4E0B\u7EA7",
      "\u63A5\u6536\u4E0B\u7EA7UID=" + uid + "\uFF08\u6765\u6E90\u4E0A\u7EA7UID=" + oldParentText + "\uFF09"
    );

    Map<String, Object> res = new LinkedHashMap<>();
    res.put("uid", uid);
    res.put("oldParentUid", oldParentUid == null ? 0 : oldParentUid);
    res.put("newParentUid", targetParentUid);
    res.put("message", "\u4E0A\u7EA7\u8FC1\u79FB\u6210\u529F");
    return res;
  }

  @Override
  @Transactional
  public GrzyKeyActionRes openApiKey(Integer uid) {
    Map<String, Object> current = requireUser(uid);
    BigDecimal balance = toBigDecimal(current.get("money"));
    if (balance.compareTo(KEY_OPEN_THRESHOLD) < 0 && balance.compareTo(KEY_OPEN_FEE) < 0) {
      throw new BizException(400, "\u4F59\u989D\u4E0D\u8DB3");
    }

    String newKey = randomAlphaNum(16);
    if (grzyMap.updateApiKeyByUid(uid, newKey) <= 0) {
      throw new BizException(500, "\u5F00\u901A\u5931\u8D25");
    }

    GrzyKeyActionRes res = new GrzyKeyActionRes();
    res.setKey(newKey);
    if (balance.compareTo(KEY_OPEN_THRESHOLD) < 0) {
      if (grzyMap.decreaseMoneyByUid(uid, KEY_OPEN_FEE) <= 0) {
        throw new BizException(500, "\u6263\u8D39\u5931\u8D25");
      }
      res.setMsg("\u82B1\u8D39 10 \u79EF\u5206\u5F00\u901A\u63A5\u53E3\u6210\u529F");
      res.setCost(KEY_OPEN_FEE);
      res.setFree(false);
      return res;
    }

    res.setMsg("\u514D\u8D39\u5F00\u901A\u6210\u529F");
    res.setCost(BigDecimal.ZERO);
    res.setFree(true);
    return res;
  }

  @Override
  @Transactional
  public GrzyKeyActionRes refreshApiKey(Integer uid) {
    Map<String, Object> current = requireUser(uid);
    String oldKey = trimToNull(toText(current.get("key")));
    if (oldKey == null || "0".equals(oldKey)) {
      throw new BizException(400, "\u8BF7\u5148\u5F00\u901A Key");
    }

    String newKey = randomAlphaNum(16);
    if (grzyMap.updateApiKeyByUid(uid, newKey) <= 0) {
      throw new BizException(500, "\u66F4\u6362\u5931\u8D25");
    }

    GrzyKeyActionRes res = new GrzyKeyActionRes();
    res.setMsg("\u66F4\u6362\u6210\u529F");
    res.setKey(newKey);
    res.setCost(BigDecimal.ZERO);
    res.setFree(true);
    return res;
  }

  @Override
  @Transactional
  public GrzyKeyActionRes closeApiKey(Integer uid) {
    Map<String, Object> current = requireUser(uid);
    String oldKey = trimToNull(toText(current.get("key")));
    if (oldKey == null || "0".equals(oldKey)) {
      throw new BizException(400, "\u8BF7\u5148\u5F00\u901A Key");
    }
    if (grzyMap.updateApiKeyByUid(uid, "0") <= 0) {
      throw new BizException(500, "\u5173\u95ED\u5931\u8D25");
    }

    GrzyKeyActionRes res = new GrzyKeyActionRes();
    res.setMsg("\u5173\u95ED\u6210\u529F");
    res.setKey("0");
    res.setCost(BigDecimal.ZERO);
    res.setFree(true);
    return res;
  }

  @Override
  @Transactional
  public GrzyInviteCodeRes regenerateInviteCode(Integer uid) {
    Map<String, Object> current = requireUser(uid);
    String oldCode = trimToNull(toText(current.get("yqm")));
    String code = generateUniqueInviteCode(uid, oldCode);

    GrzyInviteCodeRes res = new GrzyInviteCodeRes();
    res.setYqm(code);
    recordActionSafe(
      uid,
      "\u8BBE\u7F6E\u9080\u8BF7\u7801",
      (oldCode == null ? "\u5F00\u901A" : "\u66F4\u6362") + "\u9080\u8BF7\u7801\u6210\u529F\uFF1A" + code
    );
    return res;
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "\u672A\u767B\u5F55");
    }
    Map<String, Object> user = grzyMap.selectInfoByUid(uid);
    if (user == null) {
      throw new BizException(404, "\u7528\u6237\u4E0D\u5B58\u5728");
    }
    return user;
  }

  private String generateUniqueInviteCode(Integer uid, String oldCode) {
    for (int i = 0; i < 40; i += 1) {
      int length = 4 + secureRandom.nextInt(3);
      String code = randomDigits(length);
      if (oldCode != null && oldCode.equals(code)) {
        continue;
      }
      if (grzyMap.updateInviteCodeByUidIfUnique(uid, code) > 0) {
        return code;
      }
    }
    throw new BizException(500, "\u9080\u8BF7\u7801\u751F\u6210\u5931\u8D25\uFF0C\u8BF7\u7A0D\u540E\u91CD\u8BD5");
  }

  private void recordActionSafe(Integer uid, String type, String text) {
    try {
      String safeType = trimToNull(type);
      String safeText = trimToNull(text);
      wangkeLogSvc.recordAction(uid == null ? 0 : uid, safeType == null ? "-" : safeType, safeText == null ? "-" : safeText, "0");
    } catch (Exception ignore) {}
  }

  private boolean isAdmin(Integer uid) {
    return uid != null && uid == 1;
  }

  private Integer toInteger(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number number) {
      return number.intValue();
    }
    try {
      return Integer.parseInt(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return null;
    }
  }

  private String randomDigits(int length) {
    int safeLength = Math.max(length, 4);
    StringBuilder builder = new StringBuilder(safeLength);
    for (int i = 0; i < safeLength; i += 1) {
      int from = i == 0 ? 1 : 0;
      builder.append(secureRandom.nextInt(10 - from) + from);
    }
    return builder.toString();
  }

  private String randomAlphaNum(int length) {
    int safeLength = Math.max(length, 8);
    StringBuilder builder = new StringBuilder(safeLength);
    for (int i = 0; i < safeLength; i += 1) {
      builder.append(KEY_CHARS.charAt(secureRandom.nextInt(KEY_CHARS.length())));
    }
    return builder.toString();
  }

  private BigDecimal toBigDecimal(Object value) {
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
      return new BigDecimal(String.valueOf(value).trim());
    } catch (Exception ignore) {
      return BigDecimal.ZERO;
    }
  }

  private BigDecimal scale2(BigDecimal value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    return value.setScale(2, RoundingMode.HALF_UP);
  }

  private String trimToNull(String text) {
    if (text == null) {
      return null;
    }
    String val = text.trim();
    return val.isEmpty() ? null : val;
  }

  private String defaultText(String text) {
    return text == null ? "" : text;
  }

  private String toText(Object value) {
    return value == null ? "" : String.valueOf(value);
  }
}
