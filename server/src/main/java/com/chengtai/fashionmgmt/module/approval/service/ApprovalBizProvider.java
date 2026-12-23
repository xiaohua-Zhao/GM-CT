package com.chengtai.fashionmgmt.module.approval.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 审批流业务统计提供者：各业务模块实现后由审批流配置服务汇总，
 * 避免 sys 模块反向依赖 fin 模块的 Mapper。
 */
public interface ApprovalBizProvider {
    /** 业务类型编码，与 t_sys_approval_flow.biz_type_code 对应。 */
    String bizTypeCode();

    /** 引用该审批流的单据总数（含已删除/历史单据，用于删除限制）。 */
    long countUsed(Long flowId);

    /** 该审批流下正在审批中的单据数量（用于编辑限制）。 */
    long countRunning(Long flowId);

    Map<Long, Long> countUsedByFlowIds(List<Long> flowIds);

    Map<Long, Long> countRunningByFlowIds(List<Long> flowIds);

    /** 将 Mapper 返回的 flowId + cnt 行转为 Map，兼容列名大小写差异。 */
    static Map<Long, Long> toCountMap(List<Map<String, Object>> rows) {
        Map<Long, Long> result = new HashMap<>();
        if (rows == null) return result;
        for (Map<String, Object> row : rows) {
            Object flowIdValue = readValue(row, "flowId", "flow_id");
            Object cntValue = readValue(row, "cnt", "cnt");
            if (flowIdValue == null || cntValue == null) continue;
            Long flowId = flowIdValue instanceof Number number ? number.longValue()
                    : Long.parseLong(flowIdValue.toString());
            long cnt = cntValue instanceof Number number ? number.longValue()
                    : Long.parseLong(cntValue.toString());
            result.merge(flowId, cnt, Long::sum);
        }
        return result;
    }

    private static Object readValue(Map<String, Object> row, String camelKey, String snakeKey) {
        Object value = row.get(camelKey);
        if (value != null) return value;
        value = row.get(snakeKey);
        if (value != null) return value;
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && (entry.getKey().equalsIgnoreCase(camelKey)
                    || entry.getKey().equalsIgnoreCase(snakeKey))) {
                return entry.getValue();
            }
        }
        return null;
    }
}
