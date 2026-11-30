-- 生产领料切换到单表 ct_gm.t_pl_material_req。
-- 说明：该表已存在，一行 = 一条领料明细；同一张领料单靠 req_no + seq_no 归组（uk_req_seq）。
-- 本次只做两件事：补 color 字段（与库存按 仓库+材料+颜色 匹配）、把领料单号编码规则指向新表。

-- 1) 增加颜色字段（幂等：字段已存在时跳过）。
SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = 'ct_gm'
      AND TABLE_NAME = 't_pl_material_req'
      AND COLUMN_NAME = 'color'
);
SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE ct_gm.t_pl_material_req ADD COLUMN color VARCHAR(50) NULL COMMENT ''颜色 与库存按 仓库+材料+颜色 匹配'' AFTER part',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) 领料单号编码规则：目标表与目标字段切到新表，前缀/日期/序号规则保持不变（MR + yyyyMMdd + 3 位）。
UPDATE ct_gm.t_sys_code_rule
SET target_table  = 't_pl_material_req',
    target_column = 'req_no',
    updated_at    = NOW()
WHERE rule_code = 'CODE_MAT_REQUISITION';

-- 3) 旧表 t_pl_mat_requisition / t_pl_mat_requisition_item 已停用，数据保留不删除，便于核对历史。
--    确认无用后可手工执行：
--    DROP TABLE ct_gm.t_pl_mat_requisition_item;
--    DROP TABLE ct_gm.t_pl_mat_requisition;
