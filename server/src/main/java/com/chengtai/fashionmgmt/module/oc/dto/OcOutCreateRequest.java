package com.chengtai.fashionmgmt.module.oc.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 委外加工单新增请求。 */
@Data
public class OcOutCreateRequest {
    private Long deptId;
    private Long supplierId;
    private Long orderId;
    private String orderNo;
    private Integer outType;
    private Integer processStage;
    private String sendDate;
    private String expectBackDate;
    private String remark;
    private List<Item> items;
    private List<Material> materials;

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
        private BigDecimal qtyOut;
        private BigDecimal lossRate;
        private String remark;
    }
}