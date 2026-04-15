---
id: OPS-LWXD-YYLW-HYPZ-PRICE-UNIFY-20260405
title: LWXD/YYLW Price Config Unify via hypz
author: engineering
layer: L4_operations
module: lwxd-yylw
status: active
updated_at: 2026-04-05
tags: [ops, lwxd, yylw, hypz, price, sql]
---

# Purpose

让 `/#/xtgl/sppz/hypz` 成为优优论文价格唯一管理入口，并让 `/#/lwxd/yylw` 统一从 `youyou_price_config` 生效。

# Changes

1. 后端 `HypzSvcImpl` 预置服务项扩充到 8 项：`paper/rewrite_text/rewrite_document/polish_text/polish_document/taskbook/proposal/reduce_aigc`。
2. `hypz` 服务配置列表改为“预置项 + 数据库现有项”合并展示，避免新增服务项被隐藏。
3. `saveYylwServiceConfig` 支持新增并保存自定义 `serviceKey`（格式：小写字母/数字/\_/-）。
4. 新增 `DELETE /api/xtgl/sppz/hypz/yylw/services/{serviceKey}`，支持在弹窗中删除商品配置。
5. `hypz` 论文大类弹窗中“商品信息”支持新增行、删除行，最终由底部“保存”统一落库。
6. `TabPaper` 移除对 `/api/xtgl/sppz/hypz/yylw/services` 的依赖，统一只读 `/api/lwxd/yylw/price`。

# SQL

执行：

1. `sql/lwxd-yylw-hypz-price-unify-20260405.sql`
2. `sql/lwxd-yylw-price-dedup-and-uk-20260405.sql`

说明：

- 该脚本只补齐/更新服务名与备注，不覆盖已配置 `base_price` 和 `status`。
- 第二个脚本用于去重同 `service_type` 的历史脏数据，并补齐唯一索引，避免“保存成功但读到旧价”。

# Verify

1. 在 `/#/xtgl/sppz/hypz` 修改任一服务价格并保存成功。
2. 刷新 `/#/lwxd/yylw`，价格显示按最新配置变化。
3. 非管理员访问 `hypz` 保存时，出现明确权限报错，不影响 `yylw` 价格读取。

# 2026-04-06 ����

1. ���ĵ��е� `youyou_price_config` ��Դ���������ߡ�
2. ��ǰ�ھ��� `qingka_wangke_huoyuan.goods_pz.yylw_service_config` Ϊ׼��
3. �����������ű���ִ�У�`sql/05_���ļ۸�ͳһǨ�Ƶ�goods_pz�������ɱ�.sql`��
