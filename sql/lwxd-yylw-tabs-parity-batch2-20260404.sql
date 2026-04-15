/*
  LWXD/YYLW - Tabs parity batch2 patch
  Date: 2026-04-04
  Goal:
  1) 补齐七个 Tab 涉及的服务价格键（存在则更新名称/备注，不覆盖现有价格）
  2) 为论文管理列表与任务检索补充索引（仅在不存在时创建）
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

START TRANSACTION;

-- 1) 价格键补齐（保持旧值）
INSERT INTO youyou_price_config (service_type, service_name, base_price, status, remark)
VALUES
  ('rewrite_text', '文本降重', 0.50, 1, 'per 1000 words'),
  ('rewrite_document', '文档降重', 1.00, 1, 'per 1000 words'),
  ('polish_text', '文本润色', 1.20, 1, 'per 1000 words'),
  ('polish_document', '文档润色', 1.20, 1, 'per 1000 words'),
  ('format', '论文排版', 3.00, 1, 'per task'),
  ('literature_review', '文献综述', 1.20, 1, 'per 1000 words'),
  ('ppt', '答辩PPT', 5.00, 1, 'per task')
ON DUPLICATE KEY UPDATE
  service_name = VALUES(service_name),
  remark = VALUES(remark),
  status = VALUES(status);

-- 2) 任务表索引补齐（MySQL 5.7/8 兼容写法）
SET @idx_task_id := (
  SELECT COUNT(1)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'youyou_paper_order'
    AND index_name = 'idx_yy_order_task_id'
);
SET @sql_task_id := IF(
  @idx_task_id = 0,
  'ALTER TABLE youyou_paper_order ADD INDEX idx_yy_order_task_id (task_id)',
  'SELECT 1'
);
PREPARE stmt_task_id FROM @sql_task_id;
EXECUTE stmt_task_id;
DEALLOCATE PREPARE stmt_task_id;

SET @idx_uid_type_status := (
  SELECT COUNT(1)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'youyou_paper_order'
    AND index_name = 'idx_yy_order_uid_type_status_ct'
);
SET @sql_uid_type_status := IF(
  @idx_uid_type_status = 0,
  'ALTER TABLE youyou_paper_order ADD INDEX idx_yy_order_uid_type_status_ct (uid, task_type, status, created_at)',
  'SELECT 1'
);
PREPARE stmt_uid_type_status FROM @sql_uid_type_status;
EXECUTE stmt_uid_type_status;
DEALLOCATE PREPARE stmt_uid_type_status;

COMMIT;

-- verify: price keys
SELECT service_type, service_name, base_price, status, remark
FROM youyou_price_config
WHERE service_type IN (
  'rewrite_text',
  'rewrite_document',
  'polish_text',
  'polish_document',
  'format',
  'literature_review',
  'ppt'
)
ORDER BY service_type;

-- verify: indexes
SHOW INDEX FROM youyou_paper_order
WHERE Key_name IN ('idx_yy_order_task_id', 'idx_yy_order_uid_type_status_ct');

SET FOREIGN_KEY_CHECKS = 1;
