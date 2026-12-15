-- 我的报工页面权限（页面 + 授权）
INSERT INTO ct_gm.t_ct_page (page_code, page_name, module_code, route_path, page_type, parent_page_id, is_menu, icon, sort_no, status, remark)
SELECT 'wage.myReport', '我的报工', 'wage', '/wage?tab=wage-my-report', 1, NULL, 1, 'User', 5, 1, '工人自助报工页面'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_ct_page WHERE page_code = 'wage.myReport' AND is_del = 0);

SET @pid := (SELECT page_id FROM ct_gm.t_ct_page WHERE page_code = 'wage.myReport' AND is_del = 0 LIMIT 1);

-- 角色1 系统管理员 / 11 老板管理层：全量
INSERT INTO ct_gm.t_ct_permission (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark)
SELECT 1, r.role_id, @pid, a.action_code, 1, 3, '我的报工初始化授权'
FROM (SELECT 1 AS role_id UNION ALL SELECT 11) r
CROSS JOIN (SELECT 'view' AS action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit' UNION ALL SELECT 'approve') a
WHERE NOT EXISTS (
    SELECT 1 FROM ct_gm.t_ct_permission p
    WHERE p.subject_type = 1 AND p.subject_id = r.role_id AND p.page_id = @pid
      AND p.action_code = a.action_code AND p.is_del = 0
);

-- 角色7 车间组长：查看/新增/编辑/确认
INSERT INTO ct_gm.t_ct_permission (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark)
SELECT 1, 7, @pid, a.action_code, 1, 3, '我的报工初始化授权'
FROM (SELECT 'view' AS action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit' UNION ALL SELECT 'approve') a
WHERE NOT EXISTS (
    SELECT 1 FROM ct_gm.t_ct_permission p
    WHERE p.subject_type = 1 AND p.subject_id = 7 AND p.page_id = @pid
      AND p.action_code = a.action_code AND p.is_del = 0
);

-- 角色8 车间工人：查看/新增/编辑
INSERT INTO ct_gm.t_ct_permission (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark)
SELECT 1, 8, @pid, a.action_code, 1, 3, '我的报工初始化授权'
FROM (SELECT 'view' AS action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit') a
WHERE NOT EXISTS (
    SELECT 1 FROM ct_gm.t_ct_permission p
    WHERE p.subject_type = 1 AND p.subject_id = 8 AND p.page_id = @pid
      AND p.action_code = a.action_code AND p.is_del = 0
);

-- 角色12 劳资：查看
INSERT INTO ct_gm.t_ct_permission (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark)
SELECT 1, 12, @pid, 'view', 1, 3, '我的报工初始化授权'
WHERE NOT EXISTS (
    SELECT 1 FROM ct_gm.t_ct_permission p
    WHERE p.subject_type = 1 AND p.subject_id = 12 AND p.page_id = @pid
      AND p.action_code = 'view' AND p.is_del = 0
);

SELECT @pid AS page_id, page_code, page_name, route_path FROM ct_gm.t_ct_page WHERE page_id = @pid;
SELECT subject_id AS role_id, COUNT(1) AS perm_count FROM ct_gm.t_ct_permission WHERE page_id = @pid AND is_del = 0 GROUP BY subject_id;