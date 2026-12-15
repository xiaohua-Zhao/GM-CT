package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

import java.util.List;

/** 报工批量操作参数：确认 / 退回 / 撤销确认 共用。 */
@Data
public class WgReportActionRequest {

    /** 报工流水ID集合。 */
    private List<Long> reportIds;
    /** 退回原因，退回时必填。 */
    private String reason;
}