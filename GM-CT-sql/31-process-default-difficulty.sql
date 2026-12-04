-- ============================================================
-- 工序主档增加默认难度系数
-- 用途：款式工序选择工序时，回填工序名称、类别、基础单价和难度系数。
-- 可重复执行：仅当 ct_gm.t_sys_process.difficulty_rate 不存在时执行 ALTER。
-- ============================================================
SET NAMES utf8mb4;

SET @has_difficulty_rate := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'ct_gm'
    AND TABLE_NAME = 't_sys_process'
    AND COLUMN_NAME = 'difficulty_rate'
);

SET @ddl := IF(
  @has_difficulty_rate = 0,
  'ALTER TABLE ct_gm.t_sys_process ADD COLUMN difficulty_rate DECIMAL(5,2) NOT NULL DEFAULT 1.00 COMMENT ''默认难度系数，款式工序选用时回填'' AFTER base_price',
  'SELECT ''difficulty_rate already exists'' AS migration_result'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'ct_gm'
  AND TABLE_NAME = 't_sys_process'
  AND COLUMN_NAME = 'difficulty_rate';
