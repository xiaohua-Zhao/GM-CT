package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 公共账户调度可选审批流及节点预览。 */
@Data
public class FinApprovalFlowOption {
    private Long id;
    private String flowCode;
    private String flowName;
    private Integer assignMode;
    private List<SysApprovalFlowNode> nodes = new ArrayList<>();
}
