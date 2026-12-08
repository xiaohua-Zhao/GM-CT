-- ============================================================
-- 订单交期 / 款式工艺 / 生产计划 / 领料 / 采购自动入库
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

-- 1. 订单明细：一/二/三交期日期与数量
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_od_order_item' AND COLUMN_NAME='delivery_date_1');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_od_order_item ADD COLUMN delivery_date_1 DATE NULL COMMENT '一交期日期' AFTER delivery_date_plan, ADD COLUMN delivery_qty_1 DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '一交期数量' AFTER delivery_date_1, ADD COLUMN delivery_date_2 DATE NULL COMMENT '二交期日期' AFTER delivery_qty_1, ADD COLUMN delivery_qty_2 DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '二交期数量' AFTER delivery_date_2, ADD COLUMN delivery_date_3 DATE NULL COMMENT '三交期日期' AFTER delivery_qty_2, ADD COLUMN delivery_qty_3 DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '三交期数量' AFTER delivery_date_3", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 基础工序：统一工序阶段 + 工序说明
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sys_process' AND COLUMN_NAME='process_stage');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_sys_process ADD COLUMN process_stage TINYINT NOT NULL DEFAULT 2 COMMENT '工序阶段 1裁剪 2缝制 3剪线 4整烫 5包装 6质检' AFTER process_type, ADD COLUMN process_desc VARCHAR(500) NULL COMMENT '工序说明' AFTER process_stage", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
UPDATE ct_gm.t_sys_process SET process_stage = CASE process_type WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 2 WHEN 4 THEN 4 WHEN 5 THEN 5 WHEN 6 THEN 6 ELSE process_stage END WHERE process_stage IS NULL OR process_stage=2;

-- 3. 款式工序：工序阶段快照 + 款式工序说明
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sys_style_process' AND COLUMN_NAME='process_stage');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_sys_style_process ADD COLUMN process_stage TINYINT NOT NULL DEFAULT 2 COMMENT '工序阶段快照' AFTER process_name, ADD COLUMN process_desc VARCHAR(500) NULL COMMENT '本款工序说明' AFTER process_stage", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
UPDATE ct_gm.t_sys_style_process sp JOIN ct_gm.t_sys_process p ON p.process_id=sp.process_id SET sp.process_stage=COALESCE(p.process_stage,sp.process_stage), sp.process_desc=COALESCE(sp.process_desc,p.process_desc) WHERE sp.is_del=0;

-- 4. 款式物料：物料对应的工序类型
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sys_style_material' AND COLUMN_NAME='process_stage');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_sys_style_material ADD COLUMN process_stage TINYINT NOT NULL DEFAULT 2 COMMENT '物料使用工序 1裁剪 2缝制 3剪线 4整烫 5包装 6质检' AFTER is_main", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
UPDATE ct_gm.t_sys_style_material SET process_stage = IF(is_main=1,1,2) WHERE process_stage IS NULL OR process_stage=2;

-- 5. 计划工序：保存订单明细和款式工序说明快照
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pl_plan_process' AND COLUMN_NAME='order_item_id');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_pl_plan_process ADD COLUMN order_item_id BIGINT NULL COMMENT '订单明细ID' AFTER order_id, ADD COLUMN process_desc VARCHAR(500) NULL COMMENT '工序说明快照' AFTER process_name", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 6. 领料单：保存款式/工序归属，支持部门与组长权限判断
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pl_material_req' AND COLUMN_NAME='order_item_id');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_pl_material_req ADD COLUMN order_item_id BIGINT NULL COMMENT '订单明细ID' AFTER order_id, ADD COLUMN style_code VARCHAR(30) NULL COMMENT '款号快照' AFTER order_item_id, ADD COLUMN process_stage TINYINT NULL COMMENT '工序类型' AFTER style_code", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 7. 仓库：虚拟仓标识
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_st_warehouse' AND COLUMN_NAME='is_virtual');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_st_warehouse ADD COLUMN is_virtual TINYINT NOT NULL DEFAULT 0 COMMENT '是否虚拟仓' AFTER wh_type, ADD COLUMN is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认虚拟仓' AFTER is_virtual", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

INSERT INTO ct_gm.t_st_warehouse(dept_id, wh_code, wh_name, wh_type, is_virtual, is_default, location, manager_id, status, remark, created_at, updated_at, is_del)
SELECT NULL, 'VIRTUAL', '虚拟仓', 1, 1, 1, '系统默认虚拟库', NULL, 1, '采购到货未选择仓库时自动使用', NOW(), NOW(), 0
WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_st_warehouse WHERE wh_code='VIRTUAL' AND is_del=0);

-- 8. 采购到货：自动入库倒计时与确认方式
SET @has := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_receipt' AND COLUMN_NAME='auto_confirm_deadline');
SET @ddl := IF(@has=0, "ALTER TABLE ct_gm.t_pu_receipt ADD COLUMN auto_confirm_deadline DATETIME NULL COMMENT '24小时自动入库截止时间' AFTER receipt_date, ADD COLUMN confirm_mode TINYINT NOT NULL DEFAULT 1 COMMENT '确认方式 1手工 2系统自动' AFTER auto_confirm_deadline, ADD COLUMN confirmed_by BIGINT NULL COMMENT '确认人' AFTER confirm_mode, ADD COLUMN confirmed_at DATETIME NULL COMMENT '确认时间' AFTER confirmed_by, ADD COLUMN auto_confirmed_at DATETIME NULL COMMENT '自动确认时间' AFTER confirmed_at, ADD COLUMN auto_confirm_status TINYINT NOT NULL DEFAULT 0 COMMENT '自动确认状态 0待确认 1成功 2失败 3无需自动' AFTER auto_confirmed_at", 'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
UPDATE ct_gm.t_pu_receipt SET auto_confirm_deadline=DATE_ADD(created_at, INTERVAL 24 HOUR) WHERE auto_confirm_deadline IS NULL AND status=1 AND is_del=0;

-- 9. 现有明细一交期默认值：只补齐一交期，不自动拆多交期
UPDATE ct_gm.t_od_order_item SET delivery_date_1=COALESCE(delivery_date_1,delivery_date_plan), delivery_qty_1=CASE WHEN delivery_qty_1=0 THEN qty ELSE delivery_qty_1 END WHERE is_del=0;

SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND (
 (TABLE_NAME='t_od_order_item' AND COLUMN_NAME IN ('delivery_date_1','delivery_qty_1','delivery_date_2','delivery_qty_2','delivery_date_3','delivery_qty_3'))
 OR (TABLE_NAME='t_sys_process' AND COLUMN_NAME IN ('process_stage','process_desc'))
 OR (TABLE_NAME='t_sys_style_process' AND COLUMN_NAME IN ('process_stage','process_desc'))
 OR (TABLE_NAME='t_sys_style_material' AND COLUMN_NAME='process_stage')
 OR (TABLE_NAME='t_pl_plan_process' AND COLUMN_NAME IN ('order_item_id','process_desc'))
 OR (TABLE_NAME='t_pl_material_req' AND COLUMN_NAME IN ('order_item_id','style_code','process_stage'))
 OR (TABLE_NAME='t_st_warehouse' AND COLUMN_NAME IN ('is_virtual','is_default'))
 OR (TABLE_NAME='t_pu_receipt' AND COLUMN_NAME IN ('auto_confirm_deadline','confirm_mode','confirmed_by','confirmed_at','auto_confirmed_at','auto_confirm_status'))
)
ORDER BY TABLE_NAME,ORDINAL_POSITION;