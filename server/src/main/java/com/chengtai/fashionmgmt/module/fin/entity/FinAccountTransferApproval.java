package com.chengtai.fashionmgmt.module.fin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.chengtai.fashionmgmt.common.LogicEntity;
import com.chengtai.fashionmgmt.module.approval.entity.ApprovalNodeRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 公共账户调度单审批节点记录，递交时按审批流节点快照生成，对应 ct_gm.t_fin_account_transfer_approval。 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ct_gm.t_fin_account_transfer_approval")
public class FinAccountTransferApproval extends LogicEntity implements ApprovalNodeRecord {
    @TableId(value = "approval_id", type = IdType.AUTO)
    private Long id;

    private Long transferId;
    private Long flowId;
    /** 审批流节点ID快照 */
    private Long nodeId;
    private Integer seqNo;
    private String nodeName;
    /** 节点类型：1按角色 2按人员 */
    private Integer assignType;
    private Long roleId;
    private String roleName;
    private Long staffId;
    private String staffName;
    /** 0待审批 1已通过 2已驳回 */
    private Integer status;
    private Long actedBy;
    private String actedByName;
    private String actedAt;
    private String opinion;
}
