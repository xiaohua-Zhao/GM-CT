package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 受托客户来料明细，对应 ct_gm.t_oc_in_material。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_in_material")
public class OcInMaterial extends LogicEntity {
    @TableId(value = "in_material_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private Long inOrderId;
    private Long materialId;
    private String materialCode;
    private String materialName;
    private String spec;
    private String unit;
    private BigDecimal qtyReceived;
    private BigDecimal quotaUse;
    private BigDecimal lossRate;
    private BigDecimal qtyUsed;
    private String remark;
}