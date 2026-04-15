package com.qingka.minimal.lwxd.yylw.service;

import com.qingka.minimal.common.PageData;
import java.util.List;
import java.util.Map;
import org.springframework.web.multipart.MultipartFile;

public interface YylwSvc {
  Map<String, Object> health(Integer uid);

  Map<String, Object> priceInfo(Integer uid);

  Map<String, Object> generateTitles(Integer uid, String major, Integer count);

  Map<String, Object> generateOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitPaper(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitRewrite(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitRewriteDocument(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> submitPolish(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitPolishDocument(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> submitTaskbook(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitTaskbookFile(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> submitProposal(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitProposalFile(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> submitInternshipLog(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitInternshipWeekly(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitInternshipReport(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitFormat(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> searchLiterature(Integer uid, Map<String, Object> payload);

  Map<String, Object> submitLiterature(Integer uid, Map<String, Object> payload);

  Map<String, Object> parseWordCount(Integer uid, MultipartFile file);

  Map<String, Object> parseProposal(Integer uid, MultipartFile file);

  Map<String, Object> queryHistory(Integer uid, String historyType);

  Map<String, Object> paperManagementList(Integer uid, Map<String, Object> payload);

  Map<String, Object> paperAddonGenerate(Integer uid, String taskId, String addonType);

  Map<String, Object> paperAddonStatus(Integer uid, String taskId, String addonType);

  Map<String, Object> paperManagementDownload(Integer uid, String taskId, String fileType);

  List<Map<String, Object>> templateList(Integer uid, String keyword, Boolean isPublic);

  Map<String, Object> templateDetail(Integer uid, String templateId);

  Map<String, Object> templateCreate(Integer uid, Map<String, Object> payload);

  Map<String, Object> templateUpdate(Integer uid, String templateId, Map<String, Object> payload);

  Map<String, Object> templateDelete(Integer uid, String templateId);

  Map<String, Object> templateUploadCover(Integer uid, String templateId, MultipartFile file);

  Map<String, Object> templateDeleteCover(Integer uid, String templateId);

  Map<String, Object> templateParseFormat(Integer uid, String templateId, MultipartFile file);

  List<Map<String, Object>> listFormatTemplates(Integer uid);

  List<Map<String, Object>> listPptTemplates(Integer uid);

  Map<String, Object> submitPpt(Integer uid, Map<String, Object> payload, MultipartFile file);

  Map<String, Object> updatePptOutline(Integer uid, Map<String, Object> payload);

  Map<String, Object> generatePpt(Integer uid, Map<String, Object> payload);

  Map<String, Object> status(Integer uid, Integer id, String taskId);

  Map<String, Object> download(Integer uid, Integer id, String taskId);

  FilePayload downloadFile(Integer uid, Integer id, String taskId, String fileType);

  Map<String, Object> deleteTask(Integer uid, Integer id, String taskId);

  PageData<Map<String, Object>> list(Integer uid, int page, int size, String taskType, String status, String keyword);

  Map<String, Object> detail(Integer uid, Integer id);

  record FilePayload(byte[] bytes, String fileName, String contentType) {}
}
