package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 二维码列表行（带工序进度摘要与预警统计）。 */
@Data
public class QrCodeRow {
    private Long qrId;
    private String qrNo;
    private Long orderId;
    private String orderNo;
    private Long styleId;
    private String styleCode;
    private String styleName;
    private BigDecimal totalQty;
    private BigDecimal packQty;
    private Integer packTotal;
    private BigDecimal lastPackQty;
    private String qrUrl;
    private Integer status;
    private String statusName;
    private String remark;
    private String createdAt;
    private Integer processTotal;
    private Integer processDone;
    /** 各工序进度简要，例如：裁剪 1000/1000；车缝 900/1000。 */
    private String processSummary;
    private Integer warningCount;
    /** 第一条预警原因。 */
    private String warningFirst;
}