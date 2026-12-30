package com.chengtai.fashionmgmt.module.wg.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.mapper.PrReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 报工流水业务服务。
 * <p>
 * 列表按「角色 + 部门树」过滤：生产部负责人看全部，组长看本组及下级，普通工人只看自己。
 * 部门集合由 {@link ReportScopeService} 动态解析，新增小组无需改代码。
 */
@Service
@RequiredArgsConstructor
public class PrReportService extends AbstractBaseService<PrReportMapper, PrReport> {

    private final ReportScopeService reportScopeService;
    private final CtDeptMapper deptMapper;

    /** 带数据范围与业务条件的报工流水分页。 */
    public IPage<PrReport> pageScoped(long current, long size, String keyword, Integer stage,
                                      Map<String, Object> filters) {
        return baseMapper.selectPage(new Page<>(current, size), buildQuery(keyword, stage, filters));
    }

    /** 与分页同条件的汇总：条数、件数、金额，以及按部门小计。 */
    public Map<String, Object> summarize(String keyword, Integer stage, Map<String, Object> filters) {
        List<PrReport> rows = baseMapper.selectList(buildQuery(keyword, stage, filters));
        BigDecimal qty = BigDecimal.ZERO;
        BigDecimal amount = BigDecimal.ZERO;
        Map<Long, BigDecimal> qtyByDept = new LinkedHashMap<>();
        Map<Long, BigDecimal> amountByDept = new LinkedHashMap<>();
        for (PrReport row : rows) {
            BigDecimal rowQty = row.getQty() == null ? BigDecimal.ZERO : row.getQty();
            BigDecimal rowAmount = row.getAmount() == null ? BigDecimal.ZERO : row.getAmount();
            qty = qty.add(rowQty);
            amount = amount.add(rowAmount);
            if (row.getDeptId() != null) {
                qtyByDept.merge(row.getDeptId(), rowQty, BigDecimal::add);
                amountByDept.merge(row.getDeptId(), rowAmount, BigDecimal::add);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", rows.size());
        result.put("qty", qty);
        result.put("amount", amount);
        List<Map<String, Object>> deptSummary = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : qtyByDept.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("deptId", entry.getKey());
            CtDept dept = deptMapper.selectById(entry.getKey());
            item.put("deptName", dept == null ? "部门" + entry.getKey() : dept.getDeptName());
            item.put("qty", entry.getValue());
            item.put("amount", amountByDept.getOrDefault(entry.getKey(), BigDecimal.ZERO));
            deptSummary.add(item);
        }
        result.put("depts", deptSummary);
        return result;
    }

    /** 组织查询条件：数据范围 + 关键字 + 工序 + 日期/部门/工人/状态筛选。 */
    private QueryWrapper<PrReport> buildQuery(String keyword, Integer stage, Map<String, Object> filters) {
        QueryWrapper<PrReport> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like("report_no", keyword.trim());
        }
        if (stage != null) {
            query.eq("process_stage", stage);
        }
        ReportScopeService.Scope scope = reportScopeService.current();
        if (scope.role() == ReportScopeService.Role.WORKER) {
            // 普通工人只能看到自己的流水。
            query.eq("staff_id", scope.staffId());
        } else if (!scope.deptIds().isEmpty()) {
            query.in("dept_id", scope.deptIds());
        }
        if (filters != null) {
            Long deptId = asLong(filters.get("deptId"));
            if (deptId != null) {
                query.eq("dept_id", deptId);
            }
            Long staffId = asLong(filters.get("staffId"));
            if (staffId != null) {
                query.eq("staff_id", staffId);
            }
            Integer status = asInt(filters.get("status"));
            if (status != null) {
                query.eq("status", status);
            }
            // 工序筛选：列表筛选传 processStage，兼容原有 stage 参数
            Integer processStage = asInt(filters.get("processStage"));
            if (processStage != null) {
                query.eq("process_stage", processStage);
            }
            String dateFrom = asText(filters.get("dateFrom"));
            if (dateFrom != null) {
                query.ge("work_date", dateFrom);
            }
            String dateTo = asText(filters.get("dateTo"));
            if (dateTo != null) {
                query.le("work_date", dateTo);
            }
        }
        query.orderByDesc("work_date", "report_id");
        return query;
    }

    private Long asLong(Object value) {
        if (value == null || !StringUtils.hasText(String.valueOf(value))) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer asInt(Object value) {
        Long parsed = asLong(value);
        return parsed == null ? null : parsed.intValue();
    }

    private String asText(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}