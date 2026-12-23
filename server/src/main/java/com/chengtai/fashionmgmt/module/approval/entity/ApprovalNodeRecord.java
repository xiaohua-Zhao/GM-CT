package com.chengtai.fashionmgmt.module.approval.entity;

/**
 * 审批节点记录统一接口：报账、公共账户调度等业务单据的审批记录实体实现该接口，
 * 由 ApprovalRuntimeService 统一执行节点快照、审批人判断、通过/驳回/终止/改派等流转逻辑。
 */
public interface ApprovalNodeRecord {
    Long getId();

    Integer getSeqNo();

    String getNodeName();

    Integer getAssignType();

    Long getRoleId();

    String getRoleName();

    Long getStaffId();

    String getStaffName();

    Integer getStatus();

    void setFlowId(Long flowId);

    void setNodeId(Long nodeId);

    void setSeqNo(Integer seqNo);

    void setNodeName(String nodeName);

    void setAssignType(Integer assignType);

    void setRoleId(Long roleId);

    void setRoleName(String roleName);

    void setStaffId(Long staffId);

    void setStaffName(String staffName);

    void setStatus(Integer status);

    void setActedBy(Long actedBy);

    void setActedByName(String actedByName);

    void setActedAt(String actedAt);

    void setOpinion(String opinion);

    void setCreatedBy(Long createdBy);
}
