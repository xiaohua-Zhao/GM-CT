package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalBizProvider;
import com.chengtai.fashionmgmt.module.fin.mapper.FinReimburseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 报账单审批流使用统计提供者。 */
@Component
@RequiredArgsConstructor
public class ReimburseApprovalProvider implements ApprovalBizProvider {
    private final FinReimburseMapper reimburseMapper;

    @Override
    public String bizTypeCode() {
        return ApprovalBizTypes.REIMBURSE;
    }

    @Override
    public long countUsed(Long flowId) {
        Long count = reimburseMapper.countByFlow(flowId);
        return count == null ? 0L : count;
    }

    @Override
    public long countRunning(Long flowId) {
        Long count = reimburseMapper.countRunningByFlow(flowId);
        return count == null ? 0L : count;
    }

    @Override
    public Map<Long, Long> countUsedByFlowIds(List<Long> flowIds) {
        return ApprovalBizProvider.toCountMap(reimburseMapper.countUsedByFlowIds(flowIds));
    }

    @Override
    public Map<Long, Long> countRunningByFlowIds(List<Long> flowIds) {
        return ApprovalBizProvider.toCountMap(reimburseMapper.countRunningByFlowIds(flowIds));
    }
}
