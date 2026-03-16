package com.qingka.minimal.djbz.ddfk.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qingka.minimal.djbz.ddfk.dto.DdfkActionReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkCreateReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkIdReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkLbReq;
import com.qingka.minimal.djbz.ddfk.dto.DdfkMsgReq;
import com.qingka.minimal.djbz.ddfk.exception.DdfkBizEx;
import com.qingka.minimal.djbz.ddfk.mapper.DdfkMap;
import com.qingka.minimal.djbz.ddfk.service.DdfkSvc;
import com.qingka.minimal.djbz.ddfk.vo.DdfkDetailVo;
import com.qingka.minimal.djbz.ddfk.vo.DdfkItemVo;
import com.qingka.minimal.djbz.ddfk.vo.DdfkMsgVo;
import com.qingka.minimal.djbz.ddfk.vo.DdfkPgVo;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service("djbzDdfkSvc")
public class DdfkSvcImpl implements DdfkSvc {
  private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final Pattern IMG_PATTERN = Pattern.compile("\\[img\\].*?\\[/img\\]", Pattern.CASE_INSENSITIVE);

  private static final String STATE_WAIT = "待回复";
  private static final String STATE_REPLIED = "已回复";
  private static final String STATE_FINISHED = "已完结";
  private static final String STATE_CLOSED = "已关闭";
  private static final String STATE_IGNORED = "已忽略";
  private static final String PRIORITY_LOW = "低";
  private static final String PRIORITY_NORMAL = "普通";
  private static final String PRIORITY_HIGH = "高";
  private static final String PRIORITY_URGENT = "紧急";
  private static final Set<String> CLOSED_STATES = Set.of(STATE_CLOSED, STATE_FINISHED, STATE_IGNORED);

  private static final String PREVIEW_IMAGE = "[图片]";
  private static final String FREEIMAGE_UPLOAD_URL = "https://freeimage.host/api/1/upload";
  private static final String FREEIMAGE_API_KEY = "6d207e02198a847aa98d0a2a901485a5";
  private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

  private final DdfkMap ddfkMap;
  private final ObjectMapper objectMapper;

  public DdfkSvcImpl(DdfkMap ddfkMap, ObjectMapper objectMapper) {
    this.ddfkMap = ddfkMap;
    this.objectMapper = objectMapper;
  }

  @Override
  @Transactional
  public DdfkPgVo list(Integer uid, DdfkLbReq req) {
    ensureAuthenticated(uid);
    boolean admin = isAdmin(uid);

    int size = req == null ? 20 : pos(req.getSize(), 20);
    size = Math.min(size, 200);

    Integer reqOffset = req == null ? null : req.getOffset();
    int offset;
    int current;
    if (reqOffset != null && reqOffset >= 0) {
      offset = reqOffset;
      current = (offset / Math.max(1, size)) + 1;
    } else {
      current = req == null ? 1 : pos(firstPositive(req.getCurrent(), req.getPage()), 1);
      offset = (current - 1) * size;
    }

    String keyword = req == null ? null : trimToNull(req.getKeyword());
    String state = req == null ? null : trimToNull(req.getState());
    String region = req == null ? null : trimToNull(req.getRegion());
    Integer queryUid = req == null ? null : req.getUid();

    long total = ddfkMap.countList(uid, admin, keyword, state, region, queryUid);
    List<Map<String, Object>> rows = ddfkMap.listPage(uid, admin, keyword, state, region, queryUid, offset, size);

    DdfkPgVo out = new DdfkPgVo();
    out.setRecords(rows.stream().map(row -> toItem(row, uid, admin)).collect(Collectors.toList()));
    out.setTotal((int) total);
    out.setCurrent(current);
    out.setSize(size);
    out.setCurrentUid(uid);
    out.setAdmin(admin);
    return out;
  }

  @Override
  @Transactional
  public DdfkDetailVo detail(Integer uid, Integer gid) {
    ensureAuthenticated(uid);
    int safeGid = pos(gid, 0);
    if (safeGid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }

    Map<String, Object> row = requireTicket(safeGid);
    ensureOwnerOrAdmin(row, uid);
    return toDetail(row, uid);
  }

  @Override
  @Transactional
  public Integer create(Integer uid, DdfkCreateReq req) {
    ensureAuthenticated(uid);
    if (req == null) {
      throw new DdfkBizEx(400, "request body is required");
    }

    String title = clip(trimToNull(req.title), 100);
    String region = clip(trimToNull(req.region), 50);
    String content = clip(trimToNull(req.content), 5000);
    String oid = clip(trimToNull(req.oid), 64);
    String priority = normalizePriority(req.priority);

    if (title == null || region == null || content == null) {
      throw new DdfkBizEx(400, "title/region/content is required");
    }

    String now = nowText();
    List<Map<String, Object>> chat = new ArrayList<>();
    Map<String, Object> first = new LinkedHashMap<>();
    first.put("from", String.valueOf(uid));
    first.put("uid", String.valueOf(uid));
    first.put("message", content);
    first.put("addtime", now);
    first.put("isread", 0);
    chat.add(first);

    Integer createdId = ddfkMap.insertTicket(
      uid,
      title,
      region,
      content,
      oid,
      priority,
      STATE_WAIT,
      now,
      "user",
      previewText(content),
      toJson(chat),
      "[]",
      0,
      isAdmin(uid) ? 0 : 1
    );

    if (createdId == null || createdId <= 0) {
      throw new DdfkBizEx(500, "create ticket failed");
    }
    return createdId;
  }

  @Override
  @Transactional
  public Boolean send(Integer uid, DdfkMsgReq req) {
    ensureAuthenticated(uid);
    if (req == null) {
      throw new DdfkBizEx(400, "request body is required");
    }

    int gid = pos(req.gid, 0);
    if (gid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }

    String message = clip(trimToNull(req.message), 5000);
    if (message == null) {
      throw new DdfkBizEx(400, "message is required");
    }

    Map<String, Object> row = requireTicket(gid);
    ensureOwnerOrAdmin(row, uid);
    ensureOpenState(row);

    List<Map<String, Object>> chat = parseJsonList(row.get("chat"));
    String now = nowText();

    Map<String, Object> msg = new LinkedHashMap<>();
    msg.put("from", String.valueOf(uid));
    msg.put("uid", String.valueOf(uid));
    msg.put("message", message);
    msg.put("addtime", now);
    msg.put("isread", 0);
    chat.add(msg);

    boolean admin = isAdmin(uid);
    int unreadUser = Math.max(0, intVal(row.get("unread_user"), 0));
    int unreadAgent = Math.max(0, intVal(row.get("unread_agent"), 0));

    String lastReadUserAt = trimToNull(str(row.get("last_read_user_at")));
    String lastReadAgentAt = trimToNull(str(row.get("last_read_agent_at")));

    if (admin) {
      unreadUser += 1;
      unreadAgent = 0;
      lastReadAgentAt = now;
    } else {
      unreadAgent += 1;
      unreadUser = 0;
      lastReadUserAt = now;
    }

    int affected = ddfkMap.updateChatMeta(
      gid,
      toJson(chat),
      admin ? STATE_REPLIED : STATE_WAIT,
      now,
      admin ? "agent" : "user",
      previewText(message),
      unreadUser,
      unreadAgent,
      lastReadUserAt,
      lastReadAgentAt,
      now
    );
    return affected > 0;
  }

  @Override
  @Transactional
  public String uploadImage(Integer uid, Integer gid, MultipartFile file) {
    ensureAuthenticated(uid);
    int safeGid = pos(gid, 0);
    if (safeGid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }

    Map<String, Object> row = requireTicket(safeGid);
    ensureOwnerOrAdmin(row, uid);
    ensureOpenState(row);

    String imageUrl = uploadImageToFreeImageHost(file);

    List<Map<String, Object>> chat = parseJsonList(row.get("chat"));
    List<Map<String, Object>> images = parseJsonList(row.get("images"));
    String now = nowText();

    Map<String, Object> msg = new LinkedHashMap<>();
    msg.put("from", String.valueOf(uid));
    msg.put("uid", String.valueOf(uid));
    msg.put("message", "[img]" + imageUrl + "[/img]");
    msg.put("addtime", now);
    msg.put("isread", 0);
    chat.add(msg);

    Map<String, Object> image = new LinkedHashMap<>();
    image.put("url", imageUrl);
    image.put("uid", String.valueOf(uid));
    images.add(image);

    boolean admin = isAdmin(uid);
    int unreadUser = Math.max(0, intVal(row.get("unread_user"), 0));
    int unreadAgent = Math.max(0, intVal(row.get("unread_agent"), 0));

    String lastReadUserAt = trimToNull(str(row.get("last_read_user_at")));
    String lastReadAgentAt = trimToNull(str(row.get("last_read_agent_at")));

    if (admin) {
      unreadUser += 1;
      unreadAgent = 0;
      lastReadAgentAt = now;
    } else {
      unreadAgent += 1;
      unreadUser = 0;
      lastReadUserAt = now;
    }

    int affected = ddfkMap.updateImageChatMeta(
      safeGid,
      toJson(images),
      toJson(chat),
      admin ? STATE_REPLIED : STATE_WAIT,
      now,
      admin ? "agent" : "user",
      PREVIEW_IMAGE,
      unreadUser,
      unreadAgent,
      lastReadUserAt,
      lastReadAgentAt,
      now
    );
    if (affected <= 0) {
      throw new DdfkBizEx(500, "upload image failed");
    }
    return imageUrl;
  }

  @Override
  @Transactional
  public Boolean markRead(Integer uid, DdfkIdReq req) {
    ensureAuthenticated(uid);
    if (req == null) {
      throw new DdfkBizEx(400, "request body is required");
    }

    int gid = pos(req.gid, 0);
    if (gid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }

    Map<String, Object> row = requireTicket(gid);
    ensureOwnerOrAdmin(row, uid);

    List<Map<String, Object>> chat = parseJsonList(row.get("chat"));
    for (Map<String, Object> msg : chat) {
      Integer fromUid = intOrNull(firstNotBlank(str(msg.get("from")), str(msg.get("uid"))));
      if (fromUid != null && fromUid.equals(uid)) {
        continue;
      }
      msg.put("isread", 1);
    }

    boolean admin = isAdmin(uid);
    String now = nowText();
    int unreadUser = Math.max(0, intVal(row.get("unread_user"), 0));
    int unreadAgent = Math.max(0, intVal(row.get("unread_agent"), 0));

    String lastReadUserAt = trimToNull(str(row.get("last_read_user_at")));
    String lastReadAgentAt = trimToNull(str(row.get("last_read_agent_at")));

    if (admin) {
      unreadAgent = 0;
      lastReadAgentAt = now;
    } else {
      unreadUser = 0;
      lastReadUserAt = now;
    }

    int affected = ddfkMap.updateReadMeta(gid, toJson(chat), unreadUser, unreadAgent, lastReadUserAt, lastReadAgentAt, now);
    return affected > 0;
  }

  @Override
  @Transactional
  public Boolean finish(Integer uid, DdfkActionReq req) {
    return changeState(uid, req, STATE_FINISHED, false);
  }

  @Override
  @Transactional
  public Boolean close(Integer uid, DdfkActionReq req) {
    return changeState(uid, req, STATE_CLOSED, false);
  }

  @Override
  @Transactional
  public Boolean ignore(Integer uid, DdfkActionReq req) {
    return changeState(uid, req, STATE_IGNORED, true);
  }

  @Override
  @Transactional
  public Boolean remove(Integer uid, DdfkIdReq req) {
    ensureAuthenticated(uid);
    if (req == null || req.gid == null || req.gid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }
    Map<String, Object> row = requireTicket(req.gid);
    ensureOwnerOrAdmin(row, uid);
    return ddfkMap.removeById(req.gid) > 0;
  }

  private Boolean changeState(Integer uid, DdfkActionReq req, String targetState, boolean adminOnly) {
    ensureAuthenticated(uid);
    if (adminOnly) {
      ensureAdmin(uid);
    }
    if (req == null || req.gid == null || req.gid <= 0) {
      throw new DdfkBizEx(400, "invalid gid");
    }

    Map<String, Object> row = requireTicket(req.gid);
    if (!adminOnly) {
      ensureOwnerOrAdmin(row, uid);
    }

    String now = nowText();
    String reason = clip(trimToNull(req.reason), 255);
    return ddfkMap.updateState(req.gid, targetState, now, reason, now) > 0;
  }

  private DdfkItemVo toItem(Map<String, Object> row, Integer currentUid, boolean admin) {
    DdfkItemVo out = new DdfkItemVo();
    Integer ticketUid = intVal(row.get("uid"), 0);

    out.setGid(intVal(row.get("gid"), 0));
    out.setUid(ticketUid);
    out.setRegion(str(row.get("region")));
    out.setTitle(str(row.get("title")));
    out.setState(defaultState(str(row.get("state"))));
    out.setPriority(normalizePriority(str(row.get("priority"))));
    out.setOid(str(row.get("oid")));

    String addTime = firstNotBlank(str(row.get("created_at")), str(row.get("addtime")));
    String lastMessageAt = firstNotBlank(str(row.get("last_message_at")), str(row.get("updated_at")), addTime);
    out.setAddTime(addTime);
    out.setLastMessageAt(lastMessageAt);

    String preview = trimToNull(str(row.get("last_snippet")));
    if (preview == null) {
      List<Map<String, Object>> chat = parseJsonList(row.get("chat"));
      if (!chat.isEmpty()) {
        preview = previewText(str(chat.get(chat.size() - 1).get("message")));
      }
    }
    if (preview == null) {
      preview = previewText(str(row.get("content")));
    }
    out.setLastSnippet(preview);

    String userName = firstNotBlank(str(row.get("user_name")), str(row.get("user_account")));
    if (userName == null) {
      userName = "用户(" + ticketUid + ")";
    }
    out.setUserName(userName);
    out.setUserAvatar(resolveAvatar(str(row.get("user_qq")), str(row.get("user_account"))));
    out.setUnreadCount(Math.max(0, admin ? intVal(row.get("unread_agent"), 0) : intVal(row.get("unread_user"), 0)));
    return out;
  }

  private DdfkDetailVo toDetail(Map<String, Object> row, Integer currentUid) {
    DdfkDetailVo out = new DdfkDetailVo();
    Integer gid = intVal(row.get("gid"), 0);
    Integer ownerUid = intVal(row.get("uid"), 0);

    out.setGid(gid);
    out.setUid(ownerUid);
    out.setAssignee(intOrNull(row.get("assignee")));
    out.setTitle(str(row.get("title")));
    out.setRegion(str(row.get("region")));
    out.setPriority(normalizePriority(str(row.get("priority"))));
    out.setState(defaultState(str(row.get("state"))));
    out.setContent(str(row.get("content")));
    out.setOid(str(row.get("oid")));
    out.setTags(str(row.get("tags")));
    out.setAddTime(firstNotBlank(str(row.get("created_at")), str(row.get("addtime"))));
    out.setCreatedAt(str(row.get("created_at")));
    out.setUpdatedAt(str(row.get("updated_at")));
    out.setClosedAt(str(row.get("closed_at")));
    out.setCloseReason(str(row.get("close_reason")));
    out.setUnreadUser(Math.max(0, intVal(row.get("unread_user"), 0)));
    out.setUnreadAgent(Math.max(0, intVal(row.get("unread_agent"), 0)));
    out.setLastMessageAt(firstNotBlank(str(row.get("last_message_at")), str(row.get("updated_at")), str(row.get("addtime"))));
    out.setLastSnippet(firstNotBlank(str(row.get("last_snippet")), previewText(str(row.get("content")))));
    out.setCurrentUid(currentUid);
    out.setAdmin(isAdmin(currentUid));

    List<Map<String, Object>> chat = parseJsonList(row.get("chat"));
    Set<Integer> senderIds = new HashSet<>();
    senderIds.add(ownerUid);
    senderIds.add(1);
    for (Map<String, Object> msg : chat) {
      Integer fromUid = intOrNull(firstNotBlank(str(msg.get("from")), str(msg.get("uid"))));
      if (fromUid != null && fromUid > 0) {
        senderIds.add(fromUid);
      }
    }

    Map<Integer, Map<String, Object>> userMap = new HashMap<>();
    for (Map<String, Object> user : ddfkMap.usersByIds(senderIds)) {
      userMap.put(intVal(user.get("uid"), 0), user);
    }

    List<DdfkMsgVo> messages = new ArrayList<>();
    for (Map<String, Object> msg : chat) {
      String fromUidTxt = firstNotBlank(str(msg.get("from")), str(msg.get("uid")));
      Integer fromUid = intOrNull(fromUidTxt);

      String fromName;
      String avatar;
      if (fromUid != null && fromUid > 0) {
        Map<String, Object> user = userMap.get(fromUid);
        String userName = user == null ? null : firstNotBlank(str(user.get("name")), str(user.get("user")));
        fromName = fromUid == 1 ? "系统客服" : (userName == null ? "用户(" + fromUid + ")" : userName);
        avatar = user == null ? "" : resolveAvatar(str(user.get("qq")), str(user.get("user")));
      } else {
        fromName = "系统";
        avatar = "";
      }

      DdfkMsgVo msgVo = new DdfkMsgVo();
      msgVo.setFromUid(fromUidTxt == null ? "" : fromUidTxt);
      msgVo.setFromName(fromName);
      msgVo.setAvatar(avatar);
      msgVo.setMessage(str(msg.get("message")));
      msgVo.setAddTime(str(msg.get("addtime")));
      msgVo.setIsRead(Math.max(0, intVal(msg.get("isread"), 0)));
      msgVo.setMine(fromUid != null && fromUid.equals(currentUid));
      messages.add(msgVo);
    }

    out.setMessages(messages);
    return out;
  }

  private String uploadImageToFreeImageHost(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new DdfkBizEx(400, "未选择文件或上传错误");
    }

    String fileName = trimToNull(file.getOriginalFilename());
    int dotIndex = fileName == null ? -1 : fileName.lastIndexOf('.');
    String ext = dotIndex >= 0 ? fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT) : "";
    if (!Set.of("jpg", "jpeg", "png", "gif", "webp").contains(ext)) {
      throw new DdfkBizEx(400, "只支持 jpg/jpeg/png/gif/webp 格式");
    }

    if (file.getSize() > 5L * 1024L * 1024L) {
      throw new DdfkBizEx(400, "图片大小不能超过5MB");
    }

    String safeName = fileName == null ? ("upload." + ext) : fileName;
    String mime = trimToNull(file.getContentType());
    if (mime == null) {
      mime = "application/octet-stream";
    }

    String boundary = "----DdfkBoundary" + System.currentTimeMillis();

    try {
      byte[] body = buildUploadBody(boundary, file, safeName, mime);
      HttpRequest request = HttpRequest.newBuilder()
        .uri(URI.create(FREEIMAGE_UPLOAD_URL))
        .timeout(Duration.ofSeconds(45))
        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
        .POST(HttpRequest.BodyPublishers.ofByteArray(body))
        .build();

      HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      String text = response.body() == null ? "" : response.body();

      Map<String, Object> root;
      try {
        root = objectMapper.readValue(text, new TypeReference<Map<String, Object>>() {
        });
      } catch (Exception ex) {
        throw new DdfkBizEx(500, "图床返回非JSON（HTTP " + response.statusCode() + "）");
      }

      if (root == null) {
        throw new DdfkBizEx(500, "图床上传失败");
      }

      int statusCode = intVal(root.get("status_code"), 0);
      Map<String, Object> success = asMap(root.get("success"));
      int successCode = success == null ? 0 : intVal(success.get("code"), 0);
      boolean ok = statusCode == 200 || successCode == 200;

      if (!ok) {
        String msg = firstNotBlank(str(root.get("status_txt")), success == null ? null : str(success.get("message")), "图床上传失败");
        throw new DdfkBizEx(500, "图床上传失败: " + msg);
      }

      Map<String, Object> image = asMap(root.get("image"));
      if (image == null) {
        throw new DdfkBizEx(500, "图床上传失败: 缺少图片地址");
      }

      String url = firstNotBlank(
        trimToNull(str(image.get("display_url"))),
        trimToNull(str(image.get("url"))),
        nestedUrl(image, "medium"),
        nestedUrl(image, "thumb")
      );

      if (url == null) {
        throw new DdfkBizEx(500, "图床上传失败: 未返回可用地址");
      }
      return url;
    } catch (IOException ex) {
      throw new DdfkBizEx(500, "图床请求失败: " + ex.getMessage());
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new DdfkBizEx(500, "图床请求被中断");
    }
  }

  private byte[] buildUploadBody(String boundary, MultipartFile file, String fileName, String mime) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    writeTextPart(out, boundary, "key", FREEIMAGE_API_KEY);
    writeTextPart(out, boundary, "action", "upload");
    writeTextPart(out, boundary, "format", "json");

    out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
    out.write(("Content-Disposition: form-data; name=\"source\"; filename=\"" + escapeQuotes(fileName) + "\"\r\n").getBytes(StandardCharsets.UTF_8));
    out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
    out.write(file.getBytes());
    out.write("\r\n".getBytes(StandardCharsets.UTF_8));

    out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
    return out.toByteArray();
  }

  private void writeTextPart(ByteArrayOutputStream out, String boundary, String name, String value) throws IOException {
    out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
    out.write(("Content-Disposition: form-data; name=\"" + escapeQuotes(name) + "\"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
    out.write((value + "\r\n").getBytes(StandardCharsets.UTF_8));
  }

  private String escapeQuotes(String input) {
    return (input == null ? "" : input).replace("\"", "");
  }

  private String nestedUrl(Map<String, Object> image, String key) {
    Map<String, Object> node = asMap(image.get(key));
    if (node == null) {
      return null;
    }
    return trimToNull(str(node.get("url")));
  }

  private Map<String, Object> requireTicket(Integer gid) {
    Map<String, Object> row = ddfkMap.byId(gid);
    if (row == null) {
      throw new DdfkBizEx(404, "ticket not found");
    }
    return row;
  }

  private void ensureOpenState(Map<String, Object> row) {
    String state = trimToNull(str(row.get("state")));
    if (state != null && CLOSED_STATES.contains(state)) {
      throw new DdfkBizEx(400, "当前工单状态不可回复");
    }
  }

  private void ensureAuthenticated(Integer uid) {
    if (uid == null || uid <= 0) {
      throw new DdfkBizEx(401, "Unauthorized");
    }
  }

  private void ensureAdmin(Integer uid) {
    ensureAuthenticated(uid);
    if (!isAdmin(uid)) {
      throw new DdfkBizEx(403, "No permission");
    }
  }

  private void ensureOwnerOrAdmin(Map<String, Object> row, Integer uid) {
    if (isAdmin(uid)) {
      return;
    }
    int owner = intVal(row.get("uid"), 0);
    if (owner != intVal(uid, 0)) {
      throw new DdfkBizEx(403, "No permission");
    }
  }

  private boolean isAdmin(Integer uid) {
    return uid != null && uid == 1;
  }

  private List<Map<String, Object>> parseJsonList(Object raw) {
    if (raw == null) {
      return new ArrayList<>();
    }

    if (raw instanceof List<?> list) {
      List<Map<String, Object>> out = new ArrayList<>();
      for (Object item : list) {
        Map<String, Object> map = asMap(item);
        if (map != null) {
          out.add(map);
        }
      }
      return out;
    }

    String text = trimToNull(str(raw));
    if (text == null) {
      return new ArrayList<>();
    }

    try {
      List<Map<String, Object>> parsed = objectMapper.readValue(text, new TypeReference<List<Map<String, Object>>>() {
      });
      return parsed == null ? new ArrayList<>() : parsed;
    } catch (Exception ignore) {
      return new ArrayList<>();
    }
  }

  private Map<String, Object> asMap(Object raw) {
    if (!(raw instanceof Map<?, ?> map)) {
      return null;
    }
    Map<String, Object> out = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      if (entry.getKey() == null) {
        continue;
      }
      out.put(String.valueOf(entry.getKey()), entry.getValue());
    }
    return out;
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (Exception ignore) {
      return "[]";
    }
  }

  private String normalizePriority(String input) {
    String value = trimToNull(input);
    if (value == null) {
      return PRIORITY_NORMAL;
    }
    String lower = value.toLowerCase(Locale.ROOT);
    return switch (lower) {
      case "low", "较低", "低", "1" -> PRIORITY_LOW;
      case "normal", "普通", "中", "2" -> PRIORITY_NORMAL;
      case "high", "高", "3" -> PRIORITY_HIGH;
      case "urgent", "紧急", "加急", "4" -> PRIORITY_URGENT;
      default -> {
        if (PRIORITY_LOW.equals(value) || PRIORITY_NORMAL.equals(value) || PRIORITY_HIGH.equals(value) || PRIORITY_URGENT.equals(value)) {
          yield value;
        }
        yield PRIORITY_NORMAL;
      }
    };
  }

  private String defaultState(String state) {
    String out = trimToNull(state);
    return out == null ? STATE_WAIT : out;
  }

  private String resolveAvatar(String qqRaw, String accountRaw) {
    String qq = trimToNull(qqRaw);
    if (qq == null) {
      String account = trimToNull(accountRaw);
      if (account != null && account.matches("^\\d{5,12}$")) {
        qq = account;
      }
    }
    if (qq == null) {
      return "";
    }
    return "https://q2.qlogo.cn/headimg_dl?bs=qq&dst_uin=" + qq + "&src_uin=" + qq + "&fid=" + qq + "&spec=100&url_enc=0&referer=bu_interface&term_type=PC";
  }

  private String previewText(String message) {
    String input = message == null ? "" : message;
    String out = IMG_PATTERN.matcher(input).replaceAll(PREVIEW_IMAGE);
    out = out.replace("\r\n", "\n").replace('\r', '\n').replace('\n', ' ').trim();
    String clipped = clip(out, 60);
    return clipped == null ? "" : clipped;
  }

  private String nowText() {
    return LocalDateTime.now().format(DATETIME);
  }

  private String firstNotBlank(String... values) {
    if (values == null) {
      return null;
    }
    for (String value : values) {
      String out = trimToNull(value);
      if (out != null) {
        return out;
      }
    }
    return null;
  }

  private String clip(String value, int maxLen) {
    if (value == null) {
      return null;
    }
    if (maxLen <= 0 || value.length() <= maxLen) {
      return value;
    }
    return value.substring(0, maxLen);
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String out = value.trim();
    return out.isEmpty() ? null : out;
  }

  private String str(Object value) {
    return value == null ? "" : String.valueOf(value);
  }

  private Integer intOrNull(Object value) {
    if (value == null) {
      return null;
    }
    if (value instanceof Number num) {
      return num.intValue();
    }
    String text = trimToNull(String.valueOf(value));
    if (text == null) {
      return null;
    }
    try {
      return (int) Math.round(Double.parseDouble(text));
    } catch (Exception ignore) {
      return null;
    }
  }

  private int intVal(Object value, int dft) {
    Integer out = intOrNull(value);
    return out == null ? dft : out;
  }

  private int firstPositive(Integer first, Integer second) {
    if (first != null && first > 0) {
      return first;
    }
    return second == null ? 0 : second;
  }

  private int pos(Integer value, int dft) {
    if (value == null || value <= 0) {
      return dft;
    }
    return value;
  }
}
