package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 生产计划进度：总完成率 + 计划工序（含小工序任务）的累计完成情况。 */
@Data
public class PlanProgress {

    private Long prodPlanId;
    private String prodPlanNo;
    private Integer planStatus;
    /** 按件数折算的总完成率，0~100。 */
    private BigDecimal rate;
    private BigDecimal qtyPlan;
    private BigDecimal qtyDone;
    private Integer taskCount;
    private Integer taskDone;
    private List<TaskProgress> tasks;
    /** 计划工序表（t_pl_plan_process）：报工与进度以它为准。 */
    private List<ProcessProgress> processes;

    @Data
    public static class ProcessProgress {
        private Long planProcessId;
        private Integer seqNo;
        private Integer processStage;
        private String processName;
        /** 工序说明：计划工序快照为空时回落到款式工序说明，供小程序工序进度查看。 */
        private String processDesc;
        private Integer status;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal rate;
        private BigDecimal price;
    }

    @Data
    public static class TaskProgress {
        private Long taskId;
        private Integer processStage;
        private String stageName;
        private Integer status;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal rate;
        private List<SubProgress> subs;
    }

    @Data
    public static class SubProgress {
        private Long subId;
        private String subName;
        private Integer subSeq;
        private Integer status;
        private BigDecimal qtyPlan;
        private BigDecimal qtyDone;
        private BigDecimal rate;
        private BigDecimal price;
    }
}
