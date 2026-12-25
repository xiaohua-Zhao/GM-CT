package com.chengtai.fashionmgmt.module.od.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderService;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

/** 订单业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OdOrderServiceImpl extends AbstractBaseService<OdOrderMapper, OdOrder> implements OdOrderService {
    private final OdOrderMapper mapper;
    private final CodeGeneratorService codeGeneratorService;
    private final CompanyService companyService;
    private final BusinessLogJson logJson;

    /** 新增业务数据：记录入参日志、校验规则、计算业务字段并执行自定义新增SQL。 */
    @Override
    @Transactional
    public boolean create(OdOrder request) {
        log.info("[OD_ORDER][CREATE][IN] class={} method={} request={}", "OdOrderServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        request.setStatus(BizEnums.OrderStatus.INITIAL.getCode());
        request.setReviewResult(BizEnums.OrderReview.NONE.getCode());
        request.setIsProducible(BizEnums.EnableStatus.DISABLED.getCode());
        request.setDepositAmount(java.math.BigDecimal.ZERO);
        request.setCostAct(java.math.BigDecimal.ZERO);
        normalize(request);
        // 订单号一律后台生成，忽略客户端传入值。
        request.setOrderNo(codeGeneratorService.generate("ORDER").getPreviewCode());
        validate(request, true);
        if (mapper.countByOrderNo(request.getOrderNo(), null) > 0) {
            throw new BusinessValidationException("订单号已存在：" + request.getOrderNo());
        }
        Long companyId = companyService.resolveCreateCompanyId(request.getCompanyId());
        request.setCompanyId(companyId);
        if (request.getDeptId() != null && !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            throw new BusinessValidationException("所属部门必须属于所选公司");
        }
        if (request.getDeptId() == null || !companyService.deptBelongsToCompany(request.getDeptId(), companyId)) {
            request.setDeptId(companyId);
        }
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[OD_ORDER][CREATE][OUT] class={} method={} affected={} orderId={} orderNo={} response={}",
                "OdOrderServiceImpl", "create", affected, request.getId(), request.getOrderNo(), logJson.toJson(request));
        return affected == 1;
    }

    /** 修改业务数据：读取原记录、合并非空字段、保护不可变字段并执行自定义修改SQL。 */
    @Override
    @Transactional
    public boolean update(OdOrder request) {
        log.info("[OD_ORDER][UPDATE][IN] class={} method={} orderId={} request={}", "OdOrderServiceImpl", "update", request.getId(), logJson.toJson(request));
        OdOrder existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("订单不存在");
        if (!isEditableStatus(existing)) {
            throw new BusinessValidationException("订单已开始生产或已关闭，不允许修改");
        }
        String originalOrderNo = existing.getOrderNo();
        // 这几列是流程产物（单号、状态、评审、关闭、放行、下达、定金、实耗），只能由对应业务动作写入，
        // 编辑保存前先记下原值、合并后再盖回去，避免前端顺手改出"未审核却已放行"这类脏数据。
        Integer originalStatus = existing.getStatus();
        Integer originalReviewResult = existing.getReviewResult();
        Long originalReviewBy = existing.getReviewBy();
        String originalReviewTime = existing.getReviewTime();
        Integer originalCloseReasonType = existing.getCloseReasonType();
        String originalCloseReason = existing.getCloseReason();
        Long originalCloseBy = existing.getCloseBy();
        String originalCloseTime = existing.getCloseTime();
        Integer originalProducible = existing.getIsProducible();
        String originalReleaseTime = existing.getReleaseTime();
        Long originalCompanyId = existing.getCompanyId();
        java.math.BigDecimal originalDeposit = existing.getDepositAmount();
        java.math.BigDecimal originalCostAct = existing.getCostAct();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        // 所属公司创建后不允许修改，所属部门必须属于订单所属公司
        existing.setCompanyId(originalCompanyId);
        if (originalCompanyId != null && originalCompanyId > 0
                && existing.getDeptId() != null
                && !companyService.deptBelongsToCompany(existing.getDeptId(), originalCompanyId)) {
            throw new BusinessValidationException("所属部门必须属于订单所属公司");
        }
        existing.setOrderNo(originalOrderNo);
        existing.setStatus(originalStatus);
        existing.setReviewResult(originalReviewResult);
        existing.setReviewBy(originalReviewBy);
        existing.setReviewTime(originalReviewTime);
        existing.setCloseReasonType(originalCloseReasonType);
        existing.setCloseReason(originalCloseReason);
        existing.setCloseBy(originalCloseBy);
        existing.setCloseTime(originalCloseTime);
        existing.setIsProducible(originalProducible);
        existing.setReleaseTime(originalReleaseTime);
        existing.setDepositAmount(originalDeposit);
        existing.setCostAct(originalCostAct);
        normalize(existing);
        validate(existing, false);
        if (mapper.countByOrderNo(existing.getOrderNo(), existing.getId()) > 0) {
            throw new BusinessValidationException("订单号已存在：" + existing.getOrderNo());
        }
        int affected = mapper.updateBusiness(existing);
        log.info("[OD_ORDER][UPDATE][OUT] class={} method={} affected={} orderId={} orderNo={} response={}",
                "OdOrderServiceImpl", "update", affected, existing.getId(), existing.getOrderNo(), logJson.toJson(existing));
        return affected == 1;
    }

    /** 判断通用接口是否允许修改该订单。 */
    private boolean isEditableStatus(OdOrder order) {
        if (Integer.valueOf(BizEnums.OrderStatus.INITIAL.getCode()).equals(order.getStatus())
                || Integer.valueOf(BizEnums.OrderStatus.REAUDIT.getCode()).equals(order.getStatus())) return true;
        if (Integer.valueOf(BizEnums.OrderStatus.PAUSED.getCode()).equals(order.getStatus())) {
            // 兼容历史暂停态：只有暂停前仍在初始/待复议时才允许改。
            Integer previous = mapper.selectPreviousStatus(order.getId());
            return previous == null
                    || Integer.valueOf(BizEnums.OrderStatus.INITIAL.getCode()).equals(previous)
                    || Integer.valueOf(BizEnums.OrderStatus.REAUDIT.getCode()).equals(previous);
        }
        return false;
    }

    /** 填充默认值并重新计算当前模块的业务金额和汇总字段。 */
    private void normalize(OdOrder entity) {
        if (entity.getOrderType() == null) entity.setOrderType(1);
        if (!StringUtils.hasText(entity.getCurrency())) entity.setCurrency(Constants.DefaultValue.CURRENCY_CNY);
        entity.setQtyTotal(BusinessValueUtils.zero(entity.getQtyTotal()));
        entity.setAmountTotal(BusinessValueUtils.money(entity.getAmountTotal()));
        entity.setTaxRate(BusinessValueUtils.taxRate(entity.getTaxRate()));
        entity.setAmountTax(BusinessValueUtils.taxIncluded(entity.getAmountTotal(), entity.getTaxRate()));
        entity.setCostPlan(BusinessValueUtils.money(entity.getCostPlan()));
        entity.setCostAct(BusinessValueUtils.money(entity.getCostAct()));
        entity.setDepositAmount(BusinessValueUtils.money(entity.getDepositAmount()));
        if (entity.getIsProducible() == null) entity.setIsProducible(BizEnums.EnableStatus.DISABLED.getCode());
        if (entity.getStatus() == null) entity.setStatus(BizEnums.OrderStatus.INITIAL.getCode());
        if (entity.getDelayDays() == null) entity.setDelayDays(0);
        // 已收定金由财务应收收款自动回填（允许预收超过价税合计），页面不可编辑，这里不再拦截。
    }

    /** 校验当前模块必填项、关联关系和业务数值范围。 */
    private void validate(OdOrder entity, boolean creating) {
        if (creating && !StringUtils.hasText(entity.getOrderNo())) throw new BusinessValidationException("订单号不能为空");
        if (entity.getUnitId() == null) throw new BusinessValidationException("请选择客户单位");
        if (!StringUtils.hasText(entity.getOrderDate())) throw new BusinessValidationException("请选择订单日期");
        if (!StringUtils.hasText(entity.getDeliveryDatePlan())) throw new BusinessValidationException("请选择预计交付日期");
        if (entity.getAmountTotal().compareTo(BigDecimal.ZERO) < 0) throw new BusinessValidationException("订单金额不能小于0");
    }

    /**
     * 获取当前登录用户 ID；未登录时返回 null，供自定义 SQL 记录创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
