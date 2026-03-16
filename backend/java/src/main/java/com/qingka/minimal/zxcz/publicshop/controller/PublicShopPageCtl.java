package com.qingka.minimal.zxcz.publicshop.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PublicShopPageCtl {

  @GetMapping({ "/shop", "/shop/", "/shop/index" })
  public String shopIndex() {
    return "forward:/shop/index.html";
  }

  @GetMapping({ "/shop/t2", "/shop/t2/", "/shop/t2/index" })
  public String shopTemplate2() {
    return "forward:/shop/t2/index.html";
  }
}

