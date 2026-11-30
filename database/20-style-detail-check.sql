SELECT 'STYLE_COLS' AS tag, GROUP_CONCAT(column_name ORDER BY ordinal_position) AS cols
FROM information_schema.columns WHERE table_schema='ct_gm' AND table_name='t_sys_style';
SELECT 'PROC_COLS' AS tag, GROUP_CONCAT(CONCAT(column_name,'(',is_nullable,')') ORDER BY ordinal_position) AS cols
FROM information_schema.columns WHERE table_schema='ct_gm' AND table_name='t_sys_style_process';
SELECT 'MAT_COLS' AS tag, GROUP_CONCAT(CONCAT(column_name,'(',is_nullable,')') ORDER BY ordinal_position) AS cols
FROM information_schema.columns WHERE table_schema='ct_gm' AND table_name='t_sys_style_material';
SELECT 'STYLE_ROWS' AS tag, COUNT(*) AS cnt FROM ct_gm.t_sys_style;
SELECT 'PROC_ROWS' AS tag, COUNT(*) AS cnt FROM ct_gm.t_sys_style_process;
SELECT 'MAT_ROWS' AS tag, COUNT(*) AS cnt FROM ct_gm.t_sys_style_material;
