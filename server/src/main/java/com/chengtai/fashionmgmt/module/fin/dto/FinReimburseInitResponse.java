package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 新建报账单时自动带出的申请人信息。 */
@Data
public class FinReimburseInitResponse {
    private Long applicantId;
    private String applicantName;
    private Long deptId;
    private String deptName;
}
