package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 受托加工单，对应 ct_gm.t_oc_in_order。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_in_order")
public class OcInOrder extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "in_order_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private String inNo;
    private Long orderId;
    private String clientNo;
    private Long unitId;
    private Long styleId;
    private String styleName;
    private BigDecimal qtyIn;
    private BigDecimal qtyDelivered;
    private BigDecimal price;
    private BigDecimal amount;
    private Integer materialSource;
    private String receiveDate;
    private String deliverDatePlan;
    private String deliverDateAct;
    private Integer status;
    private String settleNo;
    private String remark;

    @TableField(exist = false)
    private String unitName;
    @TableField(exist = false)
    private String unitContact;
    @TableField(exist = false)
    private String unitPhone;
    @TableField(exist = false)
    private String unitAddress;
    @TableField(exist = false)
    private BigDecimal materialQty; // 客户来料累计收到数量（列表展示）
    @TableField(exist = false)
    private String processSummary; // 款式的加工范围汇总（列表展示）
}