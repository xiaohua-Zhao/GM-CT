-- ============================================================
-- 订单收款计划：客户编码/联系方式字段及常用收款类型
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

SET @has_partner_code := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_plan' AND COLUMN_NAME='partner_code'
);
SET @ddl_partner_code := IF(@has_partner_code = 0,
  'ALTER TABLE ct_gm.t_fin_plan ADD COLUMN partner_code VARCHAR(30) DEFAULT NULL COMMENT ''客户/往来单位编码快照'' AFTER partner_id',
  'SELECT ''partner_code already exists'' AS migration_result');
PREPARE stmt_partner_code FROM @ddl_partner_code;
EXECUTE stmt_partner_code;
DEALLOCATE PREPARE stmt_partner_code;

SET @has_partner_phone := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_plan' AND COLUMN_NAME='partner_phone'
);
SET @ddl_partner_phone := IF(@has_partner_phone = 0,
  'ALTER TABLE ct_gm.t_fin_plan ADD COLUMN partner_phone VARCHAR(30) DEFAULT NULL COMMENT ''客户/往来单位联系方式快照'' AFTER partner_name',
  'SELECT ''partner_phone already exists'' AS migration_result');
PREPARE stmt_partner_phone FROM @ddl_partner_phone;
EXECUTE stmt_partner_phone;
DEALLOCATE PREPARE stmt_partner_phone;

INSERT INTO ct_gm.t_sys_common
(dict_type, dict_code, dict_name, sort_no, is_system, status, remark, created_at, updated_at, is_del)
SELECT 'FIN_PLAN_NODE', '7', '首款', 7, 1, 1, '订单收款常用类型', NOW(), NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_common WHERE dict_type='FIN_PLAN_NODE' AND dict_code='7' AND is_del=0);

INSERT INTO ct_gm.t_sys_common
(dict_type, dict_code, dict_name, sort_no, is_system, status, remark, created_at, updated_at, is_del)
SELECT 'FIN_PLAN_NODE', '8', '中间款', 8, 1, 1, '订单收款常用类型', NOW(), NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_common WHERE dict_type='FIN_PLAN_NODE' AND dict_code='8' AND is_del=0);

INSERT INTO ct_gm.t_sys_common
(dict_type, dict_code, dict_name, sort_no, is_system, status, remark, created_at, updated_at, is_del)
SELECT 'FIN_PLAN_NODE', '9', '物料费用', 9, 1, 1, '订单收款常用类型', NOW(), NOW(), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_common WHERE dict_type='FIN_PLAN_NODE' AND dict_code='9' AND is_del=0);

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_plan' AND COLUMN_NAME IN ('partner_code','partner_phone')
ORDER BY ORDINAL_POSITION;

SELECT dict_code, dict_name, sort_no, status
FROM ct_gm.t_sys_common
WHERE dict_type='FIN_PLAN_NODE' AND is_del=0
ORDER BY sort_no;
