package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 「我的报工」上下文：当前登录人身份 + 本组在产计划 + 计划下可报工序。
 * 打开页面即调用，前端不需要先选订单。
 */
@Data
public class MyReportContext {

    private Long staffId;
    private String staffName;
    private String staffCode;
    private Long deptId;
    /** 组别名称（即员工所属部门）。 */
    private String deptName;
    /** 角色：PROD 生产部负责人 / LEADER 组长 / WORKER 普通工人。 */
    private String role;
    /** 是否具备确认与退回权限。 */
    private Boolean canAudit;
    /** 当前部门是否配置了对应大工序；配置后只能报该大工序下的小工序。 */
    private Boolean stageConfigured;
    /** 当前部门对应的大工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检；未配置为空。 */
    private Integer processStage;
    private String stageName;
    /** 本人被退回、待修改重报的条数。 */
    private Integer rejectedCount;
    private List<PlanOption> plans;

    /** 本组一道在产计划（一个计划只走一道大工序）。 */
    @Data
    public static class PlanOption {
        private Long prodPlanId;
        private String prodPlanNo;
        private Long orderId;
        private String orderNo;
        private String orderName;
        private BigDecimal prodQty;
        private Integer prodProcess;
        private String stageName;
        private List<ProcessOption> processes;
    }

    /** 计划下的一道工序，含可报余量。 */
    @Data
    public static class ProcessOption {
        private Long planProcessId;
        private Integer processStage;
        private String processName;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        /** 待确认占用量：已提交未确认的件数，防止重复超报。 */
        private BigDecimal qtyPending;
        /** 可报余量 = 计划量 - 已完成 - 待确认占用。 */
        private BigDecimal remainQty;
        private BigDecimal price;
    }
}