package com.chengtai.fashionmgmt.module.wg.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.dto.FinanceWageSaveRequest;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import com.chengtai.fashionmgmt.module.wg.entity.WgPaymentBatch;
import com.chengtai.fashionmgmt.module.wg.entity.WgPaymentItem;
import com.chengtai.fashionmgmt.module.wg.mapper.WgBillMapper;
import com.chengtai.fashionmgmt.module.wg.mapper.WgPaymentBatchMapper;
import com.chengtai.fashionmgmt.module.wg.mapper.WgPaymentItemMapper;
import com.chengtai.fashionmgmt.module.wg.support.WageCycle;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 财务工资单服务。
 * <p>
 * 发薪规则：两个月发一次工资，固定按奇数月起算的双月周期（1-2月、3-4月…11-12月）。
 * 管理人员（员工档案 salary_type=1 底薪+绩效）的工资 = 基础工资（档案 salary）+ 绩效（财务手动填写）；
 * 普通工人（salary_type=2 计件工）的工资 = 订单计件工资，订单结束并由生产部核对提交财务后才显示在财务界面。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WgFinanceWageService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 管理工资单业务键前缀：财务工资单页面生成的管理人员工资单（基础工资+绩效）。 */
    private static final String MGMT_BIZ_KEY_PREFIX = "C|";

    /** 工人计件工资单公共查询（列表与明细共用），WHERE 由调用方拼接。 */
    private static final String WORKER_BASE_SQL = "SELECT b.bill_id AS billId, b.bill_no AS billNo, b.company_id AS companyId,"
            + " b.bill_type AS billType, b.staff_id AS staffId,"
            + " s.staff_code AS staffCode, s.staff_name AS staffName, b.dept_id AS deptId, d.dept_name AS deptName,"
            + " b.order_id AS orderId, o.order_no AS orderNo, b.period AS period, b.period_end AS periodEnd,"
            + " b.qty_total AS qtyTotal, b.amount_piece AS amountPiece,"
            + " b.amount_time AS amountTime, b.performance AS performance, b.bonus AS bonus, b.deduct AS deduct,"
            + " b.amount_payable AS amountPayable, b.paid_amount AS paidAmount, b.status AS status,"
            + " b.payment_batch_id AS batchId, pb.batch_no AS batchNo, b.biz_key AS bizKey,"
            + " DATE_FORMAT(b.leader_confirmed_at, '%Y-%m-%d %H:%i:%s') AS leaderConfirmedAt,"
            + " DATE_FORMAT(b.labor_reviewed_at, '%Y-%m-%d %H:%i:%s') AS laborReviewedAt,"
            + " DATE_FORMAT(b.submitted_to_finance_at, '%Y-%m-%d %H:%i:%s') AS submittedAt,"
            + " sub.staff_name AS submittedByName,"
            + " DATE_FORMAT(b.finance_reviewed_at, '%Y-%m-%d %H:%i:%s') AS financeReviewedAt,"
            + " DATE_FORMAT(b.paid_at, '%Y-%m-%d %H:%i:%s') AS paidAt, DATE_FORMAT(b.pay_date, '%Y-%m-%d') AS payDate,"
            + " b.remark AS remark"
            + " FROM ct_gm.t_wg_bill b"
            + " LEFT JOIN ct_gm.t_ct_staff s ON s.staff_id = b.staff_id"
            + " LEFT JOIN ct_gm.t_ct_dept d ON d.dept_id = b.dept_id AND d.is_del = 0"
            + " LEFT JOIN ct_gm.t_od_order o ON o.order_id = b.order_id"
            + " LEFT JOIN ct_gm.t_wg_payment_batch pb ON pb.payment_batch_id = b.payment_batch_id"
            + " LEFT JOIN ct_gm.t_ct_staff sub ON sub.staff_id = b.submitted_to_finance_by";

    private final WgBillMapper billMapper;
    private final WgPaymentBatchMapper batchMapper;
    private final WgPaymentItemMapper itemMapper;
    private final JdbcTemplate jdbcTemplate;
    private final CodeGeneratorService codeGeneratorService;

    /**
     * 财务工资单总览：按双月周期返回管理人员工资（基础工资+绩效）与工人计件工资单及合计。
     *
     * @param cycleStart 周期起始月 YYYY-MM（奇数月），为空取当前周期
     * @return 周期信息、可选周期、管理人员列表、工人计件工资单列表、合计
     */
    public Map<String, Object> overview(String cycleStart) {
        WageCycle cycle = WageCycle.fromStart(cycleStart);
        Long companyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        log.info("[FIN_WAGE][OVERVIEW][IN] cycleStart={} cycle={}~{} companyId={}", cycleStart, cycle.getStart(), cycle.getEnd(), companyId);

        // 管理人员：在职且工资构成为「底薪+绩效」，左连本周期工资单
        String mgmtSql = "SELECT s.staff_id AS staffId, s.staff_code AS staffCode, s.staff_name AS staffName,"
                + " s.dept_id AS deptId, d.dept_name AS deptName, s.post AS post, s.salary AS salary,"
                + " b.bill_id AS billId, b.bill_no AS billNo, b.amount_time AS amountTime, b.performance AS performance,"
                + " b.bonus AS bonus, b.deduct AS deduct, b.amount_payable AS amountPayable, b.status AS status,"
                + " DATE_FORMAT(b.paid_at, '%Y-%m-%d %H:%i:%s') AS paidAt, DATE_FORMAT(b.pay_date, '%Y-%m-%d') AS payDate,"
                + " b.remark AS remark"
                + " FROM ct_gm.t_ct_staff s"
                + " LEFT JOIN ct_gm.t_ct_dept d ON d.dept_id = s.dept_id AND d.is_del = 0"
                + " LEFT JOIN ct_gm.t_wg_bill b ON b.is_del = 0 AND b.staff_id = s.staff_id"
                + " AND b.biz_key = CONCAT('C|', ?, '~', ?, '|', s.staff_id)"
                + " WHERE s.is_del = 0 AND s.status IN (1, 2) AND s.salary_type = 1"
                + (companyId == null ? "" : " AND s.dept_id IN (SELECT dept_id FROM ct_gm.t_ct_dept WHERE company_id = ? AND is_del = 0)")
                + " ORDER BY s.dept_id, s.staff_id";
        List<Map<String, Object>> mgmtRaw = companyId == null
                ? jdbcTemplate.queryForList(mgmtSql, cycle.getStart(), cycle.getEnd())
                : jdbcTemplate.queryForList(mgmtSql, cycle.getStart(), cycle.getEnd(), companyId);
        List<Map<String, Object>> management = new ArrayList<>();
        BigDecimal mgmtBaseTotal = BigDecimal.ZERO;
        BigDecimal mgmtPerformanceTotal = BigDecimal.ZERO;
        BigDecimal mgmtPayableTotal = BigDecimal.ZERO;
        BigDecimal mgmtPaidTotal = BigDecimal.ZERO;
        for (Map<String, Object> row : mgmtRaw) {
            Long billId = toLong(row.get("billId"));
            Integer status = billId == null ? null : toInt(row.get("status"));
            // 有工资单以工资单快照为准，没有则以员工档案当前工资为基础工资
            BigDecimal base = billId != null ? toDecimal(row.get("amountTime")) : toDecimal(row.get("salary"));
            BigDecimal performance = billId != null ? toDecimal(row.get("performance")) : BigDecimal.ZERO;
            BigDecimal bonus = billId != null ? toDecimal(row.get("bonus")) : BigDecimal.ZERO;
            BigDecimal deduct = billId != null ? toDecimal(row.get("deduct")) : BigDecimal.ZERO;
            BigDecimal payable = billId != null ? toDecimal(row.get("amountPayable")) : base;
            base = base.setScale(2, RoundingMode.HALF_UP);
            performance = performance.setScale(2, RoundingMode.HALF_UP);
            payable = payable.setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("staffId", toLong(row.get("staffId")));
            item.put("staffCode", row.get("staffCode"));
            item.put("staffName", row.get("staffName"));
            item.put("deptId", toLong(row.get("deptId")));
            item.put("deptName", row.get("deptName"));
            item.put("post", row.get("post"));
            item.put("baseSalary", base);
            item.put("performance", performance);
            item.put("bonus", bonus.setScale(2, RoundingMode.HALF_UP));
            item.put("deduct", deduct.setScale(2, RoundingMode.HALF_UP));
            item.put("amountPayable", payable);
            item.put("billId", billId);
            item.put("billNo", row.get("billNo"));
            item.put("status", status);
            item.put("paidAt", row.get("paidAt"));
            item.put("payDate", row.get("payDate"));
            item.put("remark", row.get("remark"));
            // 未生成、草稿、驳回状态允许修改绩效；已核对/已发放只读
            item.put("editable", status == null || status == 1 || status == 8);
            management.add(item);

            mgmtBaseTotal = mgmtBaseTotal.add(base);
            mgmtPerformanceTotal = mgmtPerformanceTotal.add(performance);
            mgmtPayableTotal = mgmtPayableTotal.add(payable);
            if (status != null && status == BizEnums.WageBillStatus.PAID.getCode()) {
                mgmtPaidTotal = mgmtPaidTotal.add(payable);
            }
        }

        // 工人计件工资：订单结算单与月度结算单都算（管理工资单 biz_key 以 C| 开头，排除），
        // 只显示组长与生产部已确认并提交财务（待财务核对及以后）的单据
        String workerSql = WORKER_BASE_SQL
                + " WHERE b.is_del = 0 AND b.bill_type IN (1, 2)"
                + " AND (b.biz_key IS NULL OR b.biz_key NOT LIKE 'C|%')"
                + " AND ((b.period = ? AND b.period_end = ?) OR (b.period_end IS NULL AND b.period IN (?, ?)))"
                + " AND b.status IN (4, 5, 6, 7, 8)"
                + (companyId == null ? "" : " AND b.company_id = ?")
                + " ORDER BY b.bill_id DESC";
        List<Map<String, Object>> workerRaw = companyId == null
                ? jdbcTemplate.queryForList(workerSql, cycle.getStart(), cycle.getEnd(), cycle.getStart(), cycle.getEnd())
                : jdbcTemplate.queryForList(workerSql, cycle.getStart(), cycle.getEnd(), cycle.getStart(), cycle.getEnd(), companyId);
        List<Map<String, Object>> workers = new ArrayList<>();
        BigDecimal workerQtyTotal = BigDecimal.ZERO;
        BigDecimal workerPayableTotal = BigDecimal.ZERO;
        BigDecimal workerPaidTotal = BigDecimal.ZERO;
        for (Map<String, Object> row : workerRaw) {
            Integer status = toInt(row.get("status"));
            BigDecimal qty = toDecimal(row.get("qtyTotal")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal piece = toDecimal(row.get("amountPiece")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal payable = toDecimal(row.get("amountPayable")).setScale(2, RoundingMode.HALF_UP);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("billId", toLong(row.get("billId")));
            item.put("billNo", row.get("billNo"));
            item.put("billType", toInt(row.get("billType")));
            item.put("staffId", toLong(row.get("staffId")));
            item.put("staffCode", row.get("staffCode"));
            item.put("staffName", row.get("staffName"));
            item.put("deptId", toLong(row.get("deptId")));
            item.put("deptName", row.get("deptName"));
            item.put("orderId", toLong(row.get("orderId")));
            item.put("orderNo", row.get("orderNo"));
            item.put("period", row.get("period"));
            item.put("periodEnd", row.get("periodEnd"));
            item.put("qtyTotal", qty);
            item.put("amountPiece", piece);
            item.put("amountPayable", payable);
            item.put("paidAmount", toDecimal(row.get("paidAmount")).setScale(2, RoundingMode.HALF_UP));
            item.put("status", status);
            item.put("batchNo", row.get("batchNo"));
            item.put("leaderConfirmedAt", row.get("leaderConfirmedAt"));
            item.put("laborReviewedAt", row.get("laborReviewedAt"));
            item.put("submittedAt", row.get("submittedAt"));
            item.put("submittedByName", row.get("submittedByName"));
            item.put("financeReviewedAt", row.get("financeReviewedAt"));
            item.put("paidAt", row.get("paidAt"));
            item.put("payDate", row.get("payDate"));
            item.put("remark", row.get("remark"));
            workers.add(item);

            workerQtyTotal = workerQtyTotal.add(qty);
            workerPayableTotal = workerPayableTotal.add(payable);
            if (status != null && status == BizEnums.WageBillStatus.PAID.getCode()) {
                workerPaidTotal = workerPaidTotal.add(payable);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("mgmtCount", management.size());
        summary.put("mgmtBaseTotal", mgmtBaseTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("mgmtPerformanceTotal", mgmtPerformanceTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("mgmtPayableTotal", mgmtPayableTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("mgmtPaidTotal", mgmtPaidTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("workerCount", workers.size());
        summary.put("workerQtyTotal", workerQtyTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("workerPayableTotal", workerPayableTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("workerPaidTotal", workerPaidTotal.setScale(2, RoundingMode.HALF_UP));
        summary.put("totalPayable", mgmtPayableTotal.add(workerPayableTotal).setScale(2, RoundingMode.HALF_UP));
        summary.put("totalPaid", mgmtPaidTotal.add(workerPaidTotal).setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cycle", cycleMap(cycle));
        result.put("cycles", cycleOptions(cycle));
        result.put("management", management);
        result.put("workers", workers);
        result.put("summary", summary);
        log.info("[FIN_WAGE][OVERVIEW][OUT] cycle={} mgmt={} workers={} totalPayable={}",
                cycle.getLabel(), management.size(), workers.size(), summary.get("totalPayable"));
        return result;
    }

    /**
     * 保存管理人员本期绩效工资：没有工资单则新建（草稿），已有草稿/驳回单则更新绩效与应发金额。
     * 应发金额 = 基础工资（员工档案 salary）+ 绩效 + 奖励 - 扣款。
     *
     * @param request 周期与绩效明细
     * @return 保存结果：周期、保存条数
     */
    @Transactional
    public Map<String, Object> saveManagement(FinanceWageSaveRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessValidationException("请先填写需要保存的绩效工资");
        }
        WageCycle cycle = WageCycle.fromStart(request.getCycleStart());
        log.info("[FIN_WAGE][SAVE_MGMT][IN] cycle={} items={}", cycle.getLabel(), request.getItems().size());
        int saved = 0;
        for (FinanceWageSaveRequest.Item item : request.getItems()) {
            if (item == null || item.getStaffId() == null) {
                continue;
            }
            List<Map<String, Object>> staffRows = jdbcTemplate.queryForList(
                    "SELECT s.staff_id AS staffId, s.staff_name AS staffName, s.dept_id AS deptId, s.salary,"
                            + " s.salary_type AS salaryType, s.status,"
                            + " (SELECT d.company_id FROM ct_gm.t_ct_dept d WHERE d.dept_id = s.dept_id AND d.is_del = 0 LIMIT 1) AS companyId"
                            + " FROM ct_gm.t_ct_staff s WHERE s.staff_id = ? AND s.is_del = 0",
                    item.getStaffId());
            if (staffRows.isEmpty()) {
                throw new BusinessValidationException("员工不存在或已删除");
            }
            Map<String, Object> staff = staffRows.get(0);
            Long staffCompanyId = toLong(staff.get("companyId"));
            Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
            if (filterCompanyId != null && !filterCompanyId.equals(staffCompanyId)) {
                throw new BusinessValidationException("员工不属于当前所选公司，无法保存绩效");
            }
            if (staffCompanyId == null || staffCompanyId <= 0) {
                throw new BusinessValidationException("员工未归属具体公司，无法生成工资单");
            }
            String staffName = String.valueOf(staff.get("staffName"));
            Integer salaryType = toInt(staff.get("salaryType"));
            Integer staffStatus = toInt(staff.get("status"));
            if (salaryType == null || salaryType != 1) {
                throw new BusinessValidationException("员工「" + staffName + "」不是底薪+绩效人员，不能填写管理绩效");
            }
            if (staffStatus == null || (staffStatus != 1 && staffStatus != 2)) {
                throw new BusinessValidationException("员工「" + staffName + "」已离职或停用，不能生成工资单");
            }
            BigDecimal performance = item.getPerformance() == null ? BigDecimal.ZERO : item.getPerformance();
            if (performance.signum() < 0) {
                throw new BusinessValidationException("员工「" + staffName + "」的绩效工资不能为负数");
            }
            performance = performance.setScale(2, RoundingMode.HALF_UP);
            BigDecimal base = toDecimal(staff.get("salary")).setScale(2, RoundingMode.HALF_UP);
            String bizKey = "C|" + cycle.getStart() + "~" + cycle.getEnd() + "|" + item.getStaffId();
            WgBill existing = billMapper.selectOne(new QueryWrapper<WgBill>()
                    .eq("biz_key", bizKey).last("LIMIT 1"));
            if (existing != null) {
                if (existing.getCompanyId() != null && !existing.getCompanyId().equals(staffCompanyId)) {
                    throw new BusinessValidationException("工资单「" + existing.getBillNo() + "」归属公司与员工不一致");
                }
                Integer status = existing.getStatus();
                if (status == null || (status != 1 && status != 8)) {
                    throw new BusinessValidationException("工资单「" + existing.getBillNo()
                            + "」已核对或已发放，不能再修改绩效");
                }
                existing.setAmountTime(base);
                existing.setPerformance(performance);
                BigDecimal payable = base.add(performance)
                        .add(toDecimal(existing.getBonus())).subtract(toDecimal(existing.getDeduct()))
                        .setScale(2, RoundingMode.HALF_UP);
                existing.setAmountPayable(payable);
                if (item.getRemark() != null) {
                    existing.setRemark(item.getRemark());
                }
                billMapper.updateById(existing);
            } else {
                WgBill bill = new WgBill();
                bill.setCompanyId(staffCompanyId);
                bill.setBillNo(codeGeneratorService.generate("WAGE_BILL").getPreviewCode());
                bill.setPeriod(cycle.getStart());
                bill.setPeriodEnd(cycle.getEnd());
                bill.setBillType(1);
                bill.setBizKey(bizKey);
                bill.setStaffId(item.getStaffId());
                bill.setDeptId(toLong(staff.get("deptId")));
                bill.setStaffCategory(2);
                bill.setWageType(2);
                bill.setQtyTotal(BigDecimal.ZERO);
                bill.setAmountPiece(BigDecimal.ZERO);
                bill.setAmountTime(base);
                bill.setPerformance(performance);
                bill.setAttendDays(BigDecimal.ZERO);
                bill.setBonus(BigDecimal.ZERO);
                bill.setDeduct(BigDecimal.ZERO);
                bill.setAmountPayable(base.add(performance).setScale(2, RoundingMode.HALF_UP));
                bill.setStatus(BizEnums.WageBillStatus.DRAFT.getCode());
                bill.setRemark(item.getRemark() == null || item.getRemark().isBlank()
                        ? cycle.getLabel() + " 管理工资" : item.getRemark());
                billMapper.insert(bill);
            }
            saved++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cycle", cycleMap(cycle));
        result.put("saved", saved);
        log.info("[FIN_WAGE][SAVE_MGMT][OUT] cycle={} saved={}", cycle.getLabel(), saved);
        return result;
    }

    /**
     * 财务核对确认工资单：管理员工资单（草稿）与工人计件工资单（待财务核对）均进入「待发放」。
     *
     * @param billIds 工资单ID列表
     * @return 确认条数
     */
    @Transactional
    public int confirm(List<Long> billIds) {
        List<WgBill> bills = requireBills(billIds);
        String now = LocalDateTime.now().format(TIME_FMT);
        Long userId = currentUserId();
        for (WgBill bill : bills) {
            int status = bill.getStatus() == null ? 0 : bill.getStatus();
            boolean mgmtDraft = isManagementBill(bill) && status == BizEnums.WageBillStatus.DRAFT.getCode();
            boolean workerWait = !isManagementBill(bill)
                    && status == BizEnums.WageBillStatus.WAIT_FINANCE.getCode();
            if (!mgmtDraft && !workerWait) {
                throw new BusinessValidationException("工资单「" + bill.getBillNo()
                        + "」当前状态不能核对确认（仅草稿管理工资单或待财务核对的计件工资单可确认）");
            }
            bill.setFinanceReviewedBy(userId);
            bill.setFinanceReviewedAt(now);
            bill.setStatus(BizEnums.WageBillStatus.WAIT_PAY.getCode());
            billMapper.updateById(bill);
        }
        // 关联的发放批次：本批次所有工资单都已核对（待发放/已发放）时，批次置为已核对
        List<Long> batchIds = new ArrayList<>();
        for (WgBill bill : bills) {
            if (bill.getPaymentBatchId() != null && !batchIds.contains(bill.getPaymentBatchId())) {
                batchIds.add(bill.getPaymentBatchId());
            }
        }
        for (Long batchId : batchIds) {
            refreshBatchAfterConfirm(batchId, userId, now);
        }
        log.info("[FIN_WAGE][CONFIRM][OUT] bills={} batches={}", bills.size(), batchIds.size());
        return bills.size();
    }

    /**
     * 确认发放工资单：待发放 → 已发放，回写实发金额、发放日期与发放人，并同步发放明细/批次。
     *
     * @param billIds 工资单ID列表
     * @return 发放条数
     */
    @Transactional
    public int pay(List<Long> billIds) {
        List<WgBill> bills = requireBills(billIds);
        String now = LocalDateTime.now().format(TIME_FMT);
        String today = LocalDate.now().toString();
        Long userId = currentUserId();
        List<Long> batchIds = new ArrayList<>();
        for (WgBill bill : bills) {
            int status = bill.getStatus() == null ? 0 : bill.getStatus();
            if (status != BizEnums.WageBillStatus.WAIT_PAY.getCode()) {
                throw new BusinessValidationException("工资单「" + bill.getBillNo() + "」当前不是待发放状态，不能确认发放");
            }
            bill.setStatus(BizEnums.WageBillStatus.PAID.getCode());
            bill.setPaidAmount(toDecimal(bill.getAmountPayable()).setScale(2, RoundingMode.HALF_UP));
            bill.setPayDate(today);
            bill.setPaidAt(now);
            bill.setPaidBy(userId);
            billMapper.updateById(bill);
            // 同步发放明细状态
            List<WgPaymentItem> items = itemMapper.selectList(new QueryWrapper<WgPaymentItem>()
                    .eq("bill_id", bill.getId()));
            for (WgPaymentItem item : items) {
                item.setStatus(2);
                item.setPaidAt(now);
                itemMapper.updateById(item);
            }
            if (bill.getPaymentBatchId() != null && !batchIds.contains(bill.getPaymentBatchId())) {
                batchIds.add(bill.getPaymentBatchId());
            }
        }
        for (Long batchId : batchIds) {
            refreshBatchAfterPay(batchId, userId, now);
        }
        log.info("[FIN_WAGE][PAY][OUT] bills={} batches={}", bills.size(), batchIds.size());
        return bills.size();
    }

    /** 批次内所有工资单均已核对（待发放或已发放）时，批次置为已核对。 */
    private void refreshBatchAfterConfirm(Long batchId, Long userId, String now) {
        List<WgBill> batchBills = billMapper.selectList(new QueryWrapper<WgBill>()
                .eq("payment_batch_id", batchId));
        boolean allConfirmed = !batchBills.isEmpty() && batchBills.stream()
                .allMatch(b -> b.getStatus() != null && (b.getStatus() == 6 || b.getStatus() == 7));
        if (!allConfirmed) {
            return;
        }
        WgPaymentBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            return;
        }
        if (batch.getStatus() == null || batch.getStatus() == BizEnums.WageBatchStatus.WAIT_FINANCE.getCode()) {
            batch.setStatus(BizEnums.WageBatchStatus.CHECKED.getCode());
            batch.setFinanceConfirmedBy(userId);
            batch.setFinanceConfirmedAt(now);
            batchMapper.updateById(batch);
        }
    }

    /** 批次内所有工资单均已发放时，批次置为已发放。 */
    private void refreshBatchAfterPay(Long batchId, Long userId, String now) {
        List<WgBill> batchBills = billMapper.selectList(new QueryWrapper<WgBill>()
                .eq("payment_batch_id", batchId));
        boolean allPaid = !batchBills.isEmpty() && batchBills.stream()
                .allMatch(b -> b.getStatus() != null && b.getStatus() == BizEnums.WageBillStatus.PAID.getCode());
        if (!allPaid) {
            return;
        }
        WgPaymentBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            return;
        }
        batch.setStatus(BizEnums.WageBatchStatus.PAID.getCode());
        batch.setPaidBy(userId);
        batch.setPaidAt(now);
        batchMapper.updateById(batch);
    }

    /**
     * 工人计件工资单明细：工资单基本信息 + 工资流水（报工明细）+ 发放记录。
     * <p>
     * 订单结算单按「员工 + 订单」取报工流水，月度结算单按「员工 + 工资月份」取报工流水；
     * 管理工资单（基础工资+绩效）没有计件流水，返回空列表。
     *
     * @param billId 工资单ID
     * @return 工资单信息、报工流水、发放记录、流水合计
     */
    public Map<String, Object> workerDetail(Long billId) {
        if (billId == null) {
            throw new BusinessValidationException("请选择要查看的工资单");
        }
        log.info("[FIN_WAGE][WORKER_DETAIL][IN] billId={}", billId);
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        String detailSql = WORKER_BASE_SQL + " WHERE b.is_del = 0 AND b.bill_id = ?"
                + (filterCompanyId == null ? "" : " AND b.company_id = ?");
        List<Map<String, Object>> rows = filterCompanyId == null
                ? jdbcTemplate.queryForList(detailSql, billId)
                : jdbcTemplate.queryForList(detailSql, billId, filterCompanyId);
        if (rows.isEmpty()) {
            throw new BusinessValidationException("工资单不存在或已删除");
        }
        Map<String, Object> row = rows.get(0);
        Long billCompanyId = toLong(row.get("companyId"));
        Long staffId = toLong(row.get("staffId"));
        Integer billType = toInt(row.get("billType"));
        Long orderId = toLong(row.get("orderId"));
        String period = row.get("period") == null ? null : String.valueOf(row.get("period"));
        boolean management = isManagementBizKey(row.get("bizKey"));

        Map<String, Object> bill = new LinkedHashMap<>();
        bill.put("billId", toLong(row.get("billId")));
        bill.put("billNo", row.get("billNo"));
        bill.put("billType", billType);
        bill.put("staffId", staffId);
        bill.put("staffCode", row.get("staffCode"));
        bill.put("staffName", row.get("staffName"));
        bill.put("deptName", row.get("deptName"));
        bill.put("orderId", orderId);
        bill.put("orderNo", row.get("orderNo"));
        bill.put("period", period);
        bill.put("periodEnd", row.get("periodEnd"));
        bill.put("qtyTotal", toDecimal(row.get("qtyTotal")).setScale(2, RoundingMode.HALF_UP));
        bill.put("amountPiece", toDecimal(row.get("amountPiece")).setScale(2, RoundingMode.HALF_UP));
        bill.put("bonus", toDecimal(row.get("bonus")).setScale(2, RoundingMode.HALF_UP));
        bill.put("deduct", toDecimal(row.get("deduct")).setScale(2, RoundingMode.HALF_UP));
        bill.put("amountPayable", toDecimal(row.get("amountPayable")).setScale(2, RoundingMode.HALF_UP));
        bill.put("paidAmount", toDecimal(row.get("paidAmount")).setScale(2, RoundingMode.HALF_UP));
        bill.put("status", toInt(row.get("status")));
        bill.put("batchNo", row.get("batchNo"));
        bill.put("leaderConfirmedAt", row.get("leaderConfirmedAt"));
        bill.put("laborReviewedAt", row.get("laborReviewedAt"));
        bill.put("submittedAt", row.get("submittedAt"));
        bill.put("submittedByName", row.get("submittedByName"));
        bill.put("financeReviewedAt", row.get("financeReviewedAt"));
        bill.put("paidAt", row.get("paidAt"));
        bill.put("payDate", row.get("payDate"));
        bill.put("remark", row.get("remark"));

        // 工资流水：报工明细（已审批 / 已结算）
        List<Map<String, Object>> reports = new ArrayList<>();
        BigDecimal reportQty = BigDecimal.ZERO;
        BigDecimal reportAmount = BigDecimal.ZERO;
        if (!management && staffId != null) {
            String reportSql = "SELECT r.report_id AS reportId, r.report_no AS reportNo, r.seq_no AS seqNo,"
                    + " DATE_FORMAT(r.work_date, '%Y-%m-%d') AS workDate, r.order_id AS orderId, o.order_no AS orderNo,"
                    + " r.process_stage AS processStage, r.qty AS qty, r.qty_reject AS qtyReject,"
                    + " r.price AS price, r.amount AS amount, r.status AS status,"
                    + " ls.staff_name AS leaderName, r.remark AS remark"
                    + " FROM ct_gm.t_pr_report r"
                    + " LEFT JOIN ct_gm.t_od_order o ON o.order_id = r.order_id"
                    + " LEFT JOIN ct_gm.t_ct_staff ls ON ls.staff_id = r.leader_id"
                    + " WHERE r.is_del = 0 AND r.staff_id = ? AND r.status IN (2, 3)"
                    + (billCompanyId == null ? "" : " AND r.company_id = ?")
                    + (orderId != null ? " AND r.order_id = ?" : " AND LEFT(r.work_date, 7) = ?")
                    + " ORDER BY r.work_date, r.report_id";
            List<Map<String, Object>> reportRows = orderId != null
                    ? (billCompanyId == null
                        ? jdbcTemplate.queryForList(reportSql, staffId, orderId)
                        : jdbcTemplate.queryForList(reportSql, staffId, billCompanyId, orderId))
                    : (billCompanyId == null
                        ? jdbcTemplate.queryForList(reportSql, staffId, period)
                        : jdbcTemplate.queryForList(reportSql, staffId, billCompanyId, period));
            for (Map<String, Object> reportRow : reportRows) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("reportId", toLong(reportRow.get("reportId")));
                item.put("reportNo", reportRow.get("reportNo"));
                item.put("seqNo", toInt(reportRow.get("seqNo")));
                item.put("workDate", reportRow.get("workDate"));
                item.put("orderNo", reportRow.get("orderNo"));
                item.put("processStage", toInt(reportRow.get("processStage")));
                item.put("qty", toDecimal(reportRow.get("qty")).setScale(2, RoundingMode.HALF_UP));
                item.put("qtyReject", toDecimal(reportRow.get("qtyReject")).setScale(2, RoundingMode.HALF_UP));
                item.put("price", toDecimal(reportRow.get("price")).setScale(4, RoundingMode.HALF_UP));
                item.put("amount", toDecimal(reportRow.get("amount")).setScale(2, RoundingMode.HALF_UP));
                item.put("status", toInt(reportRow.get("status")));
                item.put("leaderName", reportRow.get("leaderName"));
                item.put("remark", reportRow.get("remark"));
                reports.add(item);
                reportQty = reportQty.add(toDecimal(reportRow.get("qty")));
                reportAmount = reportAmount.add(toDecimal(reportRow.get("amount")));
            }
        }

        // 发放记录
        List<Map<String, Object>> payments = new ArrayList<>();
        String paymentSql = "SELECT i.payment_item_id AS itemId, i.amount AS amount,"
                + " i.payment_method AS paymentMethod, i.status AS status,"
                + " DATE_FORMAT(i.paid_at, '%Y-%m-%d %H:%i:%s') AS paidAt, pb.batch_no AS batchNo, i.remark AS remark"
                + " FROM ct_gm.t_wg_payment_item i"
                + " LEFT JOIN ct_gm.t_wg_payment_batch pb ON pb.payment_batch_id = i.payment_batch_id"
                + " WHERE i.is_del = 0 AND i.bill_id = ? ORDER BY i.payment_item_id";
        for (Map<String, Object> paymentRow : jdbcTemplate.queryForList(paymentSql, billId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("itemId", toLong(paymentRow.get("itemId")));
            item.put("amount", toDecimal(paymentRow.get("amount")).setScale(2, RoundingMode.HALF_UP));
            item.put("paymentMethod", toInt(paymentRow.get("paymentMethod")));
            item.put("status", toInt(paymentRow.get("status")));
            item.put("paidAt", paymentRow.get("paidAt"));
            item.put("batchNo", paymentRow.get("batchNo"));
            item.put("remark", paymentRow.get("remark"));
            payments.add(item);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("reportCount", reports.size());
        summary.put("reportQtyTotal", reportQty.setScale(2, RoundingMode.HALF_UP));
        summary.put("reportAmountTotal", reportAmount.setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("bill", bill);
        result.put("reports", reports);
        result.put("payments", payments);
        result.put("summary", summary);
        log.info("[FIN_WAGE][WORKER_DETAIL][OUT] billNo={} reports={} payments={}",
                bill.get("billNo"), reports.size(), payments.size());
        return result;
    }

    /** 是否管理工资单（基础工资+绩效，财务工资单页面生成）。 */
    private boolean isManagementBill(WgBill bill) {
        return isManagementBizKey(bill == null ? null : bill.getBizKey());
    }

    /** 业务键是否以 C| 开头（管理工资单）。 */
    private boolean isManagementBizKey(Object bizKey) {
        return bizKey != null && String.valueOf(bizKey).startsWith(MGMT_BIZ_KEY_PREFIX);
    }

    private List<WgBill> requireBills(List<Long> billIds) {
        if (billIds == null || billIds.isEmpty()) {
            throw new BusinessValidationException("请先勾选要处理的工资单");
        }
        List<WgBill> bills = billMapper.selectBatchIds(billIds);
        if (bills.isEmpty() || bills.size() != new java.util.HashSet<>(billIds).size()) {
            throw new BusinessValidationException("勾选的工资单不存在或无权访问");
        }
        Long companyId = bills.get(0).getCompanyId();
        if (companyId == null || companyId <= 0) {
            throw new BusinessValidationException("所选工资单未归属公司，无法处理");
        }
        for (WgBill bill : bills) {
            if (!companyId.equals(bill.getCompanyId())) {
                throw new BusinessValidationException("所选工资单必须属于同一公司，请切换公司后分别处理");
            }
        }
        return bills;
    }

    /** 可选周期：默认前后一年，再补上库中已生成过双月工资单的周期。 */
    private List<Map<String, Object>> cycleOptions(WageCycle current) {
        List<WageCycle> cycles = new ArrayList<>(WageCycle.options(1, 1));
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        String cycleSql = "SELECT DISTINCT period FROM ct_gm.t_wg_bill WHERE is_del = 0 AND bill_type = 1 AND period_end IS NOT NULL"
                + (filterCompanyId == null ? "" : " AND company_id = ?");
        List<Map<String, Object>> dbCycles = filterCompanyId == null
                ? jdbcTemplate.queryForList(cycleSql)
                : jdbcTemplate.queryForList(cycleSql, filterCompanyId);
        for (Map<String, Object> row : dbCycles) {
            Object period = row.get("period");
            if (period == null) {
                continue;
            }
            try {
                WageCycle cycle = WageCycle.fromStart(period.toString());
                if (cycles.stream().noneMatch(c -> c.getStart().equals(cycle.getStart()))) {
                    cycles.add(cycle);
                }
            } catch (BusinessValidationException ignored) {
                // 历史数据格式不合法时忽略
            }
        }
        if (cycles.stream().noneMatch(c -> c.getStart().equals(current.getStart()))) {
            cycles.add(current);
        }
        cycles.sort((a, b) -> b.getStart().compareTo(a.getStart()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (WageCycle cycle : cycles) {
            result.add(cycleMap(cycle));
        }
        return result;
    }

    private Map<String, Object> cycleMap(WageCycle cycle) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("start", cycle.getStart());
        map.put("end", cycle.getEnd());
        map.put("label", cycle.getLabel());
        return map;
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.longValue() : Long.valueOf(value.toString());
    }

    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number number ? number.intValue() : Integer.valueOf(value.toString());
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    }
}
