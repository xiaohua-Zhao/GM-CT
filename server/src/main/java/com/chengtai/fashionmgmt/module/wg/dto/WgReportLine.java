package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 每日报工的一行工人工作量。 */
@Data
public class WgReportLine {

    /** 工人 staff_id，必填。 */
    private Long staffId;

    /** 当日完成件数，必填且大于 0。 */
    private BigDecimal qty;

    /** 当日不合格件数，可为空。 */
    private BigDecimal qtyReject;

    /** 计划工序 ID（t_pl_plan_process），必须属于当前订单所选大工序下的计划工序。 */
    private Long planProcessId;

    /** 手工指定单价；为空时服务端按计划工序价 → 款式工序价 → 工序基础价顺序取值。 */
    private BigDecimal price;

    /** 备注。 */
    private String remark;
}
