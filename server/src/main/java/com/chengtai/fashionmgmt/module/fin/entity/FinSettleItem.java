package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 结算单明细实体，对应表 ct_gm.t_fin_settle_item。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_settle_item")
public class FinSettleItem extends LogicEntity {
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long id;

    private Long finSettleId; // 结算单ID
    private Long deptId; // 归属部门
    private Integer seqNo; // 行号
    private String batchNo; // 缸号/批号
    private String itemName; // 品名
    private String styleNo; // 款号
    private String colorName; // 颜色/色号
    private String spec; // 规格
    private BigDecimal qty; // 数量/匹数
    private String unit; // 单位 kg/个/套/米
    private BigDecimal grossWeight; // 毛坯重量kg（布料计价重量）
    private BigDecimal netWeight; // 光坯重量kg
    private BigDecimal price; // 单价
    private BigDecimal amount; // 金额 = 计价数量 × 单价
    private BigDecimal freightAmount; // 运费（摊进明细随货款付）
    private BigDecimal diffAmount; // 差异金额
    private Long finFlowId; // 关联的系统内应收/应付流水ID
    private Integer isFree; // 是否免单 0否 1是
    private String remark; // 备注
}
