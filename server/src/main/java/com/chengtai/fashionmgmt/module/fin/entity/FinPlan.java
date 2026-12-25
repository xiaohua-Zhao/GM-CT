package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 收付款计划，对应 t_fin_plan。计划只描述应收/应付安排，不直接代表实际收付款。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_plan")
public class FinPlan extends BaseEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "fin_plan_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String planNo;
    private Integer direction;
    private Integer sourceType;
    private Long sourceId;
    private String sourceNo;
    private Integer partnerType;
    private Long partnerId;
    private String partnerCode;
    private String partnerName;
    private String partnerPhone;
    private Integer seqNo;
    private Integer nodeType;
    private BigDecimal ratio;
    private String planDate;
    private BigDecimal planAmount;
    /** 财务流水确认后回写，业务详情不得直接修改。 */
    private BigDecimal paidAmount;
    /** 财务流水确认后回写，业务详情不得直接修改。 */
    private String paidDate;
    /** 财务流水确认后回写，业务详情不得直接修改。 */
    private Integer status;
    private String remark;
}