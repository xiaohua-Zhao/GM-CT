package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 应收/应付多行合并开票请求。 */
@Data
public class FinBatchInvoiceRequest {
    private List<Long> flowIds; // 勾选的应收/应付流水ID，需同一往来单位
    private String invoiceNo; // 发票号码
    private String invoiceDate; // 开票日期，为空默认今天
    private BigDecimal amount; // 本次开票金额（价税合计），为空默认所选各行剩余可开票金额合计
    private Integer invoiceKind; // 发票种类 1增值税专用发票 2普通发票 3电子发票 4收据
    private String remark; // 备注
}
