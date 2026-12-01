package com.chengtai.fashionmgmt.module.qc.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 工序抽检请求。 */
@Data
public class QcInspectionRequest {
    private Long taskId;
    private Long warehouseId;
    private Integer qcType = 2;
    private BigDecimal qtySample;
    private BigDecimal qtyPass;
    private BigDecimal qtyReject;
    private String defectCode;
    private String defectName;
    private Integer defectLevel;
    private BigDecimal defectQty;
    private Integer handle = 1;
    private Integer result = 1;
    private String qcDate;
    private String remark;
}
