package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 收付款计划与应收/应付流水的多对多关联。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_plan_flow_relation")
public class FinPlanFlowRelation extends LogicEntity {
    @TableId(value = "relation_id", type = IdType.AUTO)
    private Long id;
    private Long finPlanId;
    private Long finFlowId;
    private BigDecimal allocatedAmount;
}