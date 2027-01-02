package com.chengtai.fashionmgmt.module.od.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/**
 * 订单实体，对应表 t_od_order。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_od_order")
public class OdOrder extends BaseEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "order_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门ID
    private String orderNo; // 订单号
    private Integer orderType; // 订单类型
    private Long unitId; // 客户单位ID
    private Long salesmanId; // 业务员ID
    private String orderDate; // 订单日期
    private String startDate; // 开始日期
    private String deliveryDatePlan; // 预计交付日期
    private String deliveryDateAct; // 实际交付日期
    private String currency; // 币种
    private BigDecimal qtyTotal; // 订单总数量
    private BigDecimal amountTotal; // 订单金额
    private BigDecimal taxRate; // 税率
    private BigDecimal amountTax; // 价税合计
    private BigDecimal costPlan; // 预计成本
    private BigDecimal costAct; // 实际成本
    private BigDecimal depositAmount; // 已收定金
    private String payDatePlan; // 预计首款日期
    private Integer isProducible; // 是否允许生产
    private String releaseTime; // 放行时间
    private Integer status; // 订单状态
    private Integer delayDays; // 逾期天数
    private String remark; // 备注
    private Integer reviewResult; // 评审结论 0未评审 1可做 2不可做
    private Long reviewBy; // 评审人
    private String reviewTime; // 评审时间
    private Integer closeReasonType; // 关闭原因类型
    private String closeReason; // 关闭原因说明
    private Long closeBy; // 关闭人
    private String closeTime; // 关闭时间
    private String auditRemark; // 审核备注

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String unitCode; // 客户编码

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String unitName; // 客户名称

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String salesmanName; // 业务员姓名

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String orderName; // 订单名称（合同号/备注）

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.math.BigDecimal grossProfit; // 毛利额，实时计算

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.math.BigDecimal grossMarginRate; // 毛利率，实时计算

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.math.BigDecimal materialCost; // 物料成本，实时计算

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.math.BigDecimal laborCost; // 用工成本，实时计算

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private Boolean editable; // 是否允许编辑

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private BigDecimal issuedQty; // 当前生产工序已下发数量（按订单+工序汇总）

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private BigDecimal remainingQty; // 当前生产工序剩余可下发数量
}
