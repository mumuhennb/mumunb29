package com.qingka.minimal.lwxd.zwlw.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface ZwlwSvc {
  Map<String, Object> health(Integer uid);

  Map<String, Object> priceInfo(Integer uid);

  Map<String, Object> generateTitles(Integer uid, Map<String, Object> payload);

  Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> outlineStatus(Integer uid, String orderId);

  Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload);

  Map<String, Object> countWords(Integer uid, MultipartFile file);

  Map<String, Object> submitFileDedup(Integer uid, MultipartFile file, Map<String, Object> payload);

  Map<String, Object> submitTextRewrite(Integer uid, Map<String, Object> payload, boolean aigcMode);

  Map<String, Object> submitParaEdit(Integer uid, Map<String, Object> payload);

  PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String title,
    String shopname,
    String studentName,
    String state
  );

  Map<String, Object> download(Integer uid, String orderId, String fileName);

  Map<String, Object> generateTaskbook(Integer uid, String orderId);

  Map<String, Object> generateProposal(Integer uid, String orderId);

  Map<String, Object> templateList(Integer uid, int pageNum, int pageSize, String name, Integer isPublic);

  Map<String, Object> templateSave(Integer uid, Map<String, Object> payload);

  Map<String, Object> templateUploadCover(Integer uid, MultipartFile file);
}
