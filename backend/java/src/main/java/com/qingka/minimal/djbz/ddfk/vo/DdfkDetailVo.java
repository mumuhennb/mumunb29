package com.qingka.minimal.djbz.ddfk.vo;

import java.util.ArrayList;
import java.util.List;

public class DdfkDetailVo {
  private Integer gid;
  private Integer uid;
  private Integer assignee;
  private String title;
  private String region;
  private String state;
  private String priority;
  private String content;
  private String oid;
  private String tags;
  private String addTime;
  private String createdAt;
  private String updatedAt;
  private String closedAt;
  private String closeReason;
  private Integer unreadUser;
  private Integer unreadAgent;
  private String lastMessageAt;
  private String lastSnippet;
  private Integer currentUid;
  private Boolean admin;
  private List<DdfkMsgVo> messages = new ArrayList<>();

  public Integer getGid() {
    return gid;
  }

  public void setGid(Integer gid) {
    this.gid = gid;
  }

  public Integer getUid() {
    return uid;
  }

  public void setUid(Integer uid) {
    this.uid = uid;
  }

  public Integer getAssignee() {
    return assignee;
  }

  public void setAssignee(Integer assignee) {
    this.assignee = assignee;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getRegion() {
    return region;
  }

  public void setRegion(String region) {
    this.region = region;
  }

  public String getState() {
    return state;
  }

  public void setState(String state) {
    this.state = state;
  }

  public String getPriority() {
    return priority;
  }

  public void setPriority(String priority) {
    this.priority = priority;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }

  public String getOid() {
    return oid;
  }

  public void setOid(String oid) {
    this.oid = oid;
  }

  public String getTags() {
    return tags;
  }

  public void setTags(String tags) {
    this.tags = tags;
  }

  public String getAddTime() {
    return addTime;
  }

  public void setAddTime(String addTime) {
    this.addTime = addTime;
  }

  public String getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(String createdAt) {
    this.createdAt = createdAt;
  }

  public String getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(String updatedAt) {
    this.updatedAt = updatedAt;
  }

  public String getClosedAt() {
    return closedAt;
  }

  public void setClosedAt(String closedAt) {
    this.closedAt = closedAt;
  }

  public String getCloseReason() {
    return closeReason;
  }

  public void setCloseReason(String closeReason) {
    this.closeReason = closeReason;
  }

  public Integer getUnreadUser() {
    return unreadUser;
  }

  public void setUnreadUser(Integer unreadUser) {
    this.unreadUser = unreadUser;
  }

  public Integer getUnreadAgent() {
    return unreadAgent;
  }

  public void setUnreadAgent(Integer unreadAgent) {
    this.unreadAgent = unreadAgent;
  }

  public String getLastMessageAt() {
    return lastMessageAt;
  }

  public void setLastMessageAt(String lastMessageAt) {
    this.lastMessageAt = lastMessageAt;
  }

  public String getLastSnippet() {
    return lastSnippet;
  }

  public void setLastSnippet(String lastSnippet) {
    this.lastSnippet = lastSnippet;
  }

  public Integer getCurrentUid() {
    return currentUid;
  }

  public void setCurrentUid(Integer currentUid) {
    this.currentUid = currentUid;
  }

  public Boolean getAdmin() {
    return admin;
  }

  public void setAdmin(Boolean admin) {
    this.admin = admin;
  }

  public List<DdfkMsgVo> getMessages() {
    return messages;
  }

  public void setMessages(List<DdfkMsgVo> messages) {
    this.messages = messages == null ? new ArrayList<>() : messages;
  }
}
