package com.chengtai.fashionmgmt.module.pu.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrderItem;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderItemMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.pu.service.PuOrderItemService;
import com.chengtai.fashionmgmt.module.sys.entity.SysMaterial;
import com.chengtai.fashionmgmt.module.sys.mapper.SysMaterialMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** 采购明细业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PuOrderItemServiceImpl extends AbstractBaseService<PuOrderItemMapper, PuOrderItem> implements PuOrderItemService {
    private final PuOrderItemMapper mapper;
    private final PuOrderMapper orderMapper;
    private final SysMaterialMapper materialMapper;
    private final BusinessLogJson logJson;

    /** 新增业务数据：记录入参日志、校验规则、计算业务字段并执行自定义新增SQL。 */
    @Override
    @Transactional
    public boolean create(PuOrderItem request) {
        log.info("[PU_ORDER_ITEM][CREATE][IN] class={} method={} request={}", "PuOrderItemServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        request.setQtyReceived(BigDecimal.ZERO);
        request.setBatchNo(null);
        normalize(request, true);
        validate(request);
        int affected = mapper.insertBusiness(request, currentUserId());
        orderMapper.recalculateTotals(request.getPoId());
        log.info("[PU_ORDER_ITEM][CREATE][OUT] class={} method={} affected={} itemId={} poId={} amount={} response={}",
                "PuOrderItemServiceImpl", "create", affected, request.getId(), request.getPoId(), request.getAmount(), logJson.toJson(request));
        return affected == 1;
    }

    /** 修改业务数据：读取原记录、合并非空字段、保护不可变字段并执行自定义修改SQL。 */
    @Override
    @Transactional
    public boolean update(PuOrderItem request) {
        log.info("[PU_ORDER_ITEM][UPDATE][IN] class={} method={} itemId={} request={}", "PuOrderItemServiceImpl", "update", request.getId(), logJson.toJson(request));
        PuOrderItem existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("采购明细不存在");
        Long originalPoId = existing.getPoId();
        Long originalMaterialId = existing.getMaterialId();
        String originalMaterialCode = existing.getMaterialCode();
        String originalMaterialName = existing.getMaterialName();
        String originalSpec = existing.getSpec();
        String originalColor = existing.getColor();
        String originalUnit = existing.getUnit();
        BigDecimal originalQtyReceived = existing.getQtyReceived();
        String originalBatchNo = existing.getBatchNo();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setPoId(originalPoId);
        boolean materialChanged = !Objects.equals(originalMaterialId, existing.getMaterialId());
        if (!materialChanged) {
            existing.setMaterialCode(originalMaterialCode);
            existing.setMaterialName(originalMaterialName);
            existing.setSpec(originalSpec);
            existing.setColor(originalColor);
            existing.setUnit(originalUnit);
        }
        normalize(existing, materialChanged);
        if (BusinessValueUtils.zero(existing.getQtyReceived()).compareTo(existing.getQty()) > 0) {
            throw new BusinessValidationException("采购数量不能小于已到货数量");
        }
        existing.setQtyReceived(originalQtyReceived);
        existing.setBatchNo(originalBatchNo);
        validate(existing);
        int affected = mapper.updateBusiness(existing);
        orderMapper.recalculateTotals(existing.getPoId());
        log.info("[PU_ORDER_ITEM][UPDATE][OUT] class={} method={} affected={} itemId={} poId={} amount={} response={}",
                "PuOrderItemServiceImpl", "update", affected, existing.getId(), existing.getPoId(), existing.getAmount(), logJson.toJson(existing));
        return affected == 1;
    }

    /** 删除采购明细：已有到货记录的行禁止删除，删除后重算采购主单汇总。 */
    @Override
    @Transactional
    public boolean delete(Long id) {
        PuOrderItem existing = mapper.selectById(id);
        if (existing == null) throw new BusinessValidationException("采购明细不存在");
        PuOrder order = orderMapper.selectById(existing.getPoId());
        if (order != null && !reviewStageEditable(order)) {
            throw new BusinessValidationException("当前采购单状态不允许删除采购明细");
        }
        if (BusinessValueUtils.zero(existing.getQtyReceived()).signum() > 0) {
            throw new BusinessValidationException("已有到货记录的采购明细不能删除");
        }
        int affected = mapper.deleteBusiness(id);
        if (affected == 1) orderMapper.recalculateTotals(existing.getPoId());
        log.info("[PU_ORDER_ITEM][DELETE][OUT] class={} method={} itemId={} poId={} affected={}",
                "PuOrderItemServiceImpl", "delete", id, existing.getPoId(), affected);
        return affected == 1;
    }

    /**
     * 按采购订单 ID 查询采购明细列表。
     */
    @Override
    public List<PuOrderItem> listByPoId(Long poId) {
        return mapper.listByPoId(poId);
    }

    /** 填充默认值并重新计算当前模块的业务金额和汇总字段。 */
    private void normalize(PuOrderItem entity, boolean refreshMaterialSnapshot) {
        SysMaterial material = entity.getMaterialId() == null ? null : materialMapper.selectById(entity.getMaterialId());
        if (material == null) throw new BusinessValidationException("材料不存在");
        // 新建或换料时必须启用；历史行原材料后来停用时仍允许编辑数量、价格等业务字段。
        if (refreshMaterialSnapshot && !Integer.valueOf(1).equals(material.getStatus())) {
            throw new BusinessValidationException("只能选择启用材料");
        }
        // 新建或更换材料时生成快照；仅编辑数量/价格时保留原行快照，避免材料改名影响历史采购单。
        if (refreshMaterialSnapshot || !StringUtils.hasText(entity.getMaterialCode())) {
            entity.setMaterialCode(material.getMatCode());
            entity.setMaterialName(material.getMatName());
            entity.setSpec(material.getSpec());
            entity.setColor(material.getColor());
            entity.setUnit(material.getUnit());
        } else if (!StringUtils.hasText(entity.getUnit())) {
            entity.setUnit(material.getUnit());
        }
        if (entity.getPrice() == null) entity.setPrice(BusinessValueUtils.zero(material.getStdPrice()));
        if (entity.getTaxRate() == null) entity.setTaxRate(BusinessValueUtils.taxRate(material.getTaxRate()));
        if (!StringUtils.hasText(entity.getPart())) entity.setPart("整件");
        entity.setQty(BusinessValueUtils.zero(entity.getQty()));
        entity.setPrice(BusinessValueUtils.zero(entity.getPrice()));
        entity.setAmount(BusinessValueUtils.multiply(entity.getQty(), entity.getPrice()));
        entity.setQtyReceived(BusinessValueUtils.zero(entity.getQtyReceived()));
    }

    /** 校验当前模块必填项、关联关系和业务数值范围。 */
    private void validate(PuOrderItem entity) {
        if (entity.getPoId() == null) throw new BusinessValidationException("采购单ID不能为空");
        PuOrder order = orderMapper.selectById(entity.getPoId());
        if (order == null) throw new BusinessValidationException("采购订单不存在");
        if (!reviewStageEditable(order)) throw new BusinessValidationException("当前采购单状态不允许修改采购明细");
        if (entity.getMaterialId() == null) throw new BusinessValidationException("请选择物料");
        if (entity.getQty().signum() <= 0) throw new BusinessValidationException("采购数量必须大于0");
        if (entity.getPrice().signum() < 0) throw new BusinessValidationException("采购单价不能小于0");
    }

    /** 只有待评审(10)、待重新评审(15)、评审通过(20) 三种状态允许维护采购明细。 */
    private boolean reviewStageEditable(PuOrder order) {
        int status = order.getStatus() == null ? 0 : order.getStatus();
        return status == BizEnums.PurchaseStatus.WAIT_AUDIT.getCode()
                || status == BizEnums.PurchaseStatus.RE_AUDIT.getCode()
                || status == BizEnums.PurchaseStatus.AUDITED.getCode();
    }

    /**
     * 获取当前登录用户 ID；未登录时返回 null，供自定义 SQL 记录创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
