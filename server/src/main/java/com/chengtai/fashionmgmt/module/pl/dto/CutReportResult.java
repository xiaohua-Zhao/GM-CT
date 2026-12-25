package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 裁剪报工提交结果：报工批次号与合计。 */
@Data
public class CutReportResult {

    private String reportNo; // 报工批次号
    private BigDecimal totalQty = BigDecimal.ZERO; // 合计件数
    private BigDecimal totalAmount = BigDecimal.ZERO; // 合计金额
    private String workDate; // 报工日期
}