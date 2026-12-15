package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 报账单与订单/采购单/其他订单的多对多关系。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_reimburse_relation")
public class FinReimburseRelation extends LogicEntity {
    @TableId(value = "relation_id", type = IdType.AUTO)
    private Long id;

    private Long reimburseId;
    private Integer relatedType;
    private Long relatedId;
    private String relatedNo;
    private String relatedName;
}
