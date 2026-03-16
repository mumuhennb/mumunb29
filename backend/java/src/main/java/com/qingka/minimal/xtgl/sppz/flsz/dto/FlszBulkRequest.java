package com.qingka.minimal.xtgl.sppz.flsz.dto;

import java.util.List;

public class FlszBulkRequest {
  private String op;
  private List<Integer> ids;

  public String getOp() {
    return op;
  }

  public void setOp(String op) {
    this.op = op;
  }

  public List<Integer> getIds() {
    return ids;
  }

  public void setIds(List<Integer> ids) {
    this.ids = ids;
  }
}

