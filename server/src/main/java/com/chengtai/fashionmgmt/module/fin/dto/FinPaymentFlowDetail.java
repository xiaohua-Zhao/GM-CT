package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import lombok.Data;

/** 报账单付款流水明细：仅返回付款流水本身和账户名称快照，供报账页面直接查看流水。 */
@Data
public class FinPaymentFlowDetail {
    private FinFlow flow; // 付款流水
    private String accountName; // 公共账户名称快照（避免前端再请求公共账户下拉接口）
}
