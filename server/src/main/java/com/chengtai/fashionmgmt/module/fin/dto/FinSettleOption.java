package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 新增应收/应付时可选择的结算单选项（同一往来对象名下未作废的结算单）。 */
@Data
public class FinSettleOption {
    /** 结算单ID */
    private Long id;
    /** 结算单号 */
    private String settleNo;
    /** 结算类型 1 客户结算（应收）2 供应商结算（应付）3 委外结算 */
    private Integer settleType;
    /** 往来对象ID */
    private Long partnerId;
    /** 往来对象名称 */
    private String partnerName;
    /** 结算日期 */
    private String settleDate;
    /** 结算金额（应收/应付合计 - 折让） */
    private BigDecimal settleAmount;
    /** 已收/已付金额 */
    private BigDecimal paidAmount;
    /** 汇总笔数 */
    private Integer flowCnt;
    /** 状态 1 待确认 2 已确认 3 部分收付 4 已结清 */
    private Integer status;
    /** 备注 */
    private String remark;
}
