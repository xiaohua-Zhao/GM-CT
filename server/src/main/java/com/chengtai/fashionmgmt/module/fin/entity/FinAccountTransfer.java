package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 公司内部账户资金调度单，对应表 ct_gm.t_fin_account_transfer。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_account_transfer")
public class FinAccountTransfer extends LogicEntity {
    @TableId(value = "transfer_id", type = IdType.AUTO)
    private Long id;
    private String transferNo; // 调度单号
    private Long sourceAccountId; // 调出账户ID
    private Long targetAccountId; // 调入账户ID
    private BigDecimal amount; // 调度金额
    private String transferDate; // 调度日期
    private Long applicantId; // 申请人ID
    private String applicantName; // 申请人姓名快照
    private Long targetManagerId; // 调入账户管理人员快照
    private String reason; // 调度原因
    /** 审批流ID 关联 t_sys_approval_flow.flow_id */
    private Long flowId;
    /** 审批流名称快照 */
    private String flowName;
    /** 当前审批节点序号 */
    private Integer currentSeq;
    /** 当前审批节点名称 */
    private String currentNodeName;
    /** 提交审批时间 */
    private String submitTime;
    private String rejectReason; // 驳回原因
    private Long rejectBy; // 驳回人ID
    private String rejectTime; // 驳回时间
    /** 调度状态：0审批中 1已完成 2已驳回 3已取消 */
    private Integer status = 0;
    private Long auditBy; // 终审通过人ID
    private String auditAt; // 终审通过时间
    private String auditRemark; // 审核说明
    private Long outFlowId; // 调出流水ID
    private Long inFlowId; // 调入流水ID

    @TableField(exist = false)
    private String sourceAccountName; // 调出账户名称
    @TableField(exist = false)
    private String targetAccountName; // 调入账户名称
    @TableField(exist = false)
    private String outFlowNo; // 调出流水单号
    @TableField(exist = false)
    private String inFlowNo; // 调入流水单号
    @TableField(exist = false)
    private List<FinAccountTransferApproval> approvals = new ArrayList<>(); // 审批节点进度
    @TableField(exist = false)
    private Boolean canApprove; // 当前用户是否可审批通过
    @TableField(exist = false)
    private Boolean canReject; // 当前用户是否可驳回
    @TableField(exist = false)
    private Boolean canCancel; // 当前用户是否可撤回
    @TableField(exist = false)
    private Boolean canResubmit; // 当前用户是否可重新申请
    @TableField(exist = false)
    private Boolean canReassign; // 当前用户是否可改派当前审批节点（仅管理员）
    @TableField(exist = false)
    private java.util.List<com.chengtai.fashionmgmt.module.approval.entity.SysApprovalReassignLog> reassignLogs = new java.util.ArrayList<>(); // 改派记录（详情回填）
    @TableField(exist = false)
    private Long currentApproverId; // 当前节点指定人员ID（按人员节点）
    @TableField(exist = false)
    private String currentApproverName; // 当前节点审批人展示名称（人员或角色）
}
