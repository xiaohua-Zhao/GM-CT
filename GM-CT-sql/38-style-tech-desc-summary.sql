-- ============================================================
-- 款式工序说明按类别自动汇总到款式主档工艺说明
-- tech_desc 需要容纳多类别、多工序的汇总文本
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

SET @has_text := (
  SELECT COUNT(1)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = 'ct_gm'
    AND TABLE_NAME = 't_sys_style'
    AND COLUMN_NAME = 'tech_desc'
    AND DATA_TYPE = 'text'
);
SET @ddl := IF(
  @has_text = 0,
  'ALTER TABLE ct_gm.t_sys_style MODIFY COLUMN tech_desc TEXT NULL COMMENT ''工艺说明，由款式工序说明按类别自动汇总''',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'ct_gm'
  AND TABLE_NAME = 't_sys_style'
  AND COLUMN_NAME = 'tech_desc';