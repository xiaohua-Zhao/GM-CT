package com.chengtai.fashionmgmt.module.sh.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 创建成品发货单。 */
@Data
public class ShDeliveryCreateRequest {
    private Long orderId;
    private Integer transportType = 1;
    private String logisticsCompany;
    private String trackingNo;
    private String plateNo;
    private String driverName;
    private String driverPhone;
    private String remark;
    private List<Item> items;

    @Data
    public static class Item {
        private Long orderItemId;
        private BigDecimal qty;
        private String remark;
    }
}
