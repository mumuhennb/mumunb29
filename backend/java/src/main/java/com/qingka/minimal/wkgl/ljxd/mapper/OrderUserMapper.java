package com.qingka.minimal.wkgl.ljxd.mapper;

import java.math.BigDecimal;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderUserMapper {

  @Select("""
    SELECT uid, `user`, `pass`, money, addprice, zcz, dd
    FROM qingka_wangke_user
    WHERE uid = #{uid}
    LIMIT 1
    """)
  Map<String, Object> selectUserForTrade(@Param("uid") Integer uid);

  @Update("""
    UPDATE qingka_wangke_user
    SET money = CAST(IFNULL(money, 0) AS DECIMAL(12, 3)) - #{amount}
    WHERE uid = #{uid}
      AND CAST(IFNULL(money, 0) AS DECIMAL(12, 3)) >= #{amount}
    LIMIT 1
    """)
  int decreaseMoneyIfEnough(@Param("uid") Integer uid, @Param("amount") BigDecimal amount);

  @Select("""
    SELECT uid, favorite
    FROM qingka_wangke_user
    WHERE uid = #{uid}
    LIMIT 1
    """)
  Map<String, Object> selectFavoriteByUid(@Param("uid") Integer uid);

  @Update("""
    UPDATE qingka_wangke_user
    SET favorite = #{favorite}
    WHERE uid = #{uid}
    LIMIT 1
    """)
  int updateFavoriteByUid(@Param("uid") Integer uid, @Param("favorite") String favorite);

  @Select("""
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'qingka_wangke_user'
      AND column_name = #{columnName}
    """)
  Long countColumn(@Param("columnName") String columnName);

  @Update("""
    UPDATE qingka_wangke_user
    SET ck1 = IFNULL(ck1, 0) + #{cnt}
    WHERE uid = #{uid}
    LIMIT 1
    """)
  int increaseCheckInputCount(@Param("uid") Integer uid, @Param("cnt") int cnt);

  @Update("""
    UPDATE qingka_wangke_user
    SET
      ck = IFNULL(ck, 0) + 1,
      xdlv = CASE
        WHEN IFNULL(ck, 0) + 1 > 0 THEN ROUND(100 * (IFNULL(dd, 0) * 1.0 / (IFNULL(ck, 0) + 1)), 2)
        ELSE 0
      END
    WHERE uid = #{uid}
    LIMIT 1
    """)
  int increaseCheckCountAndRefreshRate(@Param("uid") Integer uid);

  @Update("""
    UPDATE qingka_wangke_user
    SET
      ck = IFNULL(ck, 0) + #{cnt},
      xdlv = CASE
        WHEN IFNULL(ck, 0) + #{cnt} > 0 THEN ROUND(100 * (IFNULL(dd, 0) * 1.0 / (IFNULL(ck, 0) + #{cnt})), 2)
        ELSE 0
      END
    WHERE uid = #{uid}
    LIMIT 1
    """)
  int increaseCheckCountAndRefreshRateBy(@Param("uid") Integer uid, @Param("cnt") int cnt);
}
