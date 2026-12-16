package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 应收应付金额调整请求。 */
@Data
public class FinAdjustRequest {
    private BigDecimal adjustAmount; // 调整金额（价税合计），正数增加、负数减少
    private String reason; // 调整原因
}
