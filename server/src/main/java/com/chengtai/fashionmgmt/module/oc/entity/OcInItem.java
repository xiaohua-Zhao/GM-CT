package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 受托加工成品明细，对应 ct_gm.t_oc_in_item。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_in_item")
public class OcInItem extends LogicEntity {
    @TableId(value = "in_item_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private Long inOrderId;
    private Long styleId;
    private String itemName;
    private String color;
    private String size;
    private String processScope;
    private BigDecimal qty;
    private BigDecimal price;
    private BigDecimal amount;
    private String remark;

    @TableField(exist = false)
    private String styleName;
}