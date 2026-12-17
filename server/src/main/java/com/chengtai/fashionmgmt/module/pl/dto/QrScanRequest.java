package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

/** 扫码确认报工请求。 */
@Data
public class QrScanRequest {
    /** 二维码编号（扫码页路由参数）。 */
    private String qrNo;
    /** 二维码工序进度ID。 */
    private Long qrProcessId;
}