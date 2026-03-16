package com.qingka.minimal.djbz.djwd.dto;

import java.util.List;

public class DjwdSgReq {
  public String code;
  public String title;
  public String categoryCode;
  public String categoryName;
  public String act;
  public String method;
  public String description;
  public String status;
  public String sampleCode;
  public List<DjwdSgParamReq> params;

  public static class DjwdSgParamReq {
    public String name;
    public Boolean required;
    public String description;
    public String defaultValue;
  }
}

