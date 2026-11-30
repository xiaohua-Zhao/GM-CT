package com.chengtai.fashionmgmt.module.pl.service;

import com.chengtai.fashionmgmt.module.pl.dto.PlMatReqTemplateItem;
import com.chengtai.fashionmgmt.module.pl.dto.PlMaterialReqGroup;

import java.util.List;

/**
 * 生产领料业务接口（单表 t_pl_material_req 版本）。
 * <p>
 * 一张"领料单"= 同一 req_no 下的多行明细；保存/作废按单号整体推进，保存只登记不动库存。
 * 计划下发时生成"待确认"的出库流水，库存在出入库流水确认时才校验并扣减。
 */
public interface PlMaterialReqService {

    /** 查询某生产计划下的全部领料单（按 req_no 聚合成多张单，含明细）。 */
    List<PlMaterialReqGroup> listByPlan(Long prodPlanId);

    /** 按生产计划关联订单的款式用料生成领料明细模板。 */
    List<PlMatReqTemplateItem> buildTemplate(Long prodPlanId);

    /** 保存领料单：新增（生成单号）或覆盖（复用原单号与原行），仅校验完整性，不触碰库存。 */
    PlMaterialReqGroup save(Long prodPlanId, PlMaterialReqGroup request);

    /** 组长确认领料：已出库 → 已领料；确认前再次核对库存不为负，库存异常时不允许领料。 */
    PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo);

    /**
     * 工序组长批量确认领料：逐张校验「已出库」与库存账面，任一张不满足整批回滚。
     *
     * @param prodPlanId 生产计划 ID
     * @param reqNos     领料单号集合（去重后按传入顺序处理）
     */
    List<PlMaterialReqGroup> confirmPickBatch(Long prodPlanId, List<String> reqNos);

    /** 作废：已出库 / 已领料的领料单不可作废。 */
    PlMaterialReqGroup voidReq(Long prodPlanId, String reqNo);
}
