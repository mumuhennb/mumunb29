package com.qingka.minimal.install.dto;

public class InstallDbCheckReq {
  private InstallExecuteReq.DbConfig db;

  public InstallExecuteReq.DbConfig getDb() {
    return db;
  }

  public void setDb(InstallExecuteReq.DbConfig db) {
    this.db = db;
  }
}
