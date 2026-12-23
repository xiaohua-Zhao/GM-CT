package com.chengtai.fashionmgmt.module.approval.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 审批任务改派记录，对应 ct_gm.t_sys_approval_reassign_log。 */
@Data
@TableName("ct_gm.t_sys_approval_reassign_log")
public class SysApprovalReassignLog {
    @TableId(value = "log_id", type = IdType.AUTO)
    private Long id;
    /** 业务类型编码（REIMBURSE / PUBLIC_ACCOUNT 等） */
    private String bizTypeCode;
    /** 业务单据ID */
    private Long bizId;
    /** 改派时的节点名称快照 */
    private String nodeName;
    /** 原审批人展示（人员姓名或角色名称） */
    private String oldApprover;
    /** 新审批人ID */
    private Long newStaffId;
    /** 新审批人姓名快照 */
    private String newStaffName;
    /** 操作管理员ID */
    private Long operatorId;
    /** 操作管理员姓名 */
    private String operatorName;
    /** 改派原因/备注 */
    private String remark;
    private LocalDateTime createdAt;
}
