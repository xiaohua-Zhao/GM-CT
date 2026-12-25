package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlCutReportService;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.mapper.PrReportMapper;
import com.chengtai.fashionmgmt.module.wg.service.ReportScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * 裁剪报工业务实现。
 * <p>
 * 核心口径：裁剪报工一次可录多行规格，每行生成一条报工（待确认）；规格输入即新增，幂等写入字典。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlCutReportServiceImpl implements PlCutReportService {

    private static final String DICT_SIZE = "SIZE";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 裁剪大工序。 */
    private static final int STAGE_CUT = 1;

    private final PrReportMapper reportMapper;
    private final PlProdPlanMapper planMapper;
    private final PlPlanProcessMapper processMapper;
    private final PlTaskMapper taskMapper;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final SysStyleMapper styleMapper;
    private final SysCommonMapper commonMapper;
    private final CtStaffMapper staffMapper;
    private final ReportScopeService reportScopeService;
    private final CodeGeneratorService codeGeneratorService;

    // ===================== 初始化 =====================

    @Override
    public CutReportContext context() {
        ReportScopeService.Scope scope = reportScopeService.current();
        CutReportContext ctx = new CutReportContext();
        ctx.setStaffId(scope.staffId());
        ctx.setStaffName(scope.staffName());
        ctx.setDeptId(scope.deptId());
        ctx.setDeptName(scope.deptName());
        ctx.setRole(scope.role().name());
        ctx.setCanProxy(scope.canAudit());
        ctx.setWorkDate(LocalDate.now().format(DATE_FMT));
        ctx.setSizes(sizes());

        List<CutReportContext.PlanOption> options = new ArrayList<>();
        if (!scope.deptIds().isEmpty()) {
            List<PlProdPlan> plans = planMapper.selectList(new QueryWrapper<PlProdPlan>()
                    .eq("is_del", 0)
                    .in("dept_id", scope.deptIds())
                    .in("status", 2, 3)
                    .orderByAsc("prod_plan_id"));
            for (PlProdPlan plan : plans) {
                List<PlPlanProcess> cuts = selectCutProcesses(plan.getId());
                if (cuts.isEmpty()) {
                    continue;
                }
                PlPlanProcess cut = cuts.get(0);
                CutReportContext.PlanOption option = new CutReportContext.PlanOption();
                option.setProdPlanId(plan.getId());
                option.setProdPlanNo(plan.getProdPlanNo());
                option.setOrderId(plan.getOrderId());
                option.setPlanProcessId(cut.getId());
                option.setProcessName(cut.getProcessName());
                option.setPrice(nonNull(cut.getPrice()));
                option.setQtyPlan(nonNull(cut.getQtyPlan()));
                option.setQtyDone(nonNull(cut.getQtyDone()));
                option.setQtyLeft(nonNull(cut.getQtyPlan()).subtract(nonNull(cut.getQtyDone())).max(BigDecimal.ZERO));

                OdOrder order = plan.getOrderId() == null ? null : orderMapper.selectById(plan.getOrderId());
                if (order != null) {
                    option.setOrderNo(order.getOrderNo());
                }
                List<OdOrderItem> items = plan.getOrderId() == null ? List.of()
                        : orderItemMapper.selectList(new QueryWrapper<OdOrderItem>()
                        .eq("order_id", plan.getOrderId())
                        .orderByAsc("item_no"));
                if (!items.isEmpty()) {
                    OdOrderItem first = items.get(0);
                    option.setStyleCode(first.getStyleCode());
                    SysStyle style = first.getStyleId() == null ? null : styleMapper.selectById(first.getStyleId());
                    if (style != null) {
                        option.setStyleName(style.getStyleName());
                    }
                }
                java.util.Set<String> sizeSet = new LinkedHashSet<>();
                for (OdOrderItem item : items) {
                    if (StringUtils.hasText(item.getSize())) {
                        sizeSet.add(item.getSize().trim());
                    }
                }
                option.setSizeOptions(new ArrayList<>(sizeSet));
                options.add(option);
            }
        }
        ctx.setPlans(options);
        if (scope.canAudit() && scope.deptIds() != null && !scope.deptIds().isEmpty()) {
            List<CtStaff> staffs = staffMapper.selectList(new QueryWrapper<CtStaff>()
                    .eq("is_del", 0)
                    .in("dept_id", scope.deptIds())
                    .orderByAsc("staff_name"));
            List<CutReportContext.StaffOption> staffOptions = new ArrayList<>();
            for (CtStaff staff : staffs) {
                CutReportContext.StaffOption so = new CutReportContext.StaffOption();
                so.setStaffId(staff.getId());
                so.setStaffName(staff.getStaffName());
                so.setStaffCode(staff.getStaffCode());
                staffOptions.add(so);
            }
            ctx.setStaffs(staffOptions);
        }
        return ctx;
    }

    // ===================== 裁剪报工 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CutReportResult submit(CutReportRequest request) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (request.getProdPlanId() == null) {
            throw new BusinessValidationException("请选择要报工的生产计划");
        }
        List<CutReportRequest.Line> lines = request.getLines() == null ? List.of() : request.getLines();
        if (lines.isEmpty()) {
            throw new BusinessValidationException("请至少录入一行规格与件数");
        }

        PlProdPlan plan = planMapper.selectById(request.getProdPlanId());
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在或已删除");
        }
        if (!scope.deptIds().contains(plan.getDeptId()) && scope.role() != ReportScopeService.Role.PROD) {
            throw new BusinessValidationException("该生产计划不属于你所在的组，无法报工");
        }

        PlPlanProcess cutProcess = resolveCutProcess(plan.getId(), request.getPlanProcessId());
        if (plan.getOrderId() == null) {
            throw new BusinessValidationException("该生产计划没有关联订单，无法报工");
        }
        // 报工尽量挂上该计划裁剪阶段的任务，计划未下发任务时留空。
        Long taskId = resolveTaskId(plan.getId(), STAGE_CUT);

        Long staffId = request.getStaffId() == null ? scope.staffId() : request.getStaffId();
        if (!Objects.equals(staffId, scope.staffId()) && !scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以代其他工人报工");
        }
        CtStaff cutter = staffMapper.selectById(staffId);
        if (cutter == null) {
            throw new BusinessValidationException("未找到报工工人档案");
        }

        String workDate = StringUtils.hasText(request.getWorkDate())
                ? request.getWorkDate().trim() : LocalDate.now().format(DATE_FMT);

        BigDecimal price = nonNull(cutProcess.getPrice());
        String reportNo = codeGeneratorService.generate("PIECE_REPORT").getPreviewCode();
        Long operatorId = scope.staffId();

        CutReportResult result = new CutReportResult();
        result.setReportNo(reportNo);
        result.setWorkDate(workDate);

        int seqNo = 1;
        for (CutReportRequest.Line line : lines) {
            BigDecimal qty = nonNull(line.getQty());
            if (qty.signum() <= 0) {
                throw new BusinessValidationException("件数必须大于 0");
            }
            BigDecimal reject = nonNull(line.getQtyReject());
            if (reject.compareTo(qty) > 0) {
                throw new BusinessValidationException("不合格件数不能大于完成件数");
            }
            String sizeCode = StringUtils.hasText(line.getSizeCode()) ? line.getSizeCode().trim() : null;
            if (sizeCode != null) {
                ensureSize(sizeCode);
            }
            BigDecimal amount = qty.subtract(reject).multiply(price).setScale(2, RoundingMode.HALF_UP);

            PrReport report = new PrReport();
            report.setCompanyId(plan.getCompanyId());
            report.setDeptId(plan.getDeptId());
            report.setReportNo(reportNo);
            report.setSeqNo(seqNo++);
            report.setProdPlanId(plan.getId());
            report.setTaskId(taskId);
            report.setPlanProcessId(cutProcess.getId());
            report.setOrderId(plan.getOrderId());
            report.setProcessStage(STAGE_CUT);
            report.setLeaderId(request.getLeaderId() == null ? operatorId : request.getLeaderId());
            report.setStaffId(staffId);
            report.setWorkDate(workDate);
            report.setQty(qty);
            report.setQtyReject(reject);
            report.setPrice(price);
            report.setAmount(amount);
            report.setStatus(BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
            report.setRemark(StringUtils.hasText(line.getRemark()) ? line.getRemark() : request.getRemark());
            report.setCreatedBy(operatorId);
            reportMapper.insert(report);

            result.setTotalQty(result.getTotalQty().add(qty));
            result.setTotalAmount(result.getTotalAmount().add(amount));
        }
        log.info("[CUT_REPORT][OUT] reportNo={} staff={} rows={} qty={} amount={}",
                reportNo, staffId, lines.size(), result.getTotalQty(), result.getTotalAmount());
        return result;
    }

    // ===================== 规格字典 =====================

    private List<String> sizes() {
        List<SysCommon> rows = commonMapper.selectList(new QueryWrapper<SysCommon>()
                .eq("dict_type", DICT_SIZE).eq("is_del", 0).eq("status", 1)
                .orderByAsc("sort_no", "dict_id"));
        List<String> list = new ArrayList<>();
        for (SysCommon row : rows) {
            if (StringUtils.hasText(row.getDictCode())) {
                list.add(row.getDictCode().trim());
            }
        }
        return list;
    }

    /** 规格不存在则写入字典；幂等，重复调用不报错。 */
    private void ensureSize(String sizeCode) {
        String code = sizeCode == null ? null : sizeCode.trim();
        if (!StringUtils.hasText(code)) {
            return;
        }
        SysCommon exist = commonMapper.selectOne(new QueryWrapper<SysCommon>()
                .eq("dict_type", DICT_SIZE).eq("dict_code", code).last("LIMIT 1"));
        if (exist != null) {
            if (!Integer.valueOf(1).equals(exist.getStatus())) {
                exist.setStatus(1);
                commonMapper.updateById(exist);
            }
            return;
        }
        SysCommon max = commonMapper.selectOne(new QueryWrapper<SysCommon>()
                .eq("dict_type", DICT_SIZE).orderByDesc("sort_no").last("LIMIT 1"));
        int sortNo = max == null || max.getSortNo() == null ? 1 : max.getSortNo() + 1;
        SysCommon row = new SysCommon();
        row.setDictType(DICT_SIZE);
        row.setDictCode(code);
        row.setDictName(code);
        row.setSortNo(sortNo);
        row.setIsSystem(0);
        row.setStatus(1);
        row.setRemark("报工录入时自动新增");
        commonMapper.insert(row);
        log.info("[CUT_SIZE][ADD] code={} sort={}", code, sortNo);
    }

    // ===================== 内部工具 =====================

    private List<PlPlanProcess> selectCutProcesses(Long planId) {
        List<PlPlanProcess> list = processMapper.selectList(new QueryWrapper<PlPlanProcess>()
                .eq("prod_plan_id", planId)
                .eq("process_stage", STAGE_CUT)
                .eq("is_del", 0)
                .orderByAsc("seq_no", "plan_process_id"));
        return list == null ? List.of() : list;
    }

    /** 取该计划该阶段的工序任务；计划还没下发任务时返回 null，报工照样能保存。 */
    private Long resolveTaskId(Long prodPlanId, Integer stage) {
        List<PlTask> tasks = taskMapper.selectList(new QueryWrapper<PlTask>()
                .eq("prod_plan_id", prodPlanId)
                .eq("process_stage", stage)
                .eq("is_del", 0)
                .orderByAsc("task_id")
                .last("LIMIT 1"));
        return tasks.isEmpty() ? null : tasks.get(0).getId();
    }

    private PlPlanProcess resolveCutProcess(Long planId, Long planProcessId) {
        if (planProcessId != null) {
            PlPlanProcess process = processMapper.selectById(planProcessId);
            if (process == null || !Objects.equals(process.getProdPlanId(), planId)
                    || !Integer.valueOf(STAGE_CUT).equals(process.getProcessStage())) {
                throw new BusinessValidationException("所选工序不是该计划的裁剪工序");
            }
            return process;
        }
        List<PlPlanProcess> cuts = selectCutProcesses(planId);
        if (cuts.isEmpty()) {
            throw new BusinessValidationException("该生产计划没有裁剪工序，请先在计划里维护工序");
        }
        return cuts.get(0);
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}