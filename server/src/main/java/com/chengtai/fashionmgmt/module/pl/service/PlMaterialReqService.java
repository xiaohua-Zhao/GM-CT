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

    /** 组长确认领料：按领料单数量生成出库单并扣库存；库存不足默认拒绝，allowShortage=true 时可领部分并登记欠料。 */
    PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo, boolean allowShortage);

    /** 兼容旧调用：库存不足时不允许欠料登记。 */
    PlMaterialReqGroup confirmPick(Long prodPlanId, String reqNo);

    /** 继续领料：复制原领料单物料明细生成一张新领料单，需求数量由操作人填写。 */
    PlMaterialReqGroup continueReq(Long prodPlanId, String reqNo);

    /** 按工序物料信息自动生成领料单（计划下发时调用，已存在有效领料单则不重复生成）。 */
    PlMaterialReqGroup generateFromProcess(Long prodPlanId);

    /** 补发欠料：按领料明细行补发出库，数量不能超过欠料待处理数量。 */
    PlMaterialReqGroup issueShortage(Long prodPlanId, Long materialReqId, java.math.BigDecimal qty);

    /** 核销/关闭欠料：生产主管确认不再补发，记录原因。 */
    PlMaterialReqGroup closeShortage(Long prodPlanId, Long materialReqId, String remark);

    /** 退料：生成退料入库单并回加库存，累计退料数量增加。 */
    PlMaterialReqGroup returnMaterial(Long prodPlanId, Long materialReqId, java.math.BigDecimal qty, String remark);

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
