package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 二维码扫码计件记录，对应 ct_gm.t_pl_qr_scan。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_qr_scan")
public class PlQrScan extends BaseEntity {
    @TableId(value = "scan_id", type = IdType.AUTO)
    private Long id;

    private Long qrId; // 二维码ID
    private Long qrProcessId; // 工序进度ID
    private Long reportId; // 关联报工ID
    private Long staffId; // 报工人
    private String staffName; // 报工人姓名快照
    private Long deptId; // 部门ID
    private String workDate; // 报工日期
    private BigDecimal qty; // 件数
    private Integer packNo; // 第几包（手动扣减为0）
    private Integer source; // 1扫码 2手动扣减
    private Integer status; // 1有效 2已撤销
    private Long revokedBy; // 撤销人
    private java.time.LocalDateTime revokedAt; // 撤销时间
    private String remark; // 备注
    private Long createdBy; // 录入人
}