package com.chengtai.fashionmgmt.module.oc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 受托加工工序及单价，对应 ct_gm.t_oc_in_process。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_oc_in_process")
public class OcInProcess extends LogicEntity {
    @TableId(value = "in_process_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    private Long inOrderId;
    private Integer seqNo;
    private String processName;
    private BigDecimal qty;
    private BigDecimal price;
    private BigDecimal amount;
    private String remark;
}