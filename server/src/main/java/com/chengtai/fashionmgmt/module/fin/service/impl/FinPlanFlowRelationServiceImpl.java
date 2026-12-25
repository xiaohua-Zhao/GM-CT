package com.chengtai.fashionmgmt.module.fin.service.impl;

import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationView;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlanFlowRelation;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanFlowRelationMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.service.FinPlanFlowRelationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 计划与应收/应付关联业务实现。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinPlanFlowRelationServiceImpl implements FinPlanFlowRelationService {
    private final FinPlanFlowRelationMapper mapper;
    private final FinPlanMapper planMapper;
    private final FinFlowMapper flowMapper;
    private final BusinessLogJson logJson;

    /** 查询计划已关联的应收/应付。 */
    @Override
    public List<FinPlanFlowRelationView> listByPlanId(Long planId) {
        requirePlan(planId);
        List<FinPlanFlowRelationView> result = mapper.listByPlanId(planId);
        log.info("[FIN_PLAN_FLOW][LIST_BY_PLAN][OUT] planId={} count={}", planId, result.size());
        return result;
    }

    /** 查询应收/应付已关联的计划。 */
    @Override
    public List<FinPlanFlowRelationView> listByFlowId(Long flowId) {
        requireClaimFlow(flowId);
        List<FinPlanFlowRelationView> result = mapper.listByFlowId(flowId);
        log.info("[FIN_PLAN_FLOW][LIST_BY_FLOW][OUT] flowId={} count={}", flowId, result.size());
        return result;
    }

    /** 查询计划可关联的应收/应付候选。 */
    @Override
    public List<FinFlow> optionsForPlan(Long planId, String keyword) {
        FinPlan plan = requirePlan(planId);
        Integer flowType = claimFlowType(plan.getDirection());
        List<FinFlow> result = mapper.listEligibleFlows(flowType, trim(keyword));
        Long planCompanyId = plan.getCompanyId();
        result = result.stream().filter(f -> planCompanyId != null && planCompanyId > 0
                && Objects.equals(f.getCompanyId(), planCompanyId)).toList();
        log.info("[FIN_PLAN_FLOW][OPTIONS_FOR_PLAN][OUT] planId={} flowType={} count={}", planId, flowType, result.size());
        return result;
    }

    /** 查询应收/应付可关联的计划候选。 */
    @Override
    public List<FinPlan> optionsForFlow(Long flowId, String keyword) {
        FinFlow flow = requireClaimFlow(flowId);
        Integer direction = Objects.equals(flow.getFlowType(), 1) ? 1 : 2;
        List<FinPlan> result = mapper.listEligiblePlans(direction, trim(keyword));
        Long flowCompanyId = flow.getCompanyId();
        result = result.stream().filter(p -> flowCompanyId != null && flowCompanyId > 0
                && Objects.equals(p.getCompanyId(), flowCompanyId)).toList();
        log.info("[FIN_PLAN_FLOW][OPTIONS_FOR_FLOW][OUT] flowId={} direction={} count={}", flowId, direction, result.size());
        return result;
    }

    /** 整组替换一个计划的关联，并校验方向、来源和分配金额上限。 */
    @Override
    @Transactional
    public void replaceForPlan(Long planId, List<FinPlanFlowRelationRequest> requests) {
        log.info("[FIN_PLAN_FLOW][REPLACE_BY_PLAN][IN] planId={} requests={}", planId, logJson.toJson(requests));
        FinPlan plan = requirePlan(planId);
        Integer expectedFlowType = claimFlowType(plan.getDirection());
        List<FinPlanFlowRelation> rows = new ArrayList<>();
        Map<Long, BigDecimal> flowAllocations = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (FinPlanFlowRelationRequest request : safe(requests)) {
            Long flowId = request.getFinFlowId();
            if (flowId == null) throw new BusinessValidationException("请选择应收或应付流水");
            FinFlow flow = flowMapper.selectById(flowId);
            validatePair(plan, flow, expectedFlowType);
            BigDecimal amount = positiveAmount(request.getAllocatedAmount());
            if (flowAllocations.putIfAbsent(flowId, amount) != null) {
                throw new BusinessValidationException("同一应收/应付不能重复关联");
            }
            total = total.add(amount);
            rows.add(relation(planId, flowId, amount));
        }
        if (total.compareTo(money(plan.getPlanAmount())) > 0) {
            throw new BusinessValidationException("关联金额合计不能超过计划金额 " + money(plan.getPlanAmount()));
        }
        validateFlowCapacity(planId, rows, flowAllocations);
        mapper.deleteByPlanId(planId);
        insertAll(rows);
        log.info("[FIN_PLAN_FLOW][REPLACE_BY_PLAN][OUT] planId={} count={} total={}", planId, rows.size(), total);
    }

    /** 整组替换一个应收/应付的关联，并校验方向和金额边界。 */
    @Override
    @Transactional
    public void replaceForFlow(Long flowId, List<FinPlanFlowRelationRequest> requests) {
        log.info("[FIN_PLAN_FLOW][REPLACE_BY_FLOW][IN] flowId={} requests={}", flowId, logJson.toJson(requests));
        FinFlow flow = requireClaimFlow(flowId);
        Integer direction = Objects.equals(flow.getFlowType(), 1) ? 1 : 2;
        List<FinPlanFlowRelation> rows = new ArrayList<>();
        Map<Long, BigDecimal> planAllocations = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (FinPlanFlowRelationRequest request : safe(requests)) {
            Long planId = request.getFinPlanId();
            if (planId == null) throw new BusinessValidationException("请选择收付款计划");
            FinPlan plan = planMapper.selectById(planId);
            validatePair(plan, flow, flow.getFlowType());
            if (!Objects.equals(plan.getDirection(), direction)) throw new BusinessValidationException("计划收付方向与流水方向不一致");
            BigDecimal amount = positiveAmount(request.getAllocatedAmount());
            if (planAllocations.putIfAbsent(planId, amount) != null) {
                throw new BusinessValidationException("同一计划不能重复关联");
            }
            total = total.add(amount);
            rows.add(relation(planId, flowId, amount));
        }
        BigDecimal available = money(flow.getAmount()).subtract(money(flow.getSettledAmount())).max(BigDecimal.ZERO);
        if (total.compareTo(available) > 0) {
            throw new BusinessValidationException("关联金额合计不能超过应收/应付未核销金额 " + available);
        }
        validatePlanCapacity(flowId, rows, planAllocations);
        mapper.deleteByFlowId(flowId);
        insertAll(rows);
        log.info("[FIN_PLAN_FLOW][REPLACE_BY_FLOW][OUT] flowId={} count={} total={}", flowId, rows.size(), total);
    }

    /** 校验一个计划与一个应收/应付属于同一来源单据。 */
    private void validatePair(FinPlan plan, FinFlow flow, Integer expectedFlowType) {
        if (plan == null) throw new BusinessValidationException("收付款计划不存在");
        if (flow == null) throw new BusinessValidationException("应收/应付流水不存在");
        if (plan.getCompanyId() == null || plan.getCompanyId() <= 0
                || !Objects.equals(plan.getCompanyId(), flow.getCompanyId())) {
            throw new BusinessValidationException("收付款计划与应收/应付必须属于同一公司");
        }
        if (!Objects.equals(flow.getFlowType(), expectedFlowType)) {
            throw new BusinessValidationException("计划的收付方向与所选流水类型不一致");
        }
        if (!Objects.equals(plan.getSourceType(), flow.getSourceType())
                || !Objects.equals(plan.getSourceId(), flow.getSourceId())) {
            throw new BusinessValidationException("计划与应收/应付必须来自同一订单或采购单");
        }
    }

    /** 校验每个应收/应付在排除当前计划后的剩余可分配金额。 */
    private void validateFlowCapacity(Long currentPlanId, List<FinPlanFlowRelation> rows, Map<Long, BigDecimal> allocations) {
        for (FinPlanFlowRelation row : rows) {
            FinFlow flow = flowMapper.selectById(row.getFinFlowId());
            BigDecimal already = money(mapper.sumAllocatedByFlow(row.getFinFlowId(), currentPlanId));
            BigDecimal available = money(flow.getAmount()).subtract(money(flow.getSettledAmount())).max(BigDecimal.ZERO);
            if (already.add(allocations.get(row.getFinFlowId())).compareTo(available) > 0) {
                throw new BusinessValidationException("应收/应付 " + flow.getFlowNo() + " 的可关联金额不足");
            }
        }
    }

    /** 校验每个计划在排除当前流水后的剩余可分配金额。 */
    private void validatePlanCapacity(Long currentFlowId, List<FinPlanFlowRelation> rows, Map<Long, BigDecimal> allocations) {
        for (FinPlanFlowRelation row : rows) {
            FinPlan plan = planMapper.selectById(row.getFinPlanId());
            BigDecimal already = money(mapper.sumAllocatedByPlan(row.getFinPlanId(), currentFlowId));
            if (already.add(allocations.get(row.getFinPlanId())).compareTo(money(plan.getPlanAmount())) > 0) {
                throw new BusinessValidationException("计划 " + plan.getPlanNo() + " 的关联金额超过计划金额");
            }
        }
    }

    /** 批量写入关联。 */
    private void insertAll(List<FinPlanFlowRelation> rows) {
        Long userId = currentUserId();
        for (FinPlanFlowRelation row : rows) {
            if (mapper.insertBusiness(row, userId) != 1) throw new BusinessValidationException("保存计划关联失败");
        }
    }

    /** 创建一条关联实体。 */
    private FinPlanFlowRelation relation(Long planId, Long flowId, BigDecimal amount) {
        FinPlanFlowRelation row = new FinPlanFlowRelation();
        row.setFinPlanId(planId);
        row.setFinFlowId(flowId);
        row.setAllocatedAmount(amount);
        return row;
    }

    /** 读取并校验收付款计划。 */
    private FinPlan requirePlan(Long planId) {
        if (planId == null) throw new BusinessValidationException("计划ID不能为空");
        FinPlan plan = planMapper.selectById(planId);
        if (plan == null) throw new BusinessValidationException("收付款计划不存在");
        if (!Objects.equals(plan.getDirection(), 1) && !Objects.equals(plan.getDirection(), 2)) {
            throw new BusinessValidationException("计划收付方向不合法");
        }
        return plan;
    }

    /** 读取并校验应收/应付流水。 */
    private FinFlow requireClaimFlow(Long flowId) {
        if (flowId == null) throw new BusinessValidationException("流水ID不能为空");
        FinFlow flow = flowMapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException("应收/应付流水不存在");
        if (!Objects.equals(flow.getFlowType(), 1) && !Objects.equals(flow.getFlowType(), 2)) {
            throw new BusinessValidationException("只有应收或应付流水可以关联计划");
        }
        return flow;
    }

    /** 收付方向映射到应收/应付类型。 */
    private Integer claimFlowType(Integer direction) {
        return Objects.equals(direction, 1) ? 1 : 2;
    }

    /** 分配金额必须大于 0。 */
    private BigDecimal positiveAmount(BigDecimal amount) {
        BigDecimal value = money(amount);
        if (value.signum() <= 0) throw new BusinessValidationException("关联分配金额必须大于0");
        return value;
    }

    /** 空集合统一转换为可遍历集合。 */
    private List<FinPlanFlowRelationRequest> safe(List<FinPlanFlowRelationRequest> requests) {
        return requests == null ? List.of() : requests;
    }

    /** 去除关键字首尾空白。 */
    private String trim(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }

    /** 空金额按 0 处理。 */
    private BigDecimal money(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    /** 当前登录用户 ID。 */
    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }
}