package com.qingka.minimal.djbz.djwd.vo;

public class DjwdCatVo {
  private String code;
  private String name;
  private Integer count;

  public DjwdCatVo() {
  }

  public DjwdCatVo(String code, String name, Integer count) {
    this.code = code;
    this.name = name;
    this.count = count;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public Integer getCount() {
    return count;
  }

  public void setCount(Integer count) {
    this.count = count;
  }
}

