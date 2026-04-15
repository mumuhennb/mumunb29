package com.qingka.minimal.wkgl.ljxd.service.gateway.impl.legacy;

import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class XiadanGatewaySupport {
  private static final Set<String> SUPPORTED = Set.of(
    "29",
    "xuemei",
    "axx",
    "aixuexi",
    "tom",
    "liunian",
    "cy",
    "benz",
    "yqsl",
    "xg",
    "hzw",
    "skyriver",
    "tianhe",
    "yl",
    "xxtgf",
    "29oid"
  );

  private final GatewayHttpClient httpClient;

  public XiadanGatewaySupport(GatewayHttpClient httpClient) {
    this.httpClient = httpClient;
  }

  public boolean supports(String providerType) {
    return SUPPORTED.contains(LegacyGatewaySupportUtils.pt(providerType));
  }

  public Map<String, Object> execute(String providerType,
                                     Map<String, Object> huoyuan,
                                     Map<String, Object> classRow,
                                     Map<String, Object> orderRow) {
    String pt = LegacyGatewaySupportUtils.pt(providerType);
    return switch (pt) {
      case "29", "xuemei", "tom", "liunian", "cy", "benz", "yqsl", "xg" ->
        plainAdd(huoyuan, orderRow);
      case "axx", "aixuexi" -> axxAdd(huoyuan, orderRow);
      case "hzw" -> hzw(huoyuan, orderRow);
      case "skyriver", "tianhe" -> plainAdd(huoyuan, orderRow);
      case "yl" -> yl(huoyuan, orderRow);
      case "xxtgf" -> LegacyGatewaySupportUtils.ok("下单成功");
      case "29oid" -> order29oid(huoyuan, orderRow);
      default -> null;
    };
  }

  private Map<String, Object> plainAdd(Map<String, Object> huoyuan, Map<String, Object> orderRow) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=add");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("platform", LegacyGatewaySupportUtils.text(orderRow.get("noun")));
    form.put("school", LegacyGatewaySupportUtils.text(orderRow.get("school")));
    form.put("user", LegacyGatewaySupportUtils.text(orderRow.get("user")));
    form.put("pass", LegacyGatewaySupportUtils.text(orderRow.get("pass")));
    form.put("kcname", LegacyGatewaySupportUtils.text(orderRow.get("kcname")));
    form.put("kcid", LegacyGatewaySupportUtils.text(orderRow.get("kcid")));
    form.put("score", LegacyGatewaySupportUtils.text(orderRow.get("score")));
    form.put("shichang", LegacyGatewaySupportUtils.text(orderRow.get("shichang")));
    int xiuxi = LegacyGatewaySupportUtils.intVal(orderRow.get("xiuxi"), 0);
    if (xiuxi > 0) {
      form.put("xiuxi", String.valueOf(xiuxi));
    }
    if ("true".equalsIgnoreCase(LegacyGatewaySupportUtils.text(orderRow.get("jiaojuan")))) {
      form.put("jiaojuan", "true");
    }
    if ("true".equalsIgnoreCase(LegacyGatewaySupportUtils.text(orderRow.get("anquan")))) {
      form.put("anquan", "true");
    }
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> hzw(Map<String, Object> huoyuan, Map<String, Object> orderRow) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=add");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("platform", LegacyGatewaySupportUtils.text(orderRow.get("noun")));
    form.put("school", LegacyGatewaySupportUtils.text(orderRow.get("school")));
    form.put("user", LegacyGatewaySupportUtils.text(orderRow.get("user")));
    form.put("pass", LegacyGatewaySupportUtils.text(orderRow.get("pass")));
    form.put("kcid", LegacyGatewaySupportUtils.text(orderRow.get("kcid")));
    form.put("kcname", LegacyGatewaySupportUtils.text(orderRow.get("kcname")));
    int xiuxi = LegacyGatewaySupportUtils.intVal(orderRow.get("xiuxi"), 0);
    if (xiuxi > 0) {
      form.put("xiuxi", String.valueOf(xiuxi));
    }
    if ("true".equalsIgnoreCase(LegacyGatewaySupportUtils.text(orderRow.get("jiaojuan")))) {
      form.put("jiaojuan", "true");
    }
    if ("true".equalsIgnoreCase(LegacyGatewaySupportUtils.text(orderRow.get("anquan")))) {
      form.put("anquan", "true");
    }
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> axxAdd(Map<String, Object> huoyuan, Map<String, Object> orderRow) {
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/add");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("token", LegacyGatewaySupportUtils.firstNonBlank(
      huoyuan.get("token"),
      huoyuan.get("pass"),
      huoyuan.get("user")
    ));
    form.put("platform", LegacyGatewaySupportUtils.text(orderRow.get("noun")));
    form.put("school", LegacyGatewaySupportUtils.text(orderRow.get("school")));
    form.put("user", LegacyGatewaySupportUtils.text(orderRow.get("user")));
    form.put("pass", LegacyGatewaySupportUtils.text(orderRow.get("pass")));
    form.put("kcname", LegacyGatewaySupportUtils.text(orderRow.get("kcname")));
    form.put("kcid", LegacyGatewaySupportUtils.text(orderRow.get("kcid")));
    form.put("score", LegacyGatewaySupportUtils.text(orderRow.get("score")));
    form.put("time", LegacyGatewaySupportUtils.text(orderRow.get("shichang")));
    return httpClient.postForm(url, form, null);
  }

  private Map<String, Object> yl(Map<String, Object> huoyuan, Map<String, Object> orderRow) {
    Map<String, Object> form = new LinkedHashMap<>();
    String school = LegacyGatewaySupportUtils.text(orderRow.get("school"));
    String user = LegacyGatewaySupportUtils.text(orderRow.get("user"));
    String pass = LegacyGatewaySupportUtils.text(orderRow.get("pass"));
    String userinfo = school + " " + user + " " + pass;

    form.put("cid", LegacyGatewaySupportUtils.text(orderRow.get("noun")));
    form.put("data[0][msg]", "查询成功");
    form.put("data[0][userinfo]", userinfo);
    form.put("data[0][code]", "1");
    form.put("data[0][userName]", LegacyGatewaySupportUtils.text(orderRow.get("name")));
    form.put("data[0][check_row][0][id]", LegacyGatewaySupportUtils.text(orderRow.get("kcid")));
    form.put("data[0][check_row][0][name]", LegacyGatewaySupportUtils.text(orderRow.get("kcname")));
    form.put("shichang", "500");

    Map<String, String> headers = new LinkedHashMap<>();
    headers.put("token", LegacyGatewaySupportUtils.text(huoyuan.get("token")));
    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api/ajax.php?act=addwk");
    return httpClient.postForm(url, form, headers);
  }

  private Map<String, Object> order29oid(Map<String, Object> huoyuan, Map<String, Object> orderRow) {
    int noun = LegacyGatewaySupportUtils.intVal(orderRow.get("noun"), 0);
    String kcnameUpper = LegacyGatewaySupportUtils.text(orderRow.get("kcname")).toUpperCase();
    if (kcnameUpper.contains("MOOC")) {
      noun = 6;
    } else if (kcnameUpper.contains("职教云")) {
      noun = 5;
    } else if (kcnameUpper.contains("SPOC")) {
      noun = 12;
    }

    String url = LegacyGatewaySupportUtils.buildUrl(huoyuan.get("url"), "/api.php?act=add");
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", LegacyGatewaySupportUtils.text(huoyuan.get("user")));
    form.put("key", LegacyGatewaySupportUtils.text(huoyuan.get("pass")));
    form.put("platform", String.valueOf(noun <= 0 ? 1 : noun));
    form.put("school", LegacyGatewaySupportUtils.text(orderRow.get("school")));
    form.put("user", LegacyGatewaySupportUtils.text(orderRow.get("user")));
    form.put("pass", LegacyGatewaySupportUtils.text(orderRow.get("pass")));
    form.put("kcname", LegacyGatewaySupportUtils.text(orderRow.get("kcname")));
    form.put("kcid", LegacyGatewaySupportUtils.text(orderRow.get("kcid")));
    return httpClient.postForm(url, form, null);
  }
}
