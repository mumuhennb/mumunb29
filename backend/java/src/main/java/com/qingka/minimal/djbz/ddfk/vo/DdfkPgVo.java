package com.qingka.minimal.djbz.ddfk.vo;

import java.util.ArrayList;
import java.util.List;

public class DdfkPgVo {
  private List<DdfkItemVo> records = new ArrayList<>();
  private Integer total;
  private Integer current;
  private Integer size;
  private Integer currentUid;
  private Boolean admin;

  public List<DdfkItemVo> getRecords() {
    return records;
  }

  public void setRecords(List<DdfkItemVo> records) {
    this.records = records == null ? new ArrayList<>() : records;
  }

  public Integer getTotal() {
    return total;
  }

  public void setTotal(Integer total) {
    this.total = total;
  }

  public Integer getCurrent() {
    return current;
  }

  public void setCurrent(Integer current) {
    this.current = current;
  }

  public Integer getSize() {
    return size;
  }

  public void setSize(Integer size) {
    this.size = size;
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
}
