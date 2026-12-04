-- ============================================================
-- 样衣流程：订单状态 30/40、样衣绑定订单明细、按明细防重复
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

SET @has_order_item_id := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sm_sample' AND COLUMN_NAME='order_item_id'
);
SET @ddl_order_item_id := IF(@has_order_item_id = 0,
  'ALTER TABLE ct_gm.t_sm_sample ADD COLUMN order_item_id BIGINT DEFAULT NULL COMMENT ''订单明细ID 关联 t_od_order_item.order_item_id'' AFTER order_id',
  'SELECT ''order_item_id already exists'' AS migration_result');
PREPARE stmt_order_item_id FROM @ddl_order_item_id;
EXECUTE stmt_order_item_id;
DEALLOCATE PREPARE stmt_order_item_id;

SET @has_unique_order_item := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sm_sample' AND INDEX_NAME='uk_sample_order_item'
);
SET @ddl_unique_order_item := IF(@has_unique_order_item = 0,
  'ALTER TABLE ct_gm.t_sm_sample ADD UNIQUE KEY uk_sample_order_item (order_item_id)',
  'SELECT ''uk_sample_order_item already exists'' AS migration_result');
PREPARE stmt_unique_order_item FROM @ddl_unique_order_item;
EXECUTE stmt_unique_order_item;
DEALLOCATE PREPARE stmt_unique_order_item;

-- 旧状态：10 样衣生成中 → 30；11 历史待生产（由样衣确认产生）→ 40 样衣已完成
UPDATE ct_gm.t_od_order SET status=30, updated_at=NOW() WHERE status=10 AND is_del=0;
UPDATE ct_gm.t_od_order SET status=40, updated_at=NOW() WHERE status=11 AND is_del=0;
UPDATE ct_gm.t_od_order_status_log SET from_status=30 WHERE from_status=10;
UPDATE ct_gm.t_od_order_status_log SET to_status=30 WHERE to_status=10;
UPDATE ct_gm.t_od_order_status_log SET from_status=40 WHERE from_status=11;
UPDATE ct_gm.t_od_order_status_log SET to_status=40 WHERE to_status=11;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sm_sample' AND COLUMN_NAME='order_item_id';

SELECT INDEX_NAME, NON_UNIQUE, COLUMN_NAME
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_sm_sample' AND INDEX_NAME='uk_sample_order_item';

SELECT status, COUNT(*) AS total FROM ct_gm.t_od_order WHERE is_del=0 GROUP BY status ORDER BY status;
