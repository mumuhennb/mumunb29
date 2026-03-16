package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderMijiaMapper {

  @Select("""
    SELECT cid, mode, price
    FROM qingka_wangke_mijia
    WHERE uid = #{uid}
    """)
  List<Map<String, Object>> selectByUid(@Param("uid") Integer uid);

  @Select("""
    SELECT cid, mode, price
    FROM qingka_wangke_mijia
    WHERE uid = #{uid} AND cid = #{cid}
    LIMIT 1
    """)
  Map<String, Object> selectOne(@Param("uid") Integer uid, @Param("cid") Integer cid);
}

