package com.qingka.minimal.install.dto;

public class InstallExecuteReq {
  private String mode;
  private DbConfig db;
  private SiteConfig site;

  public String getMode() {
    return mode;
  }

  public void setMode(String mode) {
    this.mode = mode;
  }

  public DbConfig getDb() {
    return db;
  }

  public void setDb(DbConfig db) {
    this.db = db;
  }

  public SiteConfig getSite() {
    return site;
  }

  public void setSite(SiteConfig site) {
    this.site = site;
  }

  public static class DbConfig {
    private String host;
    private Integer port;
    private String dbName;
    private String user;
    private String password;

    public String getHost() {
      return host;
    }

    public void setHost(String host) {
      this.host = host;
    }

    public Integer getPort() {
      return port;
    }

    public void setPort(Integer port) {
      this.port = port;
    }

    public String getDbName() {
      return dbName;
    }

    public void setDbName(String dbName) {
      this.dbName = dbName;
    }

    public String getUser() {
      return user;
    }

    public void setUser(String user) {
      this.user = user;
    }

    public String getPassword() {
      return password;
    }

    public void setPassword(String password) {
      this.password = password;
    }
  }

  public static class SiteConfig {
    private String siteName;
    private String adminUser;
    private String adminPassword;

    public String getSiteName() {
      return siteName;
    }

    public void setSiteName(String siteName) {
      this.siteName = siteName;
    }

    public String getAdminUser() {
      return adminUser;
    }

    public void setAdminUser(String adminUser) {
      this.adminUser = adminUser;
    }

    public String getAdminPassword() {
      return adminPassword;
    }

    public void setAdminPassword(String adminPassword) {
      this.adminPassword = adminPassword;
    }
  }
}
