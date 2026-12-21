package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 新建或编辑报账单请求，审批流在递交时按所选流程节点审批。 */
@Data
public class FinReimburseSaveRequest {
    private Integer reimburseType;
    private BigDecimal amount;
    private String fillDate;
    private String item;
    private String reason;
    /** 选择的报账审批流ID，只能选已启动的报账类型审批流 */
    private Long flowId;
    private String remark;
    private List<FinReimburseRelationRequest> relations = new ArrayList<>();
}
