package com.qingka.minimal.zxcz.zxsc.service.impl;

import com.qingka.common.exception.BizException;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscSaveReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscTestPayReq;
import com.qingka.minimal.zxcz.zxsc.dto.ZxscWithdrawReq;
import com.qingka.minimal.zxcz.zxsc.mapper.ZxscMap;
import com.qingka.minimal.zxcz.zxsc.service.ZxscSvc;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ZxscSvcImpl implements ZxscSvc {
  private static final Set<String> ALLOWED_PAY_TYPES = Set.of("wxpay", "alipay", "qqpay");
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(5))
    .followRedirects(HttpClient.Redirect.NORMAL)
    .build();

  private final ZxscMap zxscMap;

  public ZxscSvcImpl(ZxscMap zxscMap) {
    this.zxscMap = zxscMap;
  }

  @Override
  @Transactional
  public Map<String, Object> getConfig(Integer uid) {
    Map<String, Object> user = requireUser(uid);
    Map<String, Object> setting = ensureShopSetting(uid, user);
    Map<String, Object> stats = buildStats(uid);
    boolean shopOpenEnabled = isShopOpenEnabled();

    BigDecimal userMoney = decimal(user.get("money"));
    BigDecimal unlockMinBalance = cfgDecCompat("online_zdye", "shop_unlock_min_balance", "10");
    boolean locked = userMoney.compareTo(unlockMinBalance) < 0 || !shopOpenEnabled;

    Map<String, Object> merchant = new LinkedHashMap<>();
    String settleMode = txt(setting.get("settle_mode"));
    merchant.put("shopMsg", txt(setting.get("shop_notice")));
    merchant.put("isdf", "platform".equalsIgnoreCase(settleMode) ? "0" : "1");
    merchant.put("txAccount", txt(setting.get("tx_account")));
    merchant.put("codepayUrl", txt(setting.get("pay_api_url")));
    merchant.put("codepayId", txt(setting.get("pay_pid")));
    merchant.put("codepayKey", txt(setting.get("pay_key")));
    merchant.put("paymentMethods", normalizedMethods(txt(setting.get("pay_methods"))));
    merchant.put("template", String.valueOf(toInt(setting.get("template"), 1)));

    Map<String, Object> withdrawCfg = new LinkedHashMap<>();
    withdrawCfg.put("feeRate", cfgDecCompat("online_txsxf", "withdraw_fee_rate", "0"));
    withdrawCfg.put("minAmount", cfgDecCompat("online_txzdje", "withdraw_min_amount", "0"));
    withdrawCfg.put("maxAmount", cfgDecCompat("online_txzgje", "withdraw_max_amount", "0"));
    withdrawCfg.put("enabled", cfgIntCompat("online_ktx", "withdraw_enabled", 1) == 1);

    Map<String, Object> out = new LinkedHashMap<>();
    Map<String, Object> userInfo = new LinkedHashMap<>();
    userInfo.put("uid", toInt(user.get("uid"), 0));
    userInfo.put("user", txt(user.get("user")));
    userInfo.put("name", txt(user.get("name")));
    userInfo.put("money", userMoney.setScale(3, RoundingMode.HALF_UP));
    out.put("user", userInfo);
    out.put("yqm", txt(setting.get("yqm")));
    out.put("merchant", merchant);
    out.put("stats", stats);
    out.put("withdrawCfg", withdrawCfg);
    out.put("unlockMinBalance", unlockMinBalance);
    out.put("shopOpenEnabled", shopOpenEnabled);
    out.put("locked", locked);
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> saveConfig(Integer uid, ZxscSaveReq req) {
    Map<String, Object> user = requireUser(uid);
    requireShopOpenEnabled();
    Map<String, Object> setting = ensureShopSetting(uid, user);
    if (req == null) {
      throw new BizException(400, "请求参数不能为空");
    }

    String isdf = txt(req.getIsdf());
    if (!"0".equals(isdf) && !"1".equals(isdf)) {
      isdf = "1";
    }
    String settleMode = "0".equals(isdf) ? "platform" : "merchant";

    String shopMsg = safe(txt(req.getShopMsg()));
    String txAccount = safe(txt(req.getTxAccount()));
    String payApiUrl = safe(txt(req.getCodepayUrl()));
    String payPid = safe(txt(req.getCodepayId()));
    String payKey = safe(txt(req.getCodepayKey()));
    String payMethods = normalizedMethods(txt(req.getPaymentMethods()));
    int template = parseTemplate(req.getTemplate());

    if ("merchant".equals(settleMode)) {
      if (payApiUrl.isEmpty() || payPid.isEmpty() || payKey.isEmpty()) {
        throw new BizException(400, "自行收款模式请填写完整支付配置");
      }
      if (payMethods.isEmpty()) {
        throw new BizException(400, "请至少选择一种支付方式");
      }
    } else {
      if (txAccount.isEmpty()) {
        throw new BizException(400, "平台代收模式请填写提现账号");
      }
    }

    int changed = zxscMap.updateShopSetting(
      uid,
      shopMsg,
      template,
      settleMode,
      txAccount,
      payApiUrl,
      payPid,
      payKey,
      payMethods
    );
    if (changed <= 0) {
      throw new BizException(500, "保存失败");
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("ok", true);
    out.put("msg", "保存成功");
    out.put("yqm", txt(setting.get("yqm")));
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> refreshYqm(Integer uid) {
    Map<String, Object> user = requireUser(uid);
    requireShopOpenEnabled();
    ensureShopSetting(uid, user);

    String yqm;
    int loops = 0;
    do {
      loops += 1;
      yqm = randomDigits(6 + (loops / 8));
    } while (zxscMap.countYqmInShop(yqm) > 0L && loops < 24);

    if (zxscMap.updateYqm(uid, yqm) <= 0) {
      throw new BizException(500, "重置邀请码失败");
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("yqm", yqm);
    out.put("msg", "邀请码重置成功");
    return out;
  }

  @Override
  @Transactional
  public Map<String, Object> getStats(Integer uid) {
    requireUser(uid);
    requireShopOpenEnabled();
    return buildStats(uid);
  }

  @Override
  @Transactional
  public Map<String, Object> submitWithdraw(Integer uid, ZxscWithdrawReq req) {
    requireUser(uid);
    requireShopOpenEnabled();
    if (req == null || req.getMoney() == null) {
      throw new BizException(400, "提现金额不能为空");
    }
    if (cfgIntCompat("online_ktx", "withdraw_enabled", 1) != 1) {
      throw new BizException(400, "提现功能已关闭");
    }

    BigDecimal money = req.getMoney().setScale(2, RoundingMode.HALF_UP);
    if (money.compareTo(BigDecimal.ZERO) <= 0) {
      throw new BizException(400, "提现金额必须大于0");
    }

    BigDecimal minAmount = cfgDecCompat("online_txzdje", "withdraw_min_amount", "0");
    if (minAmount.compareTo(BigDecimal.ZERO) > 0 && money.compareTo(minAmount) < 0) {
      throw new BizException(400, "提现金额不能低于 " + minAmount.toPlainString());
    }

    BigDecimal maxAmount = cfgDecCompat("online_txzgje", "withdraw_max_amount", "0");
    if (maxAmount.compareTo(BigDecimal.ZERO) > 0 && money.compareTo(maxAmount) > 0) {
      throw new BizException(400, "提现金额不能超过 " + maxAmount.toPlainString());
    }

    String type = txt(req.getType()).toLowerCase(Locale.ROOT);
    if (!"local".equals(type) && !"alipay".equals(type)) {
      throw new BizException(400, "提现方式错误");
    }
    String account = safe(txt(req.getAccount()));
    if ("alipay".equals(type) && account.isEmpty()) {
      throw new BizException(400, "支付宝提现请填写账号");
    }
    if ("local".equals(type)) {
      account = "";
    }

    zxscMap.ensureWallet(uid);
    Map<String, Object> wallet = zxscMap.selectWallet(uid);
    BigDecimal withdrawable = wallet == null ? BigDecimal.ZERO : decimal(wallet.get("withdrawable"));
    if (withdrawable.compareTo(money) < 0) {
      throw new BizException(400, "可提现余额不足");
    }

    BigDecimal feeRate = cfgDecCompat("online_txsxf", "withdraw_fee_rate", "0");
    if (feeRate.compareTo(BigDecimal.ZERO) < 0) {
      feeRate = BigDecimal.ZERO;
    }
    if (feeRate.compareTo(new BigDecimal("100")) > 0) {
      feeRate = new BigDecimal("100");
    }
    BigDecimal feeAmount = money
      .multiply(feeRate)
      .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    if (feeAmount.compareTo(money) > 0) {
      feeAmount = money;
    }
    BigDecimal netAmount = money.subtract(feeAmount).setScale(2, RoundingMode.HALF_UP);

    int changed = zxscMap.freezeWalletMoney(uid, money);
    if (changed <= 0) {
      throw new BizException(400, "可提现余额不足");
    }

    int inserted = zxscMap.insertWithdraw(
      uid,
      money,
      feeRate.setScale(2, RoundingMode.HALF_UP),
      feeAmount,
      netAmount,
      type,
      account,
      ""
    );
    if (inserted <= 0) {
      throw new BizException(500, "提现申请失败");
    }

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("msg", "提现申请提交成功");
    out.put("money", money);
    out.put("feeRate", feeRate.setScale(2, RoundingMode.HALF_UP));
    out.put("feeAmount", feeAmount);
    out.put("netAmount", netAmount);
    out.put("type", type);
    return out;
  }

  @Override
  public Map<String, Object> testPay(Integer uid, ZxscTestPayReq req) {
    requireUser(uid);
    requireShopOpenEnabled();
    if (req == null) {
      throw new BizException(400, "请求参数不能为空");
    }
    String url = safe(txt(req.getCodepayUrl()));
    String pid = safe(txt(req.getCodepayId()));
    String key = safe(txt(req.getCodepayKey()));
    String type = safe(txt(req.getType())).toLowerCase(Locale.ROOT);

    if (url.isEmpty() || pid.isEmpty() || key.isEmpty()) {
      throw new BizException(400, "请填写完整支付配置");
    }
    if (!ALLOWED_PAY_TYPES.contains(type)) {
      throw new BizException(400, "支付方式错误");
    }

    if (!url.startsWith("http://") && !url.startsWith("https://")) {
      url = "http://" + url;
    }

    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(6))
        .GET()
        .build();
      HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
      int code = response.statusCode();
      if (code >= 200 && code < 500) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("status", code);
        out.put("msg", "测试通过，网关可访问");
        return out;
      }
      throw new BizException(400, "网关响应异常，状态码：" + code);
    } catch (IllegalArgumentException ex) {
      throw new BizException(400, "支付地址格式错误");
    } catch (BizException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new BizException(400, "网关连通失败：" + safe(ex.getMessage()));
    }
  }

  private Map<String, Object> buildStats(Integer uid) {
    int totalProducts = zxscMap.countEnabledGoods(uid);
    int todayOrders = zxscMap.countTodayOrders(uid);
    int totalOrders = zxscMap.countTotalOrders(uid);
    zxscMap.ensureWallet(uid);
    Map<String, Object> wallet = zxscMap.selectWallet(uid);

    BigDecimal withdrawable = wallet == null ? BigDecimal.ZERO : decimal(wallet.get("withdrawable"));
    BigDecimal frozen = wallet == null ? BigDecimal.ZERO : decimal(wallet.get("frozen"));
    BigDecimal totalIncome = wallet == null ? BigDecimal.ZERO : decimal(wallet.get("total_income"));

    Map<String, Object> stats = new LinkedHashMap<>();
    stats.put("withdrawable", withdrawable);
    stats.put("frozen", frozen);
    stats.put("totalIncome", totalIncome);
    stats.put("totalProducts", totalProducts);
    stats.put("todayOrders", todayOrders);
    stats.put("totalOrders", totalOrders);
    return stats;
  }

  private Map<String, Object> ensureShopSetting(Integer uid, Map<String, Object> user) {
    Map<String, Object> setting = zxscMap.selectShopSettingByUid(uid);
    if (setting != null) {
      return setting;
    }
    String userYqm = safe(txt(user.get("yqm")));
    String yqm = userYqm.isEmpty() ? randomDigits(6) : userYqm;
    int loops = 0;
    while (zxscMap.countYqmInShop(yqm) > 0L && loops < 20) {
      yqm = randomDigits(6 + (loops / 8));
      loops += 1;
    }
    zxscMap.insertDefaultShopSetting(uid, yqm);
    setting = zxscMap.selectShopSettingByUid(uid);
    if (setting == null) {
      throw new BizException(500, "初始化商城配置失败");
    }
    return setting;
  }

  private Map<String, Object> requireUser(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new BizException(401, "Unauthorized");
    }
    Map<String, Object> user = zxscMap.selectUserByUid(uid);
    if (user == null) {
      throw new BizException(404, "用户不存在");
    }
    return user;
  }

  private boolean isShopOpenEnabled() {
    return cfgIntCompat("online_qykg", "shop_open_enabled", 1) == 1;
  }

  private void requireShopOpenEnabled() {
    if (!isShopOpenEnabled()) {
      throw new BizException(403, "在线商城已关闭");
    }
  }

  private int cfgInt(String key, int dft) {
    String value = zxscMap.findConfigValue(key);
    if (value == null || value.isBlank()) {
      return dft;
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private int cfgIntCompat(String newKey, String oldKey, int dft) {
    String value = zxscMap.findConfigValue(newKey);
    if (value == null || value.isBlank()) {
      value = zxscMap.findConfigValue(oldKey);
    }
    if (value == null || value.isBlank()) {
      return dft;
    }
    try {
      return Integer.parseInt(value.trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private BigDecimal cfgDec(String key, String dft) {
    String value = zxscMap.findConfigValue(key);
    if (value == null || value.isBlank()) {
      value = dft;
    }
    return decimal(value);
  }

  private BigDecimal cfgDecCompat(String newKey, String oldKey, String dft) {
    String value = zxscMap.findConfigValue(newKey);
    if (value == null || value.isBlank()) {
      value = zxscMap.findConfigValue(oldKey);
    }
    if (value == null || value.isBlank()) {
      value = dft;
    }
    return decimal(value);
  }

  private String normalizedMethods(String raw) {
    String val = safe(raw);
    if (val.isEmpty()) {
      return "wxpay,alipay";
    }
    String[] arr = val.split(",");
    List<String> out = new ArrayList<>();
    for (String item : arr) {
      String key = safe(item).toLowerCase(Locale.ROOT);
      if (ALLOWED_PAY_TYPES.contains(key) && !out.contains(key)) {
        out.add(key);
      }
    }
    if (out.isEmpty()) {
      out.add("wxpay");
      out.add("alipay");
    }
    return String.join(",", out);
  }

  private int parseTemplate(String template) {
    int val = toInt(template, 1);
    return (val == 2) ? 2 : 1;
  }

  private String randomDigits(int len) {
    int safeLen = Math.max(len, 5);
    StringBuilder sb = new StringBuilder(safeLen);
    for (int i = 0; i < safeLen; i += 1) {
      int from = i == 0 ? 1 : 0;
      sb.append(RANDOM.nextInt(10 - from) + from);
    }
    return sb.toString();
  }

  private int toInt(Object val, int dft) {
    if (val == null) {
      return dft;
    }
    try {
      return Integer.parseInt(String.valueOf(val).trim());
    } catch (Exception ignore) {
      return dft;
    }
  }

  private String txt(Object val) {
    return val == null ? "" : String.valueOf(val);
  }

  private String safe(String text) {
    return text == null ? "" : text.trim();
  }

  private BigDecimal decimal(Object val) {
    if (val == null) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
    try {
      return new BigDecimal(String.valueOf(val).trim()).setScale(2, RoundingMode.HALF_UP);
    } catch (Exception ignore) {
      return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
  }
}
