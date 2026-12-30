package com.chengtai.fashionmgmt.module.od.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderCloseRequest;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderCostPreview;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderDetailResponse;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderListReq;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderMetrics;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderProgressNode;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderReviewRequest;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderSaveRequest;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderFlowService;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import com.chengtai.fashionmgmt.module.sm.entity.SmSample;
import com.chengtai.fashionmgmt.module.sm.mapper.SmSampleMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.mapper.PlTaskMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysProcessMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.chengtai.fashionmgmt.module.od.dto.OdOrderAuditRequest;
import com.chengtai.fashionmgmt.module.od.dto.OrderCreateSamplesRequest;
import com.chengtai.fashionmgmt.module.od.dto.OrderCreateProductionPlanRequest;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 货物订单流程服务实现。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdOrderFlowServiceImpl implements OdOrderFlowService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper itemMapper;
    private final FinPlanMapper planMapper;
    private final SysCommonMapper commonMapper;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final CompanyService companyService;
    private final CodeGeneratorService codeGeneratorService;
    private final BusinessLogJson logJson;
    private final SmSampleMapper sampleMapper;
    private final PlProdPlanMapper prodPlanMapper;
    private final PlTaskMapper taskMapper;
    private final SysProcessMapper processMapper;
    private final DataScopeService dataScopeService;

    /** 分页查询订单，并补充毛利额和毛利率。 */
    @Override
    public IPage<OdOrder> listOrders(OdOrderListReq request) {
        OdOrderListReq query = request == null ? new OdOrderListReq() : request;
        long current = query.getCurrent() <= 0 ? 1 : query.getCurrent();
        long size = query.getSize() <= 0 ? 10 : query.getSize();
        query.setKeyword(StringUtils.hasText(query.getKeyword()) ? query.getKeyword().trim() : null);
        query.setDeliveryStart(StringUtils.hasText(query.getDeliveryStart()) ? query.getDeliveryStart() : null);
        query.setDeliveryEnd(StringUtils.hasText(query.getDeliveryEnd()) ? query.getDeliveryEnd() : null);
        query.setOrderDateStart(StringUtils.hasText(query.getOrderDateStart()) ? query.getOrderDateStart().trim() : null);
        query.setOrderDateEnd(StringUtils.hasText(query.getOrderDateEnd()) ? query.getOrderDateEnd().trim() : null);
        // 条件全下推到手写 SQL：查询对象整体传给 Mapper，数据范围由 Filter 片段按别名 o 拼接。
        IPage<OdOrder> page = orderMapper.pageOrders(new Page<>(current, size), query,
                dataScopeService.filter(OdOrder.class, "o"));
        // 毛利按当前成本配置实时算，只回填不落库，配置改了列表立刻跟着变。
        page.getRecords().forEach(this::fillMetrics);
        return page;
    }

    /** 查询订单详情、明细、财务收款节点、毛利指标和流程进度。 */
    @Override
    public OdOrderDetailResponse detail(Long orderId) {
        OdOrder order = requireOrder(orderId);
        // 7 块数据各走自己的手写 SQL，一次组包返回，避免前端多次请求。
        List<OdOrderItem> items = itemMapper.listByOrderId(orderId);
        List<FinPlan> plans = planMapper.listBySource(1, orderId);
        // 库里的 cost_plan 只是保存时的快照，BOM/工价改过就必须重算，否则和审核页判定对不上。
        CostBreakdown cost = calculateCost(orderId);
        order.setCostPlan(cost.total());
        order.setMaterialCost(cost.material());
        order.setLaborCost(cost.labor());
        OdOrderMetrics metrics = calculateMetrics(order);
        order.setGrossProfit(metrics.getGrossProfit());
        order.setGrossMarginRate(metrics.getGrossMarginRate());
        order.setEditable(isOrderEditable(order));
        List<SmSample> samples = sampleMapper.listByOrderIdAsc(orderId);
        List<PlProdPlan> productionPlans = prodPlanMapper.listByOrderIdDesc(orderId);
        return new OdOrderDetailResponse(order, items, plans, metrics, buildProgress(order), samples, productionPlans);
    }

    /** 按明细款式和数量预览 BOM 物料成本及工序用工成本。 */
    @Override
    public OdOrderCostPreview previewCost(List<OdOrderItem> items) {
        CostBreakdown cost = calculatePreviewCost(items);
        return new OdOrderCostPreview(cost.material(), cost.labor(), cost.total());
    }

    /** 审核订单：通过进入已审核，不通过进入待复议。 */
    @Override
    @Transactional
    public OdOrder audit(Long orderId, OdOrderAuditRequest request) {
        boolean pass = Constants.AuditResult.PASS.equalsIgnoreCase(request.getAuditResult());
        boolean reject = Constants.AuditResult.REJECT.equalsIgnoreCase(request.getAuditResult());
        if (!pass && !reject) throw new BusinessValidationException("审核结果只能为 pass 或 reject");
        return unifiedAuditAndReview(orderId, pass, request.getAuditRemark(), false);
    }

    /** 从勾选的订单明细批量生成样衣，并将订单推进到样衣生成中。 */
    @Override
    @Transactional
    public List<SmSample> createSamples(Long orderId, OrderCreateSamplesRequest request) {
        OdOrder order = requireOrder(orderId);
        // 只允许"已审核 + 评审可做"的订单打样：没算过成本的单子不先做样衣。
        if (!Objects.equals(order.getStatus(), BizEnums.OrderStatus.AUDITED.getCode())) {
            throw new BusinessValidationException("订单状态已变更，请刷新页面");
        }
        if (!Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(order.getReviewResult())) {
            throw new BusinessValidationException("订单尚未完成可做性评审，不能制作样衣");
        }
        List<OdOrderItem> allItems = itemMapper.listByOrderId(orderId);
        if (allItems.isEmpty()) throw new BusinessValidationException("该订单暂无订单明细，无法生成样衣");
        List<Long> ids = request == null ? null : request.getSelectedItemIds();
        if (ids == null || ids.isEmpty()) {
            throw new BusinessValidationException("请选择需要生成样衣的订单明细");
        }
        // 一次查回并比对数量，防止前端混入别的订单的明细 id。
        List<OdOrderItem> selected = itemMapper.listByOrderIdAndItemIds(orderId, ids);
        if (selected.size() != ids.size()) throw new BusinessValidationException("部分订单明细不存在或不属于当前订单");
        for (OdOrderItem item : selected) {
            if (sampleMapper.countByOrderItemId(orderId, item.getId()) > 0) {
                throw new BusinessValidationException("该明细已存在样衣记录，请勿重复生成");
            }
        }
        // 并发保护：只有仍处于“已审核”的订单才能从 2 推进到 30。
        int transitioned = orderMapper.updateStatusIfCurrent(orderId,
                BizEnums.OrderStatus.AUDITED.getCode(), BizEnums.OrderStatus.SAMPLE_GENERATING.getCode());
        if (transitioned != 1) {
            throw new BusinessValidationException("订单状态已变更，请刷新页面");
        }
        for (OdOrderItem item : selected) {
            SmSample sample = new SmSample();
            sample.setCompanyId(order.getCompanyId());
            sample.setDeptId(order.getDeptId());
            sample.setSampleNo(codeGeneratorService.generate("SAMPLE").getPreviewCode());
            sample.setOrderId(orderId);
            sample.setOrderItemId(item.getId());
            sample.setStyleId(item.getStyleId());
            sample.setSampleType(1);
            // 同一款式再次打样时轮次自动递增，便于样衣列表区分第几轮。
            Long exists = (long) sampleMapper.countByOrderAndStyle(orderId, item.getStyleId());
            sample.setRoundNo(exists == 0 ? 1 : exists.intValue() + 1);
            sample.setQty(1);
            sample.setConfirmResult(0);
            sample.setStatus(BizEnums.SampleStatus.MAKING.getCode());
            sampleMapper.insert(sample);
        }
        Long userId = currentUserId();
        orderMapper.insertStatusLog(orderId, order.getDeptId(),
                BizEnums.OrderStatus.AUDITED.getCode(), BizEnums.OrderStatus.SAMPLE_GENERATING.getCode(),
                userId, "已生成样衣 " + selected.size() + " 件");
        return sampleMapper.listByOrderIdAsc(orderId);
    }

    /** 为待生产订单创建生产计划（只建档，不下发）。 */
    @Override
    @Transactional
    public PlProdPlan createProductionPlan(Long orderId, OrderCreateProductionPlanRequest request) {
        OdOrder order = requireOrder(orderId);
        // 与计划页新建同口径：评审通过 + 样衣已放行 + 待生产/生产中，防止绕过订单直接排产。
        assertCanCreatePlan(orderId);
        SysProcess process = processMapper.selectById(request.getProcessId());
        if (process == null) throw new BusinessValidationException("工序不存在");
        int stage = process.getProcessStage() == null ? (process.getProcessType() == null ? 0 : process.getProcessType()) : process.getProcessStage();
        if (stage < 1 || stage > 6) throw new BusinessValidationException("生产计划只能选择裁剪、缝制、剪线、整烫、包装或质检工序");
        // 同一订单同一工序允许分批建计划，不再因为已存在计划直接拦截；
        // 改为按下发数量校验剩余可下发数量，避免超过订单数量。
        BigDecimal planQty = request.getPlanQty() == null ? order.getQtyTotal() : request.getPlanQty();
        if (planQty == null || planQty.signum() <= 0) throw new BusinessValidationException("计划数量必须大于0");
        if (order.getQtyTotal() != null && planQty.compareTo(order.getQtyTotal()) > 0) {
            throw new BusinessValidationException("生产数量不能大于订单数量 " + order.getQtyTotal());
        }
        String today = LocalDate.now().toString();
        String start = StringUtils.hasText(order.getStartDate()) ? order.getStartDate() : today;
        String end = order.getDeliveryDatePlan();
        if (StringUtils.hasText(start) && StringUtils.hasText(end) && end.compareTo(start) < 0) {
            throw new BusinessValidationException("预计交期不能早于计划开工日，请先修正订单交期");
        }
        Long userId = currentUserId();
        PlProdPlan plan = new PlProdPlan();
        // 计划归属订单所属公司，继承来源单据
        plan.setCompanyId(order.getCompanyId());
        // 计划归属生产部；执行组在生产任务下发时按工序落到具体车间组。
        plan.setDeptId(resolveProductionDept(order.getCompanyId(), order.getDeptId()));
        String prodPlanNo = codeGeneratorService.generate("PROD_PLAN").getPreviewCode();
        plan.setProdPlanNo(prodPlanNo);
        plan.setOrderId(orderId);
        plan.setProdQty(planQty);
        // 订单详情快捷建计划没有逐款式明细，这里按下单数量校验本工序剩余可下发额度；
        // 计划页选择订单款式时会在生产计划服务里再按款式做精确校验。
        BigDecimal issuedQty = prodPlanMapper.sumPlanQtyByOrderProcess(orderId, stage, null);
        if (issuedQty == null) issuedQty = BigDecimal.ZERO;
        BigDecimal remainingQty = order.getQtyTotal() == null
                ? BigDecimal.ZERO
                : order.getQtyTotal().subtract(issuedQty).max(BigDecimal.ZERO);
        if (planQty.compareTo(remainingQty) > 0) {
            throw new BusinessValidationException("生产计划【" + prodPlanNo + "】生产数量 "
                    + planQty.stripTrailingZeros().toPlainString() + " 件，超过该工序剩余可下发数量 "
                    + remainingQty.stripTrailingZeros().toPlainString() + " 件（订单数量 "
                    + (order.getQtyTotal() == null ? "0" : order.getQtyTotal().stripTrailingZeros().toPlainString())
                    + " 件，已下发 " + issuedQty.stripTrailingZeros().toPlainString() + " 件）");
        }
        plan.setProdProcess(stage);
        plan.setStartDate(start);
        plan.setEndDate(end);
        // 待下发：下达人/下达时间由下发动作写入，状态不在这里跳到已下发。
        plan.setStatus(BizEnums.ProdPlanStatus.DRAFT.getCode());
        plan.setPlannerId(userId);
        plan.setRemark("由订单 " + order.getOrderNo() + " 创建");
        prodPlanMapper.insertBusiness(plan, userId);
        // 新增生产计划即进入待生产；已在待生产或生产中时保持不变，继续创建其他工序计划即可。
        if (!BizEnums.OrderStatus.WAIT_PRODUCING.matches(order.getStatus())
                && !BizEnums.OrderStatus.PRODUCING.matches(order.getStatus())) {
            if (!BizEnums.OrderStatus.SAMPLE_COMPLETED.matches(order.getStatus())) {
                throw new BusinessValidationException("订单状态已变更，请刷新页面");
            }
            int changed = orderMapper.updateStatusIfCurrent(orderId,
                    BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), BizEnums.OrderStatus.WAIT_PRODUCING.getCode());
            if (changed != 1) throw new BusinessValidationException("订单状态已变更，请刷新页面");
            orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(),
                    BizEnums.OrderStatus.WAIT_PRODUCING.getCode(), userId, "新增生产计划：" + plan.getProdPlanNo());
        }
        // 工序任务与计划工序由下发生产时生成，此处不预生成，避免出现"已下达但无领料单"的空计划。
        log.info("[OD_ORDER_FLOW][CREATE_PLAN] orderId={} planId={} planNo={} stage={}",
                orderId, plan.getId(), plan.getProdPlanNo(), stage);
        return plan;
    }

    /** 事务保存订单头及明细，自动重算汇总、毛利和行号。 */
    @Override
    @Transactional
    public OdOrder saveOrder(OdOrderSaveRequest request, Long orderId) {
        log.info("[OD_ORDER_FLOW][SAVE][IN] orderId={} request={}", orderId, logJson.toJson(request));
        OdOrder existing = orderId == null ? null : requireOrder(orderId);
        if (existing != null) {
            ensureEditable(existing);
        }
        List<OdOrderItem> requestedItems = request.getItems() == null ? List.of() : request.getItems();
        if (requestedItems.isEmpty()) {
            throw new BusinessValidationException("订单至少需要一条明细");
        }

        // 保存是"整体覆盖"语义：先记住旧明细，再把行号整体后移，给本次要插入的新行腾出 item_no，
        // 否则新增行和旧行撞唯一键。
        Map<Long, OdOrderItem> existingItems = new HashMap<>();
        if (existing != null) {
            itemMapper.listByOrderId(orderId).forEach(item -> existingItems.put(item.getId(), item));
            itemMapper.offsetItemNos(orderId);
        }
        Set<Long> incomingIds = new HashSet<>();
        for (OdOrderItem item : requestedItems) {
            if (item.getId() != null) incomingIds.add(item.getId());
        }
        // 前端没回传的旧明细视为删除，但已发货的不许删，否则发货单会找不到对应明细。
        for (OdOrderItem oldItem : existingItems.values()) {
            if (!incomingIds.contains(oldItem.getId())) {
                if (BusinessValueUtils.zero(oldItem.getQtyShipped()).signum() > 0) {
                    throw new BusinessValidationException("已发货的订单明细不能删除，行号：" + oldItem.getItemNo());
                }
                itemMapper.logicalDelete(oldItem.getId());
            }
        }

        Long existingCompanyId = existing == null ? null : existing.getCompanyId();
        Long existingDeptId = existing == null ? null : existing.getDeptId();
        OdOrder order = existing == null ? new OdOrder() : existing;
        copyEditableFields(request, order);
        normalizeHeader(order);
        if (existing == null) {
            // 新建时订单号一律后台生成、忽略客户端传入值；状态/评审/可做标记全部复位，
            // 保证再脏的请求也进不了生产流程。
            Long companyId = companyService.resolveCreateCompanyId(request.getCompanyId());
            order.setCompanyId(companyId);
            Long requestedDeptId = request.getDeptId();
            if (requestedDeptId != null && !companyService.deptBelongsToCompany(requestedDeptId, companyId)) {
                throw new BusinessValidationException("所属部门必须属于所选公司");
            }
            if (!companyService.deptBelongsToCompany(order.getDeptId(), companyId)) {
                order.setDeptId(companyId);
            }
            order.setOrderNo(codeGeneratorService.generate("ORDER").getPreviewCode());
            order.setStatus(BizEnums.OrderStatus.INITIAL.getCode());
            order.setReviewResult(0);
            order.setIsProducible(0);
            order.setDepositAmount(BigDecimal.ZERO);
            order.setCostAct(BigDecimal.ZERO);
        } else {
            // 已创建订单不允许改所属公司；所属部门必须仍然归属该订单的所属公司
            order.setCompanyId(existingCompanyId);
            if (request.getDeptId() == null && existingDeptId != null) {
                order.setDeptId(existingDeptId);
            }
            if (existingCompanyId != null && existingCompanyId > 0) {
                if (order.getDeptId() == null || !companyService.deptBelongsToCompany(order.getDeptId(), existingCompanyId)) {
                    throw new BusinessValidationException("所属部门必须属于订单所属公司");
                }
            }
        }

        // 明细行号按提交顺序重排成 1..n；金额只由"数量×单价"算出，不采信页面传来的金额。
        BigDecimal qtyTotal = BigDecimal.ZERO;
        BigDecimal amountTotal = BigDecimal.ZERO;
        int seq = 1;
        for (OdOrderItem item : requestedItems) {
            OdOrderItem oldItem = item.getId() == null ? null : existingItems.get(item.getId());
            if (item.getId() != null && oldItem == null) {
                throw new BusinessValidationException("订单明细不属于当前订单");
            }
            int rowNo = seq++;
            item.setItemNo(rowNo);
            item.setOrderId(order.getId());
            item.setDeptId(item.getDeptId() == null ? order.getDeptId() : item.getDeptId());
            item.setTaxRate(item.getTaxRate() == null ? order.getTaxRate() : item.getTaxRate());
            item.setQtyShipped(oldItem == null ? BigDecimal.ZERO : BusinessValueUtils.zero(oldItem.getQtyShipped()));
            normalizeItem(item, rowNo);
            qtyTotal = qtyTotal.add(item.getQty());
            amountTotal = amountTotal.add(item.getAmount());
        }
        // 明细数量/金额仍作为默认汇总值；页面显式提交的手工值时优先保留。
        if (order.getQtyTotal() == null) order.setQtyTotal(qtyTotal);
        if (order.getAmountTotal() == null) order.setAmountTotal(BusinessValueUtils.money(amountTotal));
        order.setQtyTotal(BusinessValueUtils.zero(order.getQtyTotal()));
        order.setAmountTotal(BusinessValueUtils.money(order.getAmountTotal()));
        order.setAmountTax(BusinessValueUtils.taxIncluded(order.getAmountTotal(), order.getTaxRate()));
        validateHeader(order, existing == null);
        if (mapperCount(order.getOrderNo(), order.getId()) > 0) {
            throw new BusinessValidationException("订单号已存在：" + order.getOrderNo());
        }

        if (existing == null) {
            orderMapper.insertBusiness(order, currentUserId());
        }
        for (OdOrderItem item : requestedItems) {
            item.setOrderId(order.getId());
            if (item.getId() == null) {
                itemMapper.insertBusiness(item, currentUserId());
            } else {
                itemMapper.updateBusiness(item);
            }
        }
        // 明细落库后立刻按新数据重算物料+人工成本再回写，等于"保存即重新体检一次成本"。
        CostBreakdown calculatedCost = calculateCost(order.getId());
        order.setCostPlan(calculatedCost.total());
        order.setMaterialCost(calculatedCost.material());
        order.setLaborCost(calculatedCost.labor());
        orderMapper.updateBusiness(order);
        OdOrder saved = requireOrder(order.getId());
        fillMetrics(saved);
        log.info("[OD_ORDER_FLOW][SAVE][OUT] orderId={} orderNo={} itemCount={} amountTotal={}",
                saved.getId(), saved.getOrderNo(), requestedItems.size(), saved.getAmountTotal());
        return saved;
    }

    /** 兼容旧评审入口：通过进入已审核，不通过进入待复议。 */
    @Override
    @Transactional
    public OdOrder review(Long orderId, OdOrderReviewRequest request) {
        if (!Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(request.getReviewResult()) && !Integer.valueOf(BizEnums.OrderReview.NOT_PRODUCIBLE.getCode()).equals(request.getReviewResult())) {
            throw new BusinessValidationException("评审结论只能选择可做或不可做");
        }
        // 兼容旧接口：旧“评审”入口与新“审核/评审”使用同一套业务规则。
        boolean pass = Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(request.getReviewResult());
        String remark = pass ? "审核及可做性评审通过"
                : (StringUtils.hasText(request.getCloseReason()) ? request.getCloseReason() : "评审不通过，订单待复议");
        // 兼容旧评审入口；评审通过进入已审核，不通过进入待复议。
        return unifiedAuditAndReview(orderId, pass, remark, true);
    }

    /**
     * 统一审核与可做性评审：通过只进入已审核，不通过进入待复议。
     * 成本、毛利和毛利率会重算用于经营分析，但不自动关闭订单。
     */
    private OdOrder unifiedAuditAndReview(Long orderId, boolean reviewPass, String auditRemark,
                                           boolean allowAlreadyApproved) {
        OdOrder order = requireOrder(orderId);
        boolean allowedStatus = Objects.equals(order.getStatus(), BizEnums.OrderStatus.INITIAL.getCode())
                || Objects.equals(order.getStatus(), BizEnums.OrderStatus.REAUDIT.getCode())
                || (allowAlreadyApproved && Objects.equals(order.getStatus(), BizEnums.OrderStatus.AUDITED.getCode()));
        if (!allowedStatus) {
            throw new BusinessValidationException("只有初始、待复议或已审核状态的订单可以审核/评审");
        }
        String now = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        Long userId = currentUserId();
        int fromStatus = order.getStatus();
        if (!reviewPass) {
            // 评审不通过统一进入待复议；只有明确执行关闭动作才进入已关闭状态。
            String rejectedRemark = StringUtils.hasText(auditRemark) ? auditRemark : "审核/评审不通过，订单待复议";
            orderMapper.updateAuditRejected(orderId, userId, now, rejectedRemark);
            orderMapper.insertStatusLog(orderId, order.getDeptId(), fromStatus, BizEnums.OrderStatus.REAUDIT.getCode(), userId,
                    rejectedRemark);
            return refreshCostAndMetrics(orderId);
        }

        // 评审通过只进入已审核；成本、毛利和毛利率仍会重算并回显，但不再自动关闭订单。
        validateOrderItems(orderId);
        CostBreakdown calculatedCost = calculateCost(orderId);
        order.setCostPlan(calculatedCost.total());
        order.setMaterialCost(calculatedCost.material());
        order.setLaborCost(calculatedCost.labor());
        orderMapper.updateBusiness(order);
        String passedRemark = StringUtils.hasText(auditRemark) ? auditRemark : "审核及可做性评审通过";
        orderMapper.updateAuditReviewPassed(orderId, userId, now, passedRemark);
        if (fromStatus != BizEnums.OrderStatus.AUDITED.getCode()) {
            orderMapper.insertStatusLog(orderId, order.getDeptId(), fromStatus, BizEnums.OrderStatus.AUDITED.getCode(), userId,
                    "审核/评审通过，进入已审核");
        }
        return refreshCostAndMetrics(orderId);
    }

    /** 暂停订单并记录状态历史。 */
    @Override
    @Transactional
    public OdOrder pause(Long orderId) {
        OdOrder order = requireOrder(orderId);
        // 只允许在途状态暂停；已完成/已关闭/已暂停不再受理，避免暂停态叠暂停导致恢复时找不到原状态。
        if (!List.of(BizEnums.OrderStatus.AUDITED.getCode(), BizEnums.OrderStatus.PRODUCING.getCode(), BizEnums.OrderStatus.PART_DELIVERED.getCode(), BizEnums.OrderStatus.SAMPLE_GENERATING.getCode(), BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), BizEnums.OrderStatus.WAIT_PRODUCING.getCode()).contains(order.getStatus())) {
            throw new BusinessValidationException("当前状态不允许暂停");
        }
        Long userId = currentUserId();
        orderMapper.updateStatus(orderId, BizEnums.OrderStatus.PAUSED.getCode());
        orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(), BizEnums.OrderStatus.PAUSED.getCode(), userId, "人工暂停订单");
        return requireOrder(orderId);
    }

    /** 恢复订单到暂停前状态。 */
    @Override
    @Transactional
    public OdOrder resume(Long orderId) {
        OdOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getStatus(), BizEnums.OrderStatus.PAUSED.getCode())) {
            throw new BusinessValidationException("只有暂停状态订单可以恢复");
        }
        // 目标状态不写死：回查状态日志里"进入暂停"之前的那条（selectPreviousStatus），
        // 查不到或本身就是暂停态时退回已审核，至少让订单回到可继续操作的节点。
        Integer previous = orderMapper.selectPreviousStatus(orderId);
        int target = previous == null || previous == BizEnums.OrderStatus.PAUSED.getCode() ? BizEnums.OrderStatus.AUDITED.getCode() : previous;
        Long userId = currentUserId();
        orderMapper.updateStatus(orderId, target);
        orderMapper.insertStatusLog(orderId, order.getDeptId(), BizEnums.OrderStatus.PAUSED.getCode(), target, userId, "恢复订单");
        return requireOrder(orderId);
    }

    /** 按客户原因关闭未投产订单。 */
    @Override
    @Transactional
    public OdOrder close(Long orderId, OdOrderCloseRequest request) {
        OdOrder order = requireOrder(orderId);
        // 新状态规则：只有初始、待复议状态允许关闭，后续环节必须走各自业务收尾。
        if (!List.of(BizEnums.OrderStatus.INITIAL.getCode(), BizEnums.OrderStatus.REAUDIT.getCode()).contains(order.getStatus())) {
            throw new BusinessValidationException("只有初始或待复议状态订单可以关闭");
        }
        CloseReason reason = normalizeCloseReason(request.getCloseReasonType(), request.getCloseReason(), calculateMetrics(order), false);
        Long userId = currentUserId();
        String now = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        orderMapper.updateClose(orderId, reason.type, reason.text, userId, now);
        orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(), BizEnums.OrderStatus.CLOSED.getCode(), userId, "关闭订单：" + reason.text);
        return requireOrder(orderId);
    }

    /** 手工兜底：无需样衣或样衣已清理时，允许从已审核/样衣生成中直接标记样衣已完成。 */
    @Override
    @Transactional
    public OdOrder markSampleCompleted(Long orderId) {
        OdOrder order = requireOrder(orderId);
        if (!Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(order.getReviewResult())) {
            throw new BusinessValidationException("订单尚未评审通过，不能标记样衣已完成");
        }
        if (!List.of(BizEnums.OrderStatus.AUDITED.getCode(),
                BizEnums.OrderStatus.SAMPLE_GENERATING.getCode()).contains(order.getStatus())) {
            throw new BusinessValidationException("只有已审核或样衣生成中的订单可以标记样衣已完成");
        }
        Long userId = currentUserId();
        String now = LocalDateTime.now().format(DATE_TIME_FORMATTER);
        orderMapper.releaseForProduction(orderId, now);
        orderMapper.updateStatus(orderId, BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode());
        orderMapper.insertStatusLog(orderId, order.getDeptId(), order.getStatus(),
                BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), userId, "手工标记样衣已完成");
        return requireOrder(orderId);
    }

    /** 删除初始/待复议/已关闭订单及其明细；已关闭订单用于清理误关或测试单。 */
    @Override
    @Transactional
    public void deleteOrder(Long orderId) {
        OdOrder order = requireOrder(orderId);
        if (!List.of(BizEnums.OrderStatus.INITIAL.getCode(),
                BizEnums.OrderStatus.REAUDIT.getCode(),
                BizEnums.OrderStatus.CLOSED.getCode()).contains(order.getStatus())) {
            throw new BusinessValidationException("只有初始、待复议或已关闭状态订单可以删除");
        }
        itemMapper.logicalDeleteByOrderId(orderId);
        orderMapper.logicalDelete(orderId);
        log.info("[OD_ORDER_FLOW][DELETE] orderId={} orderNo={} status={}",
                orderId, order.getOrderNo(), order.getStatus());
    }

    /** 校验订单评审通过且样衣已放行，阻止未放行订单排产。 */
    @Override
    public void assertCanCreatePlan(Long orderId) {
        OdOrder order = requireOrder(orderId);
        // 三道门按业务顺序走：先看是否关闭/评审结论，再看样衣放行，最后看订单所处状态。
        if (Objects.equals(order.getStatus(), BizEnums.OrderStatus.CLOSED.getCode()) || !Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(order.getReviewResult())) {
            throw new BusinessValidationException("订单未评审通过或已关闭，不能排产");
        }
        // 样衣没确认（is_producible 非启用）就不许排产，防止客户还没认样就占用产能。
        if (!Integer.valueOf(BizEnums.EnableStatus.ENABLED.getCode()).equals(order.getIsProducible())) {
            throw new BusinessValidationException("样衣尚未确认，订单未放行，不能排产");
        }
        // 一个计划只走一道工序，同一订单需要按裁剪、缝制、剪线、整烫、包装等分别建计划：
        // 第一条计划创建后订单会从“样衣已完成（40）”推进为“待生产（50）”，领料确认后还会变为“生产中（60）”，
        // 这些状态都必须允许继续创建后续工序计划；同时兼容历史待生产状态 11。
        List<Integer> planStatuses = List.of(
                BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(),
                BizEnums.OrderStatus.WAIT_PRODUCING.getCode(),
                BizEnums.OrderStatus.PRODUCING.getCode(),
                11);
        if (!planStatuses.contains(order.getStatus())) {
            throw new BusinessValidationException("只有样衣已完成、待生产或生产中的订单可以创建生产计划");
        }
    }

    /** 校验订单可编辑状态。 */
    private void ensureEditable(OdOrder order) {
        if (!isOrderEditable(order)) {
            throw new BusinessValidationException("订单已开始生产或已关闭，不允许修改");
        }
    }

    /** 判断订单是否处于生产开始前，可编辑初始、待样衣/待排产及生产前暂停状态。 */
    private boolean isOrderEditable(OdOrder order) {
        if (List.of(BizEnums.OrderStatus.INITIAL.getCode(), BizEnums.OrderStatus.REAUDIT.getCode()).contains(order.getStatus())) {
            return true;
        }
        // 兼容历史暂停态：只有暂停前仍在初始/待复议时才允许改。
        if (Objects.equals(order.getStatus(), BizEnums.OrderStatus.PAUSED.getCode())) {
            Integer previous = orderMapper.selectPreviousStatus(order.getId());
            return previous == null || List.of(BizEnums.OrderStatus.INITIAL.getCode(), BizEnums.OrderStatus.REAUDIT.getCode()).contains(previous);
        }
        return false;
    }

    /** 复制允许页面编辑的订单头字段。 */
    private void copyEditableFields(OdOrderSaveRequest source, OdOrder target) {
        target.setUnitId(source.getUnitId());
        target.setOrderType(source.getOrderType());
        // 预计首款日期、币种已从订单页面移除：仅在请求显式带值时才覆盖，
        // 避免页面保存时把历史数据清空（新建时由 normalizeHeader 兜底默认币种）。
        if (source.getPayDatePlan() != null) target.setPayDatePlan(source.getPayDatePlan());
        if (source.getCurrency() != null) target.setCurrency(source.getCurrency());
        target.setDeptId(source.getDeptId());
        target.setSalesmanId(source.getSalesmanId());
        target.setOrderDate(source.getOrderDate());
        target.setStartDate(source.getStartDate());
        target.setDeliveryDatePlan(source.getDeliveryDatePlan());
        target.setTaxRate(source.getTaxRate());
        // 数量/金额默认由明细汇总，但允许页面手工调整后提交。
        if (source.getQtyTotal() != null) target.setQtyTotal(source.getQtyTotal());
        if (source.getAmountTotal() != null) target.setAmountTotal(source.getAmountTotal());
        target.setRemark(source.getRemark());
    }

    /** 补齐订单头默认值和创建人部门。 */
    private void normalizeHeader(OdOrder order) {
        if (order.getOrderType() == null) order.setOrderType(1);
        if (!StringUtils.hasText(order.getCurrency())) order.setCurrency(Constants.DefaultValue.CURRENCY_CNY);
        if (order.getDeptId() == null) {
            LoginUserContext.LoginUser user = LoginUserContext.get();
            if (user != null) {
                CtStaff staff = staffMapper.selectById(user.id());
                if (staff != null) order.setDeptId(staff.getDeptId());
            }
        }
        if (order.getSalesmanId() == null) order.setSalesmanId(currentUserId());
        order.setTaxRate(BusinessValueUtils.taxRate(order.getTaxRate()));
        if (order.getCostPlan() == null) order.setCostPlan(BigDecimal.ZERO);
        if (order.getDepositAmount() == null) order.setDepositAmount(BigDecimal.ZERO);
        if (order.getCostAct() == null) order.setCostAct(BigDecimal.ZERO);
        if (order.getStatus() == null) order.setStatus(BizEnums.OrderStatus.INITIAL.getCode());
        if (order.getDelayDays() == null) order.setDelayDays(0);
    }

    /** 校验订单头必填项、税率和日期顺序。 */
    private void validateHeader(OdOrder order, boolean creating) {
        if (!StringUtils.hasText(order.getOrderNo())) throw new BusinessValidationException("订单号不能为空");
        if (order.getUnitId() == null) throw new BusinessValidationException("请选择客户单位");
        if (!StringUtils.hasText(order.getOrderDate())) throw new BusinessValidationException("请选择下单日期");
        if (!StringUtils.hasText(order.getDeliveryDatePlan())) throw new BusinessValidationException("请选择预计交期");
        if (order.getTaxRate().compareTo(BigDecimal.ZERO) < 0 || order.getTaxRate().compareTo(BigDecimal.ONE) > 0) {
            throw new BusinessValidationException("税率必须在0到1之间");
        }
        if (StringUtils.hasText(order.getStartDate()) && order.getStartDate().compareTo(order.getOrderDate()) < 0) {
            throw new BusinessValidationException("开始日期不能早于下单日期");
        }
        if (StringUtils.hasText(order.getStartDate()) && order.getDeliveryDatePlan().compareTo(order.getStartDate()) < 0) {
            throw new BusinessValidationException("预计交期不能早于开始日期");
        }
        if (order.getDeliveryDatePlan().compareTo(order.getOrderDate()) < 0) {
            throw new BusinessValidationException("预计交期不能早于下单日期");
        }
        if (StringUtils.hasText(order.getDeliveryDateAct()) && order.getDeliveryDateAct().compareTo(order.getDeliveryDatePlan()) < 0) {
            throw new BusinessValidationException("实际交期不能早于预计交期");
        }
    }

    /** 规范化明细金额、税率和数量；款式、款号、尺码、数量、单价、金额均为必填。 */
    private void normalizeItem(OdOrderItem item, int rowNo) {
        String prefix = "第 " + rowNo + " 行明细：";
        if (item.getStyleId() == null) throw new BusinessValidationException(prefix + "请选择款式");
        if (!StringUtils.hasText(item.getStyleCode())) throw new BusinessValidationException(prefix + "款号不能为空");
        if (!StringUtils.hasText(item.getSize())) throw new BusinessValidationException(prefix + "尺码不能为空");
        // 页面清空交期时前端通常会提交空字符串，MySQL DATE 列不能直接接收。
        if (!StringUtils.hasText(item.getDeliveryDatePlan())) item.setDeliveryDatePlan(null);
        if (!StringUtils.hasText(item.getDeliveryDate1())) item.setDeliveryDate1(null);
        if (!StringUtils.hasText(item.getDeliveryDate2())) item.setDeliveryDate2(null);
        if (!StringUtils.hasText(item.getDeliveryDate3())) item.setDeliveryDate3(null);
        if (item.getQty() == null) throw new BusinessValidationException(prefix + "数量不能为空");
        if (item.getQty().signum() <= 0) throw new BusinessValidationException(prefix + "数量必须大于0");
        if (item.getUnitPrice() == null) throw new BusinessValidationException(prefix + "单价不能为空");
        if (item.getUnitPrice().signum() <= 0) throw new BusinessValidationException(prefix + "单价必须大于0");
        item.setQty(BusinessValueUtils.zero(item.getQty()));
        item.setUnitPrice(BusinessValueUtils.zero(item.getUnitPrice()));
        item.setAmount(BusinessValueUtils.multiply(item.getQty(), item.getUnitPrice()));
        if (item.getAmount() == null || item.getAmount().signum() <= 0) {
            throw new BusinessValidationException(prefix + "金额必须大于0");
        }
        item.setTaxRate(BusinessValueUtils.taxRate(item.getTaxRate()));
    }

    /** 校验订单明细数量和已发货保护。 */
    private void validateOrderItems(Long orderId) {
        Long count = itemMapper.countByOrderId(orderId);
        if (count == null || count == 0) throw new BusinessValidationException("订单至少需要一条明细");
    }

    /** 计算订单毛利、毛利率和可做性。 */
    private OdOrderMetrics calculateMetrics(OdOrder order) {
        BigDecimal amount = BusinessValueUtils.money(order.getAmountTotal());
        BigDecimal cost = BusinessValueUtils.money(order.getCostPlan());
        BigDecimal gross = amount.subtract(cost);
        BigDecimal rate = amount.signum() == 0 ? BigDecimal.ZERO : gross.divide(amount, 4, RoundingMode.HALF_UP);
        // 判可做要用"含税还是不含税"同一口径：配置 COST_COMPARE_MODE=IN_TAX 时拿含税额比，
        // 否则用不含税额，避免含税报价看起来毛利虚高。
        BigDecimal minMargin = loadMinGrossMargin();
        String compareMode = loadConfig("COST_COMPARE_MODE", "EX_TAX");
        BigDecimal compareBase = "IN_TAX".equalsIgnoreCase(compareMode)
                ? BusinessValueUtils.money(order.getAmountTax()) : amount;
        // 三个条件同时满足才算可做：有金额、成本不高于比较基数、毛利率达到配置下限。
        boolean viable = compareBase.signum() > 0 && cost.compareTo(compareBase) < 0 && rate.compareTo(minMargin) >= 0;
        String warning = gross.signum() < 0 ? "LOSS" : gross.signum() == 0 ? "BREAK_EVEN" : "PROFIT";
        return new OdOrderMetrics(gross, rate, compareBase, minMargin, viable, warning);
    }

    /** 将实时毛利写回订单响应对象。 */
    private void fillMetrics(OdOrder order) {
        OdOrderMetrics metrics = calculateMetrics(order);
        order.setGrossProfit(metrics.getGrossProfit());
        order.setGrossMarginRate(metrics.getGrossMarginRate());
        order.setEditable(isOrderEditable(order));
    }

    /** 重算订单成本并写回，同时补齐响应里的成本、毛利与可编辑标记。 */
    private OdOrder refreshCostAndMetrics(Long orderId) {
        OdOrder order = requireOrder(orderId);
        CostBreakdown cost = calculateCost(orderId);
        order.setCostPlan(cost.total());
        order.setMaterialCost(cost.material());
        order.setLaborCost(cost.labor());
        orderMapper.updateBusiness(order);
        OdOrder refreshed = requireOrder(orderId);
        refreshed.setMaterialCost(cost.material());
        refreshed.setLaborCost(cost.labor());
        fillMetrics(refreshed);
        return refreshed;
    }

    /**
     * 生产计划的归属部门：优先生产部，其次订单部门。
     * 车间组只作为工序任务的执行组，计划本身挂在生产部便于统一排产。
     */
    private Long resolveProductionDept(Long companyId, Long fallbackDeptId) {
        CtDept dept = companyService.findEnabledDeptByCodeInCompany(companyId, "D1");
        if (dept == null) {
            dept = companyService.findEnabledDeptByNameInCompany(companyId, "生产部");
        }
        if (dept != null && dept.getId() != null) return dept.getId();
        if (fallbackDeptId != null && companyService.deptBelongsToCompany(fallbackDeptId, companyId)) return fallbackDeptId;
        return companyId != null && companyId > 0 ? companyId : fallbackDeptId;
    }

    /** 工序对应的车间组编码：裁剪/整烫→裁剪整烫组，缝制→缝制车缝组，剪线/包装→剪线包装组，质检→质检组。 */
    private Long resolveStageDept(Long companyId, Integer stage, Long fallbackDeptId) {
        String code = switch (stage == null ? 0 : stage) {
            case 1, 4 -> "D1-01";
            case 2 -> "D1-02";
            case 3, 5 -> "D1-03";
            case 6 -> "D1-04";
            default -> null;
        };
        if (code == null) {
            return fallbackDeptId;
        }
        CtDept dept = companyService.findEnabledDeptByCodeInCompany(companyId, code);
        return dept == null || dept.getId() == null ? fallbackDeptId : dept.getId();
    }

    /** 计算订单正式保存后的成本构成。 */
    private CostBreakdown calculateCost(Long orderId) {
        BigDecimal material = BusinessValueUtils.money(itemMapper.selectMaterialCostByOrderId(orderId));
        BigDecimal labor = BusinessValueUtils.money(itemMapper.selectLaborCostByOrderId(orderId));
        return new CostBreakdown(material, labor, BusinessValueUtils.money(material.add(labor)));
    }

    /** 计算页面尚未保存明细的成本预览。 */
    private CostBreakdown calculatePreviewCost(List<OdOrderItem> items) {
        BigDecimal material = BigDecimal.ZERO;
        BigDecimal labor = BigDecimal.ZERO;
        if (items != null) {
            // 明细还没落库，只能逐行按款式取单件物料/工价再乘数量；款式多时是 N 次查询，
            // 这条路径只服务"页面成本预览"，保存和审核走 calculateCost 的整单聚合。
            for (OdOrderItem item : items) {
                if (item.getStyleId() == null) continue;
                BigDecimal qty = BusinessValueUtils.zero(item.getQty());
                material = material.add(qty.multiply(BusinessValueUtils.money(itemMapper.selectMaterialCostByStyleId(item.getStyleId()))));
                labor = labor.add(qty.multiply(BusinessValueUtils.money(itemMapper.selectLaborCostByStyleId(item.getStyleId()))));
            }
        }
        material = BusinessValueUtils.money(material);
        labor = BusinessValueUtils.money(labor);
        return new CostBreakdown(material, labor, BusinessValueUtils.money(material.add(labor)));
    }

    /** 成本构成值对象。 */
    private record CostBreakdown(BigDecimal material, BigDecimal labor, BigDecimal total) {}

    /** 读取最低毛利率配置。 */
    private BigDecimal loadMinGrossMargin() {
        String value = loadConfig("MIN_GROSS_MARGIN", "0");
        try {
            return new BigDecimal(value);
        } catch (Exception ignored) {
            return BigDecimal.ZERO;
        }
    }

    /** 读取订单规则配置值。 */
    private String loadConfig(String code, String defaultValue) {
        SysCommon common = commonMapper.findByTypeAndCode("ORDER_RULE", code);
        return common == null || !StringUtils.hasText(common.getExtValue()) ? defaultValue : common.getExtValue();
    }

    /** 规范化关闭原因，可做性不通过时自动带出指标说明。 */
    private CloseReason normalizeCloseReason(Integer type, String reason, OdOrderMetrics metrics, boolean reviewRejected) {
        int closeType = type == null ? (reviewRejected ? 1 : 4) : type;
        if (closeType < 1 || closeType > 4) throw new BusinessValidationException("请选择有效的关闭原因类型");
        String text = reason == null ? "" : reason.trim();
        if (!StringUtils.hasText(text) && closeType == 1) {
            // 类型 1（订单不可做）允许不填原因，这里按指标自动拼一段"预计成本/订单金额/毛利率"，
            // 让关闭记录自带证据，事后不用再翻当时的成本表。
            text = "预计成本 " + metrics.getCostCompareBase().subtract(metrics.getGrossProfit()).stripTrailingZeros().toPlainString()
                    + "，订单金额 " + metrics.getCostCompareBase().stripTrailingZeros().toPlainString()
                    + "，毛利率 " + metrics.getGrossMarginRate().multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP) + "%";
        }
        if (!StringUtils.hasText(text)) throw new BusinessValidationException("请填写关闭原因");
        if (text.length() > 200) text = text.substring(0, 200);
        return new CloseReason(closeType, text);
    }

    /** 生成可做性校验提示。 */
    private String viabilityMessage(OdOrderMetrics metrics) {
        return "成本比较基数=" + metrics.getCostCompareBase() + "，毛利额=" + metrics.getGrossProfit()
                + "，毛利率=" + metrics.getGrossMarginRate().multiply(new BigDecimal("100")) + "%";
    }

    /** 构建订单流程进度。 */
    private List<OdOrderProgressNode> buildProgress(OdOrder order) {
        // 进度节点全部由状态+评审结论+放行标记推导，不落库，避免状态日志和进度表两处不一致。
        List<OdOrderProgressNode> nodes = new ArrayList<>();
        nodes.add(new OdOrderProgressNode("订单创建", Constants.ProgressState.DONE));
        int status = order.getStatus() == null ? BizEnums.OrderStatus.INITIAL.getCode() : order.getStatus();
        if (status == BizEnums.OrderStatus.CLOSED.getCode()) {
            // 已关闭的单一律停在"审核/评审"，后面两步不再亮灯。
            nodes.add(new OdOrderProgressNode("审核/评审", Constants.ProgressState.CLOSED));
            nodes.add(new OdOrderProgressNode("样衣确认 / 放行", Constants.ProgressState.PENDING));
            nodes.add(new OdOrderProgressNode("生产与交付", Constants.ProgressState.PENDING));
            return nodes;
        }
        nodes.add(new OdOrderProgressNode("审核/评审", status == BizEnums.OrderStatus.REAUDIT.getCode() ? Constants.ProgressState.CLOSED
                : Integer.valueOf(BizEnums.OrderReview.PRODUCIBLE.getCode()).equals(order.getReviewResult()) ? Constants.ProgressState.DONE : Constants.ProgressState.CURRENT));
        nodes.add(new OdOrderProgressNode("样衣确认 / 放行", Integer.valueOf(BizEnums.EnableStatus.ENABLED.getCode()).equals(order.getIsProducible()) ? Constants.ProgressState.DONE : (List.of(BizEnums.OrderStatus.SAMPLE_GENERATING.getCode(), BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(), BizEnums.OrderStatus.WAIT_PRODUCING.getCode()).contains(status) ? Constants.ProgressState.CURRENT : Constants.ProgressState.PENDING)));
        nodes.add(new OdOrderProgressNode("生产与交付", List.of(BizEnums.OrderStatus.PRODUCTION_COMPLETED.getCode(), BizEnums.OrderStatus.DONE.getCode()).contains(status) ? Constants.ProgressState.DONE : (List.of(BizEnums.OrderStatus.PRODUCING.getCode(), BizEnums.OrderStatus.PART_DELIVERED.getCode()).contains(status) ? Constants.ProgressState.CURRENT : Constants.ProgressState.PENDING)));
        nodes.add(new OdOrderProgressNode("订单完成", status == BizEnums.OrderStatus.DONE.getCode() ? Constants.ProgressState.DONE : Constants.ProgressState.PENDING));
        return nodes;
    }

    /** 查询并校验订单存在。 */
    private OdOrder requireOrder(Long orderId) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        // 用 selectActiveById 而非 selectById：已逻辑删除的订单一律按"不存在"处理。
        if (order == null) throw new BusinessValidationException("订单不存在");
        // 权限不足抛 403 而不是返回 null，避免上层把"越权"误判成"订单不存在"而继续往下走。
        if (!dataScopeService.canAccess(order)) throw new ForbiddenException("无权访问该订单");
        return order;
    }

    /** 统计订单号重复数。 */
    private int mapperCount(String orderNo, Long excludeId) {
        return orderMapper.countByOrderNo(orderNo, excludeId);
    }

    /** 获取当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    /** 关闭原因值对象。 */
    private record CloseReason(int type, String text) {}
}
