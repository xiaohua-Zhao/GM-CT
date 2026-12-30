package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 报账列表查询条件。 */
@Data
public class FinReimburseQuery {
    private long current = 1;
    private long size = 10;
    private String keyword;
    private Integer status;
    private Integer reimburseType;
    private String dateFrom;
    private String dateTo;
    private String relatedNo;
}
