package com.chengtai.fashionmgmt.module.ms.dto;

import lombok.Data;

/** 其他事项关联财务单据保存项。 */
@Data
public class MatterRelationRequest {
    private Integer targetType;
    private Long targetId;
}