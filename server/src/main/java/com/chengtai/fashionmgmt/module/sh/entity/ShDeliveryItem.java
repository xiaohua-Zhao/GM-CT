package com.chengtai.fashionmgmt.module.sh.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 成品发货明细。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sh_delivery_item")
public class ShDeliveryItem extends LogicEntity {
    @TableId(value = "delivery_item_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private Long deliveryId;
    private Long orderId;
    private Long orderItemId;
    private String styleCode;
    private String color;
    private String size;
    private BigDecimal qty;
    private String stockOutNo;
    private String remark;
}
