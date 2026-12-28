package com.chengtai.fashionmgmt.module.od.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 订单跟踪聚合视图：采购到货、委外加工、生产计划三条线分开统计并统一预警。 */
@Data
public class OrderTrackingVO {

    private OrderInfo order;
    private PurchaseSummary purchase;
    private OutsourcingSummary outsourcing;
    private ProductionSummary production;
    private List<AlertItem> alerts = new ArrayList<>();
    private String refreshedAt;

    @Data
    public static class OrderInfo {
        private Long id;
        private String orderNo;
        private Integer status;
        private String unitName;
        private BigDecimal qtyTotal;
        private String deliveryDatePlan;
        private Integer delayDays;
    }

    @Data
    public static class PurchaseSummary {
        private int poCount;
        private int activeCount;
        private int arrivedCount;
        private int partialCount;
        private int pendingCount;
        private int closedCount;
        private int overdueCount;
        private BigDecimal qtyTotal = BigDecimal.ZERO;
        private BigDecimal qtyReceived = BigDecimal.ZERO;
        private BigDecimal receivedRate = BigDecimal.ZERO;
        private List<PurchaseItem> items = new ArrayList<>();
    }

    @Data
    public static class PurchaseItem {
        private Long id;
        private String poNo;
        private String supplierName;
        private Long supplierId;
        private BigDecimal qtyTotal = BigDecimal.ZERO;
        private BigDecimal qtyReceived = BigDecimal.ZERO;
        private BigDecimal receivedRate = BigDecimal.ZERO;
        private String expectArriveDate;
        private Integer status;
        private boolean overdue;
        private long overdueDays;
        private boolean closed;
    }

    @Data
    public static class OutsourcingSummary {
        private int outCount;
        private int activeCount;
        private int completedCount;
        private int processingCount;
        private int cancelledCount;
        private int overdueCount;
        private BigDecimal qtyOut = BigDecimal.ZERO;
        private BigDecimal qtyBack = BigDecimal.ZERO;
        private BigDecimal backRate = BigDecimal.ZERO;
        private List<OutsourcingItem> items = new ArrayList<>();
    }

    @Data
    public static class OutsourcingItem {
        private Long id;
        private String outNo;
        private String supplierName;
        private String styleName;
        private String processStageName;
        private BigDecimal qtyOut = BigDecimal.ZERO;
        private BigDecimal qtyBack = BigDecimal.ZERO;
        private BigDecimal backRate = BigDecimal.ZERO;
        private String expectBackDate;
        private Integer status;
        private boolean overdue;
        private long overdueDays;
        private boolean closed;
    }

    @Data
    public static class ProductionSummary {
        private int planCount;
        private int planDoneCount;
        private int overdueCount;
        private int cancelledCount;
        private BigDecimal qtyTotal = BigDecimal.ZERO;
        private BigDecimal qtyPlanned = BigDecimal.ZERO;
        private BigDecimal qtyDone = BigDecimal.ZERO;
        private BigDecimal rate = BigDecimal.ZERO;
        private List<ProductionItem> items = new ArrayList<>();
    }

    @Data
    public static class ProductionItem {
        private Long id;
        private String prodPlanNo;
        private String prodProcessName;
        private BigDecimal prodQty = BigDecimal.ZERO;
        private BigDecimal qtyDone = BigDecimal.ZERO;
        private BigDecimal rate = BigDecimal.ZERO;
        private String startDate;
        private String endDate;
        private Integer status;
        private boolean overdue;
        private long overdueDays;
        private boolean closed;
    }

    @Data
    public static class AlertItem {
        private String type;
        private String sourceNo;
        private Long sourceId;
        private String message;
    }
}