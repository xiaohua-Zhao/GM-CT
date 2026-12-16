package com.chengtai.fashionmgmt.module.pl.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.dto.CutPackageSplitRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;
import com.chengtai.fashionmgmt.module.pl.entity.PlCutPackage;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlCutPackageMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlCutPackageService;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 裁片包业务实现。
 * <p>
 * 核心口径：
 * 1）裁剪报工一次可录多行规格，每行生成一条报工（待确认）与一个裁片包（待领用）；
 * 2）包号 PKG+日期+流水，二维码内容为 {QR_BASE_URL}/m/pkg/{包号}；
 * 3）规格输入即新增，幂等写入字典；
 * 4）拆分只允许「待领用」且同款同部位同规格的包，拆分不改工资。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlCutPackageServiceImpl implements PlCutPackageService {

    private static final String DICT_SIZE = "SIZE";
    private static final String CONFIG_TYPE = "SYS_CONFIG";
    private static final String CONFIG_QR_BASE = "QR_BASE_URL";
    private static final String DEFAULT_QR_BASE = "http://182.92.103.13";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 包状态。 */
    private static final int STATUS_WAIT_ISSUE = 1;
    private static final int STATUS_ISSUED = 2;
    private static final int STATUS_DONE = 3;
    private static final int STATUS_VOID = 4;

    /** 裁剪大工序。 */
    private static final int STAGE_CUT = 1;

    private final PlCutPackageMapper packageMapper;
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
        ctx.setQrBaseUrl(qrBaseUrl());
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
                    option.setColor(firstColor(items));
                }
                Set<String> sizeSet = new LinkedHashSet<>();
                for (OdOrderItem item : items) {
                    if (StringUtils.hasText(item.getSize())) {
                        sizeSet.add(item.getSize().trim());
                    }
                }
                option.setSizeOptions(new ArrayList<>(sizeSet));
                // 部位没有主数据：沿用该款上一次录入的部位，没有则为空由页面手填
                option.setPartName(lastPartName(option.getStyleCode()));
                options.add(option);
            }
        }
        ctx.setPlans(options);
        if (!options.isEmpty()) {
            ctx.setBedNo(nextBedNo(scope.deptId()));
        }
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
        String bedNo = StringUtils.hasText(request.getBedNo()) ? request.getBedNo().trim() : nextBedNo(plan.getDeptId());

        OdOrder order = plan.getOrderId() == null ? null : orderMapper.selectById(plan.getOrderId());
        String styleCode = null;
        String styleName = null;
        String color = request.getColor();
        if (plan.getOrderId() != null) {
            List<OdOrderItem> items = orderItemMapper.selectList(new QueryWrapper<OdOrderItem>()
                    .eq("order_id", plan.getOrderId()).orderByAsc("item_no"));
            if (!items.isEmpty()) {
                OdOrderItem first = items.get(0);
                styleCode = first.getStyleCode();
                SysStyle style = first.getStyleId() == null ? null : styleMapper.selectById(first.getStyleId());
                if (style != null) {
                    styleName = style.getStyleName();
                }
                if (!StringUtils.hasText(color)) {
                    color = firstColor(items);
                }
            }
        }
        String partName = StringUtils.hasText(request.getPartName())
                ? request.getPartName().trim() : lastPartName(styleCode);
        String fabric = StringUtils.hasText(request.getFabric()) ? request.getFabric().trim() : null;

        BigDecimal price = nonNull(cutProcess.getPrice());
        String reportNo = codeGeneratorService.generate("PIECE_REPORT").getPreviewCode();
        String baseUrl = qrBaseUrl();
        Long operatorId = scope.staffId();

        CutReportResult result = new CutReportResult();
        result.setReportNo(reportNo);
        result.setWorkDate(workDate);
        result.setBedNo(bedNo);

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

            String packageNo = codeGeneratorService.generate("PKG").getPreviewCode();
            PlCutPackage pkg = new PlCutPackage();
            pkg.setPackageNo(packageNo);
            pkg.setReportId(report.getId());
            pkg.setProdPlanId(plan.getId());
            pkg.setPlanProcessId(cutProcess.getId());
            pkg.setOrderId(plan.getOrderId());
            pkg.setOrderNo(order == null ? null : order.getOrderNo());
            pkg.setStyleCode(styleCode);
            pkg.setStyleName(styleName);
            pkg.setDeptId(plan.getDeptId());
            pkg.setCutterId(staffId);
            pkg.setCutterName(cutter.getStaffName());
            pkg.setPartName(partName);
            pkg.setSizeCode(sizeCode);
            pkg.setSizeName(sizeCode);
            pkg.setQty(qty);
            pkg.setColor(color);
            pkg.setFabric(fabric);
            pkg.setWorkDate(parseDate(workDate));
            pkg.setBedNo(bedNo);
            pkg.setStatus(STATUS_WAIT_ISSUE);
            pkg.setSplitFlag(0);
            pkg.setIssueQty(BigDecimal.ZERO);
            pkg.setShortQty(BigDecimal.ZERO);
            pkg.setQrUrl(baseUrl + "/m/pkg/" + packageNo);
            pkg.setRemark(StringUtils.hasText(line.getRemark()) ? line.getRemark() : request.getRemark());
            pkg.setCreatedBy(operatorId);
            packageMapper.insert(pkg);

            CutReportResult.Pkg view = new CutReportResult.Pkg();
            view.setId(pkg.getId());
            view.setPackageNo(packageNo);
            view.setSizeCode(sizeCode);
            view.setQty(qty);
            view.setQrUrl(pkg.getQrUrl());
            result.getPackages().add(view);

            result.setTotalQty(result.getTotalQty().add(qty));
            result.setTotalAmount(result.getTotalAmount().add(amount));
        }
        log.info("[CUT_REPORT][OUT] reportNo={} staff={} bed={} rows={} qty={} amount={}",
                reportNo, staffId, bedNo, lines.size(), result.getTotalQty(), result.getTotalAmount());
        return result;
    }

    // ===================== 列表与详情 =====================

    @Override
    public IPage<PlCutPackage> page(long current, long size, String keyword, Long prodPlanId,
                                    Integer status, String dateFrom, String dateTo) {
        ReportScopeService.Scope scope = reportScopeService.current();
        QueryWrapper<PlCutPackage> wrapper = new QueryWrapper<>();
        if (!scope.deptIds().isEmpty() && scope.role() != ReportScopeService.Role.PROD) {
            wrapper.in("dept_id", scope.deptIds());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like("package_no", kw).or().like("style_code", kw).or()
                    .like("style_name", kw).or().like("bed_no", kw)
                    .or().like("order_no", kw).or().like("color", kw));
        }
        if (prodPlanId != null) {
            wrapper.eq("prod_plan_id", prodPlanId);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        if (StringUtils.hasText(dateFrom)) {
            wrapper.ge("work_date", dateFrom.trim());
        }
        if (StringUtils.hasText(dateTo)) {
            wrapper.le("work_date", dateTo.trim());
        }
        wrapper.orderByDesc("package_id");
        return packageMapper.selectPage(new Page<>(current, size), wrapper);
    }

    @Override
    public PlCutPackage detail(Long id) {
        PlCutPackage pkg = packageMapper.selectById(id);
        if (pkg == null) {
            throw new BusinessValidationException("裁片包不存在");
        }
        return pkg;
    }

    // ===================== 拆分 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<PlCutPackage> split(CutPackageSplitRequest request) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以拆分裁片包");
        }
        List<Long> ids = request.getPackageIds();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessValidationException("请选择要拆分的裁片包");
        }
        List<PlCutPackage> packages = packageMapper.selectBatchIds(ids);
        if (packages.size() != ids.size()) {
            throw new BusinessValidationException("部分裁片包不存在，请刷新后重试");
        }
        PlCutPackage first = packages.get(0);
        for (PlCutPackage pkg : packages) {
            if (!Integer.valueOf(STATUS_WAIT_ISSUE).equals(pkg.getStatus())) {
                throw new BusinessValidationException("包 " + pkg.getPackageNo() + " 不是待领用状态，不能拆分");
            }
            if (!sameSpec(first, pkg)) {
                throw new BusinessValidationException("只能拆分同款、同部位、同规格、同材料的包，包 "
                        + pkg.getPackageNo() + " 与 " + first.getPackageNo() + " 不一致");
            }
        }
        BigDecimal total = packages.stream().map(p -> nonNull(p.getQty()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BigDecimal> parts = resolveParts(request, total);

        String mode = StringUtils.hasText(request.getMode()) ? request.getMode().trim().toUpperCase() : "AVG";
        // 原包作废
        for (PlCutPackage pkg : packages) {
            pkg.setStatus(STATUS_VOID);
            pkg.setSplitFlag(1);
            pkg.setRemark(appendRemark(pkg.getRemark(), "已拆分(" + mode + ")"));
            packageMapper.updateById(pkg);
        }
        // 生成新包
        List<PlCutPackage> created = new ArrayList<>();
        String parentNo = packages.stream().map(PlCutPackage::getPackageNo)
                .reduce((a, b) -> a + "," + b).orElse(null);
        if (parentNo != null && parentNo.length() > 32) {
            parentNo = packages.get(0).getPackageNo();
        }
        for (BigDecimal qty : parts) {
            String packageNo = codeGeneratorService.generate("PKG").getPreviewCode();
            PlCutPackage pkg = new PlCutPackage();
            pkg.setPackageNo(packageNo);
            pkg.setReportId(first.getReportId());
            pkg.setProdPlanId(first.getProdPlanId());
            pkg.setPlanProcessId(first.getPlanProcessId());
            pkg.setOrderId(first.getOrderId());
            pkg.setOrderNo(first.getOrderNo());
            pkg.setStyleCode(first.getStyleCode());
            pkg.setStyleName(first.getStyleName());
            pkg.setDeptId(first.getDeptId());
            pkg.setCutterId(first.getCutterId());
            pkg.setCutterName(first.getCutterName());
            pkg.setPartName(first.getPartName());
            pkg.setSizeCode(first.getSizeCode());
            pkg.setSizeName(first.getSizeName());
            pkg.setQty(qty);
            pkg.setColor(first.getColor());
            pkg.setFabric(first.getFabric());
            pkg.setWorkDate(first.getWorkDate());
            pkg.setBedNo(first.getBedNo());
            pkg.setStatus(STATUS_WAIT_ISSUE);
            pkg.setParentNo(parentNo);
            pkg.setSplitFlag(0);
            pkg.setIssueQty(BigDecimal.ZERO);
            pkg.setShortQty(BigDecimal.ZERO);
            pkg.setQrUrl(qrBaseUrl() + "/m/pkg/" + packageNo);
            pkg.setRemark(StringUtils.hasText(request.getRemark()) ? request.getRemark() : "由 " + parentNo + " 拆分");
            pkg.setCreatedBy(scope.staffId());
            packageMapper.insert(pkg);
            created.add(pkg);
        }
        log.info("[CUT_SPLIT][OUT] from={} mode={} total={} parts={}", parentNo, mode, total, parts.size());
        return created;
    }

    /** 计算拆分后的每份件数，合计必须等于原合计。 */
    private List<BigDecimal> resolveParts(CutPackageSplitRequest request, BigDecimal total) {
        String mode = StringUtils.hasText(request.getMode()) ? request.getMode().trim().toUpperCase() : "AVG";
        List<BigDecimal> parts = new ArrayList<>();
        if ("CUSTOM".equals(mode)) {
            List<BigDecimal> qtys = request.getQtys() == null ? List.of() : request.getQtys();
            if (qtys.isEmpty()) {
                throw new BusinessValidationException("请填写每一份的件数");
            }
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal q : qtys) {
                BigDecimal v = nonNull(q);
                if (v.signum() <= 0) {
                    throw new BusinessValidationException("每一份件数必须大于 0");
                }
                parts.add(v);
                sum = sum.add(v);
            }
            if (sum.compareTo(total) != 0) {
                throw new BusinessValidationException("拆分后合计 " + plain(sum) + " 件，与原合计 "
                        + plain(total) + " 件不一致，请调整");
            }
            return parts;
        }
        int count = request.getPartCount() == null ? 0 : request.getPartCount();
        if (count < 2) {
            throw new BusinessValidationException("拆分份数至少为 2");
        }
        if (BigDecimal.valueOf(count).compareTo(total) > 0) {
            throw new BusinessValidationException("拆分份数不能大于总件数 " + plain(total));
        }
        BigDecimal base = total.divide(BigDecimal.valueOf(count), 0, RoundingMode.DOWN);
        BigDecimal remainder = total.subtract(base.multiply(BigDecimal.valueOf(count)));
        int extra = remainder.intValue();
        for (int i = 0; i < count; i++) {
            parts.add(i < extra ? base.add(BigDecimal.ONE) : base);
        }
        return parts;
    }

    /** 两个包是否同款同部位同规格同材料。 */
    private boolean sameSpec(PlCutPackage a, PlCutPackage b) {
        return Objects.equals(a.getStyleCode(), b.getStyleCode())
                && Objects.equals(a.getPartName(), b.getPartName())
                && Objects.equals(a.getSizeCode(), b.getSizeCode())
                && Objects.equals(a.getColor(), b.getColor())
                && Objects.equals(a.getFabric(), b.getFabric());
    }

    // ===================== 领料与完工 =====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlCutPackage issue(String packageNo, BigDecimal issueQty, BigDecimal shortQty) {
        ReportScopeService.Scope scope = reportScopeService.current();
        PlCutPackage pkg = requirePackage(packageNo);
        if (!Integer.valueOf(STATUS_WAIT_ISSUE).equals(pkg.getStatus())) {
            throw new BusinessValidationException("包 " + packageNo + " 当前状态不是待领用，无需重复领料");
        }
        BigDecimal real = issueQty == null ? nonNull(pkg.getQty()) : issueQty;
        if (real.signum() <= 0) {
            throw new BusinessValidationException("实领件数必须大于 0");
        }
        BigDecimal shortValue = shortQty == null ? nonNull(pkg.getQty()).subtract(real).max(BigDecimal.ZERO) : shortQty;
        pkg.setStatus(STATUS_ISSUED);
        pkg.setIssueBy(scope.staffId());
        pkg.setIssueName(scope.staffName());
        pkg.setIssueTime(LocalDateTime.now());
        pkg.setIssueQty(real);
        pkg.setShortQty(shortValue);
        packageMapper.updateById(pkg);
        log.info("[CUT_ISSUE] packageNo={} by={} qty={} short={}", packageNo, scope.staffId(), real, shortValue);
        return pkg;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PlCutPackage finish(String packageNo) {
        ReportScopeService.Scope scope = reportScopeService.current();
        PlCutPackage pkg = requirePackage(packageNo);
        if (!Integer.valueOf(STATUS_ISSUED).equals(pkg.getStatus())) {
            throw new BusinessValidationException("包 " + packageNo + " 还未领用，不能完工");
        }
        pkg.setStatus(STATUS_DONE);
        pkg.setFinishBy(scope.staffId());
        pkg.setFinishTime(LocalDateTime.now());
        packageMapper.updateById(pkg);
        return pkg;
    }

    // ===================== 标签与扫码 =====================

    @Override
    public List<PlCutPackage> labels(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessValidationException("请选择要打印的裁片包");
        }
        List<PlCutPackage> list = packageMapper.selectBatchIds(ids);
        list.sort(Comparator.comparing(PlCutPackage::getPackageNo));
        return list;
    }

    @Override
    public PlCutPackage findByCode(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessValidationException("二维码内容为空");
        }
        String value = code.trim();
        int idx = value.indexOf("/m/pkg/");
        String packageNo = idx >= 0 ? value.substring(idx + "/m/pkg/".length()) : value;
        int query = packageNo.indexOf('?');
        if (query > 0) {
            packageNo = packageNo.substring(0, query);
        }
        if (packageNo.contains("|")) {
            packageNo = packageNo.substring(packageNo.lastIndexOf('|') + 1);
        }
        packageNo = packageNo.trim();
        if (packageNo.isEmpty()) {
            throw new BusinessValidationException("无法识别二维码内容：" + code);
        }
        return requirePackage(packageNo);
    }

    private PlCutPackage requirePackage(String packageNo) {
        PlCutPackage pkg = packageMapper.selectOne(new QueryWrapper<PlCutPackage>()
                .eq("package_no", packageNo).last("LIMIT 1"));
        if (pkg == null) {
            throw new BusinessValidationException("包号 " + packageNo + " 不存在");
        }
        return pkg;
    }

    // ===================== 规格字典 =====================

    @Override
    public List<String> sizes() {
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<String> addSize(String sizeCode) {
        if (!StringUtils.hasText(sizeCode)) {
            throw new BusinessValidationException("规格不能为空");
        }
        ensureSize(sizeCode.trim());
        return sizes();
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

    private String qrBaseUrl() {
        String value = reportScopeService.configValue(CONFIG_QR_BASE, DEFAULT_QR_BASE);
        if (!StringUtils.hasText(value)) {
            return DEFAULT_QR_BASE;
        }
        String base = value.trim();
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    /** 当天该组下一个床号。 */
    private String nextBedNo(Long deptId) {
        if (deptId == null) {
            return "1";
        }
        List<PlCutPackage> today = packageMapper.selectList(new QueryWrapper<PlCutPackage>()
                .eq("dept_id", deptId)
                .eq("work_date", LocalDate.now().format(DATE_FMT))
                .select("bed_no"));
        int max = 0;
        for (PlCutPackage pkg : today) {
            String bed = pkg.getBedNo();
            if (!StringUtils.hasText(bed)) {
                continue;
            }
            String digits = bed.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                try {
                    max = Math.max(max, Integer.parseInt(digits));
                } catch (NumberFormatException ignored) {
                    // 忽略异常床号
                }
            }
        }
        return String.valueOf(max + 1);
    }

    /** 该款上一次录入的部位。 */
    private String lastPartName(String styleCode) {
        if (!StringUtils.hasText(styleCode)) {
            return null;
        }
        List<PlCutPackage> list = packageMapper.selectList(new QueryWrapper<PlCutPackage>()
                .eq("style_code", styleCode)
                .isNotNull("part_name")
                .ne("part_name", "")
                .ne("status", STATUS_VOID)
                .orderByDesc("package_id")
                .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0).getPartName();
    }

    private String firstColor(List<OdOrderItem> items) {
        for (OdOrderItem item : items) {
            if (StringUtils.hasText(item.getColor())) {
                return item.getColor().trim();
            }
        }
        return null;
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value, DATE_FMT);
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private String appendRemark(String origin, String append) {
        if (!StringUtils.hasText(origin)) {
            return append;
        }
        String merged = origin + "；" + append;
        return merged.length() > 200 ? merged.substring(0, 200) : merged;
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String plain(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }
}