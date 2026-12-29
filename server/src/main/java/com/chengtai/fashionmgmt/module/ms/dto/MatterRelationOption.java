package com.chengtai.fashionmgmt.module.ms.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 其他事项关联财务单据候选/已关联项。 */
@Data
public class MatterRelationOption {
    private Integer targetType; // 1报账单 2应收单 3应付单
    private Long targetId;
    private String targetNo;
    private String targetName;
    private String extra;
    private BigDecimal amount;
}