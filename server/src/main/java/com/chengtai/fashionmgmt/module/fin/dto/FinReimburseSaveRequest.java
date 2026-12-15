package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 新建或编辑报账单请求。 */
@Data
public class FinReimburseSaveRequest {
    private Integer reimburseType;
    private BigDecimal amount;
    private String fillDate;
    private String item;
    private String reason;
    private Long supervisorId;
    private String remark;
    private List<FinReimburseRelationRequest> relations = new ArrayList<>();
}
