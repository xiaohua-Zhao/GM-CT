package com.chengtai.fashionmgmt.module.approval.dto;

import lombok.Data;

/** 审批任务改派请求：把当前待审批节点改派给指定人员。 */
@Data
public class ApprovalReassignRequest {
    /** 新审批人ID（员工ID） */
    private Long staffId;
    /** 改派原因/备注 */
    private String remark;
}
