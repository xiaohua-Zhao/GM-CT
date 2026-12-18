package com.chengtai.fashionmgmt.module.pu.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 到货记录列表展示对象：到货单主信息 + 采购单/供应商/仓库/验收人名称 + 明细汇总。 */
@Data
public class PuReceiptRecordVO {
    private Long id;
    private String receiptNo;
    private Long poId;
    private String poNo;
    private Long supplierId;
    private String supplierName;
    private Long warehouseId;
    private String warehouseName;
    private String receiptDate;
    private Integer status;
    private Integer confirmMode;
    private Long inspectorId;
    private String inspectorName;
    private Integer itemCount;
    private BigDecimal qtyTotal;
    private BigDecimal qtyPassTotal;
    private BigDecimal qtyRejectTotal;
    private String stockInNo;
    private String remark;
    private String confirmedAt;
    private String autoConfirmDeadline;
    private String createdAt;
}