package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinInvoice;
import lombok.Data;

import java.util.List;

/** 应收应付明细视图：本单 + 收款/付款核销记录 + 发票记录。 */
@Data
public class FinFlowDetailResponse {
    private FinFlow flow; // 应收/应付流水
    private List<FinFlow> receipts; // 收款/付款核销记录
    private List<FinInvoice> invoices; // 发票记录
    private List<FinPlanFlowRelationView> plans; // 关联的收付款计划（应收/应付）
    private String settleNo; // 关联结算单号（应收/应付）
    private String accountName; // 本单收付账户名称快照（账户停用或无权访问公共账户页时仍可展示）
}
