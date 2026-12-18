package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.util.List;

/** 财务工资单：工资单ID列表参数（核对确认 / 确认发放）。 */
@Data
public class FinanceWageBillRequest {

    /** 工资单ID列表。 */
    private List<Long> billIds;
}
