package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 报账单实体，对应表 ct_gm.t_fin_reimburse。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_reimburse")
public class FinReimburse extends LogicEntity implements com.chengtai.fashionmgmt.common.CompanyOwned {
    private Long companyId; // 所属公司ID
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String companyName; // 所属公司名称（非表字段）
    @TableId(value = "reimburse_id", type = IdType.AUTO)
    private Long id;

    private Long deptId;
    /** 审批流ID（旧固定流程历史单据为空） */
    private Long flowId;
    private String flowName;
    /** 当前审批节点顺序 */
    private Integer currentSeq;
    /** 当前审批节点名称 */
    private String currentNodeName;
    private String reimburseNo;
    private Integer reimburseType;
    private BigDecimal amount;
    private String fillDate;
    private String item;
    private String reason;
    private Long applicantId;
    private String applicantName;
    private Long supervisorId;
    private String supervisorName;
    private Integer status;
    private Integer rejectStage;
    private String rejectReason;
    private Long rejectBy;
    private String rejectTime;
    private String submitTime;
    private String supervisorAuditTime;
    private Long financeReviewerId;
    private String financeReviewerName;
    private String financeAuditTime;
    private Long reimbursedBy;
    private String reimbursedAt;
    private Integer payMethod;
    private Long accountId;
    private Long paymentFlowId;
    private Integer attachCount;
    private String remark;

    @TableField(exist = false)
    private List<FinReimburseRelation> relations = new ArrayList<>();

    @TableField(exist = false)
    private List<SysAttach> attachments = new ArrayList<>();

    @TableField(exist = false)
    private List<FinReimburseLog> logs = new ArrayList<>();

    /** 审批流节点记录（递交后按节点快照） */
    @TableField(exist = false)
    private List<FinReimburseApproval> approvals = new ArrayList<>();

    @TableField(exist = false)
    private String relationSummary;

    @TableField(exist = false)
    private Boolean canEdit;

    @TableField(exist = false)
    private Boolean canDelete;

    @TableField(exist = false)
    private Boolean canSubmit;

    @TableField(exist = false)
    private Boolean canApprove;

    @TableField(exist = false)
    private Boolean canReject;

    @TableField(exist = false)
    private Boolean canReimburse;

    /** 当前用户是否可改派当前审批节点（仅管理员、审批中且绑定审批流的单据） */
    @TableField(exist = false)
    private Boolean canReassign;

    /** 改派记录（详情回填） */
    @TableField(exist = false)
    private java.util.List<com.chengtai.fashionmgmt.module.approval.entity.SysApprovalReassignLog> reassignLogs = new java.util.ArrayList<>();

    @TableField(exist = false)
    private Boolean canViewAttachments;

    /** 已生成的付款流水单号，仅用于列表/详情展示与跳转流水明细。 */
    @TableField(exist = false)
    private String paymentFlowNo;

    /** 当前待审批节点指定的人员ID（按人员节点有值，按角色节点为空），供前端判断当前登录账号是否为审批人。 */
    @TableField(exist = false)
    private Long currentApproverId;

    /** 当前待审批节点的审批人显示名（人员姓名或角色名称）。 */
    @TableField(exist = false)
    private String currentApproverName;
}
