package com.qingka.minimal.xtgl.jcpz.cdgl.dto;

public class CdglMenuModuleReq {
  private String moduleKey;
  private String moduleName;
  private String oldKey;
  private Integer moduleSort;
  private Integer status;

  public String getModuleKey() {
    return moduleKey;
  }

  public void setModuleKey(String moduleKey) {
    this.moduleKey = moduleKey;
  }

  public String getModuleName() {
    return moduleName;
  }

  public void setModuleName(String moduleName) {
    this.moduleName = moduleName;
  }

  public String getOldKey() {
    return oldKey;
  }

  public void setOldKey(String oldKey) {
    this.oldKey = oldKey;
  }

  public Integer getModuleSort() {
    return moduleSort;
  }

  public void setModuleSort(Integer moduleSort) {
    this.moduleSort = moduleSort;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer status) {
    this.status = status;
  }
}

