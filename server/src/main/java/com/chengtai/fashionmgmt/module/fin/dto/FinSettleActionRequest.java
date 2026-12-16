package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 应收收款 / 应付付款核销请求。 */
@Data
public class FinSettleActionRequest {
    private BigDecimal amount; // 本次收款/付款金额（价税合计口径）
    private String bizDate; // 收款/付款日期，为空默认今天
    private Long accountId; // 收付账户
    private Integer payMethod; // 收付方式 1银行转账 2现金 3微信/支付宝 4承兑 5其他
    private Long finPlanId; // 关联收付款计划节点（可选）
    private String remark; // 备注
}
