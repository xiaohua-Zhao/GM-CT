-- ============================================================
-- 17. 生产计划工序表 t_pl_plan_process
--     一个生产计划（= 一道大工序，裁剪/缝制/剪线/整烫/包装/质检）
--     下面可以有多条具体工序（如缝制：上领缝合 / 上袖缝合 / 侧缝合缝）。
--     报工与进度累计统一以本表为准，t_pl_task_sub 保留历史数据、不再新增。
-- ============================================================

CREATE TABLE IF NOT EXISTS `t_pl_plan_process` (
  `plan_process_id`  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '计划工序主键',
  `prod_plan_id`     BIGINT        NOT NULL COMMENT '生产计划ID',
  `order_id`         BIGINT        NOT NULL COMMENT '订单ID（冗余，便于按订单过滤）',
  `process_stage`    TINYINT       NOT NULL COMMENT '所属大工序 1裁剪2缝制3剪线4整烫5包装6质检',
  `seq_no`           INT           NOT NULL DEFAULT 1 COMMENT '工序顺序',
  `process_id`       BIGINT        DEFAULT NULL COMMENT '工序字典ID t_sys_process.process_id',
  `style_process_id` BIGINT        DEFAULT NULL COMMENT '款式工序ID t_sys_style_process.id',
  `process_name`     VARCHAR(60)   NOT NULL COMMENT '工序名称',
  `qty_plan`         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '计划件数',
  `qty_done`         DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '已完成件数',
  `price`            DECIMAL(10,4) NOT NULL DEFAULT 0.0000 COMMENT '计件单价',
  `status`           TINYINT       NOT NULL DEFAULT 1 COMMENT '1待生产2生产中3已完成',
  `remark`           VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `created_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by`       BIGINT        DEFAULT NULL COMMENT '创建人',
  `is_del`           TINYINT       NOT NULL DEFAULT 0 COMMENT '0正常1删除',
  PRIMARY KEY (`plan_process_id`),
  UNIQUE KEY `uk_plan_process_seq` (`prod_plan_id`,`seq_no`),
  KEY `idx_plan_process_plan` (`prod_plan_id`),
  KEY `idx_plan_process_order` (`order_id`,`process_stage`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产计划工序表';

-- 报工行关联到具体计划工序（可空，兼容历史按整道工序报工的数据）
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 't_pr_report' AND COLUMN_NAME = 'plan_process_id');
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `t_pr_report` ADD COLUMN `plan_process_id` BIGINT DEFAULT NULL COMMENT ''计划工序ID'' AFTER `sub_id`',
  'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 回填：把已有的小工序行搬到计划工序表（历史演示数据同样适用）
-- ------------------------------------------------------------
INSERT INTO `t_pl_plan_process`
  (`prod_plan_id`,`order_id`,`process_stage`,`seq_no`,`style_process_id`,`process_name`,
   `qty_plan`,`qty_done`,`price`,`status`,`created_at`,`updated_at`,`is_del`)
SELECT s.prod_plan_id, p.order_id, s.process_stage, s.sub_seq, s.style_process_id,
       COALESCE(NULLIF(s.sub_name,''), CONCAT('工序', s.sub_seq)),
       s.qty_plan, s.qty_done, COALESCE(s.price,0), COALESCE(s.status,1), NOW(), NOW(), 0
FROM `t_pl_task_sub` s
JOIN `t_pl_prod_plan` p ON p.prod_plan_id = s.prod_plan_id
WHERE s.is_del = 0 AND p.is_del = 0
  AND NOT EXISTS (
    SELECT 1 FROM `t_pl_plan_process` pp
    WHERE pp.prod_plan_id = s.prod_plan_id AND pp.seq_no = s.sub_seq AND pp.is_del = 0
  );

-- 回填：已下发但没有小工序的计划，按工序任务补一条整道工序行
INSERT INTO `t_pl_plan_process`
  (`prod_plan_id`,`order_id`,`process_stage`,`seq_no`,`process_name`,
   `qty_plan`,`qty_done`,`price`,`status`,`created_at`,`updated_at`,`is_del`)
SELECT t.prod_plan_id, p.order_id, t.process_stage, 1,
       CASE t.process_stage WHEN 1 THEN '裁剪' WHEN 2 THEN '缝制' WHEN 3 THEN '剪线'
                            WHEN 4 THEN '整烫' WHEN 5 THEN '包装' WHEN 6 THEN '质检'
                            ELSE CONCAT('工序', t.process_stage) END,
       t.qty_plan, t.qty_done, 0, COALESCE(t.status,1), NOW(), NOW(), 0
FROM `t_pl_task` t
JOIN `t_pl_prod_plan` p ON p.prod_plan_id = t.prod_plan_id
WHERE t.is_del = 0 AND p.is_del = 0
  AND NOT EXISTS (
    SELECT 1 FROM `t_pl_plan_process` pp
    WHERE pp.prod_plan_id = t.prod_plan_id AND pp.is_del = 0
  );

-- 核对
SELECT pp.prod_plan_id, pp.process_stage, pp.seq_no, pp.process_name, pp.qty_plan, pp.qty_done, pp.price
FROM `t_pl_plan_process` pp
WHERE pp.is_del = 0
ORDER BY pp.prod_plan_id, pp.seq_no;
