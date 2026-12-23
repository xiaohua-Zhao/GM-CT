package com.chengtai.fashionmgmt.module.approval.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.approval.entity.ApprovalNodeRecord;
import com.chengtai.fashionmgmt.module.approval.entity.SysApprovalReassignLog;
import com.chengtai.fashionmgmt.module.approval.mapper.SysApprovalReassignLogMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlowNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 审批运行时公共服务：统一节点快照生成、待审批节点查询、审批人判断、
 * 通过/驳回/撤回终止/管理员改派等审批流转逻辑，供各业务模块复用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApprovalRuntimeService {
    private final SysApprovalReassignLogMapper reassignLogMapper;

    /** 按审批流节点生成业务单据的审批节点快照记录（先逻辑删除旧记录，保留追溯）。 */
    public <R extends ApprovalNodeRecord> void createSnapshots(ApprovalNodeStore<R> store, Long bizId,
                                                              SysApprovalFlow flow, List<SysApprovalFlowNode> nodes,
                                                              Long createdBy) {
        store.deleteByBiz(bizId);
        for (SysApprovalFlowNode node : nodes) {
            R record = store.newRecord();
            store.bindBizId(record, bizId);
            record.setFlowId(flow.getId());
            record.setNodeId(node.getId());
            record.setSeqNo(node.getSeqNo());
            record.setNodeName(node.getNodeName());
            record.setAssignType(node.getAssignType());
            record.setRoleId(node.getRoleId());
            record.setRoleName(node.getRoleName());
            record.setStaffId(node.getStaffId());
            record.setStaffName(node.getStaffName());
            record.setStatus(BizEnums.ApprovalNodeStatus.PENDING.getCode());
            record.setCreatedBy(createdBy);
            store.insert(record);
        }
    }

    public <R extends ApprovalNodeRecord> List<R> listNodes(ApprovalNodeStore<R> store, Long bizId) {
        return store.listByBiz(bizId);
    }

    public <R extends ApprovalNodeRecord> R pending(ApprovalNodeStore<R> store, Long bizId, Integer seqNo) {
        return store.findPending(bizId, seqNo);
    }

    public <R extends ApprovalNodeRecord> R nextPending(ApprovalNodeStore<R> store, Long bizId, Integer afterSeqNo) {
        return store.findNextPending(bizId, afterSeqNo);
    }

    /** 节点类型为人员时匹配本人，为角色时匹配有效角色ID；管理员/老板不兜底，避免越权审批。 */
    public boolean isApprover(ApprovalNodeRecord node, Long userId, Set<Long> roleIds) {
        if (node == null) return false;
        if (Objects.equals(node.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode())) {
            return Objects.equals(node.getStaffId(), userId);
        }
        return node.getRoleId() != null && roleIds != null && roleIds.contains(node.getRoleId());
    }

    /** 校验当前用户是否为当前节点审批人，并返回待审批节点记录。 */
    public <R extends ApprovalNodeRecord> R requirePending(ApprovalNodeStore<R> store, Long bizId, Integer seqNo,
                                                           Long userId, Set<Long> roleIds) {
        R current = store.findPending(bizId, seqNo);
        if (current == null) {
            throw new BusinessValidationException("当前审批节点不存在或已审批完成，请刷新后重试");
        }
        if (!isApprover(current, userId, roleIds)) {
            throw new ForbiddenException("当前审核人为" + approverDisplay(current) + "您不可以审核！");
        }
        return current;
    }

    /** 节点审批人展示：按人员取姓名，按角色取角色名称，兜底取节点名称。 */
    public String approverDisplay(ApprovalNodeRecord node) {
        if (node == null) return "";
        String who = Objects.equals(node.getAssignType(), BizEnums.ApprovalAssignMode.STAFF.getCode())
                ? node.getStaffName()
                : (StringUtils.hasText(node.getRoleName()) ? node.getRoleName() + "（角色）" : null);
        if (!StringUtils.hasText(who) || "（角色）".equals(who)) who = node.getNodeName();
        return who == null ? "" : who;
    }

    /** 当前节点审批通过：仅允许从待审批状态流转，返回更新后的节点。 */
    public <R extends ApprovalNodeRecord> void approve(ApprovalNodeStore<R> store, R current,
                                                       Long userId, String userName, String now) {
        int updated = store.markApproved(current, userId, userName, now, "同意");
        if (updated != 1) throw new BusinessValidationException("审批节点状态已变更，请刷新后重试");
    }

    /** 当前节点驳回：当前节点置为已驳回，并终止后续待审批节点。 */
    public <R extends ApprovalNodeRecord> void reject(ApprovalNodeStore<R> store, Long bizId, R current,
                                                      Long userId, String userName, String now, String reason) {
        int updated = store.markRejected(current, userId, userName, now, reason);
        if (updated != 1) throw new BusinessValidationException("审批节点状态已变更，请刷新后重试");
        store.terminatePendingAfter(bizId, current.getSeqNo(), "前序节点驳回，流程已终止");
    }

    /** 终止业务单据下全部待审批节点（撤回/取消场景）。 */
    public <R extends ApprovalNodeRecord> void terminateAll(ApprovalNodeStore<R> store, Long bizId, String opinion) {
        store.terminateAllPending(bizId, opinion);
    }

    /**
     * 管理员改派当前待审批节点：将当前节点改为按人员审批并指向新审批人，同时写改派记录。
     * 不改动审批流配置，仅影响当前单据的在途节点。
     */
    public <R extends ApprovalNodeRecord> R reassign(ApprovalNodeStore<R> store, Long bizId, Integer seqNo,
                                                     Long newStaffId, String newStaffName,
                                                     Long operatorId, String operatorName, String remark) {
        R current = store.findPending(bizId, seqNo);
        if (current == null) {
            throw new BusinessValidationException("当前审批节点不存在或已审批完成，请刷新后重试");
        }
        String oldApprover = approverDisplay(current);
        if (store.reassignPending(current, newStaffId, newStaffName) != 1) {
            throw new BusinessValidationException("审批节点状态已变更，请刷新后重试");
        }
        SysApprovalReassignLog logRow = new SysApprovalReassignLog();
        logRow.setBizTypeCode(store.bizTypeCode());
        logRow.setBizId(bizId);
        logRow.setNodeName(current.getNodeName());
        logRow.setOldApprover(oldApprover);
        logRow.setNewStaffId(newStaffId);
        logRow.setNewStaffName(newStaffName);
        logRow.setOperatorId(operatorId);
        logRow.setOperatorName(operatorName);
        logRow.setRemark(StringUtils.hasText(remark) ? remark.trim() : null);
        logRow.setCreatedAt(LocalDateTime.now());
        reassignLogMapper.insert(logRow);
        log.info("[APPROVAL][REASSIGN] bizType={} bizId={} node={} old={} new={}({}) operator={} remark={}",
                store.bizTypeCode(), bizId, current.getNodeName(), oldApprover,
                newStaffName, newStaffId, operatorId, logRow.getRemark());
        return current;
    }

    /** 查询业务单据的改派记录，按时间正序。 */
    public List<SysApprovalReassignLog> listReassignLogs(String bizTypeCode, Long bizId) {
        return reassignLogMapper.selectList(new QueryWrapper<SysApprovalReassignLog>()
                .eq("biz_type_code", bizTypeCode)
                .eq("biz_id", bizId)
                .orderByAsc("log_id"));
    }
}
