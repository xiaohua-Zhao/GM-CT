package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 关联单据弹框候选项。 */
@Data
public class FinReimburseRelationOption {
    private Long id;
    private Integer relatedType;
    private String code;
    private String name;
    private String extra;
}
