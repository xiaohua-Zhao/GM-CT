package com.chengtai.fashionmgmt.module.wg.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlPlanProcessMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysProcess;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysProcessMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchResult;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportEntryContext;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportLine;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import com.chengtai.fashionmgmt.module.wg.mapper.PrReportMapper;
import com.chengtai.fashionmgmt.module.wg.mapper.WgBillMapper;
import com.chengtai.fashionmgmt.module.wg.service.WgReportEntryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    private static final int PLAN_STATUS_WAIT_PRODUCE = 2;
    private static final int PLAN_STATUS_PRODUCING = 3;
    private static final int TASK_STATUS_PICKED = 3;
    private static final int TASK_STATUS_PRODUCING = 4;
    private static final int TASK_STATUS_DONE = 5;
    /** 任务状态：已驳回。 */
    private static final int TASK_STATUS_REJECTED = 8;
    private static final int PROCESS_STATUS_PRODUCING = 2;
    private static final int PROCESS_STATUS_DONE = 3;
    /** 报工状态：录入即生效，直接计入工资与进度。 */
    private static final int REPORT_STATUS_POSTED = 2;
    private static final int[] STAGES = {1, 2, 3, 4, 5, 6};
    private static final String[] STAGE_NAMES = {"", "裁剪", "缝制", "剪线", "整烫", "包装", "质检"};

    private final PlProdPlanMapper planMapper;
    private final PlTaskMapper taskMapper;
    private final PlPlanProcessMapper planProcessMapper;
    private final PrReportMapper reportMapper;
    private final WgBillMapper billMapper;
    private final OdOrderMapper orderMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final SysProcessMapper processMapper;
    private final CodeGeneratorService codeGeneratorService;

    @Override
    public WgReportEntryContext buildContext(Long deptId) {
        QueryWrapper<PlProdPlan> query = new QueryWrapper<PlProdPlan>()
                .eq("is_del", 0)
                .in("status", PLAN_STATUS_WAIT_PRODUCE, PLAN_STATUS_PRODUCING)
                .orderByAsc("created_at", "prod_plan_id");
        if (deptId != null) {
            query.eq("dept_id", deptId);
        }
        List<PlProdPlan> plans = planMapper.selectList(query);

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
                if (Integer.valueOf(TASK_STATUS_REJECTED).equals(task.getStatus())) {
                    throw new BusinessValidationException("任务 " + task.getTaskNo()
                            + " 已被驳回，请先在计划页撤销驳回后再报工");
                }
                if (Integer.valueOf(TASK_STATUS_DONE).equals(task.getStatus())) {
                    throw new BusinessValidationException("任务 " + task.getTaskNo() + " 已完成，不能再报工");
                }
                if (Integer.valueOf(1).equals(task.getStatus())) {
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
                report.setStatus(REPORT_STATUS_POSTED);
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

        // 4. 回写计划工序累计量，并刷新计划的工序任务状态（齐套最小值）。
        for (Slot slot : slots) {
            BigDecimal kitDone = null;
            for (PlPlanProcess process : slot.processes) {
                BigDecimal newDone = zero(process.getQtyDone()).add(consumed.getOrDefault(process.getId(), BigDecimal.ZERO));
                planProcessMapper.updateDone(process.getId(), newDone, processStatus(process, newDone));
                kitDone = kitDone == null ? newDone : kitDone.min(newDone);
            }
            BigDecimal taskDone = kitDone == null ? BigDecimal.ZERO : kitDone;
            if (slot.task != null) {
                taskMapper.updateQtyDone(slot.task.getId(), taskDone, taskStatus(slot.task, taskDone));
            }
            for (WgReportBatchResult.Item item : items) {
                if (item.getProdPlanId().equals(slot.plan.getId())) {
                    item.setTaskQtyDone(taskDone);
                    item.setTaskQtyPlan(zero(slot.plan.getProdQty()));
                }
            }
        }

        // 5. 计件工资：按「员工 + 工资月份」把本次报工累计到工资单，报工即产生工资单草稿。
        Map<Long, BigDecimal[]> wages = new LinkedHashMap<>();
        for (WgReportBatchResult.Item item : items) {
            BigDecimal[] acc = wages.computeIfAbsent(item.getStaffId(),
                    key -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            acc[0] = acc[0].add(zero(item.getQty()));
            acc[1] = acc[1].add(zero(item.getAmount()));
        }
        for (Map.Entry<Long, BigDecimal[]> entry : wages.entrySet()) {
            accumulateWageBill(entry.getKey(), workDate, entry.getValue()[0], entry.getValue()[1]);
        }

        // 6. 完工判定：计划下全部工序达到计划量即计划完工；订单下已建计划全部完工即订单完成。
        for (Slot slot : slots) {
            finishPlanIfCompleted(slot.plan);
        }

        WgReportBatchResult result = new WgReportBatchResult();
        result.setReportNo(reportNo);
        result.setTotalQty(totalQty);
        result.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        result.setItems(items);
        log.info("[WG_REPORT][BATCH][OUT] reportNo={} lines={} qty={} amount={}",
                reportNo, items.size(), totalQty, result.getTotalAmount());
        return result;
    }

    /**
     * 把本次计件量累计到「员工 + 工资月份」的工资单：
     * 没有工资单就建一张草稿，已有则累加计件数量与计件工资并重算应发；
     * 已发放（有实发金额或发放日期）的工资单不再叠加工资，避免覆盖已结算数据。
     */
    private void accumulateWageBill(Long staffId, LocalDate workDate, BigDecimal qty, BigDecimal amount) {
        if (staffId == null) {
            return;
        }
        String period = workDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"));
        WgBill bill = billMapper.selectOne(new QueryWrapper<WgBill>()
                .eq("staff_id", staffId).eq("period", period).eq("is_del", 0).last("LIMIT 1"));
        BigDecimal piece = amount.setScale(2, RoundingMode.HALF_UP);
        if (bill == null) {
            WgBill created = new WgBill();
            created.setBillNo(codeGeneratorService.generate("WAGE_BILL").getPreviewCode());
            created.setPeriod(period);
            created.setStaffId(staffId);
            created.setQtyTotal(qty);
            created.setAmountPiece(piece);
            created.setAmountTime(BigDecimal.ZERO);
            created.setAttendDays(BigDecimal.ZERO);
            created.setBonus(BigDecimal.ZERO);
            created.setDeduct(BigDecimal.ZERO);
            created.setAmountPayable(piece);
            created.setStatus(1);
            created.setRemark("由每日报工自动汇总");
            billMapper.insert(created);
            log.info("[WG_BILL][AUTO][CREATE] staffId={} period={} qty={} piece={}",
                    staffId, period, qty, piece);
            return;
        }
        if (zero(bill.getPaidAmount()).signum() > 0 || StringUtils.hasText(bill.getPayDate())) {
            log.warn("[WG_BILL][AUTO][SKIP] 工资单已发放 staffId={} period={}", staffId, period);
            return;
        }
        BigDecimal qtyTotal = zero(bill.getQtyTotal()).add(qty);
        BigDecimal pieceTotal = zero(bill.getAmountPiece()).add(piece).setScale(2, RoundingMode.HALF_UP);
        bill.setQtyTotal(qtyTotal);
        bill.setAmountPiece(pieceTotal);
        bill.setAmountPayable(pieceTotal.add(zero(bill.getAmountTime()))
                .add(zero(bill.getBonus())).subtract(zero(bill.getDeduct()))
                .setScale(2, RoundingMode.HALF_UP));
        billMapper.updateById(bill);
        log.info("[WG_BILL][AUTO][ACC] staffId={} period={} qtyTotal={} pieceTotal={}",
                staffId, period, qtyTotal, pieceTotal);
    }

    /**
     * 计划完工判定：该计划下所有工序行的完成量都达到计划量，则计划置 4 已完工；
     * 订单下所有已建计划都完工，则订单置 5 已完成并写状态日志。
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
        if (!Integer.valueOf(4).equals(plan.getStatus())) {
            planMapper.markFinished(plan.getId());
            log.info("[PL_PROD_PLAN][FINISH] planId={} planNo={} 全部工序完成，计划置完工",
                    plan.getId(), plan.getProdPlanNo());
        }
        List<PlProdPlan> orderPlans = planMapper.selectList(new QueryWrapper<PlProdPlan>()
                .eq("order_id", plan.getOrderId()).eq("is_del", 0));
        if (orderPlans.isEmpty()) {
            return;
        }
        for (PlProdPlan item : orderPlans) {
            boolean thisPlan = item.getId().equals(plan.getId());
            if (!thisPlan && !Integer.valueOf(4).equals(item.getStatus())) {
                return;
            }
        }
        OdOrder order = orderMapper.selectActiveById(plan.getOrderId());
        if (order == null || Integer.valueOf(5).equals(order.getStatus())) {
            return;
        }
        orderMapper.updateStatus(order.getId(), 5);
        orderMapper.insertStatusLog(order.getId(), order.getDeptId(), order.getStatus(), 5,
                currentUserId(), "生产计划全部完工：" + plan.getProdPlanNo());
        log.info("[OD_ORDER][FINISH] orderId={} orderNo={} 计划全部完工，订单置完成",
                order.getId(), order.getOrderNo());
    }

    /** 计划走哪道大工序：优先取计划上的 prod_process，历史数据回落到工序任务。 */
    private Integer resolveStage(PlProdPlan plan) {
        if (plan.getProdProcess() != null) {
            return plan.getProdProcess();
        }
        List<PlTask> tasks = taskMapper.selectList(new QueryWrapper<PlTask>()
                .eq("prod_plan_id", plan.getId()).eq("is_del", 0).orderByAsc("process_stage", "seq_no"));
        return tasks.isEmpty() ? null : tasks.get(0).getProcessStage();
    }

    private List<PlPlanProcess> loadProcesses(Long prodPlanId) {
        return planProcessMapper.selectList(new QueryWrapper<PlPlanProcess>()
                .eq("prod_plan_id", prodPlanId).eq("is_del", 0)
                .orderByAsc("seq_no", "plan_process_id"));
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
            return PROCESS_STATUS_DONE;
        }
        return done.signum() > 0 ? PROCESS_STATUS_PRODUCING : 1;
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
        for (SysProcess item : processMapper.selectList(new QueryWrapper<SysProcess>().eq("status", 1))) {
            if (matchStage(item.getProcessType(), item.getProcessName(), stage) && item.getBasePrice() != null
                    && item.getBasePrice().signum() > 0) {
                return item.getBasePrice();
            }
        }
        return BigDecimal.ZERO;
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
            return TASK_STATUS_DONE;
        }
        Integer current = task.getStatus();
        if (current != null && current == TASK_STATUS_DONE) {
            return TASK_STATUS_PRODUCING;
        }
        return done.signum() > 0 ? TASK_STATUS_PRODUCING : (current == null ? 1 : current);
    }

    private String orderNo(Long orderId) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        return order == null ? "订单#" + orderId : order.getOrderNo();
    }

    private String stageName(int stage) {
        return stage >= 1 && stage < STAGE_NAMES.length ? STAGE_NAMES[stage] : "工序" + stage;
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
