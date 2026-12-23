package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 账户资金调度申请请求：从调出账户向调入账户调拨资金，并选择审批流。 */
@Data
public class FinAccountTransferRequest {
    private Long targetAccountId; // 调入账户（需用款账户）
    private Long sourceAccountId; // 调出账户（资金来源账户）
    private BigDecimal amount; // 调度金额
    private String transferDate; // 调度日期 yyyy-MM-dd
    private String reason; // 调度原因
    private Long flowId; // 审批流ID（使用类型为公共账户的已启用审批流）
}
