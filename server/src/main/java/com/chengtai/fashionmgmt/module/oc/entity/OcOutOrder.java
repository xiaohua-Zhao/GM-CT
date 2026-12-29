package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 委外加工单，对应 ct_gm.t_oc_out_order。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_out_order")
public class OcOutOrder extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "out_order_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private String outNo;
    private Long orderId;
    private String orderNo;
    private Long prodPlanId;
    private Long supplierId;
    private Integer outType;
    private Integer processStage;
    private BigDecimal qtyOut;
    private BigDecimal price;
    private BigDecimal amount;
    private String sendDate;
    private String expectBackDate;
    private String backDate;
    private BigDecimal qtyBack;
    private Integer status;
    private String settleNo;
    private String remark;

    @TableField(exist = false)
    private String supplierName;
    @TableField(exist = false)
    private String supplierContact;
    @TableField(exist = false)
    private String supplierPhone;
    @TableField(exist = false)
    private String supplierAddress;
    @TableField(exist = false)
    private String styleName;
}