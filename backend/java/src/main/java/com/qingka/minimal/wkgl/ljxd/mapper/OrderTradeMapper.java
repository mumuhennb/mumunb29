package com.qingka.minimal.wkgl.ljxd.mapper;

import java.util.Map;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface OrderTradeMapper {

  @Select("""
    SELECT oid, uid, cid, fenlei, hid, yid, noun, ptname, school, `name`, `user`, `pass`, kcid, kcname,
           status, dockstatus, process, remarks, fees, addtime, ip, score, shichang, xiuxi, jiaojuan, anquan,
           courseStartTime, courseEndTime, examStartTime, examEndTime, bsnum
    FROM qingka_wangke_order
    WHERE oid = #{oid} AND uid = #{uid}
    LIMIT 1
    """)
  Map<String, Object> selectByOidAndUid(@Param("oid") Integer oid, @Param("uid") Integer uid);

  @Select("""
    SELECT COUNT(*)
    FROM qingka_wangke_order
    WHERE uid = #{uid}
      AND ptname = #{ptname}
      AND school = #{school}
      AND `user` = #{user}
      AND `pass` = #{pass}
      AND kcid = #{kcid}
      AND kcname = #{kcname}
    """)
  long countDuplicate(@Param("uid") Integer uid,
                      @Param("ptname") String ptname,
                      @Param("school") String school,
                      @Param("user") String user,
                      @Param("pass") String pass,
                      @Param("kcid") String kcid,
                      @Param("kcname") String kcname);

  @Insert("""
    INSERT INTO qingka_wangke_order (
      uid, cid, fenlei, hid, yid, noun, ptname, school, `name`, `user`, `pass`, phone, kcname, kcid,
      status, dockstatus, process, remarks, jindutiao, fees, addtime, uptime, bsnum, shichang, score, xiuxi, ip,
      courseStartTime, courseEndTime, examStartTime, chapterCount, unfinishedChapterCount, cookie, examEndTime,
      dlip, dakatime, leixing, jiaojuan, anquan, wuchake
    ) VALUES (
      #{row.uid}, #{row.cid}, #{row.fenlei}, #{row.hid}, #{row.yid}, #{row.noun}, #{row.ptname}, #{row.school},
      #{row.name}, #{row.user}, #{row.pass}, #{row.phone}, #{row.kcname}, #{row.kcid},
      #{row.status}, #{row.dockstatus}, #{row.process}, #{row.remarks}, #{row.jindutiao}, #{row.fees},
      #{row.addtime}, #{row.uptime}, #{row.bsnum}, #{row.shichang}, #{row.score}, #{row.xiuxi}, #{row.ip},
      #{row.courseStartTime}, #{row.courseEndTime}, #{row.examStartTime}, #{row.chapterCount},
      #{row.unfinishedChapterCount}, #{row.cookie}, #{row.examEndTime}, #{row.dlip}, #{row.dakatime},
      #{row.leixing}, #{row.jiaojuan}, #{row.anquan}, #{row.wuchake}
    )
    """)
  int insertOrder(@Param("row") Map<String, Object> row);

  @Update("""
    UPDATE qingka_wangke_order
    SET status = #{status},
        process = #{process},
        remarks = #{remarks},
        courseStartTime = #{courseStartTime},
        courseEndTime = #{courseEndTime},
        examStartTime = #{examStartTime},
        examEndTime = #{examEndTime},
        uptime = #{uptime},
        yid = CASE
                WHEN #{yid} IS NULL OR #{yid} = '' THEN yid
                ELSE #{yid}
              END
    WHERE oid = #{oid} AND uid = #{uid}
    LIMIT 1
    """)
  int updateProgress(@Param("uid") Integer uid,
                     @Param("oid") Integer oid,
                     @Param("status") String status,
                     @Param("process") String process,
                     @Param("remarks") String remarks,
                     @Param("courseStartTime") String courseStartTime,
                     @Param("courseEndTime") String courseEndTime,
                     @Param("examStartTime") String examStartTime,
                     @Param("examEndTime") String examEndTime,
                     @Param("yid") String yid,
                     @Param("uptime") String uptime);

  @Update("""
    UPDATE qingka_wangke_order
    SET bsnum = CAST(IFNULL(bsnum, 0) AS UNSIGNED) + 1,
        bstime = #{bstime}
    WHERE oid = #{oid} AND uid = #{uid}
    LIMIT 1
    """)
  int increaseRepairCount(@Param("uid") Integer uid, @Param("oid") Integer oid, @Param("bstime") String bstime);

  @Select("""
    SELECT
      c.cid, c.sort, c.name, c.queryplat, c.getnoun, c.docking, c.noun, c.price, c.yunsuan,
      c.content, c.status, c.fenlei, c.nocheck,
      c.gaimi, c.zanting, c.rizhi, c.fankui, c.youxian, c.qiehuanxiangmu,
      c.zdyfskg, c.zdysckg, c.kjxxkg, c.shoudongjiaojuankg, c.anquanmoshikg, c.zhsrzkg,
      f.name AS fenleiName,
      t.orderCount AS orderCount
    FROM (
      SELECT cid, COUNT(*) AS orderCount, MAX(oid) AS latestOid
      FROM qingka_wangke_order
      WHERE uid = #{uid}
      GROUP BY cid
      ORDER BY orderCount DESC, latestOid DESC
      LIMIT #{limit}
    ) t
    INNER JOIN qingka_wangke_class c ON c.cid = t.cid
    LEFT JOIN qingka_wangke_fenlei f ON f.id = c.fenlei
    WHERE c.status = 1
    ORDER BY t.orderCount DESC, c.sort ASC, c.cid DESC
    """)
  List<Map<String, Object>> selectTopClassByUser(@Param("uid") Integer uid, @Param("limit") Integer limit);
}
