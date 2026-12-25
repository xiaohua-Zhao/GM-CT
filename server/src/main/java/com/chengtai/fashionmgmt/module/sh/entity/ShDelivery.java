package com.chengtai.fashionmgmt.module.sh.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 成品发货单。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_sh_delivery")
public class ShDelivery extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "delivery_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String deliveryNo;
    private Long orderId;
    private Long unitId;
    private BigDecimal qty;
    private String stockOutNo;
    private Integer status = 1;
    private Integer transportType = 1;
    private String logisticsCompany;
    private String trackingNo;
    private String plateNo;
    private String driverName;
    private String driverPhone;
    private String deliveryDate;
    private Integer signStatus = 0;
    private String signDate;
    private String remark;
}
