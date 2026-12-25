package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 公司内部账户下拉选项，仅返回启用的公司内部账户。 */
@Data
public class FinCompanyAccountOption {
    private Long id;
    private String accountName;
    private Integer accountForm;
    private Integer accountType;
    private String bankName;
    private String accountNo;
    private Integer isDefault;
    private BigDecimal currentBalance;
    private Long useCompanyId;
    private String useCompanyName;
}
