package com.qingka.minimal.djbz.djwd.vo;

public class DjwdExportVo {
  private String fileName;
  private String content;

  public DjwdExportVo() {
  }

  public DjwdExportVo(String fileName, String content) {
    this.fileName = fileName;
    this.content = content;
  }

  public String getFileName() {
    return fileName;
  }

  public void setFileName(String fileName) {
    this.fileName = fileName;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content;
  }
}

