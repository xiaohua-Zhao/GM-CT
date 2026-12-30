package com.chengtai.fashionmgmt.module.oc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.oc.dto.OcActionRequest;
import com.chengtai.fashionmgmt.module.oc.dto.OcOutCreateRequest;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutItem;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutMaterial;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutOrder;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutRecord;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutItemMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutMaterialMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutOrderMapper;
import com.chengtai.fashionmgmt.module.oc.mapper.OcOutRecordMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import com.chengtai.fashionmgmt.module.st.mapper.StFlowMapper;
import com.chengtai.fashionmgmt.module.st.mapper.StWarehouseMapper;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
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
import java.util.stream.Collectors;

/** 委外加工：单据、送料明细、回货登记、仓库联动、财务流水只读。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcOutService {

    private final OcOutOrderMapper orderMapper;
    private final OcOutItemMapper itemMapper;
    private final OcOutMaterialMapper materialMapper;
    private final OcOutRecordMapper recordMapper;
    private final SysSupplierMapper supplierMapper;
    private final SysStyleMapper styleMapper;
    private final SysMaterialMapper baseMaterialMapper;
    private final StWarehouseMapper warehouseMapper;
    private final StFlowMapper flowMapper;
    private final StFlowService flowService;
    private final FinFlowMapper finFlowMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final OdOrderMapper odOrderMapper;
    private final CompanyService companyService;

    public List<OcOutOrder> list(String keyword, Integer status) {
        return list(keyword, status, null);
    }

    /** 委外单列表：支持状态、关键词和订单号查询。 */
    public List<OcOutOrder> list(String keyword, Integer status, String orderNo) {
        QueryWrapper<OcOutOrder> query = new QueryWrapper<>();
        if (status != null) query.eq("status", status);
        query.orderByDesc("created_at");
        List<OcOutOrder> rows = orderMapper.selectList(query);
        String kw = StringUtils.hasText(keyword) ? keyword.trim().toLowerCase() : null;
        String orderKw = StringUtils.hasText(orderNo) ? orderNo.trim().toLowerCase() : null;
        List<OcOutOrder> result = new ArrayList<>();
        for (OcOutOrder row : rows) {
            enrich(row);
            if (orderKw != null && !nullSafe(row.getOrderNo()).toLowerCase().contains(orderKw)) continue;
            if (kw != null) {
                String hay = String.join(" ", nullSafe(row.getOutNo()), nullSafe(row.getOrderNo()),
                        nullSafe(row.getSupplierName()), nullSafe(row.getStyleName())).toLowerCase();
                if (!hay.contains(kw)) continue;
            }
            result.add(row);
        }
        return result;
    }

    public OcOutOrder findById(Long id) {
        return id == null ? null : orderMapper.selectById(id);
    }

    public Map<String, Object> detail(Long id) {
        OcOutOrder order = orderMapper.selectById(id);
        if (order == null) throw new BusinessValidationException("委外单不存在");
        enrich(order);
        List<OcOutItem> items = itemMapper.selectList(new QueryWrapper<OcOutItem>()
                .eq("out_order_id", id).orderByAsc("out_item_id"));
        for (OcOutItem item : items) enrichItem(item);
        List<OcOutMaterial> materials = materialMapper.selectList(new QueryWrapper<OcOutMaterial>()
                .eq("out_order_id", id).orderByAsc("out_material_id"));
        List<OcOutRecord> records = recordMapper.selectList(new QueryWrapper<OcOutRecord>()
                .eq("out_order_id", id).orderByDesc("record_date", "out_record_id"));
        for (OcOutRecord record : records) enrichRecord(record);
        List<StFlow> warehouseDocs = StringUtils.hasText(order.getOutNo())
                ? flowMapper.selectList(new QueryWrapper<StFlow>().eq("source_no", order.getOutNo()).orderByDesc("created_at"))
                : Collections.emptyList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", items);
        result.put("materials", materials);
        result.put("records", records);
        result.put("warehouseDocs", warehouseDocs);
        result.put("financeFlows", financeFlows(id, order.getOutNo()));
        return result;
    }

    @Transactional
    public OcOutOrder create(OcOutCreateRequest request) {
        if (request == null || request.getSupplierId() == null) {
            throw new BusinessValidationException("请选择外协加工厂");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessValidationException("请至少录入一条外发成品/半成品明细");
        }
        Long deptId = request.getDeptId();
        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (OcOutCreateRequest.Item input : request.getItems()) {
            BigDecimal qty = value(input.getQty());
            if (qty.signum() <= 0) throw new BusinessValidationException("外发数量必须大于0");
            BigDecimal price = value(input.getPrice());
            if (price.signum() < 0) throw new BusinessValidationException("加工单价不能小于0");
            totalQty = totalQty.add(qty);
            totalAmount = totalAmount.add(money(qty.multiply(price)));
        }
        OcOutOrder order = new OcOutOrder();
        // 委外单归属订单所属公司；无来源订单时由 MetaObjectHandler 按当前写入公司兜底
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
        order.setOutNo(codeGeneratorService.generate("OC_OUT").getPreviewCode());
        order.setOrderId(request.getOrderId());
        order.setOrderNo(StringUtils.hasText(request.getOrderNo())
                ? request.getOrderNo()
                : (sourceOrder == null ? null : sourceOrder.getOrderNo()));
        order.setSupplierId(request.getSupplierId());
        order.setOutType(request.getOutType() == null ? 1 : request.getOutType());
        order.setProcessStage(request.getProcessStage());
        order.setQtyOut(totalQty);
        order.setPrice(totalQty.signum() > 0 ? totalAmount.divide(totalQty, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        order.setAmount(money(totalAmount));
        order.setSendDate(request.getSendDate());
        order.setExpectBackDate(request.getExpectBackDate());
        order.setQtyBack(BigDecimal.ZERO);
        order.setStatus(BizEnums.OcOutStatus.WAIT_SEND.getCode());
        order.setRemark(request.getRemark());
        order.setCreatedBy(currentUserId());
        orderMapper.insert(order);

        for (OcOutCreateRequest.Item input : request.getItems()) {
            OcOutItem item = new OcOutItem();
            item.setDeptId(deptId);
            item.setOutOrderId(order.getId());
            item.setStyleId(input.getStyleId());
            item.setItemName(resolveItemName(input.getStyleId(), input.getItemName()));
            item.setColor(input.getColor());
            item.setSize(input.getSize());
            item.setProcessScope(input.getProcessScope());
            item.setQty(value(input.getQty()));
            item.setQtyBack(BigDecimal.ZERO);
            item.setPrice(value(input.getPrice()));
            item.setAmount(money(value(input.getQty()).multiply(value(input.getPrice()))));
            item.setRemark(input.getRemark());
            item.setCreatedBy(currentUserId());
            itemMapper.insert(item);
        }
        if (request.getMaterials() != null) {
            for (OcOutCreateRequest.Material input : request.getMaterials()) {
                if (!StringUtils.hasText(input.getMaterialName()) && input.getMaterialId() == null) continue;
                OcOutMaterial material = new OcOutMaterial();
                material.setDeptId(deptId);
                material.setOutOrderId(order.getId());
                material.setMaterialId(input.getMaterialId());
                fillMaterialSnapshot(material, input);
                material.setQtyOut(value(input.getQtyOut()));
                material.setLossRate(value(input.getLossRate()));
                material.setQtyReturn(BigDecimal.ZERO);
                material.setRemark(input.getRemark());
                material.setCreatedBy(currentUserId());
                materialMapper.insert(material);
            }
        }
        log.info("[OC_OUT][CREATE] id={} outNo={} supplierId={} qty={} amount={}",
                order.getId(), order.getOutNo(), order.getSupplierId(), order.getQtyOut(), order.getAmount());
        return orderMapper.selectById(order.getId());
    }

    /** 回货登记：只更新委外单与收发记录，不生成仓库单据。 */
    @Transactional
    public OcOutOrder receive(Long id, OcActionRequest request) {
        OcOutOrder order = requireOrder(id);
        BigDecimal qty = value(request == null ? null : request.getQty());
        if (qty.signum() <= 0) throw new BusinessValidationException("回货数量必须大于0");
        String date = resolveDate(request.getDate());
        OcOutRecord record = new OcOutRecord();
        record.setDeptId(order.getDeptId());
        record.setOutOrderId(id);
        record.setRecordType(2);
        record.setRecordDate(date);
        record.setQty(qty);
        record.setRemark(request.getRemark());
        record.setCreatedBy(currentUserId());
        recordMapper.insert(record);
        applyReturn(order, qty, date);
        return orderMapper.selectById(id);
    }

    /** 仓库联动：生成并直接确认出入库单（8 发料/补料出库，7 回货入库）。 */
    @Transactional
    public Map<String, Object> warehouseAction(Long id, OcActionRequest request) {
        OcOutOrder order = requireOrder(id);
        if (request == null || request.getWarehouseId() == null) {
            throw new BusinessValidationException("请选择仓库");
        }
        BigDecimal qty = value(request.getQty());
        if (qty.signum() <= 0) throw new BusinessValidationException("数量必须大于0");
        String date = resolveDate(request.getDate());
        int recordType = request.getRecordType() == null ? 1 : request.getRecordType();
        StWarehouse warehouse = warehouseMapper.selectById(request.getWarehouseId());
        if (warehouse == null) throw new BusinessValidationException("仓库不存在");
        if (!java.util.Objects.equals(warehouse.getCompanyId(), order.getCompanyId())) {
            throw new BusinessValidationException("仓库必须属于委外单所属公司");
        }
        String docLabel = StringUtils.hasText(request.getDocLabel())
                ? request.getDocLabel() : (recordType == 2 ? "委外回货入库" : "委外发料出库");
        int direction = request.getDirection() == null ? (recordType == 2 ? 1 : 2) : request.getDirection();
        int bizType = request.getBizType() == null ? (recordType == 2 ? 4 : 3) : request.getBizType();
        String flowNo = codeGeneratorService.generate("STOCK_FLOW").getPreviewCode();

        StFlow flow = new StFlow();
        flow.setCompanyId(order.getCompanyId());
        flow.setDeptId(order.getDeptId());
        flow.setFlowNo(flowNo);
        flow.setSeqNo(1);
        flow.setDirection(direction);
        flow.setBizType(bizType);
        flow.setWarehouseId(request.getWarehouseId());
        flow.setItemType(request.getItemType() == null ? 2 : request.getItemType());
        flow.setItemId(request.getItemId() == null ? 0L : request.getItemId());
        flow.setItemCode(StringUtils.hasText(request.getItemCode()) ? request.getItemCode() : order.getOutNo());
        flow.setItemName(StringUtils.hasText(request.getItemName()) ? request.getItemName() : "委外加工物品");
        flow.setColor(nullSafe(request.getColor()));
        flow.setSize(nullSafe(request.getSize()));
        flow.setUnit(StringUtils.hasText(request.getUnit()) ? request.getUnit() : "件");
        flow.setQty(qty);
        flow.setPrice(value(request.getPrice()));
        flow.setAmount(money(qty.multiply(value(request.getPrice()))));
        flow.setSourceType(BizEnums.StockSourceType.OUTSOURCE.getCode());
        flow.setSourceNo(order.getOutNo());
        flow.setSupplierId(order.getSupplierId());
        flow.setFlowDate(date);
        flow.setOperatorId(currentUserId());
        flow.setStatus(BizEnums.StockFlowStatus.WAIT_CONFIRM.getCode());
        flow.setRemark(docLabel + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""));
        flowMapper.insert(flow);
        flowService.confirm(flowNo);

        OcOutRecord record = new OcOutRecord();
        record.setDeptId(order.getDeptId());
        record.setOutOrderId(id);
        record.setRecordType(recordType);
        record.setRecordDate(date);
        record.setQty(qty);
        record.setWarehouseId(request.getWarehouseId());
        record.setRemark(docLabel + (StringUtils.hasText(request.getRemark()) ? "：" + request.getRemark() : ""));
        record.setCreatedBy(currentUserId());
        recordMapper.insert(record);

        if (recordType == 2) {
            applyReturn(order, qty, date);
        } else {
            if (StringUtils.hasText(order.getSendDate()) == false) order.setSendDate(date);
            if (order.getStatus() != null && order.getStatus() == BizEnums.OcOutStatus.WAIT_SEND.getCode()) {
                order.setStatus(BizEnums.OcOutStatus.PROCESSING.getCode());
            }
            orderMapper.updateById(order);
        }
        log.info("[OC_OUT][WAREHOUSE] id={} flowNo={} doc={} direction={} qty={}",
                id, flowNo, docLabel, direction, qty);
        return detail(id);
    }

    private void applyReturn(OcOutOrder order, BigDecimal qty, String date) {
        BigDecimal qtyOut = value(order.getQtyOut());
        BigDecimal qtyBack = value(order.getQtyBack()).add(qty);
        order.setQtyBack(qtyBack);
        order.setBackDate(date);
        if (qtyOut.signum() > 0 && qtyBack.compareTo(qtyOut) >= 0) {
            order.setStatus(BizEnums.OcOutStatus.BACK.getCode());
        } else {
            order.setStatus(BizEnums.OcOutStatus.PROCESSING.getCode());
        }
        orderMapper.updateById(order);
    }

    private List<FinFlow> financeFlows(Long orderId, String outNo) {
        QueryWrapper<FinFlow> query = new QueryWrapper<>();
        query.and(w -> {
            w.and(x -> x.eq("source_type", 4).eq("source_id", orderId));
            if (StringUtils.hasText(outNo)) w.or(x -> x.eq("source_no", outNo));
        });
        List<FinFlow> base = finFlowMapper.selectList(query);
        if (base.isEmpty()) return base;
        List<Long> ids = base.stream().map(FinFlow::getId).filter(java.util.Objects::nonNull).collect(Collectors.toList());
        if (ids.isEmpty()) return base;
        List<FinFlow> actual = finFlowMapper.selectList(new QueryWrapper<FinFlow>().in("source_flow_id", ids));
        Map<Long, FinFlow> merged = new LinkedHashMap<>();
        for (FinFlow row : base) merged.put(row.getId(), row);
        for (FinFlow row : actual) merged.putIfAbsent(row.getId(), row);
        List<FinFlow> rows = new ArrayList<>(merged.values());
        rows.sort((a, b) -> String.valueOf(b.getBizDate()).compareTo(String.valueOf(a.getBizDate())));
        return rows;
    }

    private OcOutOrder requireOrder(Long id) {
        OcOutOrder order = id == null ? null : orderMapper.selectById(id);
        if (order == null) throw new BusinessValidationException("委外单不存在");
        if (order.getStatus() != null && order.getStatus() == BizEnums.OcOutStatus.CANCELED.getCode()) {
            throw new BusinessValidationException("委外单已取消，不能继续操作");
        }
        return order;
    }

    private void enrich(OcOutOrder order) {
        if (order.getSupplierId() != null) {
            SysSupplier supplier = supplierMapper.selectById(order.getSupplierId());
            order.setSupplierName(supplier == null ? null : supplier.getSupName());
            order.setSupplierContact(supplier == null ? null : supplier.getContact());
            order.setSupplierPhone(supplier == null ? null : supplier.getPhone());
            order.setSupplierAddress(supplier == null ? null : supplier.getAddress());
        }
        List<OcOutItem> items = itemMapper.selectList(new QueryWrapper<OcOutItem>()
                .eq("out_order_id", order.getId()).orderByAsc("out_item_id"));
        if (!items.isEmpty()) {
            enrichItem(items.get(0));
            order.setStyleName(items.get(0).getItemName());
        }
    }

    private void enrichItem(OcOutItem item) {
        if (item.getStyleId() != null) {
            SysStyle style = styleMapper.selectById(item.getStyleId());
            if (style != null) {
                item.setStyleName(style.getStyleName());
                if (!StringUtils.hasText(item.getItemName())) item.setItemName(style.getStyleName());
            }
        }
    }

    private void enrichRecord(OcOutRecord record) {
        if (record.getWarehouseId() != null) {
            StWarehouse warehouse = warehouseMapper.selectById(record.getWarehouseId());
            record.setWarehouseName(warehouse == null ? null : warehouse.getWhName());
        }
    }

    private void fillMaterialSnapshot(OcOutMaterial material, OcOutCreateRequest.Material input) {
        SysMaterial base = input.getMaterialId() == null ? null : baseMaterialMapper.selectById(input.getMaterialId());
        material.setMaterialCode(StringUtils.hasText(input.getMaterialCode())
                ? input.getMaterialCode() : (base == null ? null : base.getMatCode()));
        material.setMaterialName(StringUtils.hasText(input.getMaterialName())
                ? input.getMaterialName() : (base == null ? null : base.getMatName()));
        material.setSpec(StringUtils.hasText(input.getSpec()) ? input.getSpec()
                : (base == null ? null : joinSpec(base.getSpec(), base.getColor())));
        material.setUnit(StringUtils.hasText(input.getUnit()) ? input.getUnit() : (base == null ? null : base.getUnit()));
    }

    private String resolveItemName(Long styleId, String inputName) {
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