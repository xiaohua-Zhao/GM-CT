package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

/**
 * 生产计划驳回请求：工序组长在工序页提交。
 * processStage 为驳回的工序（1裁剪 2缝制 3剪线 4整烫 5包装 6质检），为空取计划自身的生产工序；
 * reason 为必填的驳回原因，最多 200 字。
 */
@Data
public class PlPlanRejectRequest {

    private Integer processStage;
    private String reason;
}
