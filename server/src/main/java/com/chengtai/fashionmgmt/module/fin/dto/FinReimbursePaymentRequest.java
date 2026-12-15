package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 确认已报销并生成付款流水请求。 */
@Data
public class FinReimbursePaymentRequest {
    private Integer payMethod;
    private Long accountId;
    private String reimbursedAt;
    private String remark;
}
