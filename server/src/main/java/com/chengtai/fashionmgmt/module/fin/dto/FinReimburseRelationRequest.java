package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 报账关联单据请求。 */
@Data
public class FinReimburseRelationRequest {
    private Integer relatedType;
    private Long relatedId;
    private String relatedNo;
    private String relatedName;
}
