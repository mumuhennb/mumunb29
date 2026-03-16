package com.qingka.minimal.wkgl.ljxd.dto;

public class OrderFavoriteToggleRequest {
  private Integer cid;
  private Boolean favorite;

  public Integer getCid() {
    return cid;
  }

  public void setCid(Integer cid) {
    this.cid = cid;
  }

  public Boolean getFavorite() {
    return favorite;
  }

  public void setFavorite(Boolean favorite) {
    this.favorite = favorite;
  }
}
