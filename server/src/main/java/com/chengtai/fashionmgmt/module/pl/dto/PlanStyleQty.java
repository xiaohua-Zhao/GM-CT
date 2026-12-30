package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 生产计划按订单款式汇总的已下发数量。 */
@Data
public class PlanStyleQty {
    private Long styleId;
    private BigDecimal qty;
}