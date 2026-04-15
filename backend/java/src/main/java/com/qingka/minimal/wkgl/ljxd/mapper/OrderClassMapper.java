package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderClassMapper {

  @Select("""
    SELECT
      f.id AS id,
      COALESCE(f.name, CAST(f.id AS CHAR)) AS name,
      COALESCE(f.sort, 999999) AS sort,
      COALESCE(f.top_sort, 0) AS topSort,
      COALESCE(f.tjxm, 0) AS tjxm,
      COALESCE(f.tags_json, '') AS tagsJson
    FROM qingka_wangke_fenlei f
    WHERE COALESCE(f.status, '1') <> '0'
    ORDER BY f.id ASC
    """)
  List<Map<String, Object>> selectActiveFenleiList();

  @Select("""
    <script>
    SELECT
      c.cid, c.sort, c.name, c.queryplat, c.getnoun, c.docking, c.noun, c.price, c.yunsuan,
      c.content, c.status, c.fenlei, c.nocheck,
      c.gaimi, c.zanting, c.rizhi, c.fankui, c.youxian, c.qiehuanxiangmu,
      c.zdyfskg, c.zdysckg, c.kjxxkg, c.shoudongjiaojuankg, c.anquanmoshikg, c.zhsrzkg,
      f.name AS fenleiName
    FROM qingka_wangke_class c
    LEFT JOIN qingka_wangke_fenlei f ON f.id = c.fenlei
    WHERE c.status = 1
    <if test="fenlei != null and fenlei != ''">
      AND c.fenlei = #{fenlei}
    </if>
    <if test="keyword != null and keyword != ''">
      AND (
        c.name LIKE CONCAT('%', #{keyword}, '%')
        OR c.getnoun LIKE CONCAT('%', #{keyword}, '%')
        OR c.noun LIKE CONCAT('%', #{keyword}, '%')
        OR CAST(c.cid AS CHAR) LIKE CONCAT('%', #{keyword}, '%')
      )
    </if>
    ORDER BY c.sort ASC, c.cid DESC
    <if test="limit != null and limit &gt; 0">
      LIMIT #{offset}, #{limit}
    </if>
    </script>
    """)
  List<Map<String, Object>> selectActiveList(
    @Param("fenlei") String fenlei,
    @Param("keyword") String keyword,
    @Param("offset") Integer offset,
    @Param("limit") Integer limit
  );

  @Select("""
    SELECT
      c.cid, c.sort, c.name, c.queryplat, c.getnoun, c.docking, c.noun, c.price, c.yunsuan,
      c.content, c.status, c.fenlei, c.nocheck,
      c.gaimi, c.zanting, c.rizhi, c.fankui, c.youxian, c.qiehuanxiangmu,
      c.zdyfskg, c.zdysckg, c.kjxxkg, c.shoudongjiaojuankg, c.anquanmoshikg, c.zhsrzkg,
      f.name AS fenleiName
    FROM qingka_wangke_class c
    LEFT JOIN qingka_wangke_fenlei f ON f.id = c.fenlei
    WHERE c.cid = #{cid}
    LIMIT 1
    """)
  Map<String, Object> selectByCid(@Param("cid") Integer cid);
}
