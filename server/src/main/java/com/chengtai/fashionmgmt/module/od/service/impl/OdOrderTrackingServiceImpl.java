package com.chengtai.fashionmgmt.module.od.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutItem;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutOrder;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutItemMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutOrderMapper;
import com.chengtai.fashionmgmt.module.od.dto.OrderTrackingVO;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderTrackingService;
import com.chengtai.fashionmgmt.module.pl.dto.PlanProgress;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pl.service.PlProdPlanService;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 订单跟踪聚合服务实现：只读汇总采购、委外、生产数据，不修改业务单据。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdOrderTrackingServiceImpl implements OdOrderTrackingService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OdOrderMapper orderMapper;
    private final DataScopeService dataScopeService;
    private final PlProdPlanMapper prodPlanMapper;
    private final PlProdPlanService prodPlanService;
    private final PuOrderMapper puOrderMapper;
    private final OcOutOrderMapper ocOutOrderMapper;
    private final OcOutItemMapper ocOutItemMapper;
    private final SysSupplierMapper supplierMapper;
    private final SysUnitMapper unitMapper;

    @Override
    public OrderTrackingVO tracking(Long orderId) {
        OdOrder order = requireOrder(orderId);
        List<PlProdPlan> plans = prodPlanMapper.listByOrderId(orderId);
        List<Long> planIds = plans.stream().map(PlProdPlan::getId).filter(Objects::nonNull).toList();

        Map<Long, PlanProgress> progressMap = loadProgressMap(planIds);
        List<PuOrder> purchases = loadPurchases(order, planIds);
        List<OcOutOrder> outOrders = loadOutOrders(order, planIds);
        Map<Long, String> supplierNames = loadSupplierNames(purchases, outOrders);
        Map<Long, String> outStyleNames = loadOutStyleNames(outOrders);

        OrderTrackingVO vo = new OrderTrackingVO();
        vo.setOrder(buildOrder(order, loadUnitName(order.getUnitId())));

        List<OrderTrackingVO.AlertItem> alerts = new ArrayList<>();
        vo.setPurchase(buildPurchase(purchases, supplierNames, alerts));
        vo.setOutsourcing(buildOutsourcing(outOrders, supplierNames, outStyleNames, alerts));
        vo.setProduction(buildProduction(order, plans, progressMap, alerts));
        vo.setAlerts(alerts);
        vo.setRefreshedAt(LocalDateTime.now().format(DATE_TIME_FORMATTER));
        log.info("[OD_ORDER_TRACKING][OUT] orderId={} purchases={} outOrders={} plans={} alerts={}",
                orderId, purchases.size(), outOrders.size(), plans.size(), alerts.size());
        return vo;
    }

    /** 与订单流程服务相同的访问校验：不存在/已删除按不存在处理，越权抛 403。 */
    private OdOrder requireOrder(Long orderId) {
        OdOrder order = orderMapper.selectActiveById(orderId);
        if (order == null) throw new BusinessValidationException("订单不存在");
        if (!dataScopeService.canAccess(order)) throw new ForbiddenException("无权访问该订单");
        return order;
    }

    private Map<Long, PlanProgress> loadProgressMap(List<Long> planIds) {
        if (planIds.isEmpty()) return Collections.emptyMap();
        List<PlanProgress> progressList = prodPlanService.progressBatch(planIds);
        if (progressList == null || progressList.isEmpty()) return Collections.emptyMap();
        Map<Long, PlanProgress> result = new HashMap<>();
        for (PlanProgress progress : progressList) {
            if (progress != null && progress.getProdPlanId() != null) {
                result.put(progress.getProdPlanId(), progress);
            }
        }
        return result;
    }

    /** 关联本订单直接采购单，以及挂在本订单生产计划下的补料采购单；同时限制公司避免串联。 */
    private List<PuOrder> loadPurchases(OdOrder order, List<Long> planIds) {
        LambdaQueryWrapper<PuOrder> wrapper = new LambdaQueryWrapper<>();
        if (order.getCompanyId() != null) wrapper.eq(PuOrder::getCompanyId, order.getCompanyId());
        wrapper.and(w -> {
            w.eq(PuOrder::getOrderId, order.getId());
            if (!planIds.isEmpty()) w.or().in(PuOrder::getProdPlanId, planIds);
        });
        wrapper.orderByDesc(PuOrder::getPoDate).orderByDesc(PuOrder::getId);
        return puOrderMapper.selectList(wrapper);
    }

    /** 关联本订单直接委外单，以及挂在本订单生产计划下的委外单；同时限制公司。 */
    private List<OcOutOrder> loadOutOrders(OdOrder order, List<Long> planIds) {
        LambdaQueryWrapper<OcOutOrder> wrapper = new LambdaQueryWrapper<>();
        if (order.getCompanyId() != null) wrapper.eq(OcOutOrder::getCompanyId, order.getCompanyId());
        wrapper.and(w -> {
            w.eq(OcOutOrder::getOrderId, order.getId());
            if (!planIds.isEmpty()) w.or().in(OcOutOrder::getProdPlanId, planIds);
        });
        wrapper.orderByDesc(OcOutOrder::getSendDate).orderByDesc(OcOutOrder::getId);
        return ocOutOrderMapper.selectList(wrapper);
    }

    private Map<Long, String> loadSupplierNames(List<PuOrder> purchases, List<OcOutOrder> outOrders) {
        Set<Long> ids = new HashSet<>();
        for (PuOrder purchase : purchases) {
            if (purchase.getSupplierId() != null) ids.add(purchase.getSupplierId());
        }
        for (OcOutOrder outOrder : outOrders) {
            if (outOrder.getSupplierId() != null) ids.add(outOrder.getSupplierId());
        }
        if (ids.isEmpty()) return Collections.emptyMap();
        List<SysSupplier> suppliers = supplierMapper.selectBatchIds(ids);
        Map<Long, String> result = new HashMap<>();
        for (SysSupplier supplier : suppliers) {
            if (supplier == null || supplier.getId() == null) continue;
            result.put(supplier.getId(), firstNonBlank(supplier.getSupName(), supplier.getSupCode()));
        }
        return result;
    }

    /** 委外单 styleName 不是表字段，用委外明细首条的成品/款式名补充。 */
    private Map<Long, String> loadOutStyleNames(List<OcOutOrder> outOrders) {
        List<Long> outIds = outOrders.stream().map(OcOutOrder::getId).filter(Objects::nonNull).toList();
        if (outIds.isEmpty()) return Collections.emptyMap();
        LambdaQueryWrapper<OcOutItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(OcOutItem::getOutOrderId, outIds).orderByAsc(OcOutItem::getOutOrderId).orderByAsc(OcOutItem::getId);
        List<OcOutItem> items = ocOutItemMapper.selectList(wrapper);
        Map<Long, String> result = new HashMap<>();
        for (OcOutItem item : items) {
            if (item == null || item.getOutOrderId() == null || !StringUtils.hasText(item.getItemName())) continue;
            result.putIfAbsent(item.getOutOrderId(), item.getItemName());
        }
        return result;
    }

    private String loadUnitName(Long unitId) {
        if (unitId == null) return null;
        SysUnit unit = unitMapper.selectById(unitId);
        return unit == null ? null : unit.getUnitName();
    }

    private OrderTrackingVO.OrderInfo buildOrder(OdOrder order, String unitName) {
        OrderTrackingVO.OrderInfo info = new OrderTrackingVO.OrderInfo();
        info.setId(order.getId());
        info.setOrderNo(order.getOrderNo());
        info.setStatus(order.getStatus());
        info.setUnitName(unitName);
        info.setQtyTotal(nvl(order.getQtyTotal()));
        info.setDeliveryDatePlan(order.getDeliveryDatePlan());
        info.setDelayDays(order.getDelayDays() == null ? 0 : order.getDelayDays());
        return info;
    }

    private OrderTrackingVO.PurchaseSummary buildPurchase(List<PuOrder> purchases,
                                                          Map<Long, String> supplierNames,
                                                          List<OrderTrackingVO.AlertItem> alerts) {
        OrderTrackingVO.PurchaseSummary summary = new OrderTrackingVO.PurchaseSummary();
        LocalDate today = LocalDate.now();
        int active = 0, arrived = 0, partial = 0, pending = 0, closed = 0, overdue = 0;
        BigDecimal qtyTotal = ZERO, qtyReceived = ZERO;
        List<OrderTrackingVO.PurchaseItem> items = new ArrayList<>();

        for (PuOrder po : purchases) {
            int status = po.getStatus() == null ? 0 : po.getStatus();
            BigDecimal total = nvl(po.getQtyTotal());
            BigDecimal received = nvl(po.getQtyReceived());
            BigDecimal rate = percent(received, total);
            boolean isClosed = status == BizEnums.PurchaseStatus.CLOSED.getCode();
            boolean completed = !isClosed && (status == BizEnums.PurchaseStatus.ARRIVED.getCode()
                    || status == BizEnums.PurchaseStatus.STORED.getCode()
                    || rate.compareTo(HUNDRED) >= 0);
            boolean hasAnyReceived = received.signum() > 0 || status == BizEnums.PurchaseStatus.PART_ARRIVED.getCode();

            if (isClosed) {
                closed++;
            } else {
                active++;
                qtyTotal = qtyTotal.add(total);
                qtyReceived = qtyReceived.add(received);
                if (completed) arrived++;
                else if (hasAnyReceived) partial++;
                else pending++;
            }

            LocalDate expect = parseDate(po.getExpectArriveDate());
            long overdueDays = 0;
            boolean isOverdue = !isClosed && !completed && expect != null && expect.isBefore(today);
            if (isOverdue) {
                overdueDays = ChronoUnit.DAYS.between(expect, today);
                overdue++;
                alerts.add(alert("purchase", po.getPoNo(), po.getId(),
                        "采购单 " + safeText(po.getPoNo()) + " 已逾期 " + overdueDays + " 天（预计到货 " + expect + "）"));
            }

            OrderTrackingVO.PurchaseItem item = new OrderTrackingVO.PurchaseItem();
            item.setId(po.getId());
            item.setPoNo(po.getPoNo());
            item.setSupplierId(po.getSupplierId());
            item.setSupplierName(supplierNames.get(po.getSupplierId()));
            item.setQtyTotal(total);
            item.setQtyReceived(received);
            item.setReceivedRate(rate);
            item.setExpectArriveDate(po.getExpectArriveDate());
            item.setStatus(status);
            item.setClosed(isClosed);
            item.setOverdue(isOverdue);
            item.setOverdueDays(overdueDays);
            items.add(item);
        }

        summary.setPoCount(purchases.size());
        summary.setActiveCount(active);
        summary.setArrivedCount(arrived);
        summary.setPartialCount(partial);
        summary.setPendingCount(pending);
        summary.setClosedCount(closed);
        summary.setOverdueCount(overdue);
        summary.setQtyTotal(qtyTotal);
        summary.setQtyReceived(qtyReceived);
        summary.setReceivedRate(percent(qtyReceived, qtyTotal));
        summary.setItems(items);
        return summary;
    }

    private OrderTrackingVO.OutsourcingSummary buildOutsourcing(List<OcOutOrder> outOrders,
                                                                 Map<Long, String> supplierNames,
                                                                 Map<Long, String> styleNames,
                                                                 List<OrderTrackingVO.AlertItem> alerts) {
        OrderTrackingVO.OutsourcingSummary summary = new OrderTrackingVO.OutsourcingSummary();
        LocalDate today = LocalDate.now();
        int active = 0, completedCount = 0, processing = 0, cancelled = 0, overdue = 0;
        BigDecimal qtyOut = ZERO, qtyBack = ZERO;
        List<OrderTrackingVO.OutsourcingItem> items = new ArrayList<>();

        for (OcOutOrder outOrder : outOrders) {
            int status = outOrder.getStatus() == null ? 0 : outOrder.getStatus();
            BigDecimal outQty = nvl(outOrder.getQtyOut());
            BigDecimal backQty = nvl(outOrder.getQtyBack());
            BigDecimal rate = percent(backQty, outQty);
            boolean isCanceled = status == BizEnums.OcOutStatus.CANCELED.getCode();
            boolean completed = !isCanceled && (status == BizEnums.OcOutStatus.BACK.getCode()
                    || status == BizEnums.OcOutStatus.SETTLED.getCode()
                    || rate.compareTo(HUNDRED) >= 0);

            if (isCanceled) {
                cancelled++;
            } else {
                active++;
                qtyOut = qtyOut.add(outQty);
                qtyBack = qtyBack.add(backQty);
                if (completed) completedCount++;
                else processing++;
            }

            LocalDate expect = parseDate(outOrder.getExpectBackDate());
            long overdueDays = 0;
            boolean isOverdue = !isCanceled && !completed && expect != null && expect.isBefore(today);
            if (isOverdue) {
                overdueDays = ChronoUnit.DAYS.between(expect, today);
                overdue++;
                alerts.add(alert("outsourcing", outOrder.getOutNo(), outOrder.getId(),
                        "委外单 " + safeText(outOrder.getOutNo()) + " 已逾期 " + overdueDays + " 天（预计回货 " + expect + "）"));
            }

            OrderTrackingVO.OutsourcingItem item = new OrderTrackingVO.OutsourcingItem();
            item.setId(outOrder.getId());
            item.setOutNo(outOrder.getOutNo());
            item.setSupplierName(supplierNames.get(outOrder.getSupplierId()));
            item.setStyleName(styleNames.get(outOrder.getId()));
            item.setProcessStageName(stageName(outOrder.getProcessStage()));
            item.setQtyOut(outQty);
            item.setQtyBack(backQty);
            item.setBackRate(rate);
            item.setExpectBackDate(outOrder.getExpectBackDate());
            item.setStatus(status);
            item.setClosed(isCanceled);
            item.setOverdue(isOverdue);
            item.setOverdueDays(overdueDays);
            items.add(item);
        }

        summary.setOutCount(outOrders.size());
        summary.setActiveCount(active);
        summary.setCompletedCount(completedCount);
        summary.setProcessingCount(processing);
        summary.setCancelledCount(cancelled);
        summary.setOverdueCount(overdue);
        summary.setQtyOut(qtyOut);
        summary.setQtyBack(qtyBack);
        summary.setBackRate(percent(qtyBack, qtyOut));
        summary.setItems(items);
        return summary;
    }

    private OrderTrackingVO.ProductionSummary buildProduction(OdOrder order,
                                                               List<PlProdPlan> plans,
                                                               Map<Long, PlanProgress> progressMap,
                                                               List<OrderTrackingVO.AlertItem> alerts) {
        OrderTrackingVO.ProductionSummary summary = new OrderTrackingVO.ProductionSummary();
        LocalDate today = LocalDate.now();
        BigDecimal orderQty = nvl(order.getQtyTotal());
        BigDecimal qtyPlanned = ZERO, qtyDone = ZERO;
        int planCount = 0, planDoneCount = 0, overdueCount = 0, cancelledCount = 0;
        List<OrderTrackingVO.ProductionItem> items = new ArrayList<>();

        for (PlProdPlan plan : plans) {
            int status = plan.getStatus() == null ? 0 : plan.getStatus();
            boolean isCanceled = status == BizEnums.ProdPlanStatus.CANCELED.getCode();
            boolean isDone = status == BizEnums.ProdPlanStatus.DONE.getCode();
            BigDecimal planQty = nvl(plan.getProdQty());
            PlanProgress progress = progressMap.get(plan.getId());
            BigDecimal rate = isDone ? HUNDRED : (progress == null ? ZERO : clampRate(progress.getRate()));
            BigDecimal weightedDone = planQty.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            BigDecimal shownDone = progress != null && progress.getQtyDone() != null && !isDone
                    ? progress.getQtyDone() : weightedDone;

            if (isCanceled) {
                cancelledCount++;
            } else {
                planCount++;
                qtyPlanned = qtyPlanned.add(planQty);
                qtyDone = qtyDone.add(weightedDone);
                if (isDone) planDoneCount++;
            }

            LocalDate end = parseDate(plan.getEndDate());
            long overdueDays = 0;
            boolean isOverdue = !isCanceled && !isDone && end != null && end.isBefore(today);
            if (isOverdue) {
                overdueDays = ChronoUnit.DAYS.between(end, today);
                overdueCount++;
                alerts.add(alert("production", plan.getProdPlanNo(), plan.getId(),
                        "生产计划 " + safeText(plan.getProdPlanNo()) + " 已逾期 " + overdueDays + " 天（计划完工 " + end + "）"));
            }

            OrderTrackingVO.ProductionItem item = new OrderTrackingVO.ProductionItem();
            item.setId(plan.getId());
            item.setProdPlanNo(plan.getProdPlanNo());
            item.setProdProcessName(stageName(plan.getProdProcess()));
            item.setProdQty(planQty);
            item.setQtyDone(shownDone);
            item.setRate(rate);
            item.setStartDate(plan.getStartDate());
            item.setEndDate(plan.getEndDate());
            item.setStatus(status);
            item.setClosed(isCanceled);
            item.setOverdue(isOverdue);
            item.setOverdueDays(overdueDays);
            items.add(item);
        }

        // 计划件数可能小于订单总数量；完成率按订单总数量折算，无订单数量时退回计划数量。
        BigDecimal denominator = orderQty.signum() > 0 ? orderQty : qtyPlanned;
        summary.setPlanCount(planCount);
        summary.setPlanDoneCount(planDoneCount);
        summary.setOverdueCount(overdueCount);
        summary.setCancelledCount(cancelledCount);
        summary.setQtyTotal(orderQty);
        summary.setQtyPlanned(qtyPlanned);
        summary.setQtyDone(qtyDone);
        summary.setRate(percent(qtyDone, denominator));
        summary.setItems(items);
        return summary;
    }

    private OrderTrackingVO.AlertItem alert(String type, String sourceNo, Long sourceId, String message) {
        OrderTrackingVO.AlertItem item = new OrderTrackingVO.AlertItem();
        item.setType(type);
        item.setSourceNo(sourceNo);
        item.setSourceId(sourceId);
        item.setMessage(message);
        return item;
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    /** 完成率：分母为 0 时返回 0，结果保留两位小数，不在这里截断（展示层再限幅）。 */
    private static BigDecimal percent(BigDecimal part, BigDecimal total) {
        if (total == null || total.signum() <= 0) return ZERO;
        return nvl(part).multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal clampRate(BigDecimal rate) {
        BigDecimal value = nvl(rate);
        if (value.signum() < 0) return ZERO;
        if (value.compareTo(HUNDRED) > 0) return HUNDRED;
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static LocalDate parseDate(String text) {
        if (!StringUtils.hasText(text)) return null;
        String value = text.trim();
        if (value.length() > 10) value = value.substring(0, 10);
        try {
            return LocalDate.parse(value);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String stageName(Integer stage) {
        if (stage == null) return null;
        return switch (stage) {
            case 1 -> "裁剪";
            case 2 -> "缝制";
            case 3 -> "剪线";
            case 4 -> "整烫";
            case 5 -> "包装";
            case 6 -> "质检";
            default -> "工序" + stage;
        };
    }

    private static String firstNonBlank(String first, String second) {
        return StringUtils.hasText(first) ? first : second;
    }

    private static String safeText(String value) {
        return StringUtils.hasText(value) ? value : "—";
    }
}