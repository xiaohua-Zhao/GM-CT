package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 生成扫码计件二维码请求。 */
@Data
public class QrCodeGenerateRequest {
    /** 订单ID。 */
    private Long orderId;
    /** 款式ID。 */
    private Long styleId;
    /** 分包量（每包件数），必填。 */
    private BigDecimal packQty;
    /** 备注。 */
    private String remark;
}