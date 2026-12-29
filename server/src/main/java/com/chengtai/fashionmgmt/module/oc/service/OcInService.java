package com.chengtai.fashionmgmt.module.oc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.oc.dto.OcActionRequest;
import com.chengtai.fashionmgmt.module.oc.dto.OcInCreateRequest;
import com.chengtai.fashionmgmt.module.oc.entity.OcInItem;
import com.chengtai.fashionmgmt.module.oc.entity.OcInMaterial;
import com.chengtai.fashionmgmt.module.oc.entity.OcInOrder;
import com.chengtai.fashionmgmt.module.oc.entity.OcInProcess;
import com.chengtai.fashionmgmt.module.oc.entity.OcInRecord;
import com.chengtai.fashionmgmt.module.oc.mapper.OcInItemMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcInMaterialMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcInOrderMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcInProcessMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcInRecordMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** 受托加工：单据、客户来料、加工工序单价、成品交付、仓库联动与财务流水只读。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcInService {

    private final OcInOrderMapper orderMapper;
    private final OcInItemMapper itemMapper;
    private final OcInMaterialMapper materialMapper;
    private final OcInProcessMapper processMapper;
    private final OcInRecordMapper recordMapper;
    private final SysUnitMapper unitMapper;
    private final SysStyleMapper styleMapper;
    private final SysMaterialMapper baseMaterialMapper;
    private final StWarehouseMapper warehouseMapper;
    private final StFlowMapper flowMapper;
    private final StFlowService flowService;
    private final FinFlowMapper finFlowMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final OdOrderMapper odOrderMapper;
    private final CompanyService companyService;

    public List<OcInOrder> list(String keyword, Integer status) {
        QueryWrapper<OcInOrder> query = new QueryWrapper<>();
        if (status != null) query.eq("status", status);
        query.orderByDesc("created_at");
        List<OcInOrder> rows = orderMapper.selectList(query);
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : null;
        List<OcInOrder> result = new ArrayList<>();
        for (OcInOrder row : rows) {
            enrich(row);
            if (kw != null) {
                String hay = String.join(" ", nullSafe(row.getInNo()), nullSafe(row.getClientNo()),
                        nullSafe(row.getUnitName()), nullSafe(row.getStyleName())).toLowerCase();
                if (!hay.contains(kw)) continue;
            }
            result.add(row);
        }
        return result;
    }

    public OcInOrder findById(Long id) {
        return id == null ? null : orderMapper.selectById(id);
    }

    public Map<String, Object> detail(Long id) {
        OcInOrder order = orderMapper.selectById(id);
        if (order == null) throw new BusinessValidationException("受托单不存在");
        enrich(order);
        List<OcInItem> items = itemMapper.selectList(new QueryWrapper<OcInItem>()
                .eq("in_order_id", id).orderByAsc("in_item_id"));
        for (OcInItem item : items) enrichItem(item);
        List<OcInMaterial> materials = materialMapper.selectList(new QueryWrapper<OcInMaterial>()
                .eq("in_order_id", id).orderByAsc("in_material_id"));
        List<OcInProcess> processes = processMapper.selectList(new QueryWrapper<OcInProcess>()
                .eq("in_order_id", id).orderByAsc("seq_no", "in_process_id"));
        List<OcInRecord> records = recordMapper.selectList(new QueryWrapper<OcInRecord>()
                .eq("in_order_id", id).orderByDesc("record_date", "in_record_id"));
        for (OcInRecord record : records) enrichRecord(record);
        List<StFlow> warehouseDocs = StringUtils.hasText(order.getInNo())
                ? flowMapper.selectList(new QueryWrapper<StFlow>().eq("source_no", order.getInNo()).orderByDesc("created_at"))
                : Collections.emptyList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", items);
        result.put("materials", materials);
        result.put("processes", processes);
        result.put("records", records);
        result.put("warehouseDocs", warehouseDocs);
        result.put("financeFlows", financeFlows(id, order.getInNo()));
        return result;
    }

    @Transactional
    public OcInOrder create(OcInCreateRequest request) {
        if (request == null || request.getUnitId() == null) {
            throw new BusinessValidationException("请选择委托单位");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessValidationException("请至少录入一条加工成品明细");
        }
        if (request.getProcesses() == null || request.getProcesses().isEmpty()) {
            throw new BusinessValidationException("请至少录入一条加工工序及单价");
        }
        Long deptId = request.getDeptId();
        BigDecimal totalQty = BigDecimal.ZERO;
        for (OcInCreateRequest.Item input : request.getItems()) {
            if (value(input.getQty()).signum() <= 0) throw new BusinessValidationException("加工数量必须大于0");
            totalQty = totalQty.add(value(input.getQty()));
        }
        BigDecimal processAmount = BigDecimal.ZERO;
        for (OcInCreateRequest.Process input : request.getProcesses()) {
            if (!StringUtils.hasText(input.getProcessName())) throw new BusinessValidationException("请填写工序名称");
            if (value(input.getQty()).signum() <= 0) throw new BusinessValidationException("工序数量必须大于0");
            if (value(input.getPrice()).signum() < 0) throw new BusinessValidationException("工序单价不能小于0");
            processAmount = processAmount.add(money(value(input.getQty()).multiply(value(input.getPrice()))));
        }
        OcInOrder order = new OcInOrder();
        // 受托单有来源订单时归属订单所属公司；无订单时由 MetaObjectHandler 按当前写入公司兜底
        OdOrder sourceOrder = request.getOrderId() == null ? null : odOrderMapper.selectById(request.getOrderId());
        if (request.getOrderId() != null && sourceOrder == null) {
            throw new BusinessValidationException("关联订单不存在或无权访问");
        }
        Long companyId;
        if (sourceOrder != null && sourceOrder.getCompanyId() != null && sourceOrder.getCompanyId() > 0) {
            companyId = sourceOrder.getCompanyId();
        } else {
            companyId = companyService.resolveCreateCompanyId(null);
        }
        order.setCompanyId(companyId);
        deptId = companyService.resolveDeptForCompany(deptId, sourceOrder == null ? null : sourceOrder.getDeptId(), companyId);
        order.setDeptId(deptId);
        order.setInNo(codeGeneratorService.generate("OC_IN").getPreviewCode());
        order.setOrderId(request.getOrderId());
        order.setClientNo(request.getClientNo());
        order.setUnitId(request.getUnitId());
        order.setStyleId(request.getStyleId());
        order.setStyleName(resolveStyleName(request.getStyleId(), request.getStyleName()));
        order.setQtyIn(totalQty);
        order.setQtyDelivered(BigDecimal.ZERO);
        order.setAmount(money(processAmount));
        order.setPrice(totalQty.signum() > 0 ? processAmount.divide(totalQty, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        order.setMaterialSource(request.getMaterialSource() == null ? 1 : request.getMaterialSource());
        order.setReceiveDate(StringUtils.hasText(request.getReceiveDate()) ? request.getReceiveDate() : LocalDate.now().toString());
        order.setDeliverDatePlan(request.getDeliverDatePlan());
        order.setStatus(BizEnums.OcInStatus.WAIT_ACCEPT.getCode());
        order.setRemark(request.getRemark());
        order.setCreatedBy(currentUserId());
        orderMapper.insert(order);

        for (OcInCreateRequest.Item input : request.getItems()) {
            OcInItem item = new OcInItem();
            item.setDeptId(deptId);
            item.setInOrderId(order.getId());
            item.setStyleId(input.getStyleId());
            item.setItemName(resolveStyleName(input.getStyleId(), input.getItemName()));
            item.setColor(input.getColor());
            item.setSize(input.getSize());
            item.setProcessScope(input.getProcessScope());
            item.setQty(value(input.getQty()));
            item.setPrice(value(input.getPrice()));
            item.setAmount(money(value(input.getQty()).multiply(value(input.getPrice()))));
            item.setRemark(input.getRemark());
            item.setCreatedBy(currentUserId());
            itemMapper.insert(item);
        }
        if (request.getMaterials() != null) {
            for (OcInCreateRequest.Material input : request.getMaterials()) {
                if (!StringUtils.hasText(input.getMaterialName()) && input.getMaterialId() == null) continue;
                OcInMaterial material = new OcInMaterial();
                material.setDeptId(deptId);
                material.setInOrderId(order.getId());
                material.setMaterialId(input.getMaterialId());
                fillMaterialSnapshot(material, input);
                material.setQtyReceived(value(input.getQtyReceived()));
                material.setQuotaUse(value(input.getQuotaUse()));
                material.setLossRate(value(input.getLossRate()));
                material.setQtyUsed(BigDecimal.ZERO);
                material.setRemark(input.getRemark());
                material.setCreatedBy(currentUserId());
                materialMapper.insert(material);
            }
        }
        int seq = 1;
        for (OcInCreateRequest.Process input : request.getProcesses()) {
            OcInProcess process = new OcInProcess();
            process.setDeptId(deptId);
            process.setInOrderId(order.getId());
            process.setSeqNo(seq++);
            process.setProcessName(input.getProcessName().trim());
            process.setQty(value(input.getQty()));
            process.setPrice(value(input.getPrice()));
            process.setAmount(money(value(input.getQty()).multiply(value(input.getPrice()))));
            process.setRemark(input.getRemark());
            process.setCreatedBy(currentUserId());
            processMapper.insert(process);
        }
        log.info("[OC_IN][CREATE] id={} inNo={} unitId={} qty={} amount={}",
                order.getId(), order.getInNo(), order.getUnitId(), order.getQtyIn(), order.getAmount());
        return orderMapper.selectById(order.getId());
    }

    /** 成品交付登记：只回写受托单与交付记录，不生成仓库单据。 */
    @Transactional
    public OcInOrder deliver(Long id, OcActionRequest request) {
        OcInOrder order = requireOrder(id);
        BigDecimal qty = value(request == null ? null : request.getQty());
        if (qty.signum() <= 0) throw new BusinessValidationException("交付数量必须大于0");
        String date = resolveDate(request.getDate());
        saveRecord(order, 3, qty, date, null, StringUtils.hasText(request.getRemark()) ? request.getRemark() : "成品交付");
        applyDelivery(order, qty, date);
        return orderMapper.selectById(id);
    }

    /** 仓库联动：来料入库/追加来料入库/成品交付出库/生产领料出库。 */
    @Transactional
    public Map<String, Object> warehouseAction(Long id, OcActionRequest request) {
        OcInOrder order = requireOrder(id);
        if (request == null || request.getWarehouseId() == null) {
            throw new BusinessValidationException("请选择仓库");
        }
        BigDecimal qty = value(request.getQty());
        if (qty.signum() <= 0) throw new BusinessValidationException("数量必须大于0");
        String date = resolveDate(request.getDate());
        int recordType = request.getRecordType() == null ? 1 : request.getRecordType();
        StWarehouse warehouse = warehouseMapper.selectById(request.getWarehouseId());
        if (warehouse == null) throw new BusinessValidationException("仓库不存在");
        if (!Objects.equals(warehouse.getCompanyId(), order.getCompanyId())) {
            throw new BusinessValidationException("仓库必须属于受托单所属公司");
        }
        String docLabel = StringUtils.hasText(request.getDocLabel()) ? request.getDocLabel() : defaultDocLabel(recordType);
        int direction = request.getDirection() == null
                ? (recordType == 1 || recordType == 2 ? 1 : 2) : request.getDirection();
        int bizType = request.getBizType() == null
                ? (recordType == 1 || recordType == 2 ? 4 : (recordType == 4 ? 1 : 4)) : request.getBizType();
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();

        StFlow flow = new StFlow();
        flow.setCompanyId(order.getCompanyId());
        flow.setDeptId(order.getDeptId());
        flow.setFlowNo(flowNo);
        flow.setSeqNo(1);
        flow.setDirection(direction);
        flow.setBizType(bizType);
        flow.setWarehouseId(request.getWarehouseId());
        flow.setItemType(request.getItemType() == null ? 1 : request.getItemType());
        flow.setItemId(request.getItemId() == null ? 0L : request.getItemId());
        flow.setItemCode(StringUtils.hasText(request.getItemCode()) ? request.getItemCode() : order.getInNo());
        flow.setItemName(StringUtils.hasText(request.getItemName()) ? request.getItemName() : "受托加工物品");
        flow.setColor(nullSafe(request.getColor()));
        flow.setSize(nullSafe(request.getSize()));
        flow.setUnit(StringUtils.hasText(request.getUnit()) ? request.getUnit() : "件");
        flow.setQty(qty);
        flow.setPrice(value(request.getPrice()));
        flow.setAmount(money(qty.multiply(value(request.getPrice()))));
        flow.setSourceType(BizEnums.StockSourceType.OUTSOURCE.getCode());
        flow.setSourceNo(order.getInNo());
        flow.setFlowDate(date);
        flow.setOperatorId(currentUserId());
        flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
        flow.setRemark(docLabel + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""));
        flowMapper.insert(flow);
        flowService.confirm(flowNo);

        saveRecord(order, recordType, qty, date, request.getWarehouseId(),
                docLabel + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""));

        if (recordType == 1 || recordType == 2) {
            if (order.getStatus() == null || order.getStatus() == BizEnums.OcInStatus.WAIT_ACCEPT.getCode()
                    || order.getStatus() == BizEnums.OcInStatus.ACCEPTED.getCode()) {
                order.setStatus(BizEnums.OcInStatus.PRODUCING.getCode());
            }
            if (recordType == 2 && request.getInMaterialId() != null) {
                OcInMaterial material = materialMapper.selectById(request.getInMaterialId());
                if (material != null && Objects.equals(material.getInOrderId(), id)) {
                    material.setQtyReceived(value(material.getQtyReceived()).add(qty));
                    materialMapper.updateById(material);
                }
            }
            orderMapper.updateById(order);
        } else if (recordType == 4) {
            if (request.getInMaterialId() != null) {
                OcInMaterial material = materialMapper.selectById(request.getInMaterialId());
                if (material == null || !Objects.equals(material.getInOrderId(), id)) {
                    throw new BusinessValidationException("来料明细不属于当前受托单");
                }
                BigDecimal used = value(material.getQtyUsed()).add(qty);
                if (used.compareTo(value(material.getQtyReceived())) > 0) {
                    throw new BusinessValidationException("领用数量不能超过该来料的已收数量");
                }
                material.setQtyUsed(used);
                materialMapper.updateById(material);
            }
            if (order.getStatus() == null || order.getStatus() == BizEnums.OcInStatus.WAIT_ACCEPT.getCode()
                    || order.getStatus() == BizEnums.OcInStatus.ACCEPTED.getCode()) {
                order.setStatus(BizEnums.OcInStatus.PRODUCING.getCode());
            }
            orderMapper.updateById(order);
        } else if (recordType == 3) {
            applyDelivery(order, qty, date);
        }
        log.info("[OC_IN][WAREHOUSE] id={} flowNo={} doc={} direction={} qty={}",
                id, flowNo, docLabel, direction, qty);
        return detail(id);
    }

    private void applyDelivery(OcInOrder order, BigDecimal qty, String date) {
        BigDecimal qtyIn = value(order.getQtyIn());
        BigDecimal delivered = value(order.getQtyDelivered()).add(qty);
        order.setQtyDelivered(delivered);
        order.setDeliverDateAct(date);
        if (qtyIn.signum() > 0 && delivered.compareTo(qtyIn) >= 0) {
            order.setStatus(BizEnums.OcInStatus.DELIVERED.getCode());
        } else {
            order.setStatus(BizEnums.OcInStatus.PRODUCING.getCode());
        }
        orderMapper.updateById(order);
    }

    private void saveRecord(OcInOrder order, int recordType, BigDecimal qty, String date, Long warehouseId, String remark) {
        OcInRecord record = new OcInRecord();
        record.setDeptId(order.getDeptId());
        record.setInOrderId(order.getId());
        record.setRecordType(recordType);
        record.setRecordDate(date);
        record.setQty(qty);
        record.setWarehouseId(warehouseId);
        record.setRemark(remark);
        record.setCreatedBy(currentUserId());
        recordMapper.insert(record);
    }

    private String defaultDocLabel(int recordType) {
        if (recordType == 1) return "客户来料入库";
        if (recordType == 2) return "追加来料入库";
        if (recordType == 3) return "成品交付出库";
        return "生产领料出库";
    }

    private List<FinFlow> financeFlows(Long orderId, String inNo) {
        QueryWrapper<FinFlow> query = new QueryWrapper<>();
        query.and(w -> {
            w.and(x -> x.eq("source_type", 7).eq("source_id", orderId));
            if (StringUtils.hasText(inNo)) w.or(x -> x.eq("source_no", inNo));
        });
        List<FinFlow> base = finFlowMapper.selectList(query);
        if (base.isEmpty()) return base;
        List<Long> ids = base.stream().map(FinFlow::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (ids.isEmpty()) return base;
        List<FinFlow> actual = finFlowMapper.selectList(new QueryWrapper<FinFlow>().in("source_flow_id", ids));
        Map<Long, FinFlow> merged = new LinkedHashMap<>();
        for (FinFlow row : base) merged.put(row.getId(), row);
        for (FinFlow row : actual) merged.putIfAbsent(row.getId(), row);
        List<FinFlow> rows = new ArrayList<>(merged.values());
        rows.sort((a, b) -> String.valueOf(b.getBizDate()).compareTo(String.valueOf(a.getBizDate())));
        return rows;
    }

    private OcInOrder requireOrder(Long id) {
        OcInOrder order = id == null ? null : orderMapper.selectById(id);
        if (order == null) throw new BusinessValidationException("受托单不存在");
        if (order.getStatus() != null && order.getStatus() == BizEnums.OcInStatus.CANCELED.getCode()) {
            throw new BusinessValidationException("受托单已取消，不能继续操作");
        }
        return order;
    }

    private void enrich(OcInOrder order) {
        if (order.getUnitId() != null) {
            SysUnit unit = unitMapper.selectById(order.getUnitId());
            order.setUnitName(unit == null ? null : unit.getUnitName());
            order.setUnitContact(unit == null ? null : unit.getContact());
            order.setUnitPhone(unit == null ? null : unit.getPhone());
            order.setUnitAddress(unit == null ? null : unit.getDeliveryAddr());
        }
        if (!StringUtils.hasText(order.getStyleName()) && order.getStyleId() != null) {
            order.setStyleName(resolveStyleName(order.getStyleId(), null));
        }
        if (order.getId() != null) {
            List<OcInItem> items = itemMapper.selectList(new QueryWrapper<OcInItem>()
                    .eq("in_order_id", order.getId()).orderByAsc("in_item_id"));
            String processSummary = items.stream()
                    .map(OcInItem::getProcessScope)
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .distinct()
                    .collect(Collectors.joining("、"));
            if (!StringUtils.hasText(processSummary)) {
                processSummary = items.stream()
                        .map(OcInItem::getItemName)
                        .filter(StringUtils::hasText)
                        .map(String::trim)
                        .distinct()
                        .collect(Collectors.joining("、"));
            }
            order.setProcessSummary(processSummary);
            List<OcInMaterial> materials = materialMapper.selectList(new QueryWrapper<OcInMaterial>()
                    .eq("in_order_id", order.getId()));
            order.setMaterialQty(materials.stream()
                    .map(OcInMaterial::getQtyReceived)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
    }

    private void enrichItem(OcInItem item) {
        if (item.getStyleId() != null) {
            SysStyle style = styleMapper.selectById(item.getStyleId());
            if (style != null) {
                item.setStyleName(style.getStyleName());
                if (!StringUtils.hasText(item.getItemName())) item.setItemName(style.getStyleName());
            }
        }
    }

    private void enrichRecord(OcInRecord record) {
        if (record.getWarehouseId() != null) {
            StWarehouse warehouse = warehouseMapper.selectById(record.getWarehouseId());
            record.setWarehouseName(warehouse == null ? null : warehouse.getWhName());
        }
    }

    private void fillMaterialSnapshot(OcInMaterial material, OcInCreateRequest.Material input) {
        SysMaterial base = input.getMaterialId() == null ? null : baseMaterialMapper.selectById(input.getMaterialId());
        material.setMaterialCode(StringUtils.hasText(input.getMaterialCode())
                ? input.getMaterialCode() : (base == null ? null : base.getMatCode()));
        material.setMaterialName(StringUtils.hasText(input.getMaterialName())
                ? input.getMaterialName() : (base == null ? null : base.getMatName()));
        material.setSpec(StringUtils.hasText(input.getSpec()) ? input.getSpec()
                : (base == null ? null : joinSpec(base.getSpec(), base.getColor())));
        material.setUnit(StringUtils.hasText(input.getUnit()) ? input.getUnit() : (base == null ? null : base.getUnit()));
    }

    private String resolveStyleName(Long styleId, String inputName) {
        if (StringUtils.hasText(inputName)) return inputName;
        if (styleId == null) return "加工成品";
        SysStyle style = styleMapper.selectById(styleId);
        return style == null ? "加工成品" : style.getStyleName();
    }

    private String joinSpec(String spec, String color) {
        if (StringUtils.hasText(spec) && StringUtils.hasText(color)) return spec + " / " + color;
        return StringUtils.hasText(spec) ? spec : color;
    }

    private String resolveDate(String input) {
        return StringUtils.hasText(input) ? input.trim() : LocalDate.now().toString();
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal money(BigDecimal value) {
        return value(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}