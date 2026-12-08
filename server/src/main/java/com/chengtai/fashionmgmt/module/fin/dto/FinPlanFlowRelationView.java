package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 财务计划与应收/应付关联的展示数据。 */
@Data
public class FinPlanFlowRelationView {
    private Long relationId;
    private Long finPlanId;
    private String planNo;
    private String planDate;
    private BigDecimal planAmount;
    private Integer nodeType;
    private Integer direction;
    private Long finFlowId;
    private String flowNo;
    private Integer flowType;
    private String partnerName;
    private String sourceNo;
    private String bizDate;
    private String dueDate;
    private BigDecimal flowAmount;
    private BigDecimal settledAmount;
    private Integer settleStatus;
    private BigDecimal allocatedAmount;
}