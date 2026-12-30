package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 生产计划工序实体，对应表 ct_gm.t_pl_plan_process。
 * <p>
 * 一个生产计划只走一道大工序（裁剪/缝制/剪线/整烫/包装/质检），
 * 该大工序下可以有多条具体工序（例如缝制下拆上领缝合、上袖缝合、侧缝合缝）。
 * 工人报工只能落在这些工序上，计划进度也按这些工序汇总。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_plan_process")
public class PlPlanProcess extends LogicEntity {
    @TableId(value = "plan_process_id", type = IdType.AUTO)
    private Long id;

    private Long prodPlanId; // 生产计划ID
    private Long orderId; // 订单ID（冗余）
    private Long orderItemId; // 订单明细ID
    private Integer processStage; // 所属大工序 1裁剪2缝制3剪线4整烫5包装6质检
    private Integer seqNo; // 工序顺序
    private Long processId; // 工序字典ID
    private Long styleProcessId; // 款式工序ID
    private String processName; // 工序名称
    private String processDesc; // 工序说明快照
    private BigDecimal qtyPlan; // 计划件数
    private BigDecimal qtyDone; // 完成件数
    private BigDecimal price; // 计件单价
    private Integer status; // 1待生产2生产中3已完成4已驳回
    private String rejectReason; // 驳回原因
    private String rejectAt; // 驳回时间
    private String remark; // 备注

    @TableField(exist = false)
    private String styleCode; // 订单明细款号快照（查询展示用）
}
