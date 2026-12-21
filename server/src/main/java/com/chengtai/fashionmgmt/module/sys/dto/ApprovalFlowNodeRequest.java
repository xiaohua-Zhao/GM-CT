package com.chengtai.fashionmgmt.module.sys.dto;

import lombok.Data;

/** 审批流节点请求：按角色填 roleId，按人员填 staffId。 */
@Data
public class ApprovalFlowNodeRequest {
    private String nodeName;
    private Long roleId;
    private Long staffId;
}
