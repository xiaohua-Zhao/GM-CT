package com.chengtai.fashionmgmt.module.fin.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.service.FinPlanService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** 收付款计划业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinPlanServiceImpl extends AbstractBaseService<FinPlanMapper, FinPlan> implements FinPlanService {
    private final FinPlanMapper mapper;
    private final BusinessLogJson logJson;
    private final com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService codeGeneratorService;
    private final OdOrderMapper orderMapper;
    private final SysUnitMapper unitMapper;

    /** 新增业务数据：记录入参日志、校验规则、计算业务字段并执行自定义新增SQL。 */
    @Override
    @Transactional
    public boolean create(FinPlan request) {
        log.info("[FIN_PLAN][CREATE][IN] class={} method={} request={}", "FinPlanServiceImpl", "create", logJson.toJson(request));
        request.setId(null);
        // 计划单号一律后台生成，忽略客户端传入值。
        request.setPlanNo(codeGeneratorService.generate("FIN_PLAN").getPreviewCode());
        normalize(request, true);
        fillOrderPartner(request);
        validate(request, true);
        checkUnique(request, null);
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[FIN_PLAN][CREATE][OUT] class={} method={} affected={} planId={} planNo={} response={}",
                "FinPlanServiceImpl", "create", affected, request.getId(), request.getPlanNo(), logJson.toJson(request));
        return affected == 1;
    }

    /** 修改业务数据：读取原记录、合并非空字段、保护不可变字段并执行自定义修改SQL。 */
    @Override
    @Transactional
    public boolean update(FinPlan request) {
        log.info("[FIN_PLAN][UPDATE][IN] class={} method={} planId={} request={}", "FinPlanServiceImpl", "update", request.getId(), logJson.toJson(request));
        FinPlan existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("收付款计划不存在");
        String originalPlanNo = existing.getPlanNo();
        Integer originalSourceType = existing.getSourceType();
        Long originalSourceId = existing.getSourceId();
        java.math.BigDecimal originalPaidAmount = existing.getPaidAmount();
        String originalPaidDate = existing.getPaidDate();
        Boolean received = request.getReceived();
        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setPlanNo(originalPlanNo);
        existing.setSourceType(originalSourceType);
        existing.setSourceId(originalSourceId);
        // 未操作“是否收款”时保留财务流水回写的实收金额和日期；显式切换时由 normalize 联动。
        if (received == null) {
            existing.setPaidAmount(originalPaidAmount);
            existing.setPaidDate(originalPaidDate);
        } else {
            existing.setReceived(received);
        }
        normalize(existing, false);
        fillOrderPartner(existing);
        validate(existing, false);
        checkUnique(existing, existing.getId());
        int affected = mapper.updateBusiness(existing);
        log.info("[FIN_PLAN][UPDATE][OUT] class={} method={} affected={} planId={} planNo={} response={}",
                "FinPlanServiceImpl", "update", affected, existing.getId(), existing.getPlanNo(), logJson.toJson(existing));
        return affected == 1;
    }

    /**
     * 按订单 ID 查询收付款计划列表。
     */
    @Override
    public List<FinPlan> listByOrderId(Long orderId) { return listBySource(1, orderId); }

    /**
     * 按采购订单 ID 查询收付款计划列表。
     */
    @Override
    public List<FinPlan> listByPurchaseOrderId(Long poId) { return listBySource(2, poId); }

    /**
     * 按来源类型和来源单据 ID 查询收付款计划列表，走自定义 SQL（排除逻辑删除，按节点序号升序）。
     */
    @Override
    public List<FinPlan> listBySource(Integer sourceType, Long sourceId) {
        return mapper.listBySource(sourceType, sourceId);
    }

    /** 填充默认值并重新计算当前模块的业务金额和汇总字段。 */
    private void normalize(FinPlan entity, boolean creating) {
        if (entity.getDirection() == null) entity.setDirection(1);
        if (entity.getSourceType() == null) entity.setSourceType(1);
        if (entity.getPartnerType() == null) entity.setPartnerType(1);
        if (entity.getSeqNo() == null) entity.setSeqNo(1);
        if (entity.getNodeType() == null) entity.setNodeType(1);
        if (entity.getStatus() == null) entity.setStatus(BizEnums.FinPlanStatus.UNPAID.getCode());
        entity.setPlanAmount(BusinessValueUtils.money(entity.getPlanAmount()));
        if (creating) {
            entity.setPaidAmount(BusinessValueUtils.zero(entity.getPaidAmount()));
            entity.setPaidDate(null);
            if (entity.getReceived() == null) entity.setReceived(false);
        }
        applyReceivedState(entity);
    }

    /** 订单来源的收款计划按订单主档回填客户ID、编码、名称和联系方式，避免前端伪造。 */
    private void fillOrderPartner(FinPlan entity) {
        if (!Integer.valueOf(1).equals(entity.getSourceType()) || entity.getSourceId() == null) return;
        OdOrder order = orderMapper.selectActiveById(entity.getSourceId());
        if (order == null) throw new BusinessValidationException("订单不存在");
        entity.setDeptId(order.getDeptId());
        entity.setSourceNo(order.getOrderNo());
        entity.setPartnerType(1);
        entity.setPartnerId(order.getUnitId());
        SysUnit unit = order.getUnitId() == null ? null : unitMapper.selectById(order.getUnitId());
        if (unit != null) {
            entity.setPartnerCode(unit.getUnitCode());
            entity.setPartnerName(unit.getUnitName());
            entity.setPartnerPhone(unit.getPhone());
        }
    }

    /** “是否收款”是页面操作口径：已收款置结清并回填实收，未收款清空实收。 */
    private void applyReceivedState(FinPlan entity) {
        if (entity.getReceived() == null) return;
        if (Boolean.TRUE.equals(entity.getReceived())) {
            entity.setStatus(BizEnums.FinPlanStatus.SETTLED.getCode());
            entity.setPaidAmount(BusinessValueUtils.money(entity.getPlanAmount()));
            if (!StringUtils.hasText(entity.getPaidDate())) entity.setPaidDate(entity.getPlanDate());
        } else {
            entity.setStatus(BizEnums.FinPlanStatus.UNPAID.getCode());
            entity.setPaidAmount(BusinessValueUtils.zero(null));
            entity.setPaidDate(null);
        }
    }

    /** 校验当前模块必填项、关联关系和业务数值范围。 */
    private void validate(FinPlan entity, boolean creating) {
        if (!StringUtils.hasText(entity.getPlanNo())) throw new BusinessValidationException("计划单号不能为空");
        if (entity.getSourceId() == null) throw new BusinessValidationException("来源单据不能为空");
        if (!StringUtils.hasText(entity.getPlanDate())) throw new BusinessValidationException("计划日期不能为空");
        if (entity.getPlanAmount().signum() < 0) throw new BusinessValidationException("计划金额不能小于0");
    }

    /**
     * 校验计划单号及同一来源单据的节点序号是否重复。
     */
    private void checkUnique(FinPlan entity, Long excludeId) {
        if (mapper.countByPlanNo(entity.getPlanNo(), excludeId) > 0) throw new BusinessValidationException("计划单号已存在");
        if (mapper.countBySourceSeq(entity.getSourceType(), entity.getSourceId(), entity.getSeqNo(), excludeId) > 0) throw new BusinessValidationException("同一单据节点序号已存在");
    }

    /**
     * 获取当前登录用户 ID；未登录时返回 null，供自定义 SQL 记录创建人。
     */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}
