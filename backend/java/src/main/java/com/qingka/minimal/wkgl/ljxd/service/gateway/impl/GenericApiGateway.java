package com.qingka.minimal.wkgl.ljxd.service.gateway.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.wkgl.ljxd.service.gateway.OrderGateway;
import com.qingka.minimal.wkgl.ljxd.support.GatewayHttpClient;
import com.qingka.minimal.wkgl.ljxd.support.OrderValueUtils;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class GenericApiGateway implements OrderGateway {
  private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};
  private static final String METHOD_GET = "GET";
  private static final String METHOD_POST_FORM = "POST_FORM";
  private static final String METHOD_POST_JSON = "POST_JSON";

  private final GatewayHttpClient httpClient;
  private final ObjectMapper objectMapper;

  public GenericApiGateway(GatewayHttpClient httpClient, ObjectMapper objectMapper) {
    this.httpClient = httpClient;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean supports(String providerType) {
    return true;
  }

  @Override
  public Map<String, Object> queryCourses(Map<String, Object> huoyuan,
                                          Map<String, Object> classRow,
                                          String school,
                                          String username,
                                          String password) {
    ModuleConfig config = resolveModuleConfig(huoyuan, "chake", METHOD_POST_FORM, "/api.php?act=get");
    Map<String, Object> context = buildBaseContext(huoyuan);
    context.put("school", OrderValueUtils.str(school));
    context.put("user", OrderValueUtils.str(username));
    context.put("pass", OrderValueUtils.str(password));
    context.put("platform", pickPlatform(classRow));
    context.put("kcid", OrderValueUtils.str(classRow.get("kcid")));
    context.put("kcname", OrderValueUtils.str(classRow.get("name")));

    Map<String, Object> resp = invokeModule(huoyuan, config, context, this::buildDefaultChakePayload);
    return normalizeCourseResponse(resp, config);
  }

  @Override
  public Map<String, Object> submitOrder(Map<String, Object> huoyuan,
                                         Map<String, Object> classRow,
                                         Map<String, Object> orderRow) {
    ModuleConfig config = resolveModuleConfig(huoyuan, "xiadan", METHOD_POST_FORM, "/api.php?act=add");
    Map<String, Object> context = buildBaseContext(huoyuan);
    context.put("platform", pickSubmitPlatform(classRow, orderRow));
    context.put("school", OrderValueUtils.str(orderRow.get("school")));
    context.put("user", OrderValueUtils.str(orderRow.get("user")));
    context.put("pass", OrderValueUtils.str(orderRow.get("pass")));
    context.put("kcname", OrderValueUtils.str(orderRow.get("kcname")));
    context.put("kcid", OrderValueUtils.str(orderRow.get("kcid")));
    context.put("score", OrderValueUtils.str(orderRow.get("score")));
    context.put("shichang", OrderValueUtils.str(orderRow.get("shichang")));
    context.put("time", OrderValueUtils.str(orderRow.get("shichang")));
    context.put("xiuxi", OrderValueUtils.str(orderRow.get("xiuxi")));
    context.put("jiaojuan", OrderValueUtils.str(orderRow.get("jiaojuan")));
    context.put("anquan", OrderValueUtils.str(orderRow.get("anquan")));

    Map<String, Object> resp = invokeModule(huoyuan, config, context, this::buildDefaultXiadanPayload);
    return normalizeSubmitResponse(resp, config);
  }

  @Override
  public Map<String, Object> queryProgress(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    ModuleConfig config = resolveModuleConfig(huoyuan, "jindu", METHOD_POST_FORM, "/api.php?act=chadan");
    Map<String, Object> context = buildBaseContext(huoyuan);
    context.put("username", OrderValueUtils.str(localOrder.get("user")));
    context.put("user", OrderValueUtils.str(localOrder.get("user")));
    context.put("yid", OrderValueUtils.str(localOrder.get("yid")));
    context.put("kcid", OrderValueUtils.str(localOrder.get("kcid")));
    context.put("kcname", OrderValueUtils.str(localOrder.get("kcname")));
    context.put("platform", OrderValueUtils.str(localOrder.get("noun")));

    Map<String, Object> resp = invokeModule(huoyuan, config, context, this::buildDefaultJinduPayload);
    return normalizeProgressResponse(resp, config, localOrder);
  }

  @Override
  public Map<String, Object> repairOrder(Map<String, Object> huoyuan, Map<String, Object> localOrder) {
    String yid = OrderValueUtils.str(localOrder.get("yid"));
    if (OrderValueUtils.isBlank(yid)) {
      return Map.of("code", -1, "msg", "missing upstream order id");
    }

    ModuleConfig config = resolveModuleConfig(huoyuan, "bushua", METHOD_POST_FORM, "/api.php?act=budan");
    Map<String, Object> context = buildBaseContext(huoyuan);
    context.put("yid", yid);
    context.put("user", OrderValueUtils.str(localOrder.get("user")));

    return invokeModule(huoyuan, config, context, this::buildDefaultBushuaPayload);
  }

  private Map<String, Object> invokeModule(Map<String, Object> huoyuan,
                                           ModuleConfig config,
                                           Map<String, Object> context,
                                           Function<Map<String, Object>, Map<String, Object>> defaultPayloadBuilder) {
    String url = joinUrl(OrderValueUtils.str(huoyuan.get("url")), config.path());
    Map<String, Object> payload = buildPayload(config, context, defaultPayloadBuilder);
    Map<String, String> headers = buildHeaders(huoyuan, context);
    return requestByMethod(config.method(), url, payload, headers);
  }

  private Map<String, String> buildHeaders(Map<String, Object> huoyuan, Map<String, Object> context) {
    Map<String, String> headers = new LinkedHashMap<>();
    Map<String, Object> headerJson = parseJsonObject(huoyuan.get("gonggong_tou"));
    for (Map.Entry<String, Object> entry : headerJson.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null) {
        continue;
      }
      String key = entry.getKey().trim();
      String value = String.valueOf(entry.getValue()).trim();
      if (!key.isEmpty() && !value.isEmpty()) {
        headers.put(key, value);
      }
    }

    String cookie = OrderValueUtils.str(context.get("cookie"));
    if (!cookie.isEmpty() && !headers.containsKey("cookie") && !headers.containsKey("Cookie")) {
      headers.put("cookie", cookie);
    }

    String ip = OrderValueUtils.str(context.get("ip"));
    if (!ip.isEmpty()) {
      headers.putIfAbsent("X-Forwarded-For", ip);
      headers.putIfAbsent("X-Real-IP", ip);
    }

    int rzfs = OrderValueUtils.intVal(huoyuan.get("rzfs"));
    if (rzfs == 3) {
      String token = OrderValueUtils.str(context.get("token"));
      if (!token.isEmpty()) {
        headers.putIfAbsent("Authorization", "Bearer " + token);
      }
    }

    return headers.isEmpty() ? null : headers;
  }

  private Map<String, Object> requestByMethod(String method,
                                              String url,
                                              Map<String, Object> payload,
                                              Map<String, String> headers) {
    String normalized = normalizeMethod(method, METHOD_POST_FORM);
    if (METHOD_GET.equals(normalized)) {
      return httpClient.getJson(buildQueryUrl(url, payload), headers);
    }
    if (METHOD_POST_JSON.equals(normalized)) {
      return httpClient.postJson(url, payload, headers);
    }
    return httpClient.postForm(url, payload, headers);
  }

  private Map<String, Object> buildPayload(ModuleConfig config,
                                           Map<String, Object> context,
                                           Function<Map<String, Object>, Map<String, Object>> defaultPayloadBuilder) {
    Map<String, Object> payload = new LinkedHashMap<>();
    for (MapPair pair : config.reqMap()) {
      String upstream = normalizeText(pair.upstream());
      String local = normalizeText(pair.local());
      if (upstream == null || local == null) {
        continue;
      }
      String value = resolveLocalValue(local, context);
      if (value != null) {
        payload.put(upstream, value);
      }
    }
    if (!payload.isEmpty()) {
      return payload;
    }
    return defaultPayloadBuilder.apply(context);
  }

  private Map<String, Object> buildDefaultChakePayload(Map<String, Object> context) {
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", OrderValueUtils.str(context.get("uid")));
    form.put("key", OrderValueUtils.str(context.get("key")));
    form.put("school", OrderValueUtils.str(context.get("school")));
    form.put("user", OrderValueUtils.str(context.get("user")));
    form.put("pass", OrderValueUtils.str(context.get("pass")));
    form.put("platform", OrderValueUtils.str(context.get("platform")));
    String kcid = OrderValueUtils.str(context.get("kcid"));
    if (!OrderValueUtils.isBlank(kcid)) {
      form.put("kcid", kcid);
    }
    return form;
  }

  private Map<String, Object> buildDefaultXiadanPayload(Map<String, Object> context) {
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", OrderValueUtils.str(context.get("uid")));
    form.put("key", OrderValueUtils.str(context.get("key")));
    form.put("platform", OrderValueUtils.str(context.get("platform")));
    form.put("school", OrderValueUtils.str(context.get("school")));
    form.put("user", OrderValueUtils.str(context.get("user")));
    form.put("pass", OrderValueUtils.str(context.get("pass")));
    form.put("kcname", OrderValueUtils.str(context.get("kcname")));
    form.put("kcid", OrderValueUtils.str(context.get("kcid")));
    form.put("score", OrderValueUtils.str(context.get("score")));
    form.put("shichang", OrderValueUtils.str(context.get("shichang")));
    int xiuxi = OrderValueUtils.intVal(context.get("xiuxi"));
    if (xiuxi > 0) {
      form.put("xiuxi", String.valueOf(xiuxi));
    }
    if ("true".equalsIgnoreCase(OrderValueUtils.str(context.get("jiaojuan")))) {
      form.put("jiaojuan", "true");
    }
    if ("true".equalsIgnoreCase(OrderValueUtils.str(context.get("anquan")))) {
      form.put("anquan", "true");
    }
    return form;
  }

  private Map<String, Object> buildDefaultJinduPayload(Map<String, Object> context) {
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("username", OrderValueUtils.str(context.get("username")));
    return form;
  }

  private Map<String, Object> buildDefaultBushuaPayload(Map<String, Object> context) {
    Map<String, Object> form = new LinkedHashMap<>();
    form.put("uid", OrderValueUtils.str(context.get("uid")));
    form.put("key", OrderValueUtils.str(context.get("key")));
    form.put("id", OrderValueUtils.str(context.get("yid")));
    return form;
  }

  private ModuleConfig resolveModuleConfig(Map<String, Object> huoyuan,
                                           String code,
                                           String defaultMethod,
                                           String defaultPath) {
    String method = defaultMethod;
    String path = defaultPath;
    List<MapPair> reqMap = new ArrayList<>();
    List<MapPair> respMap = new ArrayList<>();

    JsonNode node = toJsonNode(huoyuan.get(code + "_pz"));
    if (node != null && node.isObject()) {
      method = normalizeMethod(firstText(node, "method", "m"), defaultMethod);
      path = firstText(node, "path", "u");
      if (path == null) {
        path = defaultPath;
      }

      reqMap = parseMapPairs(node.path("reqMap"));
      respMap = parseMapPairs(node.path("respMap"));
      if (reqMap.isEmpty()) {
        reqMap = parseLegacyReqMap(node.path("p"));
      }
    }

    return new ModuleConfig(method, path, reqMap, respMap);
  }

  private String normalizeMethod(String value, String fallback) {
    String method = normalizeText(value);
    if (method == null) {
      return fallback;
    }
    String upper = method.toUpperCase(Locale.ROOT);
    if ("POST".equals(upper)) {
      return METHOD_POST_FORM;
    }
    if (METHOD_GET.equals(upper) || METHOD_POST_FORM.equals(upper) || METHOD_POST_JSON.equals(upper)) {
      return upper;
    }
    return fallback;
  }

  private JsonNode toJsonNode(Object raw) {
    if (raw == null) {
      return null;
    }
    try {
      if (raw instanceof String text) {
        String safe = normalizeText(text);
        if (safe == null) {
          return null;
        }
        return objectMapper.readTree(safe);
      }
      return objectMapper.valueToTree(raw);
    } catch (Exception ex) {
      return null;
    }
  }

  private List<MapPair> parseMapPairs(JsonNode node) {
    List<MapPair> out = new ArrayList<>();
    if (node == null || !node.isArray()) {
      return out;
    }
    for (JsonNode item : node) {
      if (item == null || !item.isObject()) {
        continue;
      }
      String upstream = normalizeText(firstText(item, "upstream", "key"));
      String local = normalizeText(firstText(item, "local", "value"));
      if (upstream == null || local == null) {
        continue;
      }
      out.add(new MapPair(upstream, local));
    }
    return out;
  }

  private List<MapPair> parseLegacyReqMap(JsonNode node) {
    List<MapPair> out = new ArrayList<>();
    if (node == null || !node.isObject()) {
      return out;
    }
    node.fields().forEachRemaining(entry -> {
      if (entry == null || entry.getKey() == null || entry.getValue() == null) {
        return;
      }
      String upstream = normalizeText(entry.getKey());
      String local = normalizeText(entry.getValue().asText(null));
      if (upstream == null || local == null) {
        return;
      }
      out.add(new MapPair(upstream, local));
    });
    return out;
  }

  private String firstText(JsonNode node, String firstKey, String secondKey) {
    String first = normalizeText(node.path(firstKey).asText(null));
    if (first != null) {
      return first;
    }
    return normalizeText(node.path(secondKey).asText(null));
  }

  private String resolveLocalValue(String local, Map<String, Object> context) {
    String key = normalizeText(local);
    if (key == null) {
      return null;
    }
    if (context.containsKey(key)) {
      return OrderValueUtils.str(context.get(key));
    }
    return switch (key) {
      case "uid", "user" -> OrderValueUtils.str(context.get("uid"));
      case "key", "pass" -> OrderValueUtils.str(context.get("key"));
      case "token" -> OrderValueUtils.str(context.get("token"));
      case "cookie" -> OrderValueUtils.str(context.get("cookie"));
      case "username" -> OrderValueUtils.str(context.get("username"));
      default -> key;
    };
  }

  private Map<String, Object> normalizeCourseResponse(Map<String, Object> resp, ModuleConfig config) {
    if (resp == null || resp.isEmpty() || config.respMap().isEmpty()) {
      return resp;
    }
    List<Map<String, Object>> list = toMapList(resp.get("data"));
    if (list.isEmpty()) {
      return resp;
    }

    List<Map<String, Object>> mapped = new ArrayList<>();
    for (Map<String, Object> row : list) {
      Map<String, Object> item = applyRespMap(row, config.respMap());
      ensureCourseFields(item);
      mapped.add(item);
    }

    Map<String, Object> out = new LinkedHashMap<>(resp);
    out.put("data", mapped);
    return out;
  }

  private Map<String, Object> normalizeSubmitResponse(Map<String, Object> resp, ModuleConfig config) {
    if (resp == null || resp.isEmpty() || config.respMap().isEmpty()) {
      return resp;
    }
    Map<String, Object> out = new LinkedHashMap<>(resp);
    Map<String, Object> data = toMap(resp.get("data"));
    if (!data.isEmpty()) {
      out.put("data", applyRespMap(data, config.respMap()));
    }

    String yid = extractMappedValue(resp, config.respMap(), "yid");
    if (!OrderValueUtils.isBlank(yid) && OrderValueUtils.isBlank(OrderValueUtils.str(out.get("id")))) {
      out.put("id", yid);
    }
    return out;
  }

  private Map<String, Object> normalizeProgressResponse(Map<String, Object> resp,
                                                        ModuleConfig config,
                                                        Map<String, Object> localOrder) {
    if (resp == null || resp.isEmpty()) {
      return resp;
    }
    if (!OrderValueUtils.successCode(resp.get("code"))) {
      return resp;
    }

    List<Map<String, Object>> list = toMapList(resp.get("data"));
    if (list.isEmpty()) {
      Map<String, Object> one = toMap(resp.get("data"));
      if (!one.isEmpty()) {
        list = List.of(one);
      }
    }
    if (list.isEmpty()) {
      return Map.of("code", -1, "msg", "upstream progress is empty");
    }

    List<Map<String, Object>> normalizedList = new ArrayList<>();
    for (Map<String, Object> item : list) {
      Map<String, Object> normalized = config.respMap().isEmpty() ? new LinkedHashMap<>(item) : applyRespMap(item, config.respMap());
      ensureProgressFields(normalized);
      normalizedList.add(normalized);
    }

    Map<String, Object> matched = pickProgressRow(normalizedList, localOrder);
    Map<String, Object> out = new LinkedHashMap<>(resp);
    out.put("data", matched);
    return out;
  }

  private Map<String, Object> pickProgressRow(List<Map<String, Object>> list, Map<String, Object> localOrder) {
    String yid = OrderValueUtils.str(localOrder.get("yid"));
    String kcid = OrderValueUtils.str(localOrder.get("kcid"));
    String username = OrderValueUtils.str(localOrder.get("user"));
    String kcname = OrderValueUtils.str(localOrder.get("kcname"));

    Map<String, Object> fallback = list.get(0);
    for (Map<String, Object> row : list) {
      String rowId = OrderValueUtils.str(row.get("id"));
      String rowYid = OrderValueUtils.str(row.get("yid"));
      if (!OrderValueUtils.isBlank(yid) && (yid.equals(rowId) || yid.equals(rowYid))) {
        return row;
      }
    }
    for (Map<String, Object> row : list) {
      String rowKcid = OrderValueUtils.str(row.get("kcid"));
      if (!OrderValueUtils.isBlank(kcid) && kcid.equals(rowKcid)) {
        return row;
      }
    }
    for (Map<String, Object> row : list) {
      String rowUser = OrderValueUtils.str(row.get("user"));
      String rowName = OrderValueUtils.str(row.get("kcname"));
      if (!OrderValueUtils.isBlank(username) && !OrderValueUtils.isBlank(kcname)
        && username.equals(rowUser) && kcname.equals(rowName)) {
        return row;
      }
    }
    return fallback;
  }

  private Map<String, Object> applyRespMap(Map<String, Object> src, List<MapPair> mapPairs) {
    Map<String, Object> out = new LinkedHashMap<>(src);
    for (MapPair pair : mapPairs) {
      if (pair == null) {
        continue;
      }
      String upstream = normalizeText(pair.upstream());
      String local = normalizeText(pair.local());
      if (upstream == null || local == null) {
        continue;
      }
      Object value = extractByPath(src, upstream);
      if (value == null) {
        continue;
      }
      putLocalField(out, local, value);
    }
    return out;
  }

  private void putLocalField(Map<String, Object> out, String local, Object value) {
    if (out == null || local == null || value == null) {
      return;
    }
    switch (local) {
      case "kcid" -> {
        out.put("kcid", value);
        out.putIfAbsent("id", value);
      }
      case "kcname" -> {
        out.put("kcname", value);
        out.putIfAbsent("name", value);
      }
      case "yid" -> {
        out.put("yid", value);
        out.putIfAbsent("id", value);
      }
      case "status" -> {
        out.put("status", value);
        out.putIfAbsent("status_text", value);
      }
      case "progress" -> {
        out.put("progress", value);
        out.putIfAbsent("process", value);
      }
      default -> out.put(local, value);
    }
  }

  private void ensureCourseFields(Map<String, Object> item) {
    if (item == null) {
      return;
    }
    String id = OrderValueUtils.str(item.get("id"));
    if (id.isEmpty()) {
      String kcid = OrderValueUtils.str(item.get("kcid"));
      if (!kcid.isEmpty()) {
        item.put("id", kcid);
      }
    }
    String name = OrderValueUtils.str(item.get("name"));
    if (name.isEmpty()) {
      String kcname = OrderValueUtils.str(item.get("kcname"));
      if (!kcname.isEmpty()) {
        item.put("name", kcname);
      }
    }
  }

  private void ensureProgressFields(Map<String, Object> item) {
    if (item == null) {
      return;
    }
    if (OrderValueUtils.isBlank(OrderValueUtils.str(item.get("yid")))) {
      String id = OrderValueUtils.str(item.get("id"));
      if (!id.isEmpty()) {
        item.put("yid", id);
      }
    }
    String process = OrderValueUtils.str(item.get("process"));
    if (process.isEmpty()) {
      String progress = OrderValueUtils.str(item.get("progress"));
      if (!progress.isEmpty()) {
        item.put("process", progress);
      }
    }
    String status = OrderValueUtils.str(item.get("status"));
    if (status.isEmpty()) {
      String statusText = OrderValueUtils.str(item.get("status_text"));
      if (!statusText.isEmpty()) {
        item.put("status", statusText);
      }
    }
  }

  private String extractMappedValue(Map<String, Object> resp, List<MapPair> respMap, String localField) {
    if (resp == null || respMap == null || respMap.isEmpty()) {
      return "";
    }
    Map<String, Object> data = toMap(resp.get("data"));
    for (MapPair pair : respMap) {
      if (pair == null || !localField.equals(normalizeText(pair.local()))) {
        continue;
      }
      Object top = extractByPath(resp, pair.upstream());
      if (top != null && !OrderValueUtils.isBlank(OrderValueUtils.str(top))) {
        return OrderValueUtils.str(top);
      }
      Object nested = extractByPath(data, pair.upstream());
      if (nested != null && !OrderValueUtils.isBlank(OrderValueUtils.str(nested))) {
        return OrderValueUtils.str(nested);
      }
    }
    return "";
  }

  private Object extractByPath(Map<String, Object> src, String path) {
    if (src == null || path == null || path.isBlank()) {
      return null;
    }
    String[] parts = path.split("\\.");
    Object current = src;
    for (String part : parts) {
      if (!(current instanceof Map<?, ?> map)) {
        return null;
      }
      current = map.get(part);
      if (current == null) {
        return null;
      }
    }
    return current;
  }

  private Map<String, Object> buildBaseContext(Map<String, Object> huoyuan) {
    Map<String, Object> context = new LinkedHashMap<>();
    String uid = OrderValueUtils.str(huoyuan.get("user"));
    String key = OrderValueUtils.str(huoyuan.get("pass"));
    String token = OrderValueUtils.str(huoyuan.get("token"));
    if (OrderValueUtils.isBlank(token)) {
      token = OrderValueUtils.isBlank(key) ? uid : key;
    }

    context.put("uid", uid);
    context.put("key", key);
    context.put("token", token);
    context.put("cookie", OrderValueUtils.str(huoyuan.get("cookie")));
    context.put("ip", OrderValueUtils.str(huoyuan.get("ip")));
    return context;
  }

  private String pickPlatform(Map<String, Object> classRow) {
    String platform = OrderValueUtils.str(classRow.get("getnoun"));
    if (OrderValueUtils.isBlank(platform)) {
      platform = OrderValueUtils.str(classRow.get("noun"));
    }
    return platform;
  }

  private String pickSubmitPlatform(Map<String, Object> classRow, Map<String, Object> orderRow) {
    String platform = OrderValueUtils.str(orderRow.get("noun"));
    if (OrderValueUtils.isBlank(platform)) {
      platform = OrderValueUtils.str(classRow.get("noun"));
    }
    if (OrderValueUtils.isBlank(platform)) {
      platform = OrderValueUtils.str(classRow.get("getnoun"));
    }
    return platform;
  }

  private String joinUrl(String baseRaw, String pathRaw) {
    String path = normalizeText(pathRaw);
    if (path == null) {
      return OrderValueUtils.withHttp(baseRaw);
    }
    String lower = path.toLowerCase(Locale.ROOT);
    if (lower.startsWith("http://") || lower.startsWith("https://")) {
      return path;
    }
    return OrderValueUtils.joinUrl(baseRaw, path);
  }

  private String buildQueryUrl(String url, Map<String, Object> payload) {
    if (payload == null || payload.isEmpty()) {
      return url;
    }
    StringBuilder query = new StringBuilder();
    for (Map.Entry<String, Object> entry : payload.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null) {
        continue;
      }
      if (!query.isEmpty()) {
        query.append("&");
      }
      query.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
      query.append("=");
      query.append(URLEncoder.encode(String.valueOf(entry.getValue()), StandardCharsets.UTF_8));
    }
    if (query.isEmpty()) {
      return url;
    }
    return url + (url.contains("?") ? "&" : "?") + query;
  }

  private Map<String, Object> parseJsonObject(Object raw) {
    if (raw == null) {
      return Map.of();
    }
    if (raw instanceof Map<?, ?> mapRaw) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : mapRaw.entrySet()) {
        if (entry.getKey() != null) {
          out.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
      return out;
    }

    String text = normalizeText(String.valueOf(raw));
    if (text == null) {
      return Map.of();
    }
    try {
      return objectMapper.readValue(text, MAP_TYPE);
    } catch (Exception ex) {
      return Map.of();
    }
  }

  private Map<String, Object> toMap(Object raw) {
    if (raw instanceof Map<?, ?> source) {
      Map<String, Object> out = new LinkedHashMap<>();
      for (Map.Entry<?, ?> entry : source.entrySet()) {
        if (entry.getKey() != null) {
          out.put(String.valueOf(entry.getKey()), entry.getValue());
        }
      }
      return out;
    }
    if (raw instanceof JsonNode node && node.isObject()) {
      try {
        return objectMapper.convertValue(node, MAP_TYPE);
      } catch (Exception ignored) {
        return Map.of();
      }
    }
    if (raw == null) {
      return Map.of();
    }
    return parseJsonObject(raw);
  }

  private List<Map<String, Object>> toMapList(Object raw) {
    List<Map<String, Object>> list = OrderValueUtils.mapList(raw);
    if (!list.isEmpty()) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Map<String, Object> item : list) {
        out.add(new LinkedHashMap<>(item));
      }
      return out;
    }

    if (raw instanceof String text) {
      String safe = normalizeText(text);
      if (safe == null || !safe.startsWith("[")) {
        return List.of();
      }
      try {
        JsonNode node = objectMapper.readTree(safe);
        if (node != null && node.isArray()) {
          List<Map<String, Object>> out = new ArrayList<>();
          for (JsonNode item : node) {
            Map<String, Object> map = toMap(item);
            if (!map.isEmpty()) {
              out.add(map);
            }
          }
          return out;
        }
      } catch (Exception ignored) {
      }
    }

    return List.of();
  }

  private String normalizeText(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private record MapPair(String upstream, String local) {}

  private record ModuleConfig(String method, String path, List<MapPair> reqMap, List<MapPair> respMap) {}
}
