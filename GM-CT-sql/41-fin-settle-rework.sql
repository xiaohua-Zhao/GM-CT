-- ============================================================
-- 财务管理模块改造 P0：字段补齐 + 结算明细表 + 开票日期放开
-- 适用：ct_gm，MySQL 5.7+
-- 执行时间：2026-12-15
-- 前置备份：backup-20261215-before-41.sql（已生成）
-- 全部语句幂等，可重复执行
-- ============================================================
SET NAMES utf8mb4;

-- 1. t_fin_flow 补 5 个扩展列 + 2 个新列
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_flow_columns_v2;
DELIMITER $$
CREATE PROCEDURE ct_gm.gmct_add_fin_flow_columns_v2()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='flow_category') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN flow_category tinyint(4) NOT NULL DEFAULT 0
      COMMENT '业务分类 应收侧1成品销售2受托加工；应付侧1面料2辅料3委外加工6其他' AFTER flow_type;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_rate') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN tax_rate decimal(5,4) NOT NULL DEFAULT 0.0000
      COMMENT '税率 0.13=13%，按未税金额计算税额' AFTER amount;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_amount') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN tax_amount decimal(14,2) NOT NULL DEFAULT 0.00
      COMMENT '税额，不含税金额=amount，价税合计=amount+tax_amount' AFTER tax_rate;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_id') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN salesman_id bigint(20) NULL
      COMMENT '业务员/采购员 关联 t_ct_staff' AFTER operator_id;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_name') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN salesman_name varchar(40) NULL
      COMMENT '业务员/采购员姓名快照' AFTER salesman_id;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='invoiced_amount') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN invoiced_amount decimal(14,2) NOT NULL DEFAULT 0.00
      COMMENT '已开票金额 价税合计，由发票回写，禁手填';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='credit_days') THEN
    ALTER TABLE ct_gm.t_fin_flow ADD COLUMN credit_days int(11) NULL
      COMMENT '账期天数快照，生成时从往来档案带出';
  END IF;
END$$
DELIMITER ;
CALL ct_gm.gmct_add_fin_flow_columns_v2();
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_flow_columns_v2;

-- 2. t_fin_settle 补 8 个字段 + 2 个索引
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_settle_columns_v2;
DELIMITER $$
CREATE PROCEDURE ct_gm.gmct_add_fin_settle_columns_v2()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_settle' AND COLUMN_NAME='source_type') THEN
    ALTER TABLE ct_gm.t_fin_settle
      ADD COLUMN source_type tinyint(4) NOT NULL DEFAULT 1 COMMENT '结算来源 1 系统明细合并 2 对账单导入 3 手工新建',
      ADD COLUMN credit_days int(11) NULL COMMENT '账期天数快照',
      ADD COLUMN pay_due_date date NULL COMMENT '本单到期日 = settle_date + credit_days',
      ADD COLUMN confirm_evidence varchar(200) NULL COMMENT '确认凭据 选填',
      ADD COLUMN source_file varchar(200) NULL COMMENT '原始对账单文件名',
      ADD COLUMN adjust_from_id bigint(20) NULL COMMENT '调整自哪张结算单',
      ADD COLUMN tax_rate decimal(5,4) NOT NULL DEFAULT 0.0000 COMMENT '综合税率',
      ADD COLUMN tax_amount decimal(14,2) NOT NULL DEFAULT 0.00 COMMENT '税额合计';
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_settle' AND INDEX_NAME='idx_settle_partner') THEN
    ALTER TABLE ct_gm.t_fin_settle ADD INDEX idx_settle_partner (partner_type, partner_id, period_start);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
      WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_settle' AND INDEX_NAME='idx_settle_status') THEN
    ALTER TABLE ct_gm.t_fin_settle ADD INDEX idx_settle_status (status, pay_due_date);
  END IF;
END$$
DELIMITER ;
CALL ct_gm.gmct_add_fin_settle_columns_v2();
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_settle_columns_v2;

-- 3. 新建结算明细表（两种方式：逐行录入 / 单行总数，靠 seq_no 区分）
CREATE TABLE IF NOT EXISTS ct_gm.t_fin_settle_item (
  item_id        bigint(20)     NOT NULL AUTO_INCREMENT COMMENT '主键',
  fin_settle_id  bigint(20)     NOT NULL COMMENT '结算单ID',
  dept_id        bigint(20)     DEFAULT NULL COMMENT '归属部门',
  seq_no         int(11)        NOT NULL DEFAULT 1 COMMENT '行号',
  batch_no       varchar(30)    DEFAULT NULL COMMENT '缸号/批号 布料对账主要维度',
  item_name      varchar(80)    DEFAULT NULL COMMENT '品名',
  style_no       varchar(30)    DEFAULT NULL COMMENT '款号',
  color_name     varchar(40)    DEFAULT NULL COMMENT '颜色/色号',
  spec           varchar(60)    DEFAULT NULL COMMENT '规格',
  qty            decimal(14,3)  NOT NULL DEFAULT 0.000 COMMENT '数量/匹数',
  unit           varchar(10)    DEFAULT NULL COMMENT '单位 kg/个/套/米',
  gross_weight   decimal(14,3)  NOT NULL DEFAULT 0.000 COMMENT '毛坯重量kg 布料计价重量',
  net_weight     decimal(14,3)  NOT NULL DEFAULT 0.000 COMMENT '光坯重量kg 参考值',
  price          decimal(12,4)  NOT NULL DEFAULT 0.0000 COMMENT '单价',
  amount         decimal(14,2)  NOT NULL DEFAULT 0.00 COMMENT '金额 = 计价重量 × 单价',
  freight_amount decimal(14,2)  NOT NULL DEFAULT 0.00 COMMENT '运费 摊进明细随货款付；也可走费用支出单列',
  diff_amount    decimal(14,2)  NOT NULL DEFAULT 0.00 COMMENT '差异金额 须在备注写原因',
  fin_flow_id    bigint(20)     DEFAULT NULL COMMENT '关联的系统内应收/应付流水ID',
  is_free        tinyint(4)     NOT NULL DEFAULT 0 COMMENT '是否免单 0否 1是',
  remark         varchar(200)   DEFAULT NULL COMMENT '备注',
  created_at     datetime       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     datetime       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by     bigint(20)     DEFAULT NULL,
  is_del         tinyint(4)     NOT NULL DEFAULT 0,
  PRIMARY KEY (item_id),
  KEY idx_item_settle (fin_settle_id, seq_no),
  KEY idx_item_batch (batch_no),
  KEY idx_item_flow (fin_flow_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='结算单明细，对账口径（缸号/款号级）';

-- 4. 放开开票日期（待开票状态可为空）
ALTER TABLE ct_gm.t_fin_invoice
  MODIFY COLUMN invoice_date date NULL COMMENT '开票日期 待开票状态可为空';

-- 5. 历史数据清理：实测 t_fin_flow 为 0 行、无自动生成的废结算单，本次无需执行。
--    备用脚本（仅在其他环境发现自动生成的废单时手工执行）：
--    UPDATE ct_gm.t_fin_flow SET fin_settle_id = NULL WHERE fin_settle_id IN
--      (SELECT fin_settle_id FROM (SELECT fin_settle_id FROM ct_gm.t_fin_settle
--       WHERE remark='业务单据自动生成' AND flow_cnt=1) s);
--    UPDATE ct_gm.t_fin_settle SET is_del=1 WHERE remark='业务单据自动生成' AND flow_cnt=1;

-- 6. 执行结果自检
SELECT 't_fin_flow' AS tbl,
       SUM(COLUMN_NAME IN ('flow_category','tax_rate','tax_amount','salesman_id','salesman_name',
                           'invoiced_amount','credit_days')) AS col_count
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow'
  AND COLUMN_NAME IN ('flow_category','tax_rate','tax_amount','salesman_id','salesman_name',
                      'invoiced_amount','credit_days')
UNION ALL
SELECT 't_fin_settle',
       SUM(COLUMN_NAME IN ('source_type','credit_days','pay_due_date','confirm_evidence',
                           'source_file','adjust_from_id','tax_rate','tax_amount'))
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_settle'
  AND COLUMN_NAME IN ('source_type','credit_days','pay_due_date','confirm_evidence',
                      'source_file','adjust_from_id','tax_rate','tax_amount');
