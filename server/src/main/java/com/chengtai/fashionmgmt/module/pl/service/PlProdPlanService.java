package com.chengtai.fashionmgmt.module.pl.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pl.dto.PlanProgress;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;

import java.util.List;

/** 生产计划服务接口。 */
public interface PlProdPlanService extends BaseService<PlProdPlan> {
    /** 分页查询评审通过、样衣已放行、待生产且未关闭、尚未创建生产计划的订单。 */
    IPage<OdOrder> pageEligibleOrders(long current, long size, String keyword, Long unitId,
                                      String orderDateStart, String orderDateEnd,
                                      String deliveryDateStart, String deliveryDateEnd,
                                      Integer prodProcess);

    /**
     * 按关键字与生产工序分页查询生产计划。
     *
     * @param prodProcess 生产工序（1 裁剪 2 缝制 3 剪线 4 整烫 5 包装 6 质检），为空表示不限
     */
    IPage<PlProdPlan> page(long current, long size, String keyword, String keywordColumn, Integer prodProcess);

    /**
     * 按列表查询条件分页查询生产计划：计划单号/订单号模糊、客户、归属部门、
     * 计划开工/完工区间、状态、回复人/下达人、下达时间区间。
     */
    IPage<PlProdPlan> page(long current, long size, String keyword, String keywordColumn,
                           Integer prodProcess, java.util.Map<String, Object> filters);

    /** 生产计划新增弹框选择订单后，按生产计划新增权限读取订单主表与明细，并返回当前工序已下发/剩余数量。 */
    java.util.Map<String, Object> eligibleOrderDetail(Long orderId, Integer prodProcess);

    /** 生产计划归属部门选项：仅返回生产部下面的启用子部门，companyId 为空时按当前公司范围返回。 */
    List<com.chengtai.fashionmgmt.module.ct.entity.CtDept> listProductionDeptOptions(Long companyId);

    /**
     * 查询生产计划的工序清单（t_pl_plan_process）。
     *
     * @param prodPlanId 生产计划 ID
     */
    List<PlPlanProcess> listProcesses(Long prodPlanId);

    /**
     * 保存生产计划的工序清单：整体覆盖，已有报工进度的工序不允许调整。
     *
     * @param prodPlanId 生产计划 ID
     * @param rows       工序行（名称、数量、单价），大工序取自计划 prod_process
     */
    List<PlPlanProcess> saveProcesses(Long prodPlanId, List<PlPlanProcess> rows);

    /**
     * 下发生产：校验领料单已选仓库、生成待确认出库流水、生成计划所选工序的工序任务，
     * 并把计划置为待生产、写入下达人与下达时间。整体一个事务。
     */
    PlProdPlan release(Long prodPlanId);

    /**
     * 批量查询生产计划的工序进度：按件数折算完成率，小工序进度一并返回。
     *
     * @param prodPlanIds 生产计划 ID 集合
     */
    List<PlanProgress> progressBatch(List<Long> prodPlanIds);

    /**
     * 驳回生产计划：工序组长在工序页发起，计划置 7 已驳回，
     * 该工序的计划工序行（4）与该工序的工序任务（8）同步置驳回，并记录原因、驳回人和时间。
     *
     * @param prodPlanId   生产计划 ID
     * @param processStage 驳回的工序（1~6），为空时取计划自身的生产工序
     * @param reason       驳回原因，必填，最多 200 字
     */
    PlProdPlan reject(Long prodPlanId, Integer processStage, String reason);

    /**
     * 撤销驳回：计划回到待下发/待生产，该计划的工序行与工序任务按实际进度还原。
     *
     * @param prodPlanId 生产计划 ID
     */
    PlProdPlan reopen(Long prodPlanId);
}
