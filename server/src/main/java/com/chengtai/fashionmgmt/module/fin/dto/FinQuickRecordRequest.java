package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 收付款流水快捷登记请求（收款/付款/费用/其他收入）。 */
@Data
public class FinQuickRecordRequest {
    private Integer flowType; // 流水类型 3收款 4付款 5费用支出 6其他收入
    private Integer partnerType; // 往来类型 1客户 2供应商 3员工 4其他
    private Long partnerId; // 往来对象ID
    private String partnerName; // 往来对象名称
    private BigDecimal amount; // 金额（收款/付款为含税实收实付）
    private String bizDate; // 业务日期，为空默认今天
    private Long accountId; // 收付账户
    private Integer payMethod; // 收付方式
    private Long sourceFlowId; // 可选：核销的应收/应付流水ID
    private String remark; // 备注
}
