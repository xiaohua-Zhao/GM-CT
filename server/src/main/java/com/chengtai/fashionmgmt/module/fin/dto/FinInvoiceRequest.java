package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 应收应付开票请求。 */
@Data
public class FinInvoiceRequest {
    private String invoiceNo; // 发票号码
    private String invoiceDate; // 开票日期，为空默认今天
    private BigDecimal amount; // 本次开票金额（价税合计），为空默认剩余可开票金额
    private Integer invoiceKind; // 发票种类 1增值税专用发票 2普通发票 3电子发票 4收据
    private String remark; // 备注
}
