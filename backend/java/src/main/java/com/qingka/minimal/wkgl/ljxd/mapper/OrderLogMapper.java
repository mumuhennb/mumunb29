package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OrderLogMapper {

  @Select("""
    SELECT
      SUM(
        type IN (
          '添加任务', 'API添加任务', 'ADD_TASK', 'API_ADD_TASK',
          '娣诲姞浠诲姟', 'API娣诲姞浠诲姟'
        )
      ) AS task_cnt,
      SUM(
        type IN (
          '查课', 'API查课', 'QUERY', 'API_QUERY',
          '查课', 'API查课'
        )
      ) AS check_cnt
    FROM qingka_wangke_log
    WHERE uid = #{uid}
    """)
  Map<String, Object> selectOrderRateStats(@Param("uid") Integer uid);
}
