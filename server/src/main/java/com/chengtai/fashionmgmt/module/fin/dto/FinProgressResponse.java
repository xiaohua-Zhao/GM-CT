package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单/采购单的真实财务进度。
 * claimFlows 是财务确认后的应收或应付；actualFlows 是实际收款或付款流水。
 * 该对象只供业务详情只读展示，不提供任何修改入口。
 */
@Data
public class FinProgressResponse {
    /** 应收/应付总额。 */
    private BigDecimal totalAmount = BigDecimal.ZERO;
    /** 已核销金额，只统计已审核收付款流水回写的金额。 */
    private BigDecimal settledAmount = BigDecimal.ZERO;
    /** 未收/未付金额。 */
    private BigDecimal outstandingAmount = BigDecimal.ZERO;
    /** 已到期但尚未结清的金额。 */
    private BigDecimal overdueAmount = BigDecimal.ZERO;
    /** 收付款进度百分比，范围 0-100。 */
    private BigDecimal progressRate = BigDecimal.ZERO;
    /** 应收或应付明细。 */
    private List<FinFlow> claimFlows = new ArrayList<>();
    /** 实际收款或付款流水。 */
    private List<FinFlow> actualFlows = new ArrayList<>();
}