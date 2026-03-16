SET NAMES utf8mb4;
START TRANSACTION;

-- Bug #1: 用户管理菜单名称保存后仍显示为 Yhgl
-- 仅更新 meta.title（显示名称），保留 name/auth_code 作为唯一标识
UPDATE qingka_wangke_menus
SET meta = JSON_SET(CAST(meta AS JSON), '$.title', '用户管理')
WHERE id = 40;

-- Bug #2: 菜单管理列表中出现乱码菜单/按钮名称
-- 无法恢复原始字符，使用可读的占位名称并保留原路径/标识
UPDATE qingka_wangke_menus
SET name = 'ldtmp2xg',
    meta = JSON_SET(CAST(meta AS JSON), '$.title', '临时菜单2修改')
WHERE id = 151;

UPDATE qingka_wangke_menus
SET name = 'ldtmp3',
    meta = JSON_SET(
      CAST(meta AS JSON),
      '$.title', '临时菜单3',
      '$.permission.buttons[0].title', '按钮1',
      '$.authList[0].title', '按钮1'
    )
WHERE id = 152;

UPDATE qingka_wangke_menus
SET name = 'ldtmp4',
    meta = JSON_SET(
      CAST(meta AS JSON),
      '$.title', '临时菜单4',
      '$.permission.buttons[0].title', '按钮1',
      '$.authList[0].title', '按钮1'
    )
WHERE id = 153;

UPDATE qingka_wangke_menus
SET name = 'ldtmp5',
    meta = JSON_SET(CAST(meta AS JSON), '$.title', '临时菜单5')
WHERE id = 154;

UPDATE qingka_wangke_menus
SET name = 'ldtmp6xg',
    meta = JSON_SET(CAST(meta AS JSON), '$.title', '临时菜单6修改')
WHERE id = 155;

COMMIT;

-- 可选校验
SELECT id, name, path, JSON_UNQUOTE(JSON_EXTRACT(meta, '$.title')) AS title
FROM qingka_wangke_menus
WHERE id IN (40, 151, 152, 153, 154, 155);
