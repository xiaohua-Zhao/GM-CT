package com.chengtai.fashionmgmt.module.wg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlQrCodeService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysProcessMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.dto.MyReportContext;
import com.chengtai.fashionmgmt.module.wg.dto.MyReportSubmitRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportActionRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchResult;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportEntryContext;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportLine;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.mapper.PrReportMapper;
import com.chengtai.fashionmgmt.module.wg.service.ReportScopeService;
import com.chengtai.fashionmgmt.module.wg.service.WgReportEntryService;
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
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 每日报工录入服务。
 * <p>
 * 计件规则：一件工作量落在「订单 → 生产计划 → 计划工序（t_pl_plan_process）」这条链上。
 * 组长先确定当日订单，工序只能选该订单下生产计划指定流程（裁剪/缝制/剪线/整烫/包装/质检）里的工序；
 * 同一订单有多个计划时先建的计划先累计，计划内按工序顺序累计；
 * 一个计划下有多道工序时，只有这些工序都做到同一批件数，这道大工序的完成量才按齐套最小值推进。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WgReportEntryServiceImpl implements WgReportEntryService {

    /** 任务状态：已驳回。 */
    /** 报工状态：录入即生效，直接计入工资与进度。 */

    private final PlProdPlanMapper planMapper;
    private final PlTaskMapper taskMapper;
    private final PlPlanProcessMapper planProcessMapper;
    private final PrReportMapper reportMapper;
    private final ReportScopeService reportScopeService;
    private final OdOrderMapper orderMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final SysProcessMapper processMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final PlQrCodeService qrCodeService;
    private final CtDeptMapper deptMapper;

    @Override
    public WgReportEntryContext buildContext(Long deptId) {
        List<PlProdPlan> plans = planMapper.listReleased(deptId);

        Map<Long, List<PlProdPlan>> byOrder = new LinkedHashMap<>();
        for (PlProdPlan plan : plans) {
            byOrder.computeIfAbsent(plan.getOrderId(), key -> new ArrayList<>()).add(plan);
        }

        List<WgReportEntryContext.OrderBlock> orders = new ArrayList<>();
        for (Map.Entry<Long, List<PlProdPlan>> entry : byOrder.entrySet()) {
            WgReportEntryContext.OrderBlock orderBlock = new WgReportEntryContext.OrderBlock();
            orderBlock.setOrderId(entry.getKey());
            OdOrder order = orderMapper.selectActiveById(entry.getKey());
            if (order != null) {
                orderBlock.setOrderNo(order.getOrderNo());
                orderBlock.setQtyTotal(order.getQtyTotal());
                orderBlock.setOrderStatus(order.getStatus());
            }
            // 以计划指定的工序阶段归组：一个计划只属于一道大工序。
            Map<Integer, List<WgReportEntryContext.PlanBlock>> planBlocksByStage = new LinkedHashMap<>();
            for (PlProdPlan plan : entry.getValue()) {
                Integer stage = resolveStage(plan);
                if (stage == null) {
                    continue;
                }
                List<PlPlanProcess> processes = loadProcesses(plan.getId());
                if (processes.isEmpty()) {
                    continue;
                }
                PlTask task = taskMapper.selectByPlanStage(plan.getId(), stage);
                WgReportEntryContext.PlanBlock planBlock = new WgReportEntryContext.PlanBlock();
                planBlock.setProdPlanId(plan.getId());
                planBlock.setProdPlanNo(plan.getProdPlanNo());
                planBlock.setPlanStatus(plan.getStatus());
                planBlock.setProdProcess(stage);
                planBlock.setStageName(stageName(stage));
                if (task != null) {
                    planBlock.setTaskId(task.getId());
                    planBlock.setTaskNo(task.getTaskNo());
                }
                BigDecimal qtyPlan = BigDecimal.ZERO;
                BigDecimal qtyDone = BigDecimal.ZERO;
                List<WgReportEntryContext.ProcessBlock> blocks = new ArrayList<>();
                for (PlPlanProcess row : processes) {
                    WgReportEntryContext.ProcessBlock block = new WgReportEntryContext.ProcessBlock();
                    block.setPlanProcessId(row.getId());
                    block.setSeqNo(row.getSeqNo());
                    block.setProcessStage(stage);
                    block.setProcessName(row.getProcessName());
                    block.setQtyPlan(zero(row.getQtyPlan()));
                    block.setQtyDone(zero(row.getQtyDone()));
                    block.setRemainQty(nonNegative(zero(row.getQtyPlan()).subtract(zero(row.getQtyDone()))));
                    block.setPrice(zero(row.getPrice()));
                    block.setStatus(row.getStatus());
                    qtyPlan = qtyPlan.add(block.getQtyPlan());
                    qtyDone = qtyDone.add(block.getQtyDone());
                    blocks.add(block);
                }
                // 计划的完成量按工序齐套口径：取各工序完成量的最小值。
                BigDecimal kitDone = kitDone(processes);
                planBlock.setQtyPlan(qtyPlan);
                planBlock.setQtyDone(kitDone);
                planBlock.setRemainQty(nonNegative(qtyPlan.subtract(kitDone)));
                planBlock.setProcesses(blocks);
                planBlocksByStage.computeIfAbsent(stage, key -> new ArrayList<>()).add(planBlock);
            }
            List<WgReportEntryContext.StageBlock> stages = new ArrayList<>();
            for (Map.Entry<Integer, List<WgReportEntryContext.PlanBlock>> stageEntry : planBlocksByStage.entrySet()) {
                WgReportEntryContext.StageBlock stageBlock = new WgReportEntryContext.StageBlock();
                stageBlock.setProcessStage(stageEntry.getKey());
                stageBlock.setStageName(stageName(stageEntry.getKey()));
                BigDecimal qtyPlan = BigDecimal.ZERO;
                BigDecimal qtyDone = BigDecimal.ZERO;
                BigDecimal remain = BigDecimal.ZERO;
                for (WgReportEntryContext.PlanBlock planBlock : stageEntry.getValue()) {
                    qtyPlan = qtyPlan.add(planBlock.getQtyPlan());
                    qtyDone = qtyDone.add(planBlock.getQtyDone());
                    remain = remain.add(planBlock.getRemainQty());
                }
                stageBlock.setQtyPlan(qtyPlan);
                stageBlock.setQtyDone(qtyDone);
                stageBlock.setRemainQty(remain);
                // 工序展示价取该阶段第一条计划工序的单价，实际以提交时服务端取价为准。
                BigDecimal price = BigDecimal.ZERO;
                for (WgReportEntryContext.PlanBlock planBlock : stageEntry.getValue()) {
                    for (WgReportEntryContext.ProcessBlock processBlock : planBlock.getProcesses()) {
                        if (processBlock.getPrice() != null && processBlock.getPrice().signum() > 0) {
                            price = processBlock.getPrice();
                            break;
                        }
                    }
                    if (price.signum() > 0) {
                        break;
                    }
                }
                if (price.signum() <= 0) {
                    price = resolvePrice(entry.getKey(), stageEntry.getKey(), null, null);
                }
                stageBlock.setPrice(price);
                stageBlock.setPlans(stageEntry.getValue());
                stages.add(stageBlock);
            }
            orderBlock.setStages(stages);
            orders.add(orderBlock);
        }

        WgReportEntryContext context = new WgReportEntryContext();
        context.setOrders(orders);
        context.setLeaderId(currentUserId());
        if (orders.size() == 1) {
            context.setDefaultOrderId(orders.get(0).getOrderId());
        }
        return context;
    }

    @Override
    @Transactional
    public WgReportBatchResult createBatch(WgReportBatchRequest request) {
        log.info("[WG_REPORT][BATCH][IN] orderId={} stage={} workDate={} lines={}",
                request == null ? null : request.getOrderId(),
                request == null ? null : request.getProcessStage(),
                request == null ? null : request.getWorkDate(),
                request == null || request.getLines() == null ? 0 : request.getLines().size());
        if (request == null || request.getOrderId() == null) {
            throw new BusinessValidationException("请先确定当日生产的订单");
        }
        if (request.getProcessStage() == null) {
            throw new BusinessValidationException("请选择工序");
        }
        int stage = request.getProcessStage();
        if (stage < 1 || stage > 6) {
            throw new BusinessValidationException("工序阶段不合法");
        }
        if (!StringUtils.hasText(request.getWorkDate())) {
            throw new BusinessValidationException("请选择报工日期");
        }
        LocalDate workDate;
        try {
            workDate = LocalDate.parse(request.getWorkDate().trim());
        } catch (DateTimeParseException e) {
            throw new BusinessValidationException("报工日期格式应为 yyyy-MM-dd");
        }
        if (workDate.isAfter(LocalDate.now())) {
            throw new BusinessValidationException("报工日期不能晚于今天");
        }
        List<WgReportLine> lines = request.getLines();
        if (lines == null || lines.isEmpty()) {
            throw new BusinessValidationException("请至少录入一名工人的当日工作量");
        }

        // 1. 该订单已下发计划，按创建先后排序；只保留走当前工序阶段的计划。
        List<PlProdPlan> plans = planMapper.selectReleasedByOrderId(request.getOrderId());
        if (plans.isEmpty()) {
            throw new BusinessValidationException("该订单还没有已下发的生产计划，无法报工");
        }
        List<Slot> slots = new ArrayList<>();
        Map<Long, Slot> slotByProcessId = new HashMap<>();
        for (PlProdPlan plan : plans) {
            Integer planStage = resolveStage(plan);
            if (planStage == null || planStage != stage) {
                continue;
            }
            List<PlPlanProcess> processes = loadProcesses(plan.getId());
            if (processes.isEmpty()) {
                continue;
            }
            PlTask task = taskMapper.selectByPlanStage(plan.getId(), stage);
            // 任务状态与报工联动：已驳回/已完工的任务不允许再报工；待下发任务在报工时自动视为组长已领取。
            if (task != null) {
                if (Integer.valueOf(BizEnums.ProdTaskStatus.REJECTED.getCode()).equals(task.getStatus())) {
                    throw new BusinessValidationException("任务 " + task.getTaskNo()
                            + " 已被驳回，请先在计划页撤销驳回后再报工");
                }
                if (Integer.valueOf(BizEnums.ProdTaskStatus.DONE.getCode()).equals(task.getStatus())) {
                    throw new BusinessValidationException("任务 " + task.getTaskNo() + " 已完成，不能再报工");
                }
                if (BizEnums.ProdTaskStatus.DRAFT.matches(task.getStatus())) {
                    taskMapper.updateStatus(task.getId(), 3, null);
                }
            }
            Slot slot = new Slot(plan, task, processes);
            slots.add(slot);
            for (PlPlanProcess process : processes) {
                slotByProcessId.put(process.getId(), slot);
            }
        }
        if (slots.isEmpty()) {
            throw new BusinessValidationException("该订单在" + stageName(stage)
                    + "工序下没有计划工序，请先下发生产或在计划里维护工序");
        }

        String reportNo = codeGeneratorService.generate("PIECE_REPORT").getPreviewCode();
        Long leaderId = request.getLeaderId() != null ? request.getLeaderId() : currentUserId();
        Long createdBy = currentUserId();
        Map<Long, BigDecimal> consumed = new HashMap<>();
        List<WgReportBatchResult.Item> items = new ArrayList<>();
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        int seqNo = 1;

        // 2. 逐行（逐工人）把当日件数落到计划工序上。
        for (WgReportLine line : lines) {
            if (line.getStaffId() == null) {
                throw new BusinessValidationException("工作量明细缺少工人");
            }
            BigDecimal qty = zero(line.getQty());
            if (qty.signum() <= 0) {
                throw new BusinessValidationException("工人工作量必须大于 0");
            }
            BigDecimal reject = nonNegative(zero(line.getQtyReject()));
            if (reject.compareTo(qty) > 0) {
                throw new BusinessValidationException("不合格件数不能大于完成件数");
            }
            List<Allocation> allocations = new ArrayList<>();
            BigDecimal remaining = qty;
            BigDecimal remainingReject = reject;

            if (line.getPlanProcessId() != null) {
                // 指定了工序：件数只能落在该工序，且不能超过该工序剩余可报量。
                Slot slot = slotByProcessId.get(line.getPlanProcessId());
                if (slot == null) {
                    throw new BusinessValidationException("所选工序不属于该订单" + stageName(stage)
                            + "工序下的生产计划，请重新选择");
                }
                PlPlanProcess process = slot.findProcess(line.getPlanProcessId());
                BigDecimal capacity = slot.capacity(process, consumed);
                if (qty.compareTo(capacity) > 0) {
                    throw new BusinessValidationException("工序「" + process.getProcessName() + "」剩余可报 "
                            + plain(capacity) + " 件，本次录入 " + plain(qty) + " 件，请调整");
                }
                allocations.add(new Allocation(slot, process, qty));
                consumed.merge(process.getId(), qty, BigDecimal::add);
                remaining = BigDecimal.ZERO;
            } else {
                // 未指定工序：按先建计划、计划内按工序顺序自动累计。
                for (Slot slot : slots) {
                    if (remaining.signum() <= 0) {
                        break;
                    }
                    for (PlPlanProcess process : slot.processes) {
                        if (remaining.signum() <= 0) {
                            break;
                        }
                        BigDecimal capacity = slot.capacity(process, consumed);
                        if (capacity.signum() <= 0) {
                            continue;
                        }
                        BigDecimal take = remaining.min(capacity);
                        if (take.signum() <= 0) {
                            continue;
                        }
                        allocations.add(new Allocation(slot, process, take));
                        consumed.merge(process.getId(), take, BigDecimal::add);
                        remaining = remaining.subtract(take);
                    }
                }
            }
            if (remaining.signum() > 0) {
                throw new BusinessValidationException("订单 " + orderNo(request.getOrderId())
                        + " 的" + stageName(stage) + "可报量不足，还差 " + plain(remaining)
                        + " 件未分配（可能是计划工序已报满）");
            }

            // 3. 不合格件数按各工序分配件数比例拆分，最后一行补差。
            for (int i = 0; i < allocations.size(); i++) {
                Allocation allocation = allocations.get(i);
                BigDecimal approveQty;
                if (i == allocations.size() - 1) {
                    approveQty = remainingReject;
                } else {
                    approveQty = reject.multiply(allocation.qty).divide(qty, 2, RoundingMode.HALF_UP);
                    approveQty = approveQty.min(remainingReject);
                }
                remainingReject = remainingReject.subtract(approveQty);
                BigDecimal price = resolvePrice(request.getOrderId(), stage, allocation.process, line.getPrice());
                BigDecimal amount = allocation.qty.subtract(approveQty).multiply(price)
                        .setScale(2, RoundingMode.HALF_UP);

                PrReport report = new PrReport();
                report.setCompanyId(allocation.slot.plan.getCompanyId());
                report.setDeptId(allocation.slot.plan.getDeptId());
                report.setReportNo(reportNo);
                report.setSeqNo(seqNo++);
                report.setProdPlanId(allocation.slot.plan.getId());
                report.setTaskId(allocation.slot.task == null ? null : allocation.slot.task.getId());
                report.setPlanProcessId(allocation.process.getId());
                report.setOrderId(request.getOrderId());
                report.setProcessStage(stage);
                report.setLeaderId(leaderId);
                report.setStaffId(line.getStaffId());
                report.setWorkDate(workDate.toString());
                report.setQty(allocation.qty);
                report.setQtyReject(approveQty);
                report.setPrice(price);
                report.setAmount(amount);
                // 保存即「待确认」：进度与工资都要等确认后才生效。
                report.setStatus(BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
                report.setRemark(StringUtils.hasText(line.getRemark()) ? line.getRemark() : request.getRemark());
                report.setCreatedBy(createdBy);
                reportMapper.insert(report);

                WgReportBatchResult.Item item = new WgReportBatchResult.Item();
                item.setProdPlanId(allocation.slot.plan.getId());
                item.setProdPlanNo(allocation.slot.plan.getProdPlanNo());
                item.setTaskId(allocation.slot.task == null ? null : allocation.slot.task.getId());
                item.setPlanProcessId(allocation.process.getId());
                item.setPlanProcessName(allocation.process.getProcessName());
                item.setStaffId(line.getStaffId());
                item.setQty(allocation.qty);
                item.setQtyReject(approveQty);
                item.setPrice(price);
                item.setAmount(amount);
                items.add(item);

                totalQty = totalQty.add(allocation.qty);
                totalAmount = totalAmount.add(amount);
            }
        }

        // 4. 落库即止：本次报工状态为「待确认」。
        //    不推进计划工序进度、不生成/累计工资单、不做完工判定——
        //    进度由组长或生产部「确认」时推进（confirm），工资由「按订单生成工资单」时汇总。
        WgReportBatchResult result = new WgReportBatchResult();
        result.setReportNo(reportNo);
        result.setTotalQty(totalQty);
        result.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        result.setItems(items);
        log.info("[WG_REPORT][BATCH][OUT] reportNo={} lines={} qty={} amount={}",
                reportNo, items.size(), totalQty, result.getTotalAmount());
        return result;
    }

    // ===================== 工人自助报工 =====================

    @Override
    public MyReportContext myContext() {
        ReportScopeService.Scope scope = reportScopeService.current();
        MyReportContext context = new MyReportContext();
        context.setStaffId(scope.staffId());
        context.setStaffName(scope.staffName());
        context.setStaffCode(scope.staffCode());
        context.setDeptId(scope.deptId());
        context.setDeptName(scope.deptName());
        context.setRole(scope.role().name());
        context.setCanAudit(scope.canAudit());
        CtDept currentDept = scope.deptId() == null ? null : deptMapper.selectById(scope.deptId());
        Integer allowedStage = currentDept == null ? null : currentDept.getProcessStage();
        boolean stageConfigured = allowedStage != null;
        context.setStageConfigured(stageConfigured);
        context.setProcessStage(allowedStage);
        context.setStageName(allowedStage == null ? null : stageName(allowedStage));
        context.setRejectedCount(countByStatus(scope.staffId(), BizEnums.PieceReportStatus.REJECTED.getCode()));

        List<MyReportContext.PlanOption> options = new ArrayList<>();
        // 普通工人所属部门未配置大工序时不允许任选全部工序；管理员/生产负责人仍可查看全部。
        if (!stageConfigured && !scope.canAudit()) {
            context.setPlans(options);
            log.info("[WG_MY_CONTEXT] staffId={} role={} plans=0 stageConfigured=false", scope.staffId(), scope.role());
            return context;
        }
        if (!scope.deptIds().isEmpty()) {
            // 本组在产计划：已下达(2)与生产中(3) 两种状态；部门集合动态取自部门树，新增小组自动纳入。
            List<PlProdPlan> plans = planMapper.selectList(new QueryWrapper<PlProdPlan>()
                    .eq("is_del", 0)
                    .in("dept_id", scope.deptIds())
                    .in("status", 2, 3)
                    .orderByAsc("created_at", "prod_plan_id"));
            for (PlProdPlan plan : plans) {
                List<PlPlanProcess> processes = loadProcesses(plan.getId());
                if (stageConfigured) {
                    processes = processes.stream()
                            .filter(row -> Objects.equals(
                                    row.getProcessStage() == null ? plan.getProdProcess() : row.getProcessStage(),
                                    allowedStage))
                            .toList();
                }
                if (processes.isEmpty()) {
                    continue;
                }
                MyReportContext.PlanOption option = new MyReportContext.PlanOption();
                option.setProdPlanId(plan.getId());
                option.setProdPlanNo(plan.getProdPlanNo());
                option.setOrderId(plan.getOrderId());
                option.setProdQty(zero(plan.getProdQty()));
                option.setProdProcess(plan.getProdProcess());
                if (plan.getProdProcess() != null) {
                    option.setStageName(stageName(plan.getProdProcess()));
                }
                OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
                if (order != null) {
                    option.setOrderNo(order.getOrderNo());
                    option.setOrderName(order.getOrderName());
                }
                Map<Long, BigDecimal> pending = pendingQty(processes);
                List<MyReportContext.ProcessOption> processOptions = new ArrayList<>();
                for (PlPlanProcess row : processes) {
                    MyReportContext.ProcessOption processOption = new MyReportContext.ProcessOption();
                    processOption.setPlanProcessId(row.getId());
                    processOption.setProcessStage(row.getProcessStage());
                    processOption.setProcessName(row.getProcessName());
                    processOption.setQtyPlan(zero(row.getQtyPlan()));
                    processOption.setQtyDone(zero(row.getQtyDone()));
                    BigDecimal pendingQty = pending.getOrDefault(row.getId(), BigDecimal.ZERO);
                    processOption.setQtyPending(pendingQty);
                    processOption.setRemainQty(nonNegative(zero(row.getQtyPlan())
                            .subtract(zero(row.getQtyDone())).subtract(pendingQty)));
                    processOption.setPrice(zero(row.getPrice()));
                    processOptions.add(processOption);
                }
                option.setProcesses(processOptions);
                options.add(option);
            }
        }
        context.setPlans(options);
        log.info("[WG_MY_CONTEXT] staffId={} role={} plans={}", scope.staffId(), scope.role(), options.size());
        return context;
    }

    @Override
    @Transactional
    public PrReport mySubmit(MyReportSubmitRequest request) {
        if (request == null || request.getProdPlanId() == null) {
            throw new BusinessValidationException("请选择生产订单");
        }
        if (request.getPlanProcessId() == null) {
            throw new BusinessValidationException("请选择工序");
        }
        BigDecimal qty = zero(request.getQty());
        if (qty.signum() <= 0) {
            throw new BusinessValidationException("本次件数必须大于 0");
        }
        BigDecimal reject = nonNegative(zero(request.getQtyReject()));
        if (reject.compareTo(qty) > 0) {
            throw new BusinessValidationException("不合格件数不能大于本次件数");
        }
        if (!StringUtils.hasText(request.getWorkDate())) {
            throw new BusinessValidationException("请选择报工日期");
        }
        LocalDate workDate;
        try {
            workDate = LocalDate.parse(request.getWorkDate().trim());
        } catch (DateTimeParseException e) {
            throw new BusinessValidationException("报工日期格式应为 yyyy-MM-dd");
        }
        if (workDate.isAfter(LocalDate.now())) {
            throw new BusinessValidationException("报工日期不能晚于今天");
        }

        ReportScopeService.Scope scope = reportScopeService.current();
        PlProdPlan plan = planMapper.selectById(request.getProdPlanId());
        if (plan == null) {
            throw new BusinessValidationException("生产计划不存在或已删除");
        }
        if (!Integer.valueOf(2).equals(plan.getStatus()) && !Integer.valueOf(3).equals(plan.getStatus())) {
            throw new BusinessValidationException("该生产计划当前不是「已下达/生产中」，不能报工");
        }
        if (!scope.deptIds().contains(plan.getDeptId())) {
            throw new BusinessValidationException("该生产计划不属于你所在的组，无法报工");
        }
        PlPlanProcess process = planProcessMapper.selectById(request.getPlanProcessId());
        if (process == null || !plan.getId().equals(process.getProdPlanId())) {
            throw new BusinessValidationException("所选工序不属于该生产计划");
        }
        BigDecimal pendingQty = pendingQtyOf(process.getId());
        BigDecimal remain = nonNegative(zero(process.getQtyPlan())
                .subtract(zero(process.getQtyDone())).subtract(pendingQty));
        if (qty.compareTo(remain) > 0) {
            throw new BusinessValidationException("工序「" + process.getProcessName() + "」可报 "
                    + plain(remain) + " 件，本次填写 " + plain(qty) + " 件，请调整");
        }

        int stage = process.getProcessStage() == null
                ? (plan.getProdProcess() == null ? 2 : plan.getProdProcess())
                : process.getProcessStage();
        CtDept currentDept = scope.deptId() == null ? null : deptMapper.selectById(scope.deptId());
        Integer allowedStage = currentDept == null ? null : currentDept.getProcessStage();
        if (allowedStage != null && !Objects.equals(stage, allowedStage)) {
            throw new BusinessValidationException("当前部门【" + currentDept.getDeptName() + "】只能选择「"
                    + stageName(allowedStage) + "」阶段工序下的工序");
        }
        if (allowedStage == null && !scope.canAudit()) {
            String deptName = currentDept == null ? "未分配部门" : currentDept.getDeptName();
            throw new BusinessValidationException("当前部门【" + deptName + "】未配置阶段工序，请联系管理员在部门管理中设置后再报工");
        }
        BigDecimal price = resolvePrice(plan.getOrderId(), stage, process, null);
        BigDecimal amount = qty.subtract(reject).multiply(price).setScale(2, RoundingMode.HALF_UP);

        PrReport report = new PrReport();
        report.setCompanyId(plan.getCompanyId());
        report.setDeptId(plan.getDeptId());
        report.setReportNo(codeGeneratorService.generate("PIECE_REPORT").getPreviewCode());
        report.setSeqNo(1);
        report.setProdPlanId(plan.getId());
        report.setPlanProcessId(process.getId());
        report.setOrderId(plan.getOrderId());
        report.setProcessStage(stage);
        report.setLeaderId(leaderOfDept(plan.getDeptId()));
        report.setStaffId(scope.staffId());
        report.setWorkDate(workDate.toString());
        report.setQty(qty);
        report.setQtyReject(reject);
        report.setPrice(price);
        report.setAmount(amount);
        // 保存即待确认：不推进 qty_done、不生成工资单。
        report.setStatus(BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
        report.setRemark(request.getRemark());
        report.setCreatedBy(scope.staffId());
        reportMapper.insert(report);
        // 手动报工：组长勾选「扣减二维码进度」时，同步扣减对应二维码工序进度并写一条手动扣减记录。
        if (Boolean.TRUE.equals(request.getDeductQr())) {
            if (!scope.canAudit()) {
                throw new BusinessValidationException("只有组长或生产部负责人可以勾选扣减二维码进度");
            }
            qrCodeService.deductManual(report.getId(), plan.getOrderId(), request.getQrProcessId(),
                    process.getProcessName(), stage, qty, scope.staffId(), scope.staffName(),
                    plan.getDeptId(), workDate.toString(), scope.staffId(), "手动报工扣减二维码进度");
        }
        log.info("[WG_MY_SUBMIT] reportId={} staffId={} processId={} qty={} amount={} deductQr={}",
                report.getId(), scope.staffId(), process.getId(), qty, amount, request.getDeductQr());
        return report;
    }

    @Override
    public IPage<PrReport> myHistory(long current, long size, String dateFrom, String dateTo) {
        ReportScopeService.Scope scope = reportScopeService.current();
        QueryWrapper<PrReport> query = new QueryWrapper<PrReport>()
                .eq("staff_id", scope.staffId())
                .ge(StringUtils.hasText(dateFrom), "work_date", dateFrom)
                .le(StringUtils.hasText(dateTo), "work_date", dateTo)
                .orderByDesc("work_date", "report_id");
        return reportMapper.selectPage(new Page<>(current, size), query);
    }

    // ===================== 确认 / 退回 / 撤销确认 =====================

    @Override
    @Transactional
    public int confirm(WgReportActionRequest request) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以确认报工");
        }
        List<PrReport> reports = loadForAction(request, BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
        // 1. 按计划工序聚合本次要推进的件数，避免同一工序多条记录读到旧值。
        Map<Long, BigDecimal> addByProcess = new LinkedHashMap<>();
        Set<Long> planIds = new LinkedHashSet<>();
        for (PrReport report : reports) {
            if (report.getPlanProcessId() != null) {
                addByProcess.merge(report.getPlanProcessId(), zero(report.getQty()), BigDecimal::add);
            }
            if (report.getProdPlanId() != null) {
                planIds.add(report.getProdPlanId());
            }
        }
        // 2. 推进计划工序完成量，并刷新工序状态。
        for (Map.Entry<Long, BigDecimal> entry : addByProcess.entrySet()) {
            PlPlanProcess process = planProcessMapper.selectById(entry.getKey());
            if (process == null) {
                continue;
            }
            BigDecimal newDone = zero(process.getQtyDone()).add(entry.getValue());
            planProcessMapper.updateDone(process.getId(), newDone, processStatus(process, newDone));
        }
        // 3. 刷新计划的工序任务（齐套最小值）并做完工判定。
        for (Long planId : planIds) {
            PlProdPlan plan = planMapper.selectById(planId);
            if (plan == null) {
                continue;
            }
            List<PlPlanProcess> processes = loadProcesses(planId);
            Integer stage = resolveStage(plan);
            if (stage != null) {
                PlTask task = taskMapper.selectByPlanStage(planId, stage);
                if (task != null) {
                    BigDecimal kitDone = kitDone(processes);
                    taskMapper.updateQtyDone(task.getId(), kitDone, taskStatus(task, kitDone));
                }
            }
            finishPlanIfCompleted(plan);
        }
        // 4. 置为已确认。
        String now = now();
        Long auditor = scope.staffId();
        for (PrReport report : reports) {
            PrReport update = new PrReport();
            update.setId(report.getId());
            update.setStatus(BizEnums.PieceReportStatus.AUDITED.getCode());
            update.setAuditorId(auditor);
            update.setAuditTime(now);
            reportMapper.updateById(update);
        }
        log.info("[WG_REPORT][CONFIRM] auditor={} count={} processes={}", auditor, reports.size(), addByProcess.size());
        return reports.size();
    }

    @Override
    @Transactional
    public int reject(WgReportActionRequest request) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以退回报工");
        }
        if (!StringUtils.hasText(request.getReason())) {
            throw new BusinessValidationException("退回必须填写原因，便于工人修改");
        }
        List<PrReport> reports = loadForAction(request, BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
        String now = now();
        for (PrReport report : reports) {
            PrReport update = new PrReport();
            update.setId(report.getId());
            update.setStatus(BizEnums.PieceReportStatus.REJECTED.getCode());
            update.setAuditorId(scope.staffId());
            update.setAuditTime(now);
            String origin = StringUtils.hasText(report.getRemark()) ? report.getRemark() + "；" : "";
            update.setRemark(origin + "退回原因：" + request.getReason().trim());
            reportMapper.updateById(update);
            // 扫码报工被退回时，同步回滚二维码工序进度与扫码记录。
            qrCodeService.rollbackByReport(report.getId(), scope.staffId(), "报工被退回");
        }
        // 退回不动进度（本就没推进），余量随之释放。
        log.info("[WG_REPORT][REJECT] auditor={} count={} reason={}",
                scope.staffId(), reports.size(), request.getReason());
        return reports.size();
    }

    @Override
    @Transactional
    public int revokeConfirm(WgReportActionRequest request) {
        ReportScopeService.Scope scope = reportScopeService.current();
        if (!scope.canAudit()) {
            throw new BusinessValidationException("只有组长或生产部负责人可以撤销确认");
        }
        List<PrReport> reports = loadForAction(request, BizEnums.PieceReportStatus.AUDITED.getCode());
        Set<Long> planIds = new LinkedHashSet<>();
        for (PrReport report : reports) {
            if (report.getPlanProcessId() != null) {
                PlPlanProcess process = planProcessMapper.selectById(report.getPlanProcessId());
                if (process != null) {
                    BigDecimal newDone = nonNegative(zero(process.getQtyDone()).subtract(zero(report.getQty())));
                    planProcessMapper.updateDone(process.getId(), newDone, processStatus(process, newDone));
                }
            }
            if (report.getProdPlanId() != null) {
                planIds.add(report.getProdPlanId());
            }
            PrReport update = new PrReport();
            update.setId(report.getId());
            update.setStatus(BizEnums.PieceReportStatus.WAIT_AUDIT.getCode());
            update.setAuditorId(null);
            update.setAuditTime(null);
            reportMapper.updateById(update);
        }
        for (Long planId : planIds) {
            PlProdPlan plan = planMapper.selectById(planId);
            if (plan == null) {
                continue;
            }
            Integer stage = resolveStage(plan);
            if (stage != null) {
                PlTask task = taskMapper.selectByPlanStage(planId, stage);
                if (task != null) {
                    BigDecimal kitDone = kitDone(loadProcesses(planId));
                    taskMapper.updateQtyDone(task.getId(), kitDone, taskStatus(task, kitDone));
                }
            }
        }
        log.info("[WG_REPORT][REVOKE] auditor={} count={}", scope.staffId(), reports.size());
        return reports.size();
    }

    /** 取出待操作的报工，校验状态与数据范围。 */
    private List<PrReport> loadForAction(WgReportActionRequest request, int expectedStatus) {
        if (request == null || request.getReportIds() == null || request.getReportIds().isEmpty()) {
            throw new BusinessValidationException("请先勾选要操作的报工记录");
        }
        ReportScopeService.Scope scope = reportScopeService.current();
        List<PrReport> reports = reportMapper.selectBatchIds(request.getReportIds());
        if (reports.isEmpty()) {
            throw new BusinessValidationException("勾选的报工记录不存在或已删除");
        }
        for (PrReport report : reports) {
            if (!Integer.valueOf(expectedStatus).equals(report.getStatus())) {
                throw new BusinessValidationException("报工「" + report.getReportNo() + "」当前状态不允许该操作，请刷新后重试");
            }
            if (!reportScopeService.inScope(scope, report.getDeptId())) {
                throw new BusinessValidationException("无权操作其他组别的报工记录");
            }
        }
        return reports;
    }

    /** 某工序待确认的占用件数。 */
    private BigDecimal pendingQtyOf(Long planProcessId) {
        if (planProcessId == null) {
            return BigDecimal.ZERO;
        }
        List<PrReport> rows = reportMapper.selectList(new QueryWrapper<PrReport>()
                .eq("plan_process_id", planProcessId)
                .eq("status", BizEnums.PieceReportStatus.WAIT_AUDIT.getCode()));
        BigDecimal sum = BigDecimal.ZERO;
        for (PrReport row : rows) {
            sum = sum.add(zero(row.getQty()));
        }
        return sum;
    }

    /** 一批工序各自的待确认占用件数。 */
    private Map<Long, BigDecimal> pendingQty(Collection<PlPlanProcess> processes) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (processes == null || processes.isEmpty()) {
            return result;
        }
        List<Long> ids = new ArrayList<>();
        for (PlPlanProcess row : processes) {
            ids.add(row.getId());
        }
        List<PrReport> rows = reportMapper.selectList(new QueryWrapper<PrReport>()
                .in("plan_process_id", ids)
                .eq("status", BizEnums.PieceReportStatus.WAIT_AUDIT.getCode()));
        for (PrReport row : rows) {
            if (row.getPlanProcessId() != null) {
                result.merge(row.getPlanProcessId(), zero(row.getQty()), BigDecimal::add);
            }
        }
        return result;
    }

    private int countByStatus(Long staffId, int status) {
        Long count = reportMapper.selectCount(new QueryWrapper<PrReport>()
                .eq("staff_id", staffId)
                .eq("status", status));
        return count == null ? 0 : count.intValue();
    }

    private Long leaderOfDept(Long deptId) {
        return reportScopeService.leaderOfDept(deptId);
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 计划完工判定：该计划下所有工序行的完成量都达到计划量，则计划置已完工；
     * 订单下所有已建计划都完工，则订单置生产完成（70）并写状态日志。
     */
    private void finishPlanIfCompleted(PlProdPlan plan) {
        List<PlPlanProcess> rows = loadProcesses(plan.getId());
        if (rows.isEmpty()) {
            return;
        }
        for (PlPlanProcess row : rows) {
            BigDecimal planQty = zero(row.getQtyPlan());
            if (planQty.signum() <= 0) {
                continue;
            }
            if (zero(row.getQtyDone()).compareTo(planQty) < 0) {
                return;
            }
        }
        if (!BizEnums.ProdPlanStatus.DONE.matches(plan.getStatus())) {
            planMapper.markFinished(plan.getId());
            log.info("[PL_PROD_PLAN][FINISH] planId={} planNo={} 全部工序完成，计划置完工",
                    plan.getId(), plan.getProdPlanNo());
        }
        List<PlProdPlan> orderPlans = planMapper.listByOrderId(plan.getOrderId());
        if (orderPlans.isEmpty()) {
            return;
        }
        for (PlProdPlan item : orderPlans) {
            if (!BizEnums.ProdPlanStatus.DONE.matches(item.getStatus())) {
                return;
            }
        }
        OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
        if (order == null
                || BizEnums.OrderStatus.PRODUCTION_COMPLETED.matches(order.getStatus())
                || BizEnums.OrderStatus.CLOSED.matches(order.getStatus())) {
            return;
        }
        int changed = orderMapper.updateStatusIfCurrent(order.getId(),
                BizEnums.OrderStatus.PRODUCING.getCode(), BizEnums.OrderStatus.PRODUCTION_COMPLETED.getCode());
        if (changed != 1) {
            log.warn("[OD_ORDER][FINISH_SKIPPED] orderId={} currentStatus={} reason=not producing",
                    order.getId(), order.getStatus());
            return;
        }
        orderMapper.insertStatusLog(order.getId(), order.getDeptId(),
                BizEnums.OrderStatus.PRODUCING.getCode(), BizEnums.OrderStatus.PRODUCTION_COMPLETED.getCode(),
                currentUserId(), "生产计划全部完工：" + plan.getProdPlanNo());
        log.info("[OD_ORDER][FINISH] orderId={} orderNo={} 计划全部完工，订单置生产完成",
                order.getId(), order.getOrderNo());
    }

    /** 计划走哪道大工序：优先取计划上的 prod_process，历史数据回落到工序任务。 */
    private Integer resolveStage(PlProdPlan plan) {
        if (plan.getProdProcess() != null) {
            return plan.getProdProcess();
        }
        List<PlTask> tasks = taskMapper.listByPlanId(plan.getId());
        return tasks.isEmpty() ? null : tasks.get(0).getProcessStage();
    }

    private List<PlPlanProcess> loadProcesses(Long prodPlanId) {
        return planProcessMapper.listByPlanId(prodPlanId);
    }

    /** 齐套完成量：计划下各工序完成件数的最小值。 */
    private BigDecimal kitDone(List<PlPlanProcess> processes) {
        BigDecimal min = null;
        for (PlPlanProcess process : processes) {
            BigDecimal done = zero(process.getQtyDone());
            min = min == null ? done : min.min(done);
        }
        return min == null ? BigDecimal.ZERO : min;
    }

    /** 工序状态：达到计划量即已完成，有进展则为生产中。 */
    private Integer processStatus(PlPlanProcess process, BigDecimal done) {
        BigDecimal plan = zero(process.getQtyPlan());
        if (plan.signum() > 0 && done.compareTo(plan) >= 0) {
            return BizEnums.ProdProcessStatus.DONE.getCode();
        }
        return done.signum() > 0 ? BizEnums.ProdProcessStatus.RUNNING.getCode() : 1;
    }

    /**
     * 单价取值顺序：手工指定 → 计划工序单价 → 款式工序价（含难度系数）→ 工序基础价 → 0。
     */
    private BigDecimal resolvePrice(Long orderId, int stage, PlPlanProcess process, BigDecimal manualPrice) {
        if (manualPrice != null && manualPrice.signum() > 0) {
            return manualPrice;
        }
        if (process != null && process.getPrice() != null && process.getPrice().signum() > 0) {
            return process.getPrice();
        }
        for (SysStyleProcess styleProcess : styleProcessMapper.selectByOrderId(orderId)) {
            if (matchStage(styleProcess.getProcessType(), styleProcess.getProcessName(), stage)
                    && styleProcess.getPiecePrice() != null && styleProcess.getPiecePrice().signum() > 0) {
                BigDecimal rate = styleProcess.getDifficultyRate() == null ? BigDecimal.ONE : styleProcess.getDifficultyRate();
                return styleProcess.getPiecePrice().multiply(rate).setScale(4, RoundingMode.HALF_UP);
            }
        }
        BigDecimal fallback = basePriceByStage(stage);
        return fallback == null ? BigDecimal.ZERO : fallback;
    }

    /**
     * 取该阶段的工序基础价：阶段匹配条件集中在 SysProcessMapper.xml 的 findBasePriceByStage，
     * 条件全部下推到 SQL，只回表命中价最低排序的第一行。
     * 早期写法是每次报工都把整张启用工序表拉回内存再逐行 matchStage，工序越多越浪费。
     */
    private BigDecimal basePriceByStage(int stage) {
        return processMapper.findBasePriceByStage(stage);
    }

    /** 工序归类：优先按工序字典的类别（裁剪1/车缝2/整烫4/包装5/检验6），再按名称兜底（剪线等）。 */
    private boolean matchStage(Integer processType, String processName, int stage) {
        int mapped = processType == null ? 0 : switch (processType) {
            case 1 -> 1;
            case 2, 3 -> 2;
            case 4 -> 4;
            case 5 -> 5;
            case 6 -> 6;
            default -> 0;
        };
        if (mapped == stage) {
            return true;
        }
        if (!StringUtils.hasText(processName)) {
            return false;
        }
        String name = processName.replace(" ", "");
        return switch (stage) {
            case 1 -> name.contains("裁剪") || name.contains("裁床");
            case 2 -> name.contains("缝") || name.contains("锁边");
            case 3 -> name.contains("剪线") || name.contains("修线");
            case 4 -> name.contains("烫");
            case 5 -> name.contains("包装");
            case 6 -> name.contains("质检") || name.contains("检验");
            default -> false;
        };
    }

    /** 任务状态：达到计划量即已完成，有进展则为生产中。 */
    private Integer taskStatus(PlTask task, BigDecimal done) {
        BigDecimal plan = zero(task.getQtyPlan());
        if (plan.signum() > 0 && done.compareTo(plan) >= 0) {
            return BizEnums.ProdTaskStatus.DONE.getCode();
        }
        Integer current = task.getStatus();
        if (current != null && current == BizEnums.ProdTaskStatus.DONE.getCode()) {
            return BizEnums.ProdTaskStatus.PRODUCING.getCode();
        }
        return done.signum() > 0 ? BizEnums.ProdTaskStatus.PRODUCING.getCode() : (current == null ? 1 : current);
    }

    private String orderNo(Long orderId) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        return order == null ? "订单#" + orderId : order.getOrderNo();
    }

    private String stageName(int stage) {
        return java.util.Arrays.stream(BizEnums.ProcessStage.values())
                .filter(item -> item.matches(stage))
                .map(BizEnums.ProcessStage::getLabel)
                .findFirst()
                .orElse("工序" + stage);
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal nonNegative(BigDecimal value) {
        return value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    /** 一个计划在当前大工序上的可报单元，包含该计划的所有工序。 */
    private static final class Slot {
        private final PlProdPlan plan;
        private final PlTask task;
        private final List<PlPlanProcess> processes;

        private Slot(PlProdPlan plan, PlTask task, List<PlPlanProcess> processes) {
            this.plan = plan;
            this.task = task;
            this.processes = processes;
        }

        private PlPlanProcess findProcess(Long planProcessId) {
            for (PlPlanProcess process : processes) {
                if (process.getId().equals(planProcessId)) {
                    return process;
                }
            }
            return null;
        }

        /** 某工序本次还能报多少件：计划量 - 已完成 - 本批次已分配。 */
        private BigDecimal capacity(PlPlanProcess process, Map<Long, BigDecimal> consumed) {
            BigDecimal planQty = process.getQtyPlan() == null ? BigDecimal.ZERO : process.getQtyPlan();
            BigDecimal doneQty = process.getQtyDone() == null ? BigDecimal.ZERO : process.getQtyDone();
            BigDecimal remain = planQty.subtract(doneQty.add(consumed.getOrDefault(process.getId(), BigDecimal.ZERO)));
            return remain.signum() < 0 ? BigDecimal.ZERO : remain;
        }
    }

    /** 一行工作量在某个计划工序上的分配结果。 */
    private static final class Allocation {
        private final Slot slot;
        private final PlPlanProcess process;
        private final BigDecimal qty;

        private Allocation(Slot slot, PlPlanProcess process, BigDecimal qty) {
            this.slot = slot;
            this.process = process;
            this.qty = qty;
        }
    }
}
