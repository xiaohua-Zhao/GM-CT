package com.chengtai.fashionmgmt.module.qc.dto;

import lombok.Data;

/** 返修处理与复检。 */
@Data
public class QcRepairRequest {
    private Long workerId;
    private String startDate;
    private String endDate;
    private Integer recheckResult;
    private String remark;
}
