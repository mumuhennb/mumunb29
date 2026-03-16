package com.qingka.minimal.xtgl.sppz.flsz.dto;

public class FlszListItem {
  private Integer id;
  private Integer sort;
  private Integer topSort;
  private String name;
  private String status;
  private Integer tjxm;
  private String time;
  private String tagsJson;
  private Integer goodsCount;

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public Integer getSort() {
    return sort;
  }

  public void setSort(Integer sort) {
    this.sort = sort;
  }

  public Integer getTopSort() {
    return topSort;
  }

  public void setTopSort(Integer topSort) {
    this.topSort = topSort;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Integer getTjxm() {
    return tjxm;
  }

  public void setTjxm(Integer tjxm) {
    this.tjxm = tjxm;
  }

  public String getTime() {
    return time;
  }

  public void setTime(String time) {
    this.time = time;
  }

  public String getTagsJson() {
    return tagsJson;
  }

  public void setTagsJson(String tagsJson) {
    this.tagsJson = tagsJson;
  }

  public Integer getGoodsCount() {
    return goodsCount;
  }

  public void setGoodsCount(Integer goodsCount) {
    this.goodsCount = goodsCount;
  }
}

