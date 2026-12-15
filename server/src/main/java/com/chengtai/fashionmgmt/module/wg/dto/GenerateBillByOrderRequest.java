package com.chengtai.fashionmgmt.module.wg.dto;

import lombok.Data;

/** 按订单生成工资单参数。 */
@Data
public class GenerateBillByOrderRequest {

    /** 订单ID，必须是已完工订单。 */
    private Long orderId;
    private String remark;
}