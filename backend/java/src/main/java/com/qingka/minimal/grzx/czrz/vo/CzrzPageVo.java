package com.qingka.minimal.grzx.czrz.vo;

import java.util.ArrayList;
import java.util.List;

public class CzrzPageVo {
  private List<CzrzItemVo> records = new ArrayList<>();
  private long total;
  private int current;
  private int size;

  public List<CzrzItemVo> getRecords() {
    return records;
  }

  public void setRecords(List<CzrzItemVo> records) {
    this.records = records;
  }

  public long getTotal() {
    return total;
  }

  public void setTotal(long total) {
    this.total = total;
  }

  public int getCurrent() {
    return current;
  }

  public void setCurrent(int current) {
    this.current = current;
  }

  public int getSize() {
    return size;
  }

  public void setSize(int size) {
    this.size = size;
  }
}
