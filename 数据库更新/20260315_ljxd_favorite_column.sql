-- 连脚下单：用户收藏商品（多CID）字段
-- 说明：
-- 1) favorite 使用逗号分隔 CID，例如：'101,205,399'
-- 2) 为空字符串表示无收藏

ALTER TABLE `qingka_wangke_user`
ADD COLUMN `favorite` VARCHAR(1000) NOT NULL DEFAULT '' COMMENT '连脚下单收藏CID列表，逗号分隔';

