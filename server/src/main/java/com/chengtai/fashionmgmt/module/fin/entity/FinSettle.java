package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/** 结算管理实体，对应表 ct_gm.t_fin_settle。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_settle")
public class FinSettle extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "fin_settle_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门
    private String settleNo; // 结算单号
    private Integer settleType; // 结算类型
    private Integer partnerType; // 往来类型
    private Long partnerId; // 往来对象ID
    private String partnerName; // 往来对象名称
    private String periodStart; // 结算起日
    private String periodEnd; // 结算止日
    private Integer flowCnt; // 汇总笔数
    private BigDecimal amountTotal; // 结算合计
    private BigDecimal discountAmount; // 折让金额
    private BigDecimal settleAmount; // 结算金额
    private BigDecimal paidAmount; // 已收付金额
    private String settleDate; // 结算日期
    private Integer status; // 状态
    private Long confirmBy; // 确认人
    private String confirmTime; // 确认时间
    private Integer sourceType; // 结算来源 1系统明细合并 2对账单导入 3手工新建
    private Integer creditDays; // 账期天数快照
    private String payDueDate; // 本单到期日
    private String confirmEvidence; // 确认凭据
    private String sourceFile; // 原始对账单文件名
    private Long adjustFromId; // 调整自哪张结算单
    private BigDecimal taxRate; // 综合税率
    private BigDecimal taxAmount; // 税额合计
    private String remark; // 备注
}
