package com.qingka.minimal.djbz.bzzx.vo;

import java.util.List;

public class BzzxPgVo<T> {
  private List<T> records;
  private Integer total;
  private Integer current;
  private Integer size;

  public BzzxPgVo() {
  }

  public BzzxPgVo(List<T> records, Integer total, Integer current, Integer size) {
    this.records = records;
    this.total = total;
    this.current = current;
    this.size = size;
  }

  public List<T> getRecords() {
    return records;
  }

  public void setRecords(List<T> records) {
    this.records = records;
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
}

