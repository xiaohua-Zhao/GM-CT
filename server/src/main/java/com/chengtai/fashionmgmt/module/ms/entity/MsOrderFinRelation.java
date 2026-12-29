package com.chengtai.fashionmgmt.module.ms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 其他事项与财务单据关联关系，对应 ct_gm.t_ms_order_fin_relation。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_ms_order_fin_relation")
public class MsOrderFinRelation extends LogicEntity {
    @TableId(value = "relation_id", type = IdType.AUTO)
    private Long id;
    private Long msOrderId;
    private Integer targetType; // 1报账单 2应收单 3应付单
    private Long targetId;
    private String targetNo;
    private String targetName;
    private BigDecimal targetAmount;
}