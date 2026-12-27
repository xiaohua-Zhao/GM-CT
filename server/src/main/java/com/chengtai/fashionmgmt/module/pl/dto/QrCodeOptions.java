package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 可生成二维码的订单与款式选项（含是否可生成与原因）。 */
@Data
public class QrCodeOptions {

    private List<OrderOption> orders = new ArrayList<>();

    @Data
    public static class OrderOption {
        private Long orderId;
        private String orderNo;
        private Long unitId;
        private String unitName;
        private String orderDate;
        private String deliveryDatePlan;
        private BigDecimal qtyTotal;
        private Integer status;
        private String statusName;
        /** 订单层面是否满足（状态 + 样衣客户确认）。 */
        private boolean ready;
        /** 不可生成原因。 */
        private String reason;
        private List<StyleOption> styles = new ArrayList<>();
    }

    @Data
    public static class StyleOption {
        private Long styleId;
        private String styleCode;
        private String styleName;
        /** 该订单该款总件数。 */
        private BigDecimal totalQty;
        /** 款式有效工序数。 */
        private Integer processCount;
        /** 是否已生成过二维码。 */
        private boolean hasQr;
        private String existQrNo;
        /** 该款式是否可生成。 */
        private boolean ready;
        private String reason;
    }
}