package com.chengtai.fashionmgmt.module.pl.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.BaseEntity;
import com.chengtai.fashionmgmt.module.pl.dto.PlMaterialReqGroup;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

/** 生产计划实体，对应表 ct_gm.t_pl_prod_plan。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pl_prod_plan")
public class PlProdPlan extends BaseEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "prod_plan_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门
    private String prodPlanNo; // 生产计划单号
    private Long orderId; // 订单ID
    private BigDecimal prodQty; // 生产数量
    private Integer prodProcess; // 生产工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检
    private Integer quarter; // 季度：1~4，取公共基础信息 QUARTER 值集
    private String startDate; // 计划开工日期
    private String endDate; // 计划完工日期
    private Integer status; // 计划状态
    private Long plannerId; // 计划人或生产主管
    private Long releaseBy; // 下达人
    private String releaseTime; // 下达时间
    private String remark; // 备注
    private Integer rejectStage; // 驳回工序：1裁剪 2缝制 3剪线 4整烫 5包装 6质检
    private String rejectReason; // 驳回原因
    private Long rejectBy; // 驳回人
    private String rejectAt; // 驳回时间

    /**
     * 新增计划时选择的工序阶段（1裁剪 2缝制 3剪线 4整烫 5包装 6质检）。
     * 仅用于创建计划后生成对应工序任务，不落库。
     */
    @TableField(exist = false)
    private List<Integer> processStages;

    /** 新增计划时选定的订单明细ID，用于前端按款式生成工序和领料，不落库。 */
    @TableField(exist = false)
    private List<Long> orderItemIds;

    /** 新增计划时一并保存的工序清单，不落计划主表。 */
    @TableField(exist = false)
    private List<PlPlanProcess> processRows;

    /** 新增计划时一并保存的领料单，不落计划主表。 */
    @TableField(exist = false)
    private PlMaterialReqGroup materialReq;

    /** 列表展示用：关联订单号、客户单位（非表字段）。 */
    @TableField(exist = false)
    private String orderNo;
    @TableField(exist = false)
    private Long unitId;
    @TableField(exist = false)
    private String unitName;
}
