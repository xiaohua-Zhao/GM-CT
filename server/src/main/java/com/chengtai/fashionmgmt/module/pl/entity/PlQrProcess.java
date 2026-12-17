package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 二维码工序进度，对应 ct_gm.t_pl_qr_process。每道款式工序一行。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_qr_process")
public class PlQrProcess extends BaseEntity {
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long qrId; // 二维码ID
    private Long styleProcessId; // 款式工序ID
    private Long processId; // 基础工序ID
    private String processName; // 工序名快照
    private Integer processStage; // 大工序 1裁剪 2车缝 3锁钉 4整烫 5包装 6质检
    private Integer seqNo; // 款式工序顺序
    private BigDecimal piecePrice; // 计件单价快照
    private BigDecimal qtyPlan; // 计划件数
    private BigDecimal qtyDone; // 已做件数
    private Integer packDone; // 已做包数
    private Integer status; // 0未开始 1进行中 2已完成
}