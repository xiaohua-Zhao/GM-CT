package com.chengtai.fashionmgmt.module.od.dto;

import lombok.Data;

/** 订单审核请求。 */
@Data
public class OdOrderAuditRequest {
    private String auditResult;
    private String auditRemark;
    /** 可做性评审不通过时使用；为空时按成本倒挂原因自动生成。 */
    private Integer closeReasonType;
    private String closeReason;
}
