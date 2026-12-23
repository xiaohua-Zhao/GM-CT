package com.chengtai.fashionmgmt.module.approval.service;

import com.chengtai.fashionmgmt.module.approval.entity.ApprovalNodeRecord;

import java.util.List;

/**
 * 审批节点记录存储适配器：屏蔽不同业务审批记录表（报账单/调度单）的差异，
 * 由各业务模块实现，供 ApprovalRuntimeService 统一驱动流转。
 */
public interface ApprovalNodeStore<R extends ApprovalNodeRecord> {
    /** 业务类型编码，与 t_sys_approval_flow.biz_type_code 对应。 */
    String bizTypeCode();

    R newRecord();

    /** 绑定业务单据ID（reimburse_id / transfer_id）。 */
    void bindBizId(R record, Long bizId);

    void insert(R record);

    /** 逻辑删除业务单据下全部审批节点记录（重新递交时保留历史追溯）。 */
    void deleteByBiz(Long bizId);

    List<R> listByBiz(Long bizId);

    R findPending(Long bizId, Integer seqNo);

    R findNextPending(Long bizId, Integer afterSeqNo);

    int markApproved(R record, Long actedBy, String actedByName, String actedAt, String opinion);

    int markRejected(R record, Long actedBy, String actedByName, String actedAt, String opinion);

    /** 将指定序号之后的待审批节点标记为已终止。 */
    int terminatePendingAfter(Long bizId, Integer afterSeqNo, String opinion);

    /** 将业务单据下全部待审批节点标记为已终止。 */
    int terminateAllPending(Long bizId, String opinion);

    /** 将待审批节点改派为指定人员（按人员节点）。 */
    int reassignPending(R record, Long staffId, String staffName);
}
