package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalNodeStore;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransferApproval;
import com.chengtai.fashionmgmt.module.fin.mapper.FinAccountTransferApprovalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** 公共账户调度单审批节点记录存储适配器。 */
@Component
@RequiredArgsConstructor
public class TransferApprovalStore implements ApprovalNodeStore<FinAccountTransferApproval> {
    private final FinAccountTransferApprovalMapper mapper;

    @Override
    public String bizTypeCode() {
        return ApprovalBizTypes.PUBLIC_ACCOUNT;
    }

    @Override
    public FinAccountTransferApproval newRecord() {
        return new FinAccountTransferApproval();
    }

    @Override
    public void bindBizId(FinAccountTransferApproval record, Long bizId) {
        record.setTransferId(bizId);
    }

    @Override
    public void insert(FinAccountTransferApproval record) {
        mapper.insert(record);
    }

    @Override
    public void deleteByBiz(Long bizId) {
        mapper.delete(new QueryWrapper<FinAccountTransferApproval>().eq("transfer_id", bizId));
    }

    @Override
    public List<FinAccountTransferApproval> listByBiz(Long bizId) {
        return mapper.selectList(new QueryWrapper<FinAccountTransferApproval>()
                .eq("transfer_id", bizId).eq("is_del", 0)
                .orderByAsc("seq_no", "approval_id"));
    }

    @Override
    public FinAccountTransferApproval findPending(Long bizId, Integer seqNo) {
        if (bizId == null || seqNo == null) return null;
        return mapper.selectOne(new QueryWrapper<FinAccountTransferApproval>()
                .eq("transfer_id", bizId)
                .eq("seq_no", seqNo)
                .eq("status", BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq("is_del", 0)
                .last("LIMIT 1"));
    }

    @Override
    public FinAccountTransferApproval findNextPending(Long bizId, Integer afterSeqNo) {
        return mapper.selectOne(new QueryWrapper<FinAccountTransferApproval>()
                .eq("transfer_id", bizId).eq("is_del", 0)
                .eq("status", BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .gt("seq_no", afterSeqNo)
                .orderByAsc("seq_no").last("LIMIT 1"));
    }

    @Override
    public int markApproved(FinAccountTransferApproval record, Long actedBy, String actedByName, String actedAt, String opinion) {
        return updateNodeStatus(record, BizEnums.ApprovalNodeStatus.APPROVED.getCode(), actedBy, actedByName, actedAt, opinion);
    }

    @Override
    public int markRejected(FinAccountTransferApproval record, Long actedBy, String actedByName, String actedAt, String opinion) {
        return updateNodeStatus(record, BizEnums.ApprovalNodeStatus.REJECTED.getCode(), actedBy, actedByName, actedAt, opinion);
    }

    private int updateNodeStatus(FinAccountTransferApproval record, int status, Long actedBy, String actedByName,
                                 String actedAt, String opinion) {
        LambdaUpdateWrapper<FinAccountTransferApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransferApproval::getStatus, status)
                .set(FinAccountTransferApproval::getActedBy, actedBy)
                .set(FinAccountTransferApproval::getActedByName, actedByName)
                .set(FinAccountTransferApproval::getActedAt, actedAt)
                .set(FinAccountTransferApproval::getOpinion, opinion)
                .eq(FinAccountTransferApproval::getId, record.getId())
                .eq(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinAccountTransferApproval::getIsDel, 0);
        return mapper.update(null, update);
    }

    @Override
    public int terminatePendingAfter(Long bizId, Integer afterSeqNo, String opinion) {
        LambdaUpdateWrapper<FinAccountTransferApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.TERMINATED.getCode())
                .set(FinAccountTransferApproval::getOpinion, opinion)
                .eq(FinAccountTransferApproval::getTransferId, bizId)
                .eq(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinAccountTransferApproval::getIsDel, 0)
                .gt(FinAccountTransferApproval::getSeqNo, afterSeqNo);
        return mapper.update(null, update);
    }

    @Override
    public int terminateAllPending(Long bizId, String opinion) {
        LambdaUpdateWrapper<FinAccountTransferApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.TERMINATED.getCode())
                .set(FinAccountTransferApproval::getOpinion, opinion)
                .eq(FinAccountTransferApproval::getTransferId, bizId)
                .eq(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinAccountTransferApproval::getIsDel, 0);
        return mapper.update(null, update);
    }

    @Override
    public int reassignPending(FinAccountTransferApproval record, Long staffId, String staffName) {
        LambdaUpdateWrapper<FinAccountTransferApproval> update = new LambdaUpdateWrapper<>();
        update.set(FinAccountTransferApproval::getAssignType, BizEnums.ApprovalAssignMode.STAFF.getCode())
                .set(FinAccountTransferApproval::getRoleId, null)
                .set(FinAccountTransferApproval::getRoleName, null)
                .set(FinAccountTransferApproval::getStaffId, staffId)
                .set(FinAccountTransferApproval::getStaffName, staffName)
                .eq(FinAccountTransferApproval::getId, record.getId())
                .eq(FinAccountTransferApproval::getStatus, BizEnums.ApprovalNodeStatus.PENDING.getCode())
                .eq(FinAccountTransferApproval::getIsDel, 0);
        return mapper.update(null, update);
    }
}
