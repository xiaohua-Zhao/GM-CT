package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 报账单可选审批流（仅已启动的报账类型审批流）。 */
@Data
public class FinReimburseFlowOption {
    private Long id;
    private String flowCode;
    private String flowName;
    private Integer assignMode;
    private List<SysApprovalFlowNode> nodes = new ArrayList<>();
}
