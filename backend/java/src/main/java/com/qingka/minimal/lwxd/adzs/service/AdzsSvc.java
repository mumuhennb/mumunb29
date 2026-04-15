package com.qingka.minimal.lwxd.adzs.service;

import com.qingka.minimal.common.PageData;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface AdzsSvc {
  Map<String, Object> health(Integer uid);

  Map<String, Object> priceInfo(Integer uid);

  Map<String, Object> generateTitles(Integer uid, Map<String, Object> payload);

  Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload);

  Map<String, Object> paperFormFields(Integer uid);

  Map<String, Object> paperTemplates(Integer uid, int page, String name, String type);

  Map<String, Object> kaitiTemplates(Integer uid, int page, String name);

  Map<String, Object> kaitiOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitKaiti(Integer uid, Map<String, Object> payload);

  Map<String, Object> rwsTemplates(Integer uid, int page, String name);

  Map<String, Object> rwsOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitRws(Integer uid, Map<String, Object> payload);

  Map<String, Object> sxTemplates(Integer uid, int page, String name);

  Map<String, Object> submitSx(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitSxrz(Integer uid, Map<String, Object> payload);

  Map<String, Object> pptTemplates(Integer uid, int page, String name);

  Map<String, Object> pptOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitPpt(Integer uid, Map<String, Object> payload);

  Map<String, Object> pptPreview(Integer uid, String orderId);

  Map<String, Object> autodocCreate(Integer uid, Map<String, Object> payload);

  Map<String, Object> autodocList(Integer uid, int page, int size, String keyword);

  Map<String, Object> autodocDetail(Integer uid, String templateId);

  Map<String, Object> autodocDelete(Integer uid, String templateId);

  Map<String, Object> autodocChangeStatus(Integer uid, String templateId, Integer status);

  Map<String, Object> paperServices(Integer uid);

  Map<String, Object> aigcConfig(Integer uid);

  Map<String, Object> aigcEstimate(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitAigc(Integer uid, Map<String, Object> payload);

  Map<String, Object> toolLiterature(Integer uid, Map<String, Object> payload);

  Map<String, Object> toolRewrite(Integer uid, Map<String, Object> payload);

  Map<String, Object> toolIllustration(Integer uid, Map<String, Object> payload);

  Map<String, Object> toolChart(Integer uid, Map<String, Object> payload);

  Map<String, Object> toolOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> checkWordcount(Integer uid, MultipartFile file);

  Map<String, Object> checkCreateOrder(
    Integer uid,
    MultipartFile file,
    MultipartFile reportFile,
    Map<String, Object> payload
  );

  Map<String, Object> download(Integer uid, String orderId, String scene);

  PageData<Map<String, Object>> list(
    Integer uid,
    int page,
    int size,
    String keyword,
    String status,
    String scene
  );

  Map<String, Object> queryStatus(Integer uid, String orderId, String scene);
}
