package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

/** 公共账户调度驳回请求：填写驳回原因。 */
@Data
public class FinAccountTransferRejectRequest {
    private String reason; // 驳回原因
}
