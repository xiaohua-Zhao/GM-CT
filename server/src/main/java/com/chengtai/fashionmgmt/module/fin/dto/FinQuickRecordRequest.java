package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 收付款流水快捷登记请求（收款/付款/费用/其他收入）。 */
@Data
public class FinQuickRecordRequest {
    private Integer flowType; // 流水类型 3收款 4付款 5费用支出 6其他收入
    private Long deptId; // 归属部门ID，为空取当前登录人部门
    private Integer partnerType; // 往来类型 1客户 2供应商 3员工 4其他
    private Long partnerId; // 往来对象ID
    private String partnerName; // 往来对象名称
    private String contactName; // 联系人快照
    private String contactPhone; // 联系方式快照
    private BigDecimal amount; // 金额（收款/付款为含税实收实付）
    private String bizDate; // 业务日期，为空默认今天
    private Long accountId; // 收付账户
    private Integer payMethod; // 收付方式
    private Long sourceFlowId; // 兼容旧调用：单张核销的应收/应付流水ID
    private String invoiceNo; // 票据/发票号
    private String categoryName; // 费用类别/收入类别
    private String description; // 款项描述/摘要
    private String remark; // 备注
    private List<Allocation> allocations; // 多张应收/应付核销分摊明细

    /** 单张应收/应付单据的本次核销金额。 */
    @Data
    public static class Allocation {
        private Long sourceFlowId; // 被核销的应收/应付流水ID
        private BigDecimal amount; // 本次核销金额
    }
}
