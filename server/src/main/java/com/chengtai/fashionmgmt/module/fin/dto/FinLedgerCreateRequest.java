package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 手工新增应收/应付请求：应收必须关联订单，应付必须关联采购单。 */
@Data
public class FinLedgerCreateRequest {
    private Long sourceId; // 必填：应收=销售订单ID，应付=采购单ID
    private Integer flowCategory; // 往来类别，不传按订单类型/采购类型自动带出
    private BigDecimal amount; // 未税金额，不传取订单/采购单金额
    private BigDecimal taxRate; // 税率，不传取订单/采购单税率
    private String bizDate; // 业务日期 yyyy-MM-dd，为空默认今天
    private String dueDate; // 到期日期 yyyy-MM-dd，为空默认业务日期+往来档案账期
    private String contactName; // 联系人，不传取客户/供应商档案默认联系人
    private String contactPhone; // 联系方式，不传取客户/供应商档案默认电话
    private String bankName; // 开户行，不传取客户/供应商默认银行账户
    private String bankAccount; // 银行账号，不传取客户/供应商默认银行账户
    private String remark; // 备注
}
