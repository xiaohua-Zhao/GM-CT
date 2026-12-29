package com.chengtai.fashionmgmt.module.ms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 其他事项实体，对应表 ct_gm.t_ms_order。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ms_order")
public class MsOrder extends BaseEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "ms_order_id", type = IdType.AUTO)
    private Long id;

    private String miscNo; // 其他事项单号
    private String title; // 事项名称/事由
    private Integer matterType; // 事项类型：1消防检查整改 2采购/设备采购计划 3年度固定消费 4风险/异常事项 5其他事项
    private Integer fixedExpense; // 是否年度固定消费 0否 1是
    private Integer recurCycle; // 重复周期 0不重复 1每年 2每半年 3每季度 4每月
    private Integer riskLevel; // 风险等级 0无 1低 2中 3高
    private String riskDesc; // 风险/异常说明
    private Integer orderType; // 兼容旧字段：细分类型
    private Integer refType; // 关联类型
    private String refNo; // 关联单号
    private Long unitId; // 往来单位
    private Long supplierId; // 供应商
    private Long applicantId; // 申请人
    private Long deptId; // 申请部门
    private String applyDate; // 申请日期
    private String contractNo; // 合同或发票号
    private BigDecimal amount; // 不含税金额
    private BigDecimal taxRate; // 税率
    private BigDecimal amountTax; // 价税合计
    private String payDatePlan; // 预计付款日期
    private String expectDate; // 预计完成日期
    private String finishDate; // 实际完成日期
    private String nextDueDate; // 下次到期日期
    private String certNo; // 证书或验收单号
    private String inspectionUnit; // 消防检查单位/上级检查部门
    private String inspectionDate; // 消防检查日期
    private String rectifyDeadline; // 消防整改期限
    private String hazardLocation; // 隐患地点/区域
    private Long rectifyOwnerId; // 整改责任人
    private Long rectifyDeptId; // 整改责任部门
    private Integer rectifyStatus; // 整改状态：0待整改 1整改中 2待验收 3已完成
    private String rectifyMeasure; // 整改要求/措施
    private String rectifyResult; // 整改完成情况/验收结果
    private Integer status; // 单据状态
    private Integer attachCount; // 附件数量
    private String remark; // 备注
    private Long createdBy; // 创建人ID

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private java.util.List<Long> viewerIds; // 可见人员ID集合，空表示所有有查看权限人员可见

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String viewerLabel; // 列表展示：可见范围

    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String reminderLabel; // 列表展示：到期/风险提醒
}
