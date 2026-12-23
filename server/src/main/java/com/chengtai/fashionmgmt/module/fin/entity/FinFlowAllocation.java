package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 收付款与应收应付核销分摊明细，对应表 ct_gm.t_fin_flow_allocation。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_flow_allocation")
public class FinFlowAllocation extends LogicEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long actualFlowId; // 收款/付款流水ID
    private Long targetFlowId; // 被核销应收/应付流水ID
    private BigDecimal amount; // 本次核销金额（价税合计口径）
}