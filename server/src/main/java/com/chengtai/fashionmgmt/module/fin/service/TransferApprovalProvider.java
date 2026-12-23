package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.enums.ApprovalBizTypes;
import com.chengtai.fashionmgmt.module.approval.service.ApprovalBizProvider;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransfer;
import com.chengtai.fashionmgmt.module.fin.mapper.FinAccountTransferMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** 公共账户调度申请审批流使用统计提供者。 */
@Component
@RequiredArgsConstructor
public class TransferApprovalProvider implements ApprovalBizProvider {
    private final FinAccountTransferMapper transferMapper;

    @Override
    public String bizTypeCode() {
        return ApprovalBizTypes.PUBLIC_ACCOUNT;
    }

    @Override
    public long countUsed(Long flowId) {
        Long count = transferMapper.selectCount(new QueryWrapper<FinAccountTransfer>().eq("flow_id", flowId));
        return count == null ? 0L : count;
    }

    @Override
    public long countRunning(Long flowId) {
        // 调度单 0=审批中
        Long count = transferMapper.selectCount(new QueryWrapper<FinAccountTransfer>()
                .eq("flow_id", flowId).eq("status", 0));
        return count == null ? 0L : count;
    }

    @Override
    public Map<Long, Long> countUsedByFlowIds(List<Long> flowIds) {
        List<Map<String, Object>> rows = transferMapper.selectMaps(new QueryWrapper<FinAccountTransfer>()
                .select("flow_id AS flowId", "COUNT(1) AS cnt")
                .in("flow_id", flowIds).groupBy("flow_id"));
        return ApprovalBizProvider.toCountMap(rows);
    }

    @Override
    public Map<Long, Long> countRunningByFlowIds(List<Long> flowIds) {
        List<Map<String, Object>> rows = transferMapper.selectMaps(new QueryWrapper<FinAccountTransfer>()
                .select("flow_id AS flowId", "COUNT(1) AS cnt")
                .in("flow_id", flowIds).eq("status", 0).groupBy("flow_id"));
        return ApprovalBizProvider.toCountMap(rows);
    }
}
