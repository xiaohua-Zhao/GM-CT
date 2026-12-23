package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 委外送料明细，对应 ct_gm.t_oc_out_material。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_out_material")
public class OcOutMaterial extends LogicEntity {
    @TableId(value = "out_material_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private Long outOrderId;
    private Long materialId;
    private String materialCode;
    private String materialName;
    private String spec;
    private String unit;
    private BigDecimal qtyOut;
    private BigDecimal lossRate;
    private BigDecimal qtyReturn;
    private String remark;
}