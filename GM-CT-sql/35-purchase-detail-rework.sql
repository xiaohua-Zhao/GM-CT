-- ============================================================
-- 采购新增/详情页字段完善
-- 分批到货复用 t_pu_receipt / t_pu_receipt_item（batch_no）
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

SET @has_supplier_address := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sys_supplier' AND COLUMN_NAME='address');
SET @ddl := IF(@has_supplier_address=0,
  'ALTER TABLE ct_gm.t_sys_supplier ADD COLUMN address VARCHAR(200) DEFAULT NULL COMMENT ''送货/开票地址'' AFTER phone',
  'SELECT ''supplier.address exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_source_type := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order' AND COLUMN_NAME='source_type');
SET @ddl := IF(@has_source_type=0,
  'ALTER TABLE ct_gm.t_pu_order ADD COLUMN source_type TINYINT NOT NULL DEFAULT 1 COMMENT ''需求来源 1订单采购 2计划补料 3备货'' AFTER prod_plan_id',
  'SELECT ''po.source_type exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_currency := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order' AND COLUMN_NAME='currency');
SET @ddl := IF(@has_currency=0,
  'ALTER TABLE ct_gm.t_pu_order ADD COLUMN currency VARCHAR(10) NOT NULL DEFAULT ''CNY'' COMMENT ''币种'' AFTER buyer_id',
  'SELECT ''po.currency exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_audit_by := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order' AND COLUMN_NAME='audit_by');
SET @ddl := IF(@has_audit_by=0,
  'ALTER TABLE ct_gm.t_pu_order ADD COLUMN audit_by BIGINT DEFAULT NULL COMMENT ''审核人'' AFTER currency',
  'SELECT ''po.audit_by exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_audit_time := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order' AND COLUMN_NAME='audit_time');
SET @ddl := IF(@has_audit_time=0,
  'ALTER TABLE ct_gm.t_pu_order ADD COLUMN audit_time DATETIME DEFAULT NULL COMMENT ''审核时间'' AFTER audit_by',
  'SELECT ''po.audit_time exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_material_code := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order_item' AND COLUMN_NAME='material_code');
SET @ddl := IF(@has_material_code=0,
  'ALTER TABLE ct_gm.t_pu_order_item ADD COLUMN material_code VARCHAR(30) DEFAULT NULL COMMENT ''材料编码快照'' AFTER material_id, ADD COLUMN material_name VARCHAR(80) DEFAULT NULL COMMENT ''材料名称快照'' AFTER material_code, ADD COLUMN spec VARCHAR(80) DEFAULT NULL COMMENT ''规格快照'' AFTER material_name, ADD COLUMN color VARCHAR(30) DEFAULT NULL COMMENT ''颜色快照'' AFTER spec',
  'SELECT ''po_item snapshots exist'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_item_tax := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order_item' AND COLUMN_NAME='tax_rate');
SET @ddl := IF(@has_item_tax=0,
  'ALTER TABLE ct_gm.t_pu_order_item ADD COLUMN tax_rate DECIMAL(5,4) DEFAULT NULL COMMENT ''行税率'' AFTER amount',
  'SELECT ''po_item.tax_rate exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @has_batch_no := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pu_order_item' AND COLUMN_NAME='batch_no');
SET @ddl := IF(@has_batch_no=0,
  'ALTER TABLE ct_gm.t_pu_order_item ADD COLUMN batch_no VARCHAR(30) DEFAULT NULL COMMENT ''最近到货批次/缸号'' AFTER arrive_date',
  'SELECT ''po_item.batch_no exists'' AS migration_result');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm'
  AND ((TABLE_NAME='t_sys_supplier' AND COLUMN_NAME='address')
    OR (TABLE_NAME='t_pu_order' AND COLUMN_NAME IN ('source_type','currency','audit_by','audit_time'))
    OR (TABLE_NAME='t_pu_order_item' AND COLUMN_NAME IN ('material_code','material_name','spec','color','tax_rate','batch_no')))
ORDER BY TABLE_NAME, ORDINAL_POSITION;
