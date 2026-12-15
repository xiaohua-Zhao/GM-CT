package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 报账审核人选择项，避免向普通员工暴露员工档案敏感字段。 */
@Data
public class FinReimburseStaffOption {
    private Long id;
    private String staffCode;
    private String staffName;
    private Long deptId;
}
