package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 生产小工序任务实体，对应表 ct_gm.t_pl_task_sub。
 * <p>
 * 一道工序阶段（裁剪/缝制/剪线/整烫/包装）下可以拆出多条小工序；
 * 报工落到小工序，只有该任务的全部小工序都做到计划量，这道工序的完成量才齐套推进。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_task_sub")
public class PlTaskSub extends LogicEntity {
    @TableId(value = "sub_id", type = IdType.AUTO)
    private Long id;

    private Long taskId; // 所属工序任务ID
    private Long prodPlanId; // 生产计划ID
    private Long styleProcessId; // 款式工序ID
    private Integer subSeq; // 同任务内小工序顺序
    private String subName; // 小工序名称
    private Integer processStage; // 工序阶段
    private BigDecimal qtyPlan; // 计划件数
    private BigDecimal qtyDone; // 累计完成件数
    private BigDecimal price; // 计件单价快照
    private Integer status; // 1待生产 2生产中 3已完成
    private String remark; // 备注
}
