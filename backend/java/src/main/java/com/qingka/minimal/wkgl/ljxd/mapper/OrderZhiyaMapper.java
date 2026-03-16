package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderZhiyaMapper {

  @Select("""
    SELECT
      b.category_id AS categoryId,
      MIN(CAST(b.discount_rate AS DECIMAL(10, 4))) AS discountRate
    FROM qingka_wangke_zhiya_records a
    INNER JOIN qingka_wangke_zhiya_config b ON b.id = a.config_id
    WHERE a.uid = #{uid}
      AND a.status = 1
      AND b.status = 1
      AND a.endtime > NOW()
    GROUP BY b.category_id
    """)
  List<Map<String, Object>> selectActiveDiscountByUid(@Param("uid") Integer uid);
}
