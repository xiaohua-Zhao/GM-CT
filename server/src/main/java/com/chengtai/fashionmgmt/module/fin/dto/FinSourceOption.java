package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 新增应收/应付时可关联的单据选项（订单或采购单）。
 * 用于弹窗选择器展示：单号、往来对象编码/名称、金额、税率、日期、状态及是否已生成应收/应付。
 */
@Data
public class FinSourceOption {
    /** 订单ID 或 采购单ID */
    private Long id;
    /** 订单号 或 采购单号 */
    private String sourceNo;
    /** 客户ID 或 供应商ID */
    private Long partnerId;
    /** 客户编码 或 供应商编码 */
    private String partnerCode;
    /** 客户名称 或 供应商名称 */
    private String partnerName;
    /** 订单日期 或 采购日期 */
    private String bizDate;
    /** 订单类型（1内销 2加工 3返单） 或 采购类型（1面料 2辅料 3包装 4外协） */
    private Integer bizType;
    /** 未税金额 */
    private BigDecimal amount;
    /** 税率 */
    private BigDecimal taxRate;
    /** 价税合计 */
    private BigDecimal amountTax;
    /** 单据状态 */
    private Integer status;
    /** 最新一条有效应收/应付流水号；为空表示尚未生成 */
    private String ledgerNo;
    /** 该单据已存在的有效应收/应付笔数（允许同一单据多笔应收/应付） */
    private Integer ledgerCount;
}
