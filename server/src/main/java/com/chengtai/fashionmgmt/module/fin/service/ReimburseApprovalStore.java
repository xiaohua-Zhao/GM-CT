package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalNodeStore;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseApproval;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseApprovalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** 报账单审批节点记录存储适配器。 */
@Component
@RequiredArgsConstructor
public class ReimburseApprovalStore implements ApprovalNodeStore<FinReimburseApproval> {
    private final FinReimburseApprovalMapper mapper;

    @Override
    public String bizTypeCode() {
        return ApprovalBizTypes.REIMBURSE;
    }

    @Override
    public FinReimburseApproval newRecord() {
        return new FinReimburseApproval();
    }

    @Override
    public void bindBizId(FinReimburseApproval record, Long bizId) {
        record.setReimburseId(bizId);
    }

    @Override
    public void insert(FinReimburseApproval record) {
        mapper.insert(record);
    }

    @Override
    public void deleteByBiz(Long bizId) {
        mapper.delete(new QueryWrapper<FinReimburseApproval>().eq("reimburse_id", bizId));
    }

    @Override
    public List<FinReimburseApproval> listByBiz(Long bizId) {
        return mapper.selectList(new QueryWrapper<FinReimburseApproval>()
                .eq("reimburse_id", bizId).eq("is_del", 0)
                .orderByAsc("seq_no", "approval_id"));
    }

    @Override
    public FinReimburseApproval findPending(Long bizId, Integer seqNo) {
        if (bizId == null || seqNo == null) return null;
        return mapper.selectOne(new QueryWrapper<FinReimburseApproval>()
                .eq("reimburse_id", bizId)
                .eq("seq_no", seqNo)
                .eq("status", BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq("is_del", 0)
                .last("LIMIT 1"));
    }

    @Override
    public FinReimburseApproval findNextPending(Long bizId, Integer afterSeqNo) {
        return mapper.selectOne(new QueryWrapper<FinReimburseApproval>()
                .eq("reimburse_id", bizId).eq("is_del", 0)
                .eq("status", BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .gt("seq_no", afterSeqNo)
                .orderByAsc("seq_no").last("LIMIT 1"));
    }

    @Override
    public int markApproved(FinReimburseApproval record, Long actedBy, String actedByName, String actedAt, String opinion) {
        return updateNodeStatus(record, BizEnums.ApprovalNodeStatus.APPROVED.getCode(), actedBy, actedByName, actedAt, opinion);
    }

    @Override
    public int markRejected(FinReimburseApproval record, Long actedBy, String actedByName, String actedAt, String opinion) {
        return updateNodeStatus(record, BizEnums.ApprovalNodeStatus.REJECTED.getCode(), actedBy, actedByName, actedAt, opinion);
    }

    private int updateNodeStatus(FinReimburseApproval record, int status, Long actedBy, String actedByName,
                                 String actedAt, String opinion) {
        LambdaUpdateWrapper<FinReimburseApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburseApproval::getStatus, status)
                .set(FinReimburseApproval::getActedBy, actedBy)
                .set(FinReimburseApproval::getActedByName, actedByName)
                .set(FinReimburseApproval::getActedAt, actedAt)
                .set(FinReimburseApproval::getOpinion, opinion)
                .eq(FinReimburseApproval::getId, record.getId())
                .eq(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinReimburseApproval::getIsDel, 0);
        return mapper.update(null, update);
    }

    @Override
    public int terminatePendingAfter(Long bizId, Integer afterSeqNo, String opinion) {
        LambdaUpdateWrapper<FinReimburseApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.TERMINATED.getCode())
                .set(FinReimburseApproval::getOpinion, opinion)
                .eq(FinReimburseApproval::getReimburseId, bizId)
                .eq(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinReimburseApproval::getIsDel, 0)
                .gt(FinReimburseApproval::getSeqNo, afterSeqNo);
        return mapper.update(null, update);
    }

    @Override
    public int terminateAllPending(Long bizId, String opinion) {
        LambdaUpdateWrapper<FinReimburseApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.TERMINATED.getCode())
                .set(FinReimburseApproval::getOpinion, opinion)
                .eq(FinReimburseApproval::getReimburseId, bizId)
                .eq(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinReimburseApproval::getIsDel, 0);
        return mapper.update(null, update);
    }

    @Override
    public int reassignPending(FinReimburseApproval record, Long staffId, String staffName) {
        LambdaUpdateWrapper<FinReimburseApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinReimburseApproval::getAssignType, BizEnums.ApprovalAssignMode.STAFF.getCode())
                .set(FinReimburseApproval::getRoleId, null)
                .set(FinReimburseApproval::getRoleName, null)
                .set(FinReimburseApproval::getStaffId, staffId)
                .set(FinReimburseApproval::getStaffName, staffName)
                .eq(FinReimburseApproval::getId, record.getId())
                .eq(FinReimburseApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinReimburseApproval::getIsDel, 0);
        return mapper.update(null, update);
    }
}
