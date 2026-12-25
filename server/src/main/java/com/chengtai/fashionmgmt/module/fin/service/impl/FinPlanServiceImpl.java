package com.chengtai.fashionmgmt.module.fin.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.BusinessValueUtils;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.service.FinPlanService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/** 收付款计划业务服务，保存和修改均使用自定义 SQL。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinPlanServiceImpl extends AbstractBaseService<FinPlanMapper, FinPlan> implements FinPlanService {
    private final FinPlanMapper mapper;
    private final BusinessLogJson logJson;
    private final CodeGeneratorService codeGeneratorService;
    private final OdOrderMapper orderMapper;
    private final PuOrderMapper puOrderMapper;
    private final SysUnitMapper unitMapper;
    private final CompanyService companyService;

    /**
     * 新增计划：编码后台生成，实收/实付字段强制归零。
     * 实际收款或付款只能由财务资金流水确认后回写，计划页面不能自行标记已收/已付。
     */
    @Override
    @Transactional
    public boolean create(FinPlan request) {
        log.info("[FIN_PLAN][CREATE][IN] request={}", logJson.toJson(request));
        request.setId(null);
        request.setPlanNo(codeGeneratorService.generate("FIN_PLAN").getPreviewCode());
        request.setPaidAmount(BigDecimal.ZERO);
        request.setPaidDate(null);
        request.setStatus(BizEnums.FinPlanStatus.UNPAID.getCode());
        normalize(request);
        fillOrderPartner(request);
        validate(request);
        checkUnique(request, null);
        request.setCompanyId(companyService.resolveCreateCompanyId(request.getCompanyId()));
        int affected = mapper.insertBusiness(request, currentUserId());
        log.info("[FIN_PLAN][CREATE][OUT] affected={} planId={} planNo={}", affected, request.getId(), request.getPlanNo());
        return affected == 1;
    }

    /**
     * 修改计划：只允许修改计划信息；实收/实付金额、日期和状态始终保留财务回写值。
     */
    @Override
    @Transactional
    public boolean update(FinPlan request) {
        log.info("[FIN_PLAN][UPDATE][IN] planId={} request={}", request.getId(), logJson.toJson(request));
        FinPlan existing = mapper.selectById(request.getId());
        if (existing == null) throw new BusinessValidationException("收付款计划不存在");
        String originalPlanNo = existing.getPlanNo();
        Integer originalSourceType = existing.getSourceType();
        Long originalSourceId = existing.getSourceId();
        BigDecimal originalPaidAmount = existing.getPaidAmount();
        String originalPaidDate = existing.getPaidDate();
        Integer originalStatus = existing.getStatus();
        Long originalCompanyId = existing.getCompanyId();

        BusinessValueUtils.copyNonNullProperties(request, existing);
        existing.setPlanNo(originalPlanNo);
        existing.setSourceType(originalSourceType);
        existing.setSourceId(originalSourceId);
        existing.setPaidAmount(originalPaidAmount);
        existing.setPaidDate(originalPaidDate);
        existing.setStatus(originalStatus);
        normalize(existing);
        fillOrderPartner(existing);
        if (!Integer.valueOf(1).equals(existing.getSourceType()) && !Integer.valueOf(2).equals(existing.getSourceType())) {
            existing.setCompanyId(originalCompanyId);
        }
        validate(existing);
        checkUnique(existing, existing.getId());
        int affected = mapper.updateBusiness(existing);
        log.info("[FIN_PLAN][UPDATE][OUT] affected={} planId={} planNo={} paidAmount={}",
                affected, existing.getId(), existing.getPlanNo(), existing.getPaidAmount());
        return affected == 1;
    }

    /** 按订单 ID 查询收款计划。 */
    @Override
    public List<FinPlan> listByOrderId(Long orderId) { return listBySource(1, orderId); }

    /** 按采购订单 ID 查询付款计划。 */
    @Override
    public List<FinPlan> listByPurchaseOrderId(Long poId) { return listBySource(2, poId); }

    /** 按来源类型和来源单据 ID 查询计划。 */
    @Override
    public List<FinPlan> listBySource(Integer sourceType, Long sourceId) {
        return mapper.listBySource(sourceType, sourceId);
    }

    /** 仅补默认值；不得覆盖财务流水回写的实收/实付数据；款项类型和金额保留空值交给必填校验。 */
    private void normalize(FinPlan entity) {
        if (entity.getDirection() == null) entity.setDirection(1);
        if (entity.getSourceType() == null) entity.setSourceType(1);
        if (entity.getPartnerType() == null) entity.setPartnerType(1);
        if (entity.getSeqNo() == null) entity.setSeqNo(1);
        if (entity.getStatus() == null) entity.setStatus(BizEnums.FinPlanStatus.UNPAID.getCode());
        if (entity.getPaidAmount() == null) entity.setPaidAmount(BigDecimal.ZERO);
        if (entity.getPlanAmount() != null) entity.setPlanAmount(BusinessValueUtils.money(entity.getPlanAmount()));
    }

    /** 按来源单据回填客户/供应商、部门与所属公司，避免前端伪造或跨公司创建收付款计划。 */
    private void fillOrderPartner(FinPlan entity) {
        if (Integer.valueOf(1).equals(entity.getSourceType()) && entity.getSourceId() != null) {
            OdOrder order = orderMapper.selectActiveById(entity.getSourceId());
            if (order == null) throw new BusinessValidationException("订单不存在或无权访问");
            if (order.getCompanyId() != null && order.getCompanyId() > 0) {
                entity.setCompanyId(order.getCompanyId());
            }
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
            return;
        }
        if (Integer.valueOf(2).equals(entity.getSourceType()) && entity.getSourceId() != null) {
            PuOrder po = puOrderMapper.selectById(entity.getSourceId());
            if (po == null) throw new BusinessValidationException("采购订单不存在或无权访问");
            if (po.getCompanyId() != null && po.getCompanyId() > 0) {
                entity.setCompanyId(po.getCompanyId());
            }
            entity.setDeptId(po.getDeptId());
            entity.setSourceNo(po.getPoNo());
            return;
        }
        if (entity.getCompanyId() == null || entity.getCompanyId() <= 0) {
            entity.setCompanyId(companyService.resolveCreateCompanyId(null));
        }
        if (entity.getDeptId() != null && !companyService.deptBelongsToCompany(entity.getDeptId(), entity.getCompanyId())) {
            entity.setDeptId(companyService.resolveDeptForCompany(null, null, entity.getCompanyId()));
        }
    }

    /** 校验计划必填项和金额：款项类型、计划日期、计划金额必填，金额必须大于0。 */
    private void validate(FinPlan entity) {
        if (!StringUtils.hasText(entity.getPlanNo())) throw new BusinessValidationException("计划单号不能为空");
        if (entity.getSourceId() == null) throw new BusinessValidationException("来源单据不能为空");
        if (entity.getNodeType() == null) throw new BusinessValidationException("请选择款项类型");
        if (entity.getNodeType() < 1 || entity.getNodeType() > 9) throw new BusinessValidationException("款项类型不合法");
        if (!StringUtils.hasText(entity.getPlanDate())) throw new BusinessValidationException("计划日期不能为空");
        if (entity.getPlanAmount() == null) throw new BusinessValidationException("计划金额不能为空");
        if (entity.getPlanAmount().signum() <= 0) {
            throw new BusinessValidationException(Integer.valueOf(2).equals(entity.getSourceType())
                    ? "付款金额必须大于0" : "收款金额必须大于0");
        }
    }

    /** 校验计划单号及同一来源单据的节点序号是否重复。 */
    private void checkUnique(FinPlan entity, Long excludeId) {
        if (mapper.countByPlanNo(entity.getPlanNo(), excludeId) > 0) throw new BusinessValidationException("计划单号已存在");
        if (mapper.countBySourceSeq(entity.getSourceType(), entity.getSourceId(), entity.getSeqNo(), excludeId) > 0) {
            throw new BusinessValidationException("同一单据节点序号已存在");
        }
    }

    /** 获取当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}