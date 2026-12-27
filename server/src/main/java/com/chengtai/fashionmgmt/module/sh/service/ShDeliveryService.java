package com.chengtai.fashionmgmt.module.sh.service;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeService;
import com.chengtai.fashionmgmt.module.fin.service.FinanceIntegrationService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.sh.dto.ShDeliveryCreateRequest;
import com.chengtai.fashionmgmt.module.sh.entity.ShDelivery;
import com.chengtai.fashionmgmt.module.sh.entity.ShDeliveryItem;
import com.chengtai.fashionmgmt.module.sh.mapper.ShDeliveryItemMapper;
import com.chengtai.fashionmgmt.module.sh.mapper.ShDeliveryMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 成品发货、成品出库、签收与应收生成。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShDeliveryService extends AbstractBaseService<ShDeliveryMapper, ShDelivery> {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ShDeliveryMapper deliveryMapper;
    private final ShDeliveryItemMapper itemMapper;
    private final OdOrderMapper orderMapper;
    private final OdOrderItemMapper orderItemMapper;
    private final SysUnitMapper unitMapper;
    private final StFlowMapper flowMapper;
    private final StWarehouseMapper warehouseMapper;
    private final StFlowService flowService;
    private final FinanceIntegrationService financeIntegrationService;
    private final CodeGeneratorService codeGeneratorService;
    private final DataScopeService dataScopeService;

    public List<ShDeliveryItem> items(Long deliveryId) {
        return itemMapper.listByDeliveryId(deliveryId);
    }

    /** 发货单选订单后读取订单与明细欠数，权限跟随成品发货页面，不要求订单页面权限。 */
    public Map<String, Object> orderDetail(Long orderId) {
        OdOrder order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessValidationException("订单不存在或无权访问");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", orderItemMapper.listByOrderId(orderId));
        return result;
    }

    @Transactional
    public ShDelivery createDraft(ShDeliveryCreateRequest request) {
        if (request == null || request.getOrderId() == null) throw new BusinessValidationException("请选择订单");
        OdOrder order = orderMapper.selectById(request.getOrderId());
        if (order == null) throw new BusinessValidationException("订单不存在");
        if (!dataScopeService.canAccess(order)) throw new ForbiddenException("无权发货该订单");
        if (request.getItems() == null || request.getItems().isEmpty()) throw new BusinessValidationException("请选择发货明细");

        ShDelivery delivery = new ShDelivery();
        delivery.setCompanyId(order.getCompanyId());
        delivery.setDeptId(order.getDeptId());
        delivery.setDeliveryNo(codeGeneratorService.generate("DELIVERY").getPreviewCode());
        delivery.setOrderId(order.getId());
        delivery.setUnitId(order.getUnitId());
        delivery.setStatus(BizEnums.DeliveryStatus.DRAFT.getCode());
        delivery.setTransportType(request.getTransportType() == null ? 1 : request.getTransportType());
        delivery.setLogisticsCompany(request.getLogisticsCompany());
        delivery.setTrackingNo(request.getTrackingNo());
        delivery.setPlateNo(request.getPlateNo());
        delivery.setDriverName(request.getDriverName());
        delivery.setDriverPhone(request.getDriverPhone());
        delivery.setRemark(request.getRemark());
        delivery.setQty(BigDecimal.ZERO);
        deliveryMapper.insert(delivery);

        BigDecimal total = BigDecimal.ZERO;
        for (ShDeliveryCreateRequest.Item input : request.getItems()) {
            OdOrderItem orderItem = orderItemMapper.selectById(input.getOrderItemId());
            if (orderItem == null || !orderItem.getOrderId().equals(order.getId())) {
                throw new BusinessValidationException("发货明细不属于当前订单");
            }
            BigDecimal qty = value(input.getQty());
            BigDecimal remaining = value(orderItem.getQty()).subtract(value(orderItem.getQtyShipped()));
            if (qty.signum() <= 0 || qty.compareTo(remaining) > 0) {
                throw new BusinessValidationException("发货数量超过订单欠数，明细行 " + orderItem.getItemNo());
            }
            ShDeliveryItem item = new ShDeliveryItem();
            item.setDeptId(order.getDeptId());
            item.setDeliveryId(delivery.getId());
            item.setOrderId(order.getId());
            item.setOrderItemId(orderItem.getId());
            item.setStyleCode(orderItem.getStyleCode());
            item.setColor(orderItem.getColor() == null ? "" : orderItem.getColor());
            item.setSize(orderItem.getSize() == null ? "" : orderItem.getSize());
            item.setQty(qty);
            item.setRemark(input.getRemark());
            itemMapper.insert(item);
            total = total.add(qty);
        }
        delivery.setQty(total);
        deliveryMapper.updateById(delivery);
        return delivery;
    }

    @Transactional
    public ShDelivery confirm(Long deliveryId) {
        ShDelivery delivery = deliveryMapper.selectById(deliveryId);
        if (delivery == null) throw new BusinessValidationException("发货单不存在");
        if (!dataScopeService.canAccess(delivery)) throw new ForbiddenException("无权操作该发货单");
        if (!BizEnums.DeliveryStatus.DRAFT.matches(delivery.getStatus())) throw new BusinessValidationException("只有草稿发货单可以确认出库");
        List<ShDeliveryItem> items = items(deliveryId);
        if (items.isEmpty()) throw new BusinessValidationException("发货明细为空");
        StWarehouse warehouse = delivery.getCompanyId() == null ? null : warehouseMapper.findFirstEnabledFinishedByCompany(delivery.getCompanyId());
        if (warehouse == null) throw new BusinessValidationException("当前公司尚未维护成品仓库");
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();
        int seq = 1;
        for (ShDeliveryItem item : items) {
            OdOrderItem orderItem = orderItemMapper.selectById(item.getOrderItemId());
            if (orderItem == null) throw new BusinessValidationException("订单明细不存在");
            StFlow flow = new StFlow();
            flow.setCompanyId(delivery.getCompanyId());
            flow.setDeptId(delivery.getDeptId());
            flow.setFlowNo(flowNo);
            flow.setSeqNo(seq++);
            flow.setDirection(2);
            flow.setBizType(2);
            flow.setWarehouseId(warehouse.getId());
            flow.setItemType(2);
            flow.setItemId(orderItem.getStyleId());
            flow.setItemCode(orderItem.getStyleCode());
            flow.setItemName(orderItem.getStyleCode());
            flow.setColor(item.getColor());
            flow.setSize(item.getSize());
            flow.setUnit("件");
            flow.setQty(item.getQty());
            flow.setSourceType(5);
            flow.setSourceNo(delivery.getDeliveryNo());
            flow.setFlowDate(LocalDate.now().toString());
            flow.setOperatorId(currentUserId());
            flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
            flow.setRemark("成品发货出库");
            flowMapper.insert(flow);
        }
        flowService.confirm(flowNo);
        delivery.setStockOutNo(flowNo);
        delivery.setStatus(BizEnums.DeliveryStatus.OUT.getCode());
        deliveryMapper.updateById(delivery);

        BigDecimal amount = BigDecimal.ZERO;
        for (ShDeliveryItem item : items) {
            OdOrderItem orderItem = orderItemMapper.selectById(item.getOrderItemId());
            BigDecimal shipped = value(orderItem.getQtyShipped()).add(item.getQty());
            orderItem.setQtyShipped(shipped);
            orderItemMapper.updateById(orderItem);
            amount = amount.add(item.getQty().multiply(value(orderItem.getUnitPrice())));
        }
        refreshOrderProgress(delivery.getOrderId(), null);
        SysUnit unit = delivery.getUnitId() == null ? null : unitMapper.selectById(delivery.getUnitId());
        financeIntegrationService.createReceivable(delivery.getDeptId(), delivery.getOrderId(), orderNo(delivery.getOrderId()),
                delivery.getUnitId(), unit == null ? null : unit.getUnitName(), LocalDate.now().toString(), amount, delivery.getDeliveryNo());
        return deliveryMapper.selectById(deliveryId);
    }

    @Transactional
    public ShDelivery sign(Long deliveryId) {
        ShDelivery delivery = deliveryMapper.selectById(deliveryId);
        if (delivery == null) throw new BusinessValidationException("发货单不存在");
        if (!dataScopeService.canAccess(delivery)) throw new ForbiddenException("无权操作该发货单");
        if (!BizEnums.DeliveryStatus.OUT.matches(delivery.getStatus()) && !BizEnums.DeliveryStatus.SENT.matches(delivery.getStatus())) {
            throw new BusinessValidationException("当前发货单不能签收");
        }
        String now = LocalDateTime.now().format(DATE_TIME);
        delivery.setStatus(BizEnums.DeliveryStatus.SIGNED.getCode());
        delivery.setSignStatus(BizEnums.DeliverySignStatus.SIGNED.getCode());
        delivery.setSignDate(now);
        deliveryMapper.updateById(delivery);
        refreshOrderProgress(delivery.getOrderId(), now.substring(0, 10));
        return deliveryMapper.selectById(deliveryId);
    }

    private void refreshOrderProgress(Long orderId, String deliveryDateAct) {
        OdOrder order = orderMapper.selectById(orderId);
        if (order == null) return;
        List<OdOrderItem> items = orderItemMapper.listByOrderId(orderId);
        boolean allShipped = !items.isEmpty() && items.stream().allMatch(item -> value(item.getQtyShipped()).compareTo(value(item.getQty())) >= 0);
        List<ShDelivery> deliveries = deliveryMapper.listByOrderId(orderId);
        boolean allSigned = !deliveries.isEmpty() && deliveries.stream().allMatch(item -> BizEnums.DeliveryStatus.SIGNED.matches(item.getStatus()));
        order.setStatus(allShipped && allSigned ? BizEnums.OrderStatus.DONE.getCode()
                : allShipped ? BizEnums.OrderStatus.PART_DELIVERED.getCode() : BizEnums.OrderStatus.PRODUCING.getCode());
        if (deliveryDateAct != null) order.setDeliveryDateAct(deliveryDateAct);
        orderMapper.updateById(order);
    }

    private String orderNo(Long orderId) {
        OdOrder order = orderMapper.selectById(orderId);
        return order == null ? null : order.getOrderNo();
    }

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
