package com.chengtai.fashionmgmt.module.pu.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.pu.service.PuOrderService;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/** 采购订单业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PuOrderServiceImpl extends AbstractBaseService<PuOrderMapper, PuOrder> implements PuOrderService {
    private final PuOrderMapper mapper;
    private final OdOrderMapper orderMapper;
    private final SysSupplierMapper supplierMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final BusinessLogJson logJson;

    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    @Override
    public List<OdOrder> listEligibleOrders(String customerKeyword, String orderNoKeyword, String orderNameKeyword) {
        return orderMapper.listEligibleForPurchase(
                StringUtils.hasText(customerKeyword) ? customerKeyword.trim() : null,
                StringUtils.hasText(orderNoKeyword) ? orderNoKeyword.trim() : null,
                StringUtils.hasText(orderNameKeyword) ? orderNameKeyword.trim() : null);
    }

    /** 新增业务数据：记录入参日志、校验规则、计算业务字段并执行自定义新增SQL。 */
    @Override
    @Transactional
    public boolean create(PuOrder request) {
        log.info("[PU_ORDER][CREATE][IN] class={} method={} request={}", "PuOrderServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        // 新建采购单的汇总、到货、状态和审核信息均由业务流程生成，不接收客户端值。
        request.setQtyTotal(BigDecimal.ZERO);
        request.setAmount(BigDecimal.ZERO);
        request.setAmountTax(BigDecimal.ZERO);
        request.setQtyReceived(BigDecimal.ZERO);
        request.setStatus(BizEnums.PurchaseStatus.WAIT_AUDIT.getCode());
        request.setStockInNo(null);
        request.setAuditBy(null);
        request.setAuditTime(null);
        normalize(request);
        // 采购单号一律后台生成，忽略客户端传入值。
        request.setPoNo(codeGeneratorService.generate("PURCHASE").getPreviewCode());
        validate(request, true);
        if (mapper.countByPoNo(request.getPoNo(), null) > 0) throw new BusinessValidationException("采购单号已存在：" + request.getPoNo());
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[PU_ORDER][CREATE][OUT] class={} method={} affected={} poId={} poNo={} response={}",
                "PuOrderServiceImpl", "create", affected, request.getId(), request.getPoNo(), logJson.toJson(request));
        return affected == 1;
    }

    /** 修改业务数据：读取原记录、合并非空字段、保护不可变字段并执行自定义修改SQL。 */
    @Override
    @Transactional
    public boolean update(PuOrder request) {
        log.info("[PU_ORDER][UPDATE][IN] class={} method={} poId={} request={}", "PuOrderServiceImpl", "update", request.getId(), logJson.toJson(request));
        PuOrder existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("采购订单不存在");
        // 到货、金额、审核和状态均由业务流程回写，普通编辑请求不得覆盖。
        String originalPoNo = existing.getPoNo();
        BigDecimal originalQtyTotal = existing.getQtyTotal();
        BigDecimal originalAmount = existing.getAmount();
        BigDecimal originalQtyReceived = existing.getQtyReceived();
        Integer originalStatus = existing.getStatus();
        String originalStockInNo = existing.getStockInNo();
        Long originalAuditBy = existing.getAuditBy();
        String originalAuditTime = existing.getAuditTime();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        normalize(existing);
        existing.setPoNo(originalPoNo);
        existing.setQtyTotal(originalQtyTotal);
        existing.setAmount(originalAmount);
        // 金额来自明细汇总，但头表税率可编辑，因此价税合计按最新税率重新计算。
        existing.setAmountTax(BusinessValueUtils.taxIncluded(originalAmount, existing.getTaxRate()));
        existing.setQtyReceived(originalQtyReceived);
        existing.setStatus(originalStatus);
        existing.setStockInNo(originalStockInNo);
        existing.setAuditBy(originalAuditBy);
        existing.setAuditTime(originalAuditTime);
        validate(existing, false);
        if (mapper.countByPoNo(existing.getPoNo(), existing.getId()) > 0) throw new BusinessValidationException("采购单号已存在：" + existing.getPoNo());
        int affected = mapper.updateBusiness(existing);
        log.info("[PU_ORDER][UPDATE][OUT] class={} method={} affected={} poId={} poNo={} response={}",
                "PuOrderServiceImpl", "update", affected, existing.getId(), existing.getPoNo(), logJson.toJson(existing));
        return affected == 1;
    }

    /** 填充默认值并重新计算当前模块的业务金额和汇总字段。 */
    private void normalize(PuOrder entity) {
        if (entity.getPoType() == null) entity.setPoType(1);
        if (entity.getSourceType() == null) entity.setSourceType(BizEnums.PurchaseSourceType.ORDER.getCode());
        // 当前业务仅支持人民币采购，币种由系统固定，忽略客户端手工值。
        entity.setCurrency("CNY");
        if (BizEnums.PurchaseSourceType.ORDER.getCode() == entity.getSourceType()) entity.setProdPlanId(null);
        if (BizEnums.PurchaseSourceType.PLAN.getCode() == entity.getSourceType()) entity.setOrderId(null);
        if (BizEnums.PurchaseSourceType.STOCK.getCode() == entity.getSourceType()) {
            entity.setOrderId(null);
            entity.setProdPlanId(null);
        }
        entity.setQtyTotal(BusinessValueUtils.zero(entity.getQtyTotal()));
        entity.setAmount(BusinessValueUtils.money(entity.getAmount()));
        entity.setTaxRate(BusinessValueUtils.taxRate(entity.getTaxRate()));
        entity.setAmountTax(BusinessValueUtils.taxIncluded(entity.getAmount(), entity.getTaxRate()));
        entity.setQtyReceived(BusinessValueUtils.zero(entity.getQtyReceived()));
        if (entity.getStatus() == null) entity.setStatus(BizEnums.PurchaseStatus.WAIT_AUDIT.getCode());
    }

    /** 校验当前模块必填项、关联关系和业务数值范围。 */
    private void validate(PuOrder entity, boolean creating) {
        if (creating && !StringUtils.hasText(entity.getPoNo())) throw new BusinessValidationException("采购单号不能为空");
        if (!List.of(BizEnums.PurchaseSourceType.ORDER.getCode(), BizEnums.PurchaseSourceType.PLAN.getCode(),
                BizEnums.PurchaseSourceType.STOCK.getCode()).contains(entity.getSourceType())) {
            throw new BusinessValidationException("采购需求来源不合法");
        }
        if (entity.getSourceType() == BizEnums.PurchaseSourceType.ORDER.getCode()) {
            if (entity.getOrderId() == null) throw new BusinessValidationException("订单采购必须选择关联订单");
            OdOrder order = orderMapper.selectActiveById(entity.getOrderId());
            if (order == null) throw new BusinessValidationException("关联订单不存在");
            if (!Integer.valueOf(1).equals(order.getReviewResult())
                    || !List.of(BizEnums.OrderStatus.AUDITED.getCode(),
                    BizEnums.OrderStatus.SAMPLE_GENERATING.getCode(),
                    BizEnums.OrderStatus.SAMPLE_COMPLETED.getCode(),
                    BizEnums.OrderStatus.WAIT_PRODUCING.getCode()).contains(order.getStatus())) {
                throw new BusinessValidationException("关联订单必须评审可做且尚未进入生产中");
            }
        }
        if (entity.getSourceType() == BizEnums.PurchaseSourceType.PLAN.getCode() && entity.getProdPlanId() == null) {
            throw new BusinessValidationException("计划补料必须选择关联生产计划");
        }
        if (entity.getSupplierId() == null) throw new BusinessValidationException("请选择供应商");
        if (creating) {
            SysSupplier supplier = supplierMapper.selectById(entity.getSupplierId());
            if (supplier == null || !Integer.valueOf(1).equals(supplier.getStatus())) {
                throw new BusinessValidationException("只能选择启用供应商");
            }
        }
        if (!StringUtils.hasText(entity.getPoDate())) throw new BusinessValidationException("请选择采购日期");
        if (entity.getAmount().compareTo(BigDecimal.ZERO) < 0) throw new BusinessValidationException("采购金额不能小于0");
    }

    /**
     * 获取当前登录用户 ID；未登录时返回 null，供自定义 SQL 记录创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
