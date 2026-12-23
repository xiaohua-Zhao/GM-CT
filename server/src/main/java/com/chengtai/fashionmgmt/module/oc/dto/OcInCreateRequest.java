package com.chengtai.fashionmgmt.module.oc.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 受托加工单新增请求。 */
@Data
public class OcInCreateRequest {
    private Long deptId;
    private Long unitId;
    private Long orderId;
    private String clientNo;
    private Long styleId;
    private String styleName;
    private Integer materialSource;
    private String receiveDate;
    private String deliverDatePlan;
    private String remark;
    private List<Item> items;
    private List<Material> materials;
    private List<Process> processes;

    @Data
    public static class Item {
        private Long styleId;
        private String itemName;
        private String color;
        private String size;
        private String processScope;
        private BigDecimal qty;
        private BigDecimal price;
        private String remark;
    }

    @Data
    public static class Material {
        private Long materialId;
        private String materialCode;
        private String materialName;
        private String spec;
        private String unit;
        private BigDecimal qtyReceived;
        private BigDecimal quotaUse;
        private BigDecimal lossRate;
        private String remark;
    }

    @Data
    public static class Process {
        private String processName;
        private BigDecimal qty;
        private BigDecimal price;
        private String remark;
    }
}