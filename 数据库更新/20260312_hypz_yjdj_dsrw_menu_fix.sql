-- 修复查课/下单/同步/补刷相关菜单的component字段

-- hypz (货源配置)
UPDATE qingka_wangke_menus 
SET component = 'xtgl/sppz/hypz/index' 
WHERE name = 'Hypz' AND path = '/xtgl/sppz/hypz';

-- yjdj (一键对接)  
UPDATE qingka_wangke_menus 
SET component = 'xtgl/sppz/yjdj/index' 
WHERE name = 'Yjdj' AND path = '/xtgl/sppz/yjdj';

-- dsrw (定时任务)
UPDATE qingka_wangke_menus 
SET component = 'xtgl/jcpz/dsrw/index' 
WHERE name = 'Dsrw' AND path = '/xtgl/jcpz/dsrw';

-- 查看更新结果
SELECT id, pid, name, type, path, component, status, sort 
FROM qingka_wangke_menus 
WHERE name IN ('Hypz', 'Yjdj', 'Dsrw');
