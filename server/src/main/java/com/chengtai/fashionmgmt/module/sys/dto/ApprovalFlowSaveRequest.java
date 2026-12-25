package com.chengtai.fashionmgmt.module.sys.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 审批流新增/编辑请求。 */
@Data
public class ApprovalFlowSaveRequest {
    private String flowCode;
    private String flowName;
    private Integer flowType;
    /** 业务类型编码，留空时按 flowType 自动推导 */
    private String bizTypeCode;
    private Integer assignMode;
    private String remark;
    /** 适用公司ID（公司根部门ID）；为空时默认当前写入公司，必填且必须为有效公司 */
    private Long companyId;
    private List<ApprovalFlowNodeRequest> nodes = new ArrayList<>();
}
