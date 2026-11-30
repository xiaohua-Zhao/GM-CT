package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 一次每日报工提交。 */
@Data
public class WgReportBatchRequest {

    /** 订单ID，必填；组长名下只有一个订单时前端自动带出。 */
    private Long orderId;

    /** 报工日期 yyyy-MM-dd，必填。 */
    private String workDate;

    /** 工序阶段 1裁剪 2缝制 3剪线 4整烫 5包装，必填。 */
    private Integer processStage;

    /** 提交组长，为空时取当前登录用户。 */
    private Long leaderId;

    /** 备注。 */
    private String remark;

    /** 工人工作量明细，一人一行。 */
    private java.util.List<WgReportLine> lines;
}
