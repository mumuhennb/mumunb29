package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderHuoyuanMapper {

  @Select("""
    SELECT hid, pt, name, url, `user`, `pass`, token, ip, cookie, status
    FROM qingka_wangke_huoyuan
    WHERE hid = #{hid}
    LIMIT 1
    """)
  Map<String, Object> selectByHid(@Param("hid") String hid);
}

