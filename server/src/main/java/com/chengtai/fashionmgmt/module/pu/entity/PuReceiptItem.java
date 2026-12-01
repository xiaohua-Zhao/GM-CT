package com.chengtai.fashionmgmt.module.pu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 采购到货明细。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pu_receipt_item")
public class PuReceiptItem extends LogicEntity {
    @TableId(value = "receipt_item_id", type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private Long receiptId;
    private Long poItemId;
    private Long materialId;
    private BigDecimal qty;
    private BigDecimal qtyPass;
    private BigDecimal qtyReject;
    private BigDecimal price;
    private BigDecimal amount;
    private String batchNo;
    private String remark;
}
