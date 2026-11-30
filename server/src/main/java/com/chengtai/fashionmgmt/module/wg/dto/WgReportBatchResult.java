package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 每日报工提交结果：批次号、合计件数金额，以及按计划拆分后的每一行。 */
@Data
public class WgReportBatchResult {

    private String reportNo;
    private BigDecimal totalQty;
    private BigDecimal totalAmount;
    private List<Item> items;

    @Data
    public static class Item {
        private Long prodPlanId;
        private String prodPlanNo;
        private Long taskId;
        private Long subId;
        private String subName;
        /** 计划工序表 ID 与名称（t_pl_plan_process）。 */
        private Long planProcessId;
        private String planProcessName;
        private Long staffId;
        private BigDecimal qty;
        private BigDecimal qtyReject;
        private BigDecimal price;
        private BigDecimal amount;
        /** 该计划该工序报工后的累计完成量与计划量，便于前端回显进度。 */
        private BigDecimal taskQtyDone;
        private BigDecimal taskQtyPlan;
    }
}
