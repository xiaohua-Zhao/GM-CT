package com.chengtai.fashionmgmt.module.pu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/**
 * 采购订单实体，对应表 t_pu_order。
 * 状态：10 待评审 15 待重新评审 20 评审通过（采购中）30 部分到货 40 已到货 50 已入库 90 已关闭。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pu_order")
public class PuOrder extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "po_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门ID
    private String poNo; // 采购单号
    private Long orderId; // 关联订单ID
    private Long prodPlanId; // 关联生产计划ID
    private Integer sourceType; // 需求来源：1订单采购 2计划补料 3备货
    private Long supplierId; // 供应商ID
    private Integer poType; // 采购类型
    private String poDate; // 采购日期
    private String expectArriveDate; // 预计到货日期
    private BigDecimal qtyTotal; // 采购总数量
    private BigDecimal amount; // 采购金额
    private BigDecimal taxRate; // 税率
    private BigDecimal amountTax; // 价税合计
    private BigDecimal qtyReceived; // 累计到货数量
    private Integer status; // 采购状态
    private String stockInNo; // 最近入库单号
    private Long buyerId; // 采购员ID
    private String currency = "CNY"; // 币种
    private Long auditBy; // 实际评审人（审核人）
    private String auditTime; // 评审时间
    private Integer reviewMode; // 评审方式：1提交评审人评审 2本人直接评审通过
    private Long reviewerId; // 指定评审人ID（提交评审时必填）
    private String reviewSubmitTime; // 提交评审时间
    private String reviewReason; // 评审未通过原因
    private Integer arriveFinishMode; // 到货完成方式：1足额自动 2手动确认完成
    private String arriveFinishTime; // 到货完成时间
    private String remark; // 备注
}