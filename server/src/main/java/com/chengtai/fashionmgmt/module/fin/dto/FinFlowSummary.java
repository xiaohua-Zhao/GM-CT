package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 应收应付列表汇总结果。 */
@Data
public class FinFlowSummary {
    private BigDecimal amountTotal = BigDecimal.ZERO; // 未税合计
    private BigDecimal taxTotal = BigDecimal.ZERO; // 税额合计
    private BigDecimal taxInclusiveTotal = BigDecimal.ZERO; // 含税合计（价税合计）
    private BigDecimal settledTotal = BigDecimal.ZERO; // 已收付合计
    private BigDecimal balanceTotal = BigDecimal.ZERO; // 未收付余额（含税口径）
    private BigDecimal overdueTotal = BigDecimal.ZERO; // 逾期余额（含税口径）
    private Integer overdueCount = 0; // 逾期笔数
    private BigDecimal dueSoonTotal = BigDecimal.ZERO; // 30天内到期金额（含税口径）
    private Integer dueSoonCount = 0; // 30天内到期笔数
}
