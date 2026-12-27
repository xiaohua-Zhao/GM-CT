package com.chengtai.fashionmgmt.module.wg.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import com.chengtai.fashionmgmt.module.wg.entity.WgPaymentBatch;
import com.chengtai.fashionmgmt.module.wg.entity.WgPaymentItem;
import com.chengtai.fashionmgmt.module.wg.mapper.WgBillMapper;
import com.chengtai.fashionmgmt.module.wg.mapper.WgPaymentBatchMapper;
import com.chengtai.fashionmgmt.module.wg.mapper.WgPaymentItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 工资单业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WgBillService extends AbstractBaseService<WgBillMapper, WgBill> {

    private final WgBillMapper billMapper;
    private final WgPaymentBatchMapper batchMapper;
    private final WgPaymentItemMapper itemMapper;
    private final OdOrderMapper orderMapper;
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
    /** 按订单生成工资单的候选订单：已完工或已关闭，并按当前用户数据范围过滤。 */
    public List<OdOrder> eligibleOrders() {
        QueryWrapper<OdOrder> query = new QueryWrapper<>();
        query.in("status", BizEnums.OrderStatus.PRODUCTION_COMPLETED.getCode(), BizEnums.OrderStatus.CLOSED.getCode());
        dataScopeService.apply(query, OdOrder.class);
        query.orderByDesc("updated_at");
        return orderMapper.selectList(query);
    }

    @Transactional
    public int generateByPeriod(String period, Long deptId) {
        if (period == null || !period.matches("\\d{4}-\\d{2}")) {
            throw new BusinessValidationException("工资月份格式应为 yyyy-MM");
        }
        // 用途：按月份汇总已审核(status=2)的计件报工，按员工归集数量与金额，作为工资单生成来源
        Long companyId = CompanyContext.requireWriteCompanyId();
        String sql = "SELECT staff_id, MAX(dept_id) AS dept_id, SUM(qty) AS qty_total, SUM(amount) AS amount_piece"
                + " /* 数据源：计件报工明细表 */ FROM ct_gm.t_pr_report"
                + " /* 只统计未删除且已审核的报工，月份取 work_date 前 7 位(yyyy-MM) */"
                + " WHERE is_del = 0 AND status = 2 AND company_id = ? AND LEFT(work_date, 7) = ?"
                + (deptId == null ? "" : " /* 指定部门时再按部门过滤 */ AND dept_id = ?")
                + " /* 按员工汇总，一名员工一行 */ GROUP BY staff_id";
        List<Map<String, Object>> rows = deptId == null
                ? jdbcTemplate.queryForList(sql, companyId, period)
                : jdbcTemplate.queryForList(sql, companyId, period, deptId);
        int affected = 0;
        for (Map<String, Object> row : rows) {
            Long staffId = toLong(row.get("staff_id"));
            if (staffId == null) {
                continue;
            }
            BigDecimal qty = toDecimal(row.get("qty_total"));
            BigDecimal piece = toDecimal(row.get("amount_piece")).setScale(2, RoundingMode.HALF_UP);
            WgBill bill = billMapper.selectActiveByStaffPeriod(staffId, period);
            if (bill != null && (toDecimal(bill.getPaidAmount()).signum() > 0 || bill.getPayDate() != null)) {
                log.info("[WG_BILL][GENERATE][SKIP] 已发放 staffId={} period={}", staffId, period);
                continue;
            }
            if (bill == null) {
                bill = new WgBill();
                bill.setCompanyId(companyId);
                bill.setBillNo(codeGeneratorService.generate("WAGE_BILL").getPreviewCode());
                bill.setPeriod(period);
                bill.setBillType(1);
                bill.setBizKey("M|" + period + "|" + staffId);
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

    /**
     * 按订单生成工资单——系统里唯一的工资累计点。
     * <p>
     * 只汇总「已确认(status=2)」的报工；按员工各生成一张「订单结算」工资单（草稿），
     * 同时把涉及的报工置为「已结算(status=3)」，避免重复汇总。
     * 同一订单重复生成会被唯一键 uk_bill_biz 与前置校验双重拦截。
     *
     * @param orderId 订单ID
     * @param remark  备注
     * @return 生成结果：工资单号、人数、总金额、件数
     */
    @Transactional
    public Map<String, Object> generateByOrder(Long orderId, String remark) {
        if (orderId == null) {
            throw new BusinessValidationException("请选择要结算工资的订单");
        }
        OdOrder order = orderMapper.selectActiveById(orderId);
        if (order == null) {
            throw new BusinessValidationException("订单不存在或已删除");
        }
        if (!BizEnums.OrderStatus.PRODUCTION_COMPLETED.matches(order.getStatus())
                && !BizEnums.OrderStatus.CLOSED.matches(order.getStatus())) {
            throw new BusinessValidationException("订单尚未完工，完工后才能生成工资单");
        }
        Long existing = billMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<WgBill>()
                .eq("order_id", orderId)
                .eq("bill_type", 2));
        if (existing != null && existing > 0) {
            throw new BusinessValidationException("该订单已生成过工资单，如需重做请先作废原工资单");
        }
        // 数据源：该订单已确认(status=2)的计件报工，按员工归集件数与金额。
        String sql = "SELECT staff_id, MAX(dept_id) AS dept_id, SUM(qty) AS qty_total, SUM(amount) AS amount_piece"
                + " FROM ct_gm.t_pr_report"
                + " WHERE is_del = 0 AND status = 2 AND order_id = ?"
                + " GROUP BY staff_id";
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, orderId);
        if (rows.isEmpty()) {
            throw new BusinessValidationException("该订单没有已确认的报工，无法生成工资单");
        }
        // 订单结算工资单归入当前双月发薪周期（1-2月、3-4月…11-12月），财务工资单按周期展示
        com.chengtai.fashionmgmt.module.wg.support.WageCycle cycle =
                com.chengtai.fashionmgmt.module.wg.support.WageCycle.current();
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalQty = BigDecimal.ZERO;
        List<String> billNos = new ArrayList<>();
        List<Long> staffIds = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long staffId = toLong(row.get("staff_id"));
            if (staffId == null) {
                continue;
            }
            BigDecimal qty = toDecimal(row.get("qty_total"));
            BigDecimal piece = toDecimal(row.get("amount_piece")).setScale(2, RoundingMode.HALF_UP);
            WgBill bill = new WgBill();
            bill.setCompanyId(order.getCompanyId());
            bill.setBillNo(codeGeneratorService.generate("WAGE_BILL").getPreviewCode());
            bill.setPeriod(cycle.getStart());
            bill.setPeriodEnd(cycle.getEnd());
            bill.setBillType(2);
            bill.setOrderId(orderId);
            bill.setBizKey("O|" + orderId + "|" + staffId);
            bill.setStaffId(staffId);
            bill.setDeptId(toLong(row.get("dept_id")));
            bill.setQtyTotal(qty);
            bill.setAmountPiece(piece);
            bill.setAmountTime(BigDecimal.ZERO);
            bill.setAttendDays(BigDecimal.ZERO);
            bill.setBonus(BigDecimal.ZERO);
            bill.setDeduct(BigDecimal.ZERO);
            bill.setAmountPayable(piece);
            bill.setWageType(1);
            bill.setStaffCategory(1);
            bill.setStatus(BizEnums.WageBillStatus.DRAFT.getCode());
            bill.setRemark("按订单 " + order.getOrderNo() + " 结算生成"
                    + (remark == null || remark.isBlank() ? "" : "：" + remark));
            billMapper.insert(bill);
            billNos.add(bill.getBillNo());
            staffIds.add(staffId);
            totalAmount = totalAmount.add(piece);
            totalQty = totalQty.add(qty);
        }
        // 报工置「已结算」，防止再次被任何工资单汇总。
        jdbcTemplate.update("UPDATE ct_gm.t_pr_report SET status = 3, updated_at = NOW()"
                + " WHERE is_del = 0 AND status = 2 AND order_id = ?", orderId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderId", orderId);
        result.put("orderNo", order.getOrderNo());
        result.put("billNos", billNos);
        result.put("staffCount", staffIds.size());
        result.put("qtyTotal", totalQty);
        result.put("amountTotal", totalAmount.setScale(2, RoundingMode.HALF_UP));
        log.info("[WG_BILL][BY_ORDER] orderId={} staff={} amount={}", orderId, staffIds.size(), totalAmount);
        return result;
    }

    /**
     * 把选中的工资单打包成发放批次，提交财务申请工资。
     *
     * @param billIds 工资单ID列表（必须是草稿状态）
     * @return 发放批次号、人数、应发合计
     */
    @Transactional
    public Map<String, Object> submitFinance(List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            throw new BusinessValidationException("请先勾选要提交财务的工资单");
        }
        List<WgBill> bills = billMapper.selectBatchIds(billIds);
        Set<Long> requestedIds = new HashSet<>(billIds);
        if (bills.isEmpty() || bills.size() != requestedIds.size()) {
            throw new BusinessValidationException("勾选的工资单不存在或无权访问");
        }
        Long batchCompanyId = null;
        BigDecimal total = BigDecimal.ZERO;
        for (WgBill bill : bills) {
            if (bill.getCompanyId() == null || bill.getCompanyId() <= 0) {
                throw new BusinessValidationException("工资单「" + bill.getBillNo() + "」未归属公司，无法提交财务");
            }
            if (batchCompanyId == null) {
                batchCompanyId = bill.getCompanyId();
            } else if (!Objects.equals(batchCompanyId, bill.getCompanyId())) {
                throw new BusinessValidationException("所选工资单必须属于同一公司，请切换公司后分别提交");
            }
            if (!BizEnums.WageBillStatus.DRAFT.matches(bill.getStatus())) {
                throw new BusinessValidationException("工资单「" + bill.getBillNo() + "」不是草稿状态，不能重复提交");
            }
            if (Integer.valueOf(1).equals(bill.getBillType()) && bill.getPeriodEnd() != null) {
                throw new BusinessValidationException("工资单「" + bill.getBillNo() + "」是双月管理工资单，请在财务工资单页面处理");
            }
            total = total.add(toDecimal(bill.getAmountPayable()));
        }
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        WgPaymentBatch batch = new WgPaymentBatch();
        batch.setCompanyId(batchCompanyId);
        batch.setBatchNo(codeGeneratorService.generate("WAGE_BATCH").getPreviewCode());
        batch.setPeriod(bills.get(0).getPeriod());
        batch.setDeptId(bills.get(0).getDeptId());
        batch.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        batch.setStaffCount(bills.size());
        batch.setStatus(1);
        batch.setPaymentMethod(1);
        batch.setLaborSubmittedBy(currentUserId());
        batch.setLaborSubmittedAt(now);
        batch.setRemark("由工资单提交财务生成");
        batchMapper.insert(batch);
        for (WgBill bill : bills) {
            WgPaymentItem item = new WgPaymentItem();
            item.setPaymentBatchId(batch.getId());
            item.setBillId(bill.getId());
            item.setStaffId(bill.getStaffId());
            item.setDeptId(bill.getDeptId());
            item.setAmount(toDecimal(bill.getAmountPayable()));
            item.setPaymentMethod(1);
            item.setStatus(1);
            itemMapper.insert(item);
            bill.setPaymentBatchId(batch.getId());
            bill.setSubmittedToFinanceBy(currentUserId());
            bill.setSubmittedToFinanceAt(now);
            bill.setStatus(BizEnums.WageBillStatus.WAIT_FINANCE.getCode());
            billMapper.updateById(bill);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batch.getId());
        result.put("batchNo", batch.getBatchNo());
        result.put("staffCount", bills.size());
        result.put("totalAmount", batch.getTotalAmount());
        log.info("[WG_BILL][SUBMIT_FINANCE] batchNo={} bills={} total={}",
                batch.getBatchNo(), bills.size(), batch.getTotalAmount());
        return result;
    }

    private Long currentUserId() {
        com.chengtai.fashionmgmt.module.auth.context.LoginUserContext.LoginUser user =
                com.chengtai.fashionmgmt.module.auth.context.LoginUserContext.get();
        return user == null ? null : user.id();
    }

    /**
     * 通用新增工资单：一律从草稿开始，审批痕迹与发放信息不接受客户端传值。
     */
    @Override
    @Transactional
    public boolean create(WgBill entity) {
        if (entity == null) return false;
        entity.setStatus(BizEnums.WageBillStatus.DRAFT.getCode());
        entity.setPaidAmount(BigDecimal.ZERO);
        clearWorkflowFields(entity);
        return super.create(entity);
    }

    /**
     * 通用修改工资单：只有草稿或驳回状态允许改，状态与审批痕迹只能由业务流程推进，
     * 已进入审批或已发放的工资单必须先在业务流程里驳回，避免绕过审批改金额。
     */
    @Override
    @Transactional
    public boolean update(WgBill entity) {
        WgBill existing = entity == null || entity.getId() == null ? null : billMapper.selectById(entity.getId());
        if (existing == null) {
            throw new BusinessValidationException("工资单不存在或已删除");
        }
        requireEditable(existing, "修改");
        entity.setStatus(existing.getStatus());
        entity.setPaymentBatchId(existing.getPaymentBatchId());
        entity.setPaidAmount(existing.getPaidAmount());
        clearWorkflowFields(entity);
        return super.update(entity);
    }

    /** 通用删除工资单：同样只允许草稿或驳回状态。 */
    @Override
    @Transactional
    public boolean delete(Long id) {
        WgBill existing = id == null ? null : billMapper.selectById(id);
        if (existing == null) return false;
        requireEditable(existing, "删除");
        return super.delete(id);
    }

    /** 校验工资单是否仍处于可直接编辑的业务状态。 */
    private void requireEditable(WgBill bill, String action) {
        Integer status = bill.getStatus();
        boolean editable = BizEnums.WageBillStatus.DRAFT.matches(status)
                || BizEnums.WageBillStatus.REJECTED.matches(status);
        if (!editable) {
            throw new BusinessValidationException("工资单「" + bill.getBillNo() + "」当前状态为「"
                    + statusLabel(status) + "」，不能直接" + action + "；如需调整请先驳回为草稿");
        }
    }

    /** 清空审批、发放痕迹，这些字段只能由对应业务流程写入。 */
    private void clearWorkflowFields(WgBill bill) {
        bill.setLeaderConfirmedBy(null);
        bill.setLeaderConfirmedAt(null);
        bill.setLaborReviewedBy(null);
        bill.setLaborReviewedAt(null);
        bill.setSubmittedToFinanceBy(null);
        bill.setSubmittedToFinanceAt(null);
        bill.setFinanceReviewedBy(null);
        bill.setFinanceReviewedAt(null);
        bill.setApprovedBy(null);
        bill.setApprovedAt(null);
        bill.setPaidBy(null);
        bill.setPaidAt(null);
    }

    /** 状态中文名，用于错误提示。 */
    private String statusLabel(Integer status) {
        if (status == null) return "未知";
        for (BizEnums.WageBillStatus item : BizEnums.WageBillStatus.values()) {
            if (item.getCode() == status) return item.getLabel();
        }
        return "未知(" + status + ")";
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
