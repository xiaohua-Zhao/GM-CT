package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 新增/编辑公司内部账户请求。 */
@Data
public class FinCompanyAccountRequest {
    private Integer accountForm; // 1 银行账户 2 虚拟账户
    private Integer accountType; // 1 银行 2 现金 3 微信 4 支付宝 5 其他虚拟
    private String accountName;
    private String bankName;
    private String branchName;
    private String accountNo;
    private Long managerId;
    private BigDecimal openingBalance;
    private Integer status;
    private Integer isDefault;
    private String effDate;
    private String remark;
    /** 适用公司ID：0=通用（所有公司可用），>0=仅指定公司可用 */
    private Long useCompanyId;
}
