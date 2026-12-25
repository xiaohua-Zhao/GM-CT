package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 公司内部账户列表统计项：账户基础信息 + 实时余额 + 当月/上月收支。 */
@Data
public class FinCompanyAccountStat {
    private Long id;
    private Integer accountForm; // 1 银行账户 2 虚拟账户
    private Integer accountType; // 1 银行 2 现金 3 微信 4 支付宝 5 其他虚拟
    private String bankName;
    private String branchName;
    private String accountName;
    private String accountNo;
    private String currency;
    private Integer isDefault;
    private Integer status;
    private Long managerId;
    private String managerName;
    private BigDecimal openingBalance;
    private BigDecimal currentBalance;
    private BigDecimal currentMonthIncome;
    private BigDecimal currentMonthExpense;
    private BigDecimal lastMonthIncome;
    private BigDecimal lastMonthExpense;
    private String effDate;
    private String remark;
    private Long useCompanyId;
    private String useCompanyName;
}
