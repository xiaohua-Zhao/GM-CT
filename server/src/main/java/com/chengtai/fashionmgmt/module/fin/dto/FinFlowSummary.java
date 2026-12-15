package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 应收应付列表汇总结果。 */
@Data
public class FinFlowSummary {
    private BigDecimal amountTotal = BigDecimal.ZERO;
    private BigDecimal settledTotal = BigDecimal.ZERO;
    private BigDecimal balanceTotal = BigDecimal.ZERO;
    private BigDecimal overdueTotal = BigDecimal.ZERO;
    private Integer overdueCount = 0;
}
