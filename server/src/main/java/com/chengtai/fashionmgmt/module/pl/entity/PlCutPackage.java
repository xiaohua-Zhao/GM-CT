package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 裁片包实体，对应表 ct_gm.t_pl_cut_package。
 * <p>
 * 裁剪工人在报工页录入「规格 + 件数」保存时同步生成，一行为一个包；
 * 包是后续领料与工序计件的流转单位，可拆分（拆分后原包作废、生成多个新包）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_cut_package")
public class PlCutPackage extends BaseEntity {
    @TableId(value = "package_id", type = IdType.AUTO)
    private Long id;

    private String packageNo; // 包号 如 PKG20261216001
    private Long reportId; // 来源报工ID
    private Long prodPlanId; // 生产计划ID
    private Long planProcessId; // 工序ID
    private Long orderId; // 订单ID
    private String orderNo; // 订单号快照
    private String styleCode; // 款号快照
    private String styleName; // 款名快照
    private Long deptId; // 生产部ID
    private Long cutterId; // 裁床人ID（工资归属人）
    private String cutterName; // 裁床人姓名
    private String partName; // 部位
    private String sizeCode; // 规格
    private String sizeName; // 规格名称
    private BigDecimal qty; // 件数
    private String color; // 颜色
    private String fabric; // 面料
    private LocalDate workDate; // 裁剪日期
    private String bedNo; // 床号
    private Integer status; // 1待领用 2已领用 3已完工 4已作废
    private String parentNo; // 拆分来源包号
    private Integer splitFlag; // 是否被拆分过 0否 1是
    private Long issueBy; // 领用人
    private String issueName; // 领用人姓名
    private LocalDateTime issueTime; // 领用时间
    private BigDecimal issueQty; // 实领件数
    private BigDecimal shortQty; // 短少件数
    private Long finishBy; // 完工人
    private LocalDateTime finishTime; // 完工时间
    private String qrUrl; // 二维码内容快照
    private String remark; // 备注
    private Long createdBy; // 录入人
}