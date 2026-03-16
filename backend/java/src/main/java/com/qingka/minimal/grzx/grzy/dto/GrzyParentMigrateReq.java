package com.qingka.minimal.grzx.grzy.dto;

public class GrzyParentMigrateReq {
  private Integer parentUid;
  private String inviteCode;

  public Integer getParentUid() {
    return parentUid;
  }

  public void setParentUid(Integer parentUid) {
    this.parentUid = parentUid;
  }

  public String getInviteCode() {
    return inviteCode;
  }

  public void setInviteCode(String inviteCode) {
    this.inviteCode = inviteCode;
  }
}
