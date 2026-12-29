package com.chengtai.fashionmgmt.module.pu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.mapper.PlProdPlanMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.pu.mapper.PuReceiptMapper;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 采购订单业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PuOrderServiceImpl extends AbstractBaseService<PuOrderMapper, PuOrder> implements PuOrderService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PuOrderMapper mapper;
    private final PuReceiptMapper receiptMapper;
    private final OdOrderMapper orderMapper;
    private final PlProdPlanMapper planMapper;
    private final SysSupplierMapper supplierMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final BusinessLogJson logJson;

    /** 采购订单列表分页：支持采购单号、供应商、状态、关联订单、采购类型和采购日期区间筛选。 */
    @Override
    public IPage<PuOrder> pageOrders(long current, long size, String keyword, String keywordColumn, Map<String, Object> filters) {
        QueryWrapper<PuOrder> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) query.like(keywordColumn, keyword.trim());
        Long supplierId = filterLong(filters, "supplierId");
        if (supplierId != null) query.eq("supplier_id", supplierId);
        Integer status = filterInt(filters, "status");
        if (status != null) query.eq("status", status);
        Long orderId = filterLong(filters, "orderId");
        if (orderId != null) query.eq("order_id", orderId);
        Integer poType = filterInt(filters, "poType");
        if (poType != null) query.eq("po_type", poType);
        String poDateStart = filterText(filters, "poDateStart");
        if (poDateStart != null) query.ge("po_date", poDateStart);
        String poDateEnd = filterText(filters, "poDateEnd");
        if (poDateEnd != null) query.le("po_date", poDateEnd);
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        IPage<PuOrder> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    private String filterText(Map<String, Object> filters, String key) {
        if (filters == null || filters.get(key) == null) return null;
        String value = String.valueOf(filters.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    private Long filterLong(Map<String, Object> filters, String key) {
        String text = filterText(filters, key);
        if (text == null) return null;
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer filterInt(Map<String, Object> filters, String key) {
        Long value = filterLong(filters, key);
        return value == null ? null : value.intValue();
    }

    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    @Override
    public List<OdOrder> listEligibleOrders(String customerKeyword, String orderNoKeyword, String orderNameKeyword) {
        return orderMapper.listEligibleForPurchase(
                StringUtils.hasText(customerKeyword) ? customerKeyword.trim() : null,
                StringUtils.hasText(orderNoKeyword) ? orderNoKeyword.trim() : null,
                StringUtils.hasText(orderNameKeyword) ? orderNameKeyword.trim() : null);
    }

    /** 采购详情回显关联订单，不校验订单页面查看权限。 */
    @Override
    public OdOrder relatedOrder(Long orderId) {
        OdOrder order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessValidationException("订单不存在或无权访问");
        return order;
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
        request.setReviewMode(null);
        request.setReviewerId(null);
        request.setReviewSubmitTime(null);
        request.setReviewReason(null);
        request.setArriveFinishMode(null);
        request.setArriveFinishTime(null);
        normalize(request);
        // 采购单继承来源订单所属公司；无来源订单时默认当前写入公司
        OdOrder sourceOrder = request.getOrderId() == null ? null : orderMapper.selectById(request.getOrderId());
        if (request.getOrderId() != null && sourceOrder == null) {
            throw new BusinessValidationException("关联订单不存在或无权访问");
        }
        PlProdPlan sourcePlan = request.getProdPlanId() == null ? null : planMapper.selectById(request.getProdPlanId());
        if (request.getProdPlanId() != null && sourcePlan == null) {
            throw new BusinessValidationException("关联生产计划不存在或无权访问");
        }
        if (sourceOrder != null && sourcePlan != null
                && !Objects.equals(sourceOrder.getCompanyId(), sourcePlan.getCompanyId())) {
            throw new BusinessValidationException("关联订单与生产计划不属于同一公司");
        }
        Long companyId;
        Long preferredDeptId = null;
        if (sourceOrder != null && sourceOrder.getCompanyId() != null && sourceOrder.getCompanyId() > 0) {
            companyId = sourceOrder.getCompanyId();
            preferredDeptId = sourceOrder.getDeptId();
        } else if (sourcePlan != null && sourcePlan.getCompanyId() != null && sourcePlan.getCompanyId() > 0) {
            companyId = sourcePlan.getCompanyId();
            preferredDeptId = sourcePlan.getDeptId();
        } else {
            companyId = companyService.resolveCreateCompanyId(request.getCompanyId());
        }
        request.setCompanyId(companyId);
        if (request.getDeptId() != null && !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            throw new BusinessValidationException("采购部门必须属于采购单所属公司");
        }
        if (request.getDeptId() == null || !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            request.setDeptId(companyService.resolveDeptForCompany(null, preferredDeptId, companyId));
        }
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
        int status = existing.getStatus() == null ? 0 : existing.getStatus();
        if (status == BizEnums.PurchaseStatus.STORED.getCode() || status == BizEnums.PurchaseStatus.CLOSED.getCode()) {
            throw new BusinessValidationException("已入库或已关闭的采购单不能修改");
        }
        // 到货、金额、审核、评审和状态均由业务流程回写，普通编辑请求不得覆盖。
        String originalPoNo = existing.getPoNo();
        BigDecimal originalQtyTotal = existing.getQtyTotal();
        BigDecimal originalAmount = existing.getAmount();
        BigDecimal originalQtyReceived = existing.getQtyReceived();
        Integer originalStatus = existing.getStatus();
        String originalStockInNo = existing.getStockInNo();
        Long originalAuditBy = existing.getAuditBy();
        String originalAuditTime = existing.getAuditTime();
        Integer originalReviewMode = existing.getReviewMode();
        Long originalReviewerId = existing.getReviewerId();
        String originalReviewSubmitTime = existing.getReviewSubmitTime();
        String originalReviewReason = existing.getReviewReason();
        Integer originalArriveFinishMode = existing.getArriveFinishMode();
        String originalArriveFinishTime = existing.getArriveFinishTime();
        Long originalSupplierId = existing.getSupplierId();
        Long originalCompanyId = existing.getCompanyId();
        Long originalOrderId = existing.getOrderId();
        Long originalProdPlanId = existing.getProdPlanId();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        normalize(existing);
        // 所属公司、来源订单/生产计划创建后不允许修改；采购部门必须属于采购单所属公司
        existing.setCompanyId(originalCompanyId);
        existing.setOrderId(originalOrderId);
        existing.setProdPlanId(originalProdPlanId);
        if (existing.getDeptId() != null && originalCompanyId != null
                && !companyService.deptBelongsToCompany(existing.getDeptId(), originalCompanyId)) {
            throw new BusinessValidationException("采购部门必须属于采购单所属公司");
        }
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
        existing.setReviewMode(originalReviewMode);
        existing.setReviewerId(originalReviewerId);
        existing.setReviewSubmitTime(originalReviewSubmitTime);
        existing.setReviewReason(originalReviewReason);
        existing.setArriveFinishMode(originalArriveFinishMode);
        existing.setArriveFinishTime(originalArriveFinishTime);
        if (status == BizEnums.PurchaseStatus.AUDITED.getCode() && !Objects.equals(originalSupplierId, existing.getSupplierId())) {
            throw new BusinessValidationException("评审通过后不能修改供应商，请先退回评审");
        }
        validate(existing, false);
        if (mapper.countByPoNo(existing.getPoNo(), existing.getId()) > 0) throw new BusinessValidationException("采购单号已存在：" + existing.getPoNo());
        int affected = mapper.updateBusiness(existing);
        log.info("[PU_ORDER][UPDATE][OUT] class={} method={} affected={} poId={} poNo={} response={}",
                "PuOrderServiceImpl", "update", affected, existing.getId(), existing.getPoNo(), logJson.toJson(existing));
        return affected == 1;
    }

    /** 流程 A：提交评审，指定评审人；已指定评审人后由评审人审核。 */
    @Override
    @Transactional
    public PuOrder submitReview(Long id, Long reviewerId) {
        PuOrder po = requireOrder(id);
        requireReviewStage(po, "只有待评审或待重新评审的采购单可以提交评审");
        if (reviewerId == null) throw new BusinessValidationException("请选择评审人");
        Long current = currentUserId();
        if (current != null && current.equals(reviewerId)) throw new BusinessValidationException("评审人不能是提交人自己");
        po.setStatus(BizEnums.PurchaseStatus.WAIT_AUDIT.getCode());
        po.setReviewMode(BizEnums.PurchaseReviewMode.SUBMIT_REVIEW.getCode());
        po.setReviewerId(reviewerId);
        po.setReviewSubmitTime(now());
        po.setAuditBy(null);
        po.setAuditTime(null);
        mapper.updateReview(po);
        log.info("[PU_ORDER][SUBMIT_REVIEW] poId={} reviewerId={}", id, reviewerId);
        return mapper.selectById(id);
    }

    /** 流程 B：本人直接评审通过，不指定评审人。 */
    @Override
    @Transactional
    public PuOrder selfApprove(Long id) {
        PuOrder po = requireOrder(id);
        requireReviewStage(po, "只有待评审或待重新评审的采购单可以评审通过");
        if (po.getReviewerId() != null) throw new BusinessValidationException("该采购单已提交评审人评审，不能本人直接通过");
        Long current = currentUserId();
        if (!isOwner(po, current)) throw new BusinessValidationException("只有采购单的采购员或创建人可以本人直接评审通过");
        po.setStatus(BizEnums.PurchaseStatus.AUDITED.getCode());
        po.setReviewMode(BizEnums.PurchaseReviewMode.SELF_APPROVE.getCode());
        po.setAuditBy(current);
        po.setAuditTime(now());
        po.setReviewReason(null);
        po.setReviewerId(null);
        po.setReviewSubmitTime(null);
        mapper.updateReview(po);
        log.info("[PU_ORDER][SELF_APPROVE] poId={} by={}", id, current);
        return mapper.selectById(id);
    }

    /** 评审人评审：通过→20，不通过→15 且必须填写原因。 */
    @Override
    @Transactional
    public PuOrder review(Long id, Integer result, String reason) {
        PuOrder po = requireOrder(id);
        if (!Integer.valueOf(BizEnums.PurchaseStatus.WAIT_AUDIT.getCode()).equals(po.getStatus())) {
            throw new BusinessValidationException("只有待评审的采购单可以评审");
        }
        Long current = currentUserId();
        if (po.getReviewerId() == null) throw new BusinessValidationException("该采购单尚未提交评审人，请先提交评审");
        if (current == null || !current.equals(po.getReviewerId())) throw new BusinessValidationException("只有指定评审人可以评审该采购单");
        if (result == null || (result != 1 && result != 2)) throw new BusinessValidationException("评审结果不合法");
        String trimmedReason = reason == null ? null : reason.trim();
        if (result == 1) {
            po.setStatus(BizEnums.PurchaseStatus.AUDITED.getCode());
            po.setReviewReason(null);
        } else {
            if (!StringUtils.hasText(trimmedReason)) throw new BusinessValidationException("评审不通过必须填写原因");
            if (trimmedReason.length() > 255) throw new BusinessValidationException("评审未通过原因不能超过255字");
            po.setStatus(BizEnums.PurchaseStatus.RE_AUDIT.getCode());
            po.setReviewReason(trimmedReason);
        }
        po.setAuditBy(current);
        po.setAuditTime(now());
        mapper.updateReview(po);
        log.info("[PU_ORDER][REVIEW] poId={} result={} by={}", id, result, current);
        return mapper.selectById(id);
    }

    /** 撤回已提交的评审：清空指定评审人，状态保持 10 待评审。 */
    @Override
    @Transactional
    public PuOrder withdrawReview(Long id) {
        PuOrder po = requireOrder(id);
        if (!Integer.valueOf(BizEnums.PurchaseStatus.WAIT_AUDIT.getCode()).equals(po.getStatus())) {
            throw new BusinessValidationException("只有待评审的采购单可以撤回评审");
        }
        if (po.getReviewerId() == null) throw new BusinessValidationException("该采购单尚未提交评审，无需撤回");
        Long current = currentUserId();
        if (!isOwner(po, current)) throw new BusinessValidationException("只有采购单的采购员或创建人可以撤回评审");
        po.setReviewerId(null);
        po.setReviewSubmitTime(null);
        po.setReviewMode(null);
        po.setAuditBy(null);
        po.setAuditTime(null);
        mapper.updateReview(po);
        log.info("[PU_ORDER][WITHDRAW_REVIEW] poId={} by={}", id, current);
        return mapper.selectById(id);
    }

    /** 关闭采购单：评审阶段（10/15/20）且尚未发生到货时允许关闭。 */
    @Override
    @Transactional
    public PuOrder close(Long id) {
        PuOrder po = requireOrder(id);
        int status = po.getStatus() == null ? 0 : po.getStatus();
        if (!(status == BizEnums.PurchaseStatus.WAIT_AUDIT.getCode()
                || status == BizEnums.PurchaseStatus.RE_AUDIT.getCode()
                || status == BizEnums.PurchaseStatus.AUDITED.getCode())) {
            throw new BusinessValidationException("当前采购单状态不允许关闭");
        }
        if (receiptMapper.countByPoId(id) > 0) throw new BusinessValidationException("已有到货记录的采购单不能关闭");
        po.setStatus(BizEnums.PurchaseStatus.CLOSED.getCode());
        mapper.updateReview(po);
        log.info("[PU_ORDER][CLOSE] poId={} by={}", id, currentUserId());
        return mapper.selectById(id);
    }

    /** 按主键读取采购单，不存在时抛出业务异常。 */
    private PuOrder requireOrder(Long id) {
        PuOrder po = id == null ? null : mapper.selectById(id);
        if (po == null) throw new BusinessValidationException("采购订单不存在");
        if (dataScopeService != null && !dataScopeService.canAccess(po)) throw new ForbiddenException("无权操作该采购订单");
        return po;
    }

    /** 校验当前采购单处于待评审/待重新评审阶段。 */
    private void requireReviewStage(PuOrder po, String message) {
        int status = po.getStatus() == null ? 0 : po.getStatus();
        if (status != BizEnums.PurchaseStatus.WAIT_AUDIT.getCode()
                && status != BizEnums.PurchaseStatus.RE_AUDIT.getCode()) {
            throw new BusinessValidationException(message);
        }
    }

    /** 判断当前用户是否为采购单的采购员或创建人。 */
    private boolean isOwner(PuOrder po, Long current) {
        if (current == null) return false;
        return current.equals(po.getBuyerId()) || current.equals(po.getCreatedBy());
    }

    /** 当前时间（yyyy-MM-dd HH:mm:ss）。 */
    private String now() {
        return LocalDateTime.now().format(DATE_TIME);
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