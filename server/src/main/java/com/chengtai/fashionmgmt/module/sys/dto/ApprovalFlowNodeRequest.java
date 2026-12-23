package com.chengtai.fashionmgmt.module.sys.dto;

import lombok.Data;

/** 审批流节点请求：按角色填 roleId，按人员填 staffId；节点自定义模式下 assignType 指定本节点类型。 */
@Data
public class ApprovalFlowNodeRequest {
    private String nodeName;
    /** 节点类型：1按角色 2按人员；为空时取审批流配置方式 */
    private Integer assignType;
    private Long roleId;
    private Long staffId;
}
