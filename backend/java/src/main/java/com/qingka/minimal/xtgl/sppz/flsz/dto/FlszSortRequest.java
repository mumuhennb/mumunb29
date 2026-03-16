package com.qingka.minimal.xtgl.sppz.flsz.dto;

import java.util.List;

public class FlszSortRequest {
  private List<SortItem> list;

  public List<SortItem> getList() {
    return list;
  }

  public void setList(List<SortItem> list) {
    this.list = list;
  }

  public static class SortItem {
    private Integer id;
    private Integer sort;
    private Integer topSort;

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
  }
}

