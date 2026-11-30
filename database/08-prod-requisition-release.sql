-- 生产计划领料单 + 下发生产改造。
-- 1) 领料单主表：只登记，保存时状态为待审，不扣库存、不生成出库单。
CREATE TABLE IF NOT EXISTS ct_gm.t_pl_mat_requisition (
    requisition_id   BIGINT       NOT NULL AUTO_INCREMENT COMMENT '领料单ID',
    dept_id          BIGINT       NULL COMMENT '归属部门',
    requisition_no   VARCHAR(40)  NOT NULL COMMENT '领料单号(MR+日期+序号)',
    prod_plan_id     BIGINT       NOT NULL COMMENT '生产计划ID',
    order_id         BIGINT       NOT NULL COMMENT '订单ID',
    requisition_type TINYINT      NOT NULL DEFAULT 1 COMMENT '领料类型：1主料 2辅料 3补料',
    status           TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1待审 2已审 3已发料 4已作废',
    applicant_id     BIGINT       NULL COMMENT '申请人',
    apply_date       VARCHAR(10)  NULL COMMENT '申请日期',
    audit_by         BIGINT       NULL COMMENT '审核人',
    audit_at         VARCHAR(19)  NULL COMMENT '审核时间',
    issue_by         BIGINT       NULL COMMENT '发料人',
    issue_at         VARCHAR(19)  NULL COMMENT '发料时间',
    outbound_no      VARCHAR(40)  NULL COMMENT '回写出库单号',
    remark           VARCHAR(500) NULL COMMENT '备注',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by       BIGINT       NULL,
    is_del           TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (requisition_id),
    UNIQUE KEY uk_requisition_no (requisition_no),
    KEY idx_prod_plan (prod_plan_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产领料单';

-- 2) 领料单明细：按订单款式用料自动带出，每行必须选发料仓库。
CREATE TABLE IF NOT EXISTS ct_gm.t_pl_mat_requisition_item (
    item_id        BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    requisition_id BIGINT        NOT NULL COMMENT '领料单ID',
    seq_no         INT           NOT NULL DEFAULT 1 COMMENT '行号',
    material_id    BIGINT        NOT NULL COMMENT '材料ID',
    material_code  VARCHAR(40)   NULL COMMENT '材料编码快照',
    material_name  VARCHAR(100)  NOT NULL COMMENT '材料名称快照',
    part           VARCHAR(50)   NULL COMMENT '使用部位',
    color          VARCHAR(50)   NULL COMMENT '颜色',
    size           VARCHAR(50)   NULL COMMENT '尺码',
    unit           VARCHAR(20)   NULL COMMENT '单位',
    unit_consume   DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '单耗快照',
    loss_rate      DECIMAL(10,4) NOT NULL DEFAULT 0 COMMENT '损耗率快照',
    apply_qty      DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '申请数量',
    issue_qty      DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '实发数量',
    warehouse_id   BIGINT        NULL COMMENT '发料仓库',
    remark         VARCHAR(200)  NULL COMMENT '备注',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by     BIGINT        NULL,
    is_del         TINYINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (item_id),
    KEY idx_requisition (requisition_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生产领料单明细';

-- 3) 领料单号自动编码规则：MR + yyyyMMdd + 3 位序号。
INSERT INTO ct_gm.t_sys_code_rule
    (rule_code, rule_name, biz_type, target_table, target_column, prefix, date_format, `separator`,
     sequence_length, sequence_start, sequence_step, reset_cycle, allow_manual, enabled, remark,
     created_at, updated_at, is_del)
VALUES
    ('CODE_MAT_REQUISITION', '领料单号', 'MAT_REQUISITION', 't_pl_mat_requisition', 'requisition_no', 'MR', 'yyyyMMdd', '', 3, 1, 1, 'DAY', 1, 1, '生产领料单号自动编码', NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE
    rule_name = VALUES(rule_name), target_table = VALUES(target_table), target_column = VALUES(target_column),
    prefix = VALUES(prefix), date_format = VALUES(date_format), `separator` = VALUES(`separator`),
    sequence_length = VALUES(sequence_length), reset_cycle = VALUES(reset_cycle), enabled = VALUES(enabled),
    updated_at = NOW(), is_del = 0;
