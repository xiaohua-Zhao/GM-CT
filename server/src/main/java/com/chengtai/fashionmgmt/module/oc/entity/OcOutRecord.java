package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 委外收发记录，对应 ct_gm.t_oc_out_record。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_out_record")
public class OcOutRecord extends LogicEntity {
    @TableId(value = "out_record_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private Long outOrderId;
    private Integer recordType;
    private String recordDate;
    private BigDecimal qty;
    private Long warehouseId;
    private String remark;

    @TableField(exist = false)
    private String warehouseName;
}