package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 发票与应收应付流水关联（多行合并开票时记录每行分摊金额），对应表 ct_gm.t_fin_invoice_flow。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_invoice_flow")
public class FinInvoiceFlow extends LogicEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long invoiceId; // 发票ID
    private Long finFlowId; // 应收/应付流水ID
    private BigDecimal amount; // 本单分摊开票金额（价税合计）
}
