package com.chengtai.fashionmgmt.module.od.dto;

import lombok.Data;

/**
 * 订单列表分页查询参数。
 */
@Data
public class OdOrderListReq {
    /** 当前页码，默认第 1 页。 */
    private long current = 1;

    /** 每页条数，默认 10 条。 */
    private long size = 10;

    /** 订单号、合同号或客户名称关键字。 */
    private String keyword;

    /** 客户单位ID。 */
    private Long unitId;

    /** 业务员ID。 */
    private Long salesmanId;

    /** 订单状态。 */
    private Integer status;

    /** 交期开始日期。 */
    private String deliveryStart;

    /** 交期结束日期。 */
    private String deliveryEnd;

    /** 归属部门ID。 */
    private Long deptId;

    /** 订单类型。 */
    private Integer orderType;

    /** 评审结论：0未评审 1可做 2不可做。 */
    private Integer reviewResult;

    /** 下单开始日期。 */
    private String orderDateStart;

    /** 下单结束日期。 */
    private String orderDateEnd;
}
