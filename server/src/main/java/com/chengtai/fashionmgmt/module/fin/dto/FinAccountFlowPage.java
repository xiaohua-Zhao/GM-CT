package com.chengtai.fashionmgmt.module.fin.dto;

import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 账户流水分页结果：当前页流水 + 筛选条件下的支出/收入/调度合计。 */
@Data
public class FinAccountFlowPage {
    private List<FinFlow> records = new ArrayList<>();
    private long total;
    private long current;
    private long size;
    private BigDecimal incomeTotal = BigDecimal.ZERO;
    private BigDecimal expenseTotal = BigDecimal.ZERO;
    private BigDecimal transferTotal = BigDecimal.ZERO;
}
