USE ct_gm;

-- 1. 报工行挂小工序：t_pr_report 增加 sub_id
SET @has_sub := (SELECT COUNT(*) FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = 'ct_gm' AND TABLE_NAME = 't_pr_report' AND COLUMN_NAME = 'sub_id');
SET @ddl := IF(@has_sub = 0,
    "ALTER TABLE ct_gm.t_pr_report ADD COLUMN sub_id BIGINT(20) DEFAULT NULL COMMENT '小工序任务ID 关联 t_pl_task_sub；为空表示按整道工序报工' AFTER task_id",
    "DO 0");
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 小工序任务表：一道工序阶段（裁剪/缝制/剪线/整烫/包装）下可挂多条小工序
CREATE TABLE IF NOT EXISTS ct_gm.t_pl_task_sub (
    sub_id           BIGINT(20)   NOT NULL AUTO_INCREMENT COMMENT '主键',
    task_id          BIGINT(20)   NOT NULL COMMENT '所属工序任务ID 关联 t_pl_task',
    prod_plan_id     BIGINT(20)   NOT NULL COMMENT '生产计划ID',
    style_process_id BIGINT(20)   DEFAULT NULL COMMENT '款式工序ID 关联 t_sys_style_process',
    sub_seq          INT(11)      NOT NULL DEFAULT 1 COMMENT '小工序顺序 同任务内递增',
    sub_name         VARCHAR(60)  NOT NULL COMMENT '小工序名称',
    process_stage    TINYINT(4)   NOT NULL DEFAULT 1 COMMENT '工序阶段 1裁剪2缝制3剪线4整烫5包装',
    qty_plan         DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '计划件数',
    qty_done         DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '累计完成件数 报工回写',
    price            DECIMAL(12,4) NOT NULL DEFAULT 0.0000 COMMENT '计件单价 款式工序单价快照',
    status           TINYINT(4)   NOT NULL DEFAULT 1 COMMENT '1待生产 2生产中 3已完成',
    remark           VARCHAR(200) DEFAULT NULL COMMENT '备注',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by       BIGINT(20)   DEFAULT NULL COMMENT '创建人',
    is_del           TINYINT(4)   NOT NULL DEFAULT 0 COMMENT '逻辑删除 0正常 1已删',
    PRIMARY KEY (sub_id),
    UNIQUE KEY uk_task_sub_seq (task_id, sub_seq),
    KEY idx_plan (prod_plan_id),
    KEY idx_task (task_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '生产小工序任务表';

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'ct_gm' AND TABLE_NAME IN ('t_pr_report', 't_pl_task_sub') AND COLUMN_NAME IN ('sub_id', 'sub_seq', 'qty_done')
ORDER BY TABLE_NAME, ORDINAL_POSITION;
