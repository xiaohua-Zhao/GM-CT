package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 工人自助报工提交参数：一条报工对应一道工序。
 * 只落报工流水（待确认），不推进计划进度、不生成工资单。
 */
@Data
public class MyReportSubmitRequest {

    /** 生产计划ID。 */
    private Long prodPlanId;
    /** 计划工序ID（t_pl_plan_process）。 */
    private Long planProcessId;
    /** 报工日期 yyyy-MM-dd。 */
    private String workDate;
    /** 完成件数。 */
    private BigDecimal qty;
    /** 不合格件数，可为空。 */
    private BigDecimal qtyReject;
    private String remark;
    /** 手动报工时由组长勾选：是否同时扣减二维码进度。 */
    private Boolean deductQr;
    /** 可选：指定扣减的二维码工序进度ID（订单有多款二维码时可显式指定）。 */
    private Long qrProcessId;
}