-- 领料出库流程调整：取消审核、下发不校验库存、出库在流水页确认时校验。
-- 1) t_st_flow.status 增加"0 待确认"语义（单据已生成，尚未过账，不影响库存）。
-- 2) t_pl_material_req.status 语义改为 1 新建 / 2 待出库 / 3 已出库 / 4 已领料 / 5 作废。

ALTER TABLE ct_gm.t_st_flow
    MODIFY COLUMN status TINYINT(4) NOT NULL DEFAULT 1
    COMMENT '记账状态 0 待确认 1 已记账 2 作废；作废与待确认行不计入库存';

ALTER TABLE ct_gm.t_pl_material_req
    MODIFY COLUMN status TINYINT(4) NOT NULL DEFAULT 1
    COMMENT '领料状态 1 新建 2 待出库 3 已出库 4 已领料 5 作废';
