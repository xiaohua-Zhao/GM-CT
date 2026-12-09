-- ============================================================
-- 单位/供应商多银行账户维护
-- t_sys_bank 已通过 owner_type + owner_id 关联单位(1)或供应商(2)
-- 将原账号唯一索引调整为普通查询索引，避免逻辑删除后无法重新启用同一账号
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

SET @has_unique := (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = 'ct_gm'
    AND TABLE_NAME = 't_sys_bank'
    AND INDEX_NAME = 'uk_owner_account'
);
SET @ddl := IF(@has_unique > 0,
  'ALTER TABLE ct_gm.t_sys_bank DROP INDEX uk_owner_account',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_index := (
  SELECT COUNT(1)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = 'ct_gm'
    AND TABLE_NAME = 't_sys_bank'
    AND INDEX_NAME = 'idx_owner_account'
);
SET @ddl := IF(@has_index = 0,
  'ALTER TABLE ct_gm.t_sys_bank ADD INDEX idx_owner_account (owner_type, owner_id, account_no, is_del)',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT INDEX_NAME, GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS columns
FROM information_schema.STATISTICS
WHERE TABLE_SCHEMA = 'ct_gm'
  AND TABLE_NAME = 't_sys_bank'
GROUP BY INDEX_NAME;