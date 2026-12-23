package com.chengtai.fashionmgmt.module.oc.dto;

import lombok.Data;

import java.math.BigDecimal;

/** 委外/受托 回货、交付及仓库联动动作请求。 */
@Data
public class OcActionRequest {
    /** 本次数量 */
    private BigDecimal qty;
    /** 业务日期 */
    private String date;
    /** 备注 */
    private String remark;
    /** 记录类型：委外 1发料 2回货 3补料；受托 1来料收货 2追加来料 3成品交付 4生产领料 */
    private Integer recordType;

    /** 仓库单据 */
    private String docLabel;
    private Long warehouseId;
    private Integer direction;
    private Integer bizType;
    private Integer itemType;
    private Long itemId;
    private String itemCode;
    private String itemName;
    private String color;
    private String size;
    private String unit;
    private BigDecimal price;
    /** 来料领用时的来料明细ID */
    private Long inMaterialId;
    private String materialCode;
    private String materialName;
}