-- ============================================================
-- 收付款计划与应收/应付流水多对多关系
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS ct_gm.t_fin_plan_flow_relation (
  relation_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  fin_plan_id BIGINT NOT NULL COMMENT '收付款计划ID',
  fin_flow_id BIGINT NOT NULL COMMENT '应收/应付流水ID',
  allocated_amount DECIMAL(14,2) NOT NULL DEFAULT 0 COMMENT '本计划分配到该应收/应付的核销金额',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by BIGINT DEFAULT NULL,
  is_del TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (relation_id),
  UNIQUE KEY uk_plan_flow (fin_plan_id, fin_flow_id),
  KEY idx_plan_flow_plan (fin_plan_id),
  KEY idx_plan_flow_flow (fin_flow_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='收付款计划与应收应付多对多关系';

SELECT TABLE_NAME,COLUMN_NAME,COLUMN_TYPE,IS_NULLABLE,COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_plan_flow_relation'
ORDER BY ORDINAL_POSITION;