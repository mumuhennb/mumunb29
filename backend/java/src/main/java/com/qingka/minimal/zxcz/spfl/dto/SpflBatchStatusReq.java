package com.qingka.minimal.zxcz.spfl.dto;

import java.util.List;

public class SpflBatchStatusReq {
  private List<Integer> cids;
  private Integer status;

  public List<Integer> getCids() {
    return cids;
  }

  public void setCids(List<Integer> cids) {
    this.cids = cids;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer status) {
    this.status = status;
  }
}
