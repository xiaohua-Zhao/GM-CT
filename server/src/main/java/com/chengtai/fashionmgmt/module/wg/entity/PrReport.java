package com.chengtai.fashionmgmt.module.wg.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

/** 报工流水实体，对应表 ct_gm.t_pr_report。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_pr_report")
public class PrReport extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "report_id", type = IdType.AUTO)
    private Long id;

    private Long deptId; // 归属部门
    private String reportNo; // 报工批次号
    private Integer seqNo; // 行号
    private Long prodPlanId; // 生产计划
    private Long taskId; // 工序任务
    private Long subId; // 小工序任务（历史字段，新报工不再写入）
    private Long planProcessId; // 计划工序 ID（t_pl_plan_process），计划报工写入
    private Long qrId; // 扫码计件二维码ID（t_pl_qr_code）
    private Long qrProcessId; // 二维码工序进度ID（t_pl_qr_process）
    private Long orderId; // 订单
    private Long styleId; // 款式ID
    private Long styleProcessId; // 款式工序ID（t_sys_style_process）
    private Integer packNo; // 第几包（扫码报工固定分包量）
    private Integer processStage; // 工序
    private Long leaderId; // 提交组长
    private Long staffId; // 工人
    private String workDate; // 报工日期
    private BigDecimal qty; // 完成件数
    private BigDecimal qtyReject; // 不合格件数
    private Long qcRecordId; // 质检记录ID
    private BigDecimal price; // 单件工价
    private BigDecimal amount; // 计件金额
    private Integer status; // 审批状态
    private Long auditorId; // 财务审批人
    private String auditTime; // 审批时间
    private String remark; // 备注
}
