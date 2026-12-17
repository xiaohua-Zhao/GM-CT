package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

/** 组长撤销扫码记录请求。 */
@Data
public class QrRevokeRequest {
    /** 扫码记录ID。 */
    private Long scanId;
}