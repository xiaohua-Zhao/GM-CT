package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 每日报工录入上下文：组长可选的订单 → 计划 → 计划工序。 */
@Data
public class WgReportEntryContext {

    private Long deptId;
    private Long leaderId;
    /** 只有一个订单时给出默认订单 ID，前端直接锁定；多订单为空，必须人工选择。 */
    private Long defaultOrderId;
    private List<OrderBlock> orders;

    @Data
    public static class OrderBlock {
        private Long orderId;
        private String orderNo;
        private String customerName;
        private BigDecimal qtyTotal;
        private Integer orderStatus;
        /** 该订单所有已下发计划涉及的大工序（1裁剪2缝制3剪线4整烫5包装6质检），供前端做工序页签。 */
        private List<StageBlock> stages;
    }

    @Data
    public static class StageBlock {
        private Integer processStage;
        private String stageName;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal remainQty;
        /** 该工序的预估计件单价，供录入页试算金额；实际以提交时服务端取价为准。 */
        private BigDecimal price;
        private List<PlanBlock> plans;
    }

    @Data
    public static class PlanBlock {
        private Long prodPlanId;
        private String prodPlanNo;
        private Integer planStatus;
        /** 计划走的大工序（t_pl_prod_plan.prod_process），必须与 StageBlock 一致。 */
        private Integer prodProcess;
        private String stageName;
        private Long taskId;
        private String taskNo;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal remainQty;
        /** 计划工序表：报工只能从这些工序里选。 */
        private List<ProcessBlock> processes;
    }

    @Data
    public static class ProcessBlock {
        private Long planProcessId;
        private Integer seqNo;
        private Integer processStage;
        private String processName;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal remainQty;
        private BigDecimal price;
        private Integer status;
    }
}
