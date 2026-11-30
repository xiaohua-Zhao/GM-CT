-- 23：生产计划驳回（计划级 + 工序级 + 任务级）
-- 计划状态新增 7 = 已驳回；计划工序状态新增 4 = 已驳回；工序任务状态新增 8 = 已驳回。
-- 驳回时同时记录原因、驳回人和时间，供列表标红与追溯。

ALTER TABLE t_pl_prod_plan
    MODIFY COLUMN status tinyint DEFAULT 1 COMMENT '生产计划状态 1 待下达 2 已下达（可生产）3 生产中 4 已完工 5 暂停 6 取消 7 已驳回',
    ADD COLUMN reject_stage tinyint NULL COMMENT '驳回工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检',
    ADD COLUMN reject_reason varchar(200) NULL COMMENT '驳回原因',
    ADD COLUMN reject_by bigint NULL COMMENT '驳回人 关联 t_ct_staff.id',
    ADD COLUMN reject_at datetime NULL COMMENT '驳回时间';

ALTER TABLE t_pl_plan_process
    MODIFY COLUMN status tinyint DEFAULT 1 COMMENT '工序状态 1待开工 2进行中 3已完成 4已驳回',
    ADD COLUMN reject_reason varchar(200) NULL COMMENT '驳回原因',
    ADD COLUMN reject_at datetime NULL COMMENT '驳回时间';

ALTER TABLE t_pl_task
    MODIFY COLUMN status tinyint DEFAULT 1 COMMENT '任务状态 1待下发 2已下发 3组长已领取 4生产中 5已完成 6暂停 7取消 8已驳回',
    ADD COLUMN reject_reason varchar(200) NULL COMMENT '驳回原因',
    ADD COLUMN reject_by bigint NULL COMMENT '驳回人 关联 t_ct_staff.id',
    ADD COLUMN reject_at datetime NULL COMMENT '驳回时间';
