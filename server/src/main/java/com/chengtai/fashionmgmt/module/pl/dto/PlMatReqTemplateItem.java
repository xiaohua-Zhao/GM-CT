package com.chengtai.fashionmgmt.module.pl.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 领料单明细模板行：按订单款式用料自动带出，供新建领料时回填。
 * <p>
 * 申请数量 = 单耗 × 订单明细数量 × (1 + 损耗率)，在 SQL 中计算好后返回。
 */
@Data
public class PlMatReqTemplateItem {
    private Long materialId;     // 材料ID
    private String materialCode; // 材料编码
    private String materialName; // 材料名称
    private Integer isMain;      // 是否主料 1是 0否
    private BigDecimal price;    // 标准单价
    private String part;         // 使用部位
    private String color;        // 颜色（来自订单明细）
    private String size;         // 尺码（来自订单明细）
    private String unit;         // 单位
    private BigDecimal unitConsume; // 单耗
    private BigDecimal lossRate;    // 损耗率
    private Integer processStage;   // 工序类型
    private BigDecimal applyQty;    // 申请数量（已含损耗）
    private Long orderItemId;    // 订单明细ID
    private Long styleId;        // 款式ID
    private String styleCode;    // 款号
}
