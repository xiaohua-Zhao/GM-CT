package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.util.List;

/** 工资单提交财务参数。 */
@Data
public class SubmitFinanceRequest {

    /** 工资单ID列表，必须都是草稿状态。 */
    private List<Long> billIds;
}