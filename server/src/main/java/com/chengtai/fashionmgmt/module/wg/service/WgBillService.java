package com.chengtai.fashionmgmt.module.wg.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import com.chengtai.fashionmgmt.module.wg.mapper.WgBillMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/** 工资单业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WgBillService extends AbstractBaseService<WgBillMapper, WgBill> {

    private final WgBillMapper billMapper;
    private final JdbcTemplate jdbcTemplate;
    private final CodeGeneratorService codeGeneratorService;

    /**
     * 按工资月份把报工流水汇总成工资单（计件口径）。
     * <p>
     * 数据源是 t_pr_report：按员工聚合当月完成件数与计件金额，
     * 没有工资单就建草稿，已有工资单则重算计件部分（保留底薪、奖励、扣款等人工录入项），
     * 已发放的工资单跳过，避免覆盖已结算数据。
     *
     * @param period 工资月份，格式 yyyy-MM
     * @param deptId 可选，限定部门
     * @return 实际新建或更新的工资单条数
     */
    @Transactional
    public int generateByPeriod(String period, Long deptId) {
        if (period == null || !period.matches("\\d{4}-\\d{2}")) {
            throw new BusinessValidationException("工资月份格式应为 yyyy-MM");
        }
        // 用途：按月份汇总已审核(status=2)的计件报工，按员工归集数量与金额，作为工资单生成来源
        String sql = "SELECT staff_id, MAX(dept_id) AS dept_id, SUM(qty) AS qty_total, SUM(amount) AS amount_piece"
                + " /* 数据源：计件报工明细表 */ FROM ct_gm.t_pr_report"
                + " /* 只统计未删除且已审核的报工，月份取 work_date 前 7 位(yyyy-MM) */"
                + " WHERE is_del = 0 AND status = 2 AND LEFT(work_date, 7) = ?"
                + (deptId == null ? "" : " /* 指定部门时再按部门过滤 */ AND dept_id = ?")
                + " /* 按员工汇总，一名员工一行 */ GROUP BY staff_id";
        List<Map<String, Object>> rows = deptId == null
                ? jdbcTemplate.queryForList(sql, period)
                : jdbcTemplate.queryForList(sql, period, deptId);
        int affected = 0;
        for (Map<String, Object> row : rows) {
            Long staffId = toLong(row.get("staff_id"));
            if (staffId == null) {
                continue;
            }
            BigDecimal qty = toDecimal(row.get("qty_total"));
            BigDecimal piece = toDecimal(row.get("amount_piece")).setScale(2, RoundingMode.HALF_UP);
            WgBill bill = billMapper.selectOne(new QueryWrapper<WgBill>()
                    .eq("staff_id", staffId).eq("period", period).eq("is_del", 0).last("LIMIT 1"));
            if (bill != null && (toDecimal(bill.getPaidAmount()).signum() > 0 || bill.getPayDate() != null)) {
                log.info("[WG_BILL][GENERATE][SKIP] 已发放 staffId={} period={}", staffId, period);
                continue;
            }
            if (bill == null) {
                bill = new WgBill();
                bill.setBillNo(codeGeneratorService.generate("WAGE_BILL").getPreviewCode());
                bill.setPeriod(period);
                bill.setStaffId(staffId);
                bill.setDeptId(toLong(row.get("dept_id")));
                bill.setQtyTotal(qty);
                bill.setAmountPiece(piece);
                bill.setAmountTime(BigDecimal.ZERO);
                bill.setAttendDays(BigDecimal.ZERO);
                bill.setBonus(BigDecimal.ZERO);
                bill.setDeduct(BigDecimal.ZERO);
                bill.setAmountPayable(piece);
                bill.setStatus(BizEnums.WageBillStatus.DRAFT.getCode());
                bill.setRemark("按 " + period + " 报工汇总生成");
                billMapper.insert(bill);
            } else {
                bill.setQtyTotal(qty);
                bill.setAmountPiece(piece);
                bill.setAmountPayable(piece.add(toDecimal(bill.getAmountTime()))
                        .add(toDecimal(bill.getBonus())).subtract(toDecimal(bill.getDeduct()))
                        .setScale(2, RoundingMode.HALF_UP));
                billMapper.updateById(bill);
            }
            affected++;
        }
        log.info("[WG_BILL][GENERATE] period={} deptId={} staffRows={} affected={}",
                period, deptId, rows.size(), affected);
        return affected;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.longValue() : Long.valueOf(value.toString());
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }
}
