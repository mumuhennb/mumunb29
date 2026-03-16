-- 修复flsz菜单component字段
-- 路由路径: /xtgl/sppz/flsz
-- 组件路径应为: xtgl/sppz/flsz/flsz

UPDATE qingka_wangke_menus 
SET component = 'xtgl/sppz/flsz/flsz' 
WHERE name = 'Flsz' AND path = '/xtgl/sppz/flsz';

-- 查看更新结果
SELECT id, pid, name, type, path, component, status, sort 
FROM qingka_wangke_menus 
WHERE name = 'Flsz';
