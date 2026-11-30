-- 24：生产部（D1）下新增车间组（二级部门）
-- 覆盖六道工序：裁剪/整烫 → 裁剪整烫组，缝制 → 缝制车缝组，剪线/包装 → 剪线包装组，质检 → 质检组。
-- 负责人（leader_staff_id）留空，请到「组织架构 → 部门管理」按实际组长维护；
-- 生产计划的「计划人」取自归属部门负责人，组里不设负责人时计划人会为空。

INSERT INTO t_ct_dept (dept_code, dept_name, short_name, parent_id, dept_path, dept_level,
                       leader_staff_id, status, sort_no, remark, created_at, updated_at, is_del)
VALUES
('D1-01', '裁剪整烫组', '裁烫组', 1, '/D1/D1-01', 2, NULL, 1, 1, '承接裁剪(1)、整烫(4)两道工序', NOW(), NOW(), 0),
('D1-02', '缝制车缝组', '车缝组', 1, '/D1/D1-02', 2, NULL, 1, 2, '承接缝制(2)工序，含上领/上袖/侧缝等小工序', NOW(), NOW(), 0),
('D1-03', '剪线包装组', '后道组', 1, '/D1/D1-03', 2, NULL, 1, 3, '承接剪线(3)、包装(5)两道工序', NOW(), NOW(), 0),
('D1-04', '质检组',       '质检组', 1, '/D1/D1-04', 2, NULL, 1, 4, '承接质检(6)工序', NOW(), NOW(), 0);

SELECT dept_id, dept_code, dept_name, parent_id, dept_path, dept_level, leader_staff_id, status, sort_no
FROM t_ct_dept
ORDER BY dept_level, parent_id, sort_no, dept_id;
