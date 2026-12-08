package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 保存计划与应收/应付关联时的单行请求。 */
@Data
public class FinPlanFlowRelationRequest {
    private Long finPlanId;
    private Long finFlowId;
    private BigDecimal allocatedAmount;
}