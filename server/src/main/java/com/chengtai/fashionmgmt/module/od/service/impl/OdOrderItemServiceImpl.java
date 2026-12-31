package com.chengtai.fashionmgmt.module.od.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderItemMapper;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderItemService;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysProcess;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysProcessMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleProcessMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 订单明细业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdOrderItemServiceImpl extends AbstractBaseService<OdOrderItemMapper, OdOrderItem> implements OdOrderItemService {
    private final OdOrderItemMapper mapper;
    private final OdOrderMapper orderMapper;
    private final BusinessLogJson logJson;
    private final SysStyleMapper styleMapper;
    private final SysStyleProcessMapper styleProcessMapper;
    private final SysProcessMapper processMapper;
    private final SysStyleMaterialMapper styleMaterialMapper;
    private final SysMaterialMapper materialMapper;

    /** 新增业务数据：记录入参日志、校验规则、计算业务字段并执行自定义新增SQL。 */
    @Override
    @Transactional
    public boolean create(OdOrderItem request) {
        log.info("[OD_ORDER_ITEM][CREATE][IN] class={} method={} request={}", "OdOrderItemServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        normalize(request);
        validate(request, true);
        if (mapper.countByItemNo(request.getOrderId(), request.getItemNo(), null) > 0) {
            throw new BusinessValidationException("订单内行号已存在：" + request.getItemNo());
        }
        int affected = mapper.insertBusiness(request, currentUserId());
        // 明细一变动就按明细重算订单汇总（数量、金额、价税合计），保证单头数字不滞后于明细。
        orderMapper.recalculateTotals(request.getOrderId());
        log.info("[OD_ORDER_ITEM][CREATE][OUT] class={} method={} affected={} itemId={} orderId={} amount={} response={}",
                "OdOrderItemServiceImpl", "create", affected, request.getId(), request.getOrderId(), request.getAmount(), logJson.toJson(request));
        return affected == 1;
    }

    /** 修改业务数据：读取原记录、合并非空字段、保护不可变字段并执行自定义修改SQL。 */
    @Override
    @Transactional
    public boolean update(OdOrderItem request) {
        log.info("[OD_ORDER_ITEM][UPDATE][IN] class={} method={} itemId={} request={}", "OdOrderItemServiceImpl", "update", request.getId(), logJson.toJson(request));
        OdOrderItem existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("订单明细不存在");
        Long originalOrderId = existing.getOrderId();
        java.math.BigDecimal originalQtyShipped = existing.getQtyShipped();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setOrderId(originalOrderId);
        normalize(existing);
        // 已发数量由发货流程回写，普通明细编辑不得覆盖。
        existing.setQtyShipped(originalQtyShipped);
        validate(existing, false);
        if (mapper.countByItemNo(existing.getOrderId(), existing.getItemNo(), existing.getId()) > 0) {
            throw new BusinessValidationException("订单内行号已存在：" + existing.getItemNo());
        }
        int affected = mapper.updateBusiness(existing);
        // 同新增：明细改完立刻重算订单汇总，避免单头金额与明细合计长期不一致。
        orderMapper.recalculateTotals(existing.getOrderId());
        log.info("[OD_ORDER_ITEM][UPDATE][OUT] class={} method={} affected={} itemId={} orderId={} amount={} response={}",
                "OdOrderItemServiceImpl", "update", affected, existing.getId(), existing.getOrderId(), existing.getAmount(), logJson.toJson(existing));
        return affected == 1;
    }

    /**
     * 按订单 ID 查询订单明细列表。
     */
    @Override
    public List<OdOrderItem> listByOrderId(Long orderId) {
        return mapper.listByOrderId(orderId);
    }

    /** 校验订单明细存在、所属订单在数据范围内，并返回明细。 */
    private OdOrderItem requireAccessibleItem(Long itemId) {
        if (itemId == null) throw new BusinessValidationException("订单明细ID不能为空");
        OdOrderItem item = mapper.selectById(itemId);
        if (item == null) throw new BusinessValidationException("订单明细不存在");
        OdOrder order = orderMapper.selectById(item.getOrderId());
        if (order == null) throw new BusinessValidationException("订单不存在");
        if (dataScopeService != null && !dataScopeService.canAccess(order)) {
            throw new ForbiddenException("无权访问该订单");
        }
        if (item.getStyleId() == null) throw new BusinessValidationException("该订单明细尚未选择款式");
        return item;
    }

    /**
     * 查询订单明细对应款式的工序工价列表和物料列表。
     * 工价、工时取自款式工序；物料列表按款式用料关联物料主数据补齐编码、名称、规格和标准价。
     */
    @Override
    public Map<String, Object> getStyleDetail(Long itemId) {
        OdOrderItem item = requireAccessibleItem(itemId);
        SysStyle style = styleMapper.selectById(item.getStyleId());
        if (style == null) throw new BusinessValidationException("款式不存在或已删除");
        List<SysStyleProcess> processes = styleProcessMapper.listByStyle(style.getId());
        List<SysStyleMaterial> materials = styleMaterialMapper.listByStyle(style.getId());
        List<Long> materialIds = materials.stream()
                .map(SysStyleMaterial::getMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, SysMaterial> materialMap = new HashMap<>();
        if (!materialIds.isEmpty()) {
            for (SysMaterial material : materialMapper.selectBatchIds(materialIds)) {
                if (material != null && material.getId() != null) materialMap.put(material.getId(), material);
            }
        }
        List<Map<String, Object>> materialRows = new ArrayList<>();
        for (SysStyleMaterial row : materials) {
            SysMaterial material = materialMap.get(row.getMaterialId());
            Map<String, Object> record = new LinkedHashMap<>();
            record.put("id", row.getId());
            record.put("materialId", row.getMaterialId());
            record.put("materialCode", material == null ? "" : material.getMatCode());
            record.put("materialName", material == null ? "" : material.getMatName());
            record.put("spec", material == null ? "" : material.getSpec());
            record.put("color", material == null ? "" : material.getColor());
            record.put("part", row.getPart());
            record.put("unit", StringUtils.hasText(row.getUnit()) ? row.getUnit() : (material == null ? "" : material.getUnit()));
            record.put("unitConsume", row.getUnitConsume());
            record.put("lossRate", row.getLossRate());
            record.put("isMain", row.getIsMain());
            record.put("processStage", row.getProcessStage());
            record.put("seqNo", row.getSeqNo());
            record.put("stdPrice", material == null ? BigDecimal.ZERO : material.getStdPrice());
            record.put("remark", row.getRemark());
            materialRows.add(record);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("itemId", item.getId());
        result.put("orderId", item.getOrderId());
        result.put("styleId", style.getId());
        result.put("styleCode", style.getStyleCode());
        result.put("styleName", style.getStyleName());
        result.put("quotePrice", style.getQuotePrice());
        // 损耗率口径与成本核算 SQL 一致：款式级损耗率优先，未维护时才回退到用料行损耗率。
        result.put("materialLossRate", style.getMaterialLossRate());
        result.put("laborLossRate", style.getLaborLossRate());
        result.put("processes", processes);
        result.put("materials", materialRows);
        return result;
    }

    /**
     * 保存订单明细当前款式的完整工序清单：可新增、移除、调整顺序并维护工价和标准工时。
     * 订单进入生产后仍允许调整；工序维护在款式维度，所有使用该款式的订单共享新标准。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> updateStyleProcesses(Long itemId, List<SysStyleProcess> rows) {
        OdOrderItem item = requireAccessibleItem(itemId);
        if (rows == null || rows.isEmpty()) throw new BusinessValidationException("当前款式至少需要保留一道工序");
        Map<Long, SysStyleProcess> existingMap = new HashMap<>();
        for (SysStyleProcess process : styleProcessMapper.listByStyle(item.getStyleId())) {
            existingMap.put(process.getId(), process);
        }
        Set<Long> keptIds = new HashSet<>();
        Set<Long> processIds = new HashSet<>();
        int inserted = 0;
        int updated = 0;
        for (int i = 0; i < rows.size(); i++) {
            SysStyleProcess request = rows.get(i);
            if (request == null) throw new BusinessValidationException("第 " + (i + 1) + " 行缺少工序信息");
            BigDecimal stdMinute = request.getStdMinute();
            BigDecimal piecePrice = request.getPiecePrice();
            if (stdMinute == null || stdMinute.signum() < 0) {
                throw new BusinessValidationException("第 " + (i + 1) + " 行标准工时不能小于0");
            }
            if (piecePrice == null || piecePrice.signum() < 0) {
                throw new BusinessValidationException("第 " + (i + 1) + " 行计件工价不能小于0");
            }
            if (request.getId() == null) {
                if (request.getProcessId() == null) throw new BusinessValidationException("第 " + (i + 1) + " 行请选择工序");
                SysProcess master = processMapper.selectById(request.getProcessId());
                if (master == null) throw new BusinessValidationException("第 " + (i + 1) + " 行工序不存在或已删除");
                if (!processIds.add(request.getProcessId())) throw new BusinessValidationException("第 " + (i + 1) + " 行工序「" + master.getProcessName() + "」重复");
                SysStyleProcess created = new SysStyleProcess();
                created.setStyleId(item.getStyleId());
                created.setProcessId(master.getId());
                created.setProcessName(master.getProcessName());
                created.setProcessStage(master.getProcessStage() == null ? master.getProcessType() : master.getProcessStage());
                created.setProcessDesc(master.getProcessDesc());
                created.setSeqNo(i + 1);
                created.setStdMinute(BusinessValueUtils.money(stdMinute));
                created.setPiecePrice(BusinessValueUtils.money(piecePrice));
                BigDecimal difficulty = request.getDifficultyRate() != null ? request.getDifficultyRate()
                        : (master.getDifficultyRate() == null ? BigDecimal.ONE : master.getDifficultyRate());
                created.setDifficultyRate(difficulty);
                created.setIsOutsource(0);
                created.setEffDate(LocalDate.now().toString());
                created.setStatus(1);
                created.setRemark("");
                inserted += styleProcessMapper.insertBusiness(created);
            } else {
                SysStyleProcess existing = existingMap.get(request.getId());
                if (existing == null) throw new BusinessValidationException("第 " + (i + 1) + " 行工序不属于当前款式，请刷新后重试");
                if (!keptIds.add(existing.getId())) throw new BusinessValidationException("第 " + (i + 1) + " 行工序重复");
                if (existing.getProcessId() != null && !processIds.add(existing.getProcessId())) {
                    throw new BusinessValidationException("第 " + (i + 1) + " 行工序「" + existing.getProcessName() + "」重复");
                }
                existing.setSeqNo(i + 1);
                existing.setStdMinute(BusinessValueUtils.money(stdMinute));
                existing.setPiecePrice(BusinessValueUtils.money(piecePrice));
                if (request.getDifficultyRate() != null && request.getDifficultyRate().signum() >= 0) {
                    existing.setDifficultyRate(request.getDifficultyRate());
                }
                updated += styleProcessMapper.updateBusiness(existing);
            }
        }
        int removed = 0;
        for (SysStyleProcess existing : existingMap.values()) {
            if (!keptIds.contains(existing.getId())) {
                removed += styleProcessMapper.deleteBusiness(existing.getId(), item.getStyleId());
            }
        }
        log.info("[OD_ORDER_ITEM][STYLE_PROCESS_UPDATE][OUT] itemId={} styleId={} requestRows={} inserted={} updated={} removed={}",
                itemId, item.getStyleId(), rows.size(), inserted, updated, removed);
        return getStyleDetail(itemId);
    }

    /** 判断订单是否处于允许维护明细的生产前状态。 */
    private boolean isEditableStatus(OdOrder order) {
        if (BizEnums.OrderStatus.INITIAL.matches(order.getStatus())
                || BizEnums.OrderStatus.REAUDIT.matches(order.getStatus())) return true;
        if (BizEnums.OrderStatus.PAUSED.matches(order.getStatus())) {
            Integer previous = orderMapper.selectPreviousStatus(order.getId());
            return previous == null || BizEnums.OrderStatus.INITIAL.matches(previous) || BizEnums.OrderStatus.REAUDIT.matches(previous);
        }
        return false;
    }

    /** 填充默认值并重新计算当前模块的业务金额和汇总字段。 */
    private void normalize(OdOrderItem entity) {
        if (entity.getItemNo() == null) entity.setItemNo(1);
        // MySQL 日期列不接受空字符串；页面清空行交期时统一落为 NULL。
        if (!StringUtils.hasText(entity.getDeliveryDatePlan())) entity.setDeliveryDatePlan(null);
        // 必填数值保留 null 交给 validate 校验，避免未填被 0 掩盖；数量、单价都有值时再计算金额。
        if (entity.getQty() != null) entity.setQty(BusinessValueUtils.zero(entity.getQty()));
        if (entity.getUnitPrice() != null) entity.setUnitPrice(BusinessValueUtils.zero(entity.getUnitPrice()));
        entity.setAmount(entity.getQty() == null || entity.getUnitPrice() == null
                ? null : BusinessValueUtils.multiply(entity.getQty(), entity.getUnitPrice()));
        entity.setTaxRate(BusinessValueUtils.taxRate(entity.getTaxRate()));
        entity.setQtyShipped(BusinessValueUtils.zero(entity.getQtyShipped()));
    }

    /** 校验当前模块必填项、关联关系和业务数值范围；款式、款号、尺码、数量、单价、金额均为必填。 */
    private void validate(OdOrderItem entity, boolean creating) {
        if (entity.getOrderId() == null) throw new BusinessValidationException("订单ID不能为空");
        OdOrder order = orderMapper.selectById(entity.getOrderId());
        if (order == null) throw new BusinessValidationException("订单不存在");
        if (!isEditableStatus(order)) {
            throw new BusinessValidationException("订单已开始生产或已关闭，不允许维护明细");
        }
        if (entity.getStyleId() == null) throw new BusinessValidationException("请选择款式");
        if (!StringUtils.hasText(entity.getStyleCode())) throw new BusinessValidationException("款号不能为空");
        if (!StringUtils.hasText(entity.getSize())) throw new BusinessValidationException("尺码不能为空");
        if (entity.getQty() == null) throw new BusinessValidationException("数量不能为空");
        if (entity.getQty().signum() <= 0) throw new BusinessValidationException("数量必须大于0");
        if (entity.getUnitPrice() == null) throw new BusinessValidationException("单价不能为空");
        if (entity.getUnitPrice().signum() <= 0) throw new BusinessValidationException("单价必须大于0");
        if (entity.getAmount() == null || entity.getAmount().signum() <= 0) throw new BusinessValidationException("金额必须大于0");
    }

    /**
     * 获取当前登录用户 ID；未登录时返回 null，供自定义 SQL 记录创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
