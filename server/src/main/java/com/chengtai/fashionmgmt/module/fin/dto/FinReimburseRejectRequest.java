package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 驳回报账单请求。 */
@Data
public class FinReimburseRejectRequest {
    private String reason;
}
