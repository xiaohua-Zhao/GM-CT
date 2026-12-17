package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 扫码计件二维码主表，对应 ct_gm.t_pl_qr_code。一个订单 + 一个款式一条。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_qr_code")
public class PlQrCode extends BaseEntity {
    @TableId(value = "qr_id", type = IdType.AUTO)
    private Long id;

    private String qrNo; // 二维码编号 QR+日期+流水
    private Long orderId; // 订单ID
    private String orderNo; // 订单号快照
    private Long styleId; // 款式ID
    private String styleCode; // 款号快照
    private String styleName; // 款名快照
    private BigDecimal totalQty; // 该订单该款总件数
    private BigDecimal packQty; // 分包量（每包件数）
    private Integer packTotal; // 总包数
    private BigDecimal lastPackQty; // 最后一包件数
    private String qrUrl; // 二维码内容快照
    private Integer status; // 1未开始 2生产中 3已完成 4已作废
    private String remark; // 备注
    private Long createdBy; // 生成人
}