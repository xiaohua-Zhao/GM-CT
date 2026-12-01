package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

/** 资金流水业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinFlowService extends AbstractBaseService<FinFlowMapper, FinFlow> {
    private final FinFlowMapper mapper;
    private final FinPlanMapper planMapper;
    private final FinSettleMapper settleMapper;

    /** 审核收款/付款流水，并回写应收应付、收付款计划和结算单。 */
    @Transactional
    public FinFlow confirm(Long flowId) {
        FinFlow flow = mapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException("资金流水不存在");
        if (!BizEnums.FinFlowStatus.WAIT_AUDIT.matches(flow.getStatus())) throw new BusinessValidationException("只有待审流水可以确认");
        if (!BizEnums.FinFlowType.RECEIPT.matches(flow.getFlowType()) && !BizEnums.FinFlowType.PAYMENT.matches(flow.getFlowType())) {
            throw new BusinessValidationException("只有收款或付款流水需要手工确认");
        }
        if (flow.getSourceFlowId() == null) throw new BusinessValidationException("请先关联应收或应付流水");
        FinFlow target = mapper.selectById(flow.getSourceFlowId());
        if (target == null || (!Objects.equals(target.getFlowType(), 1) && !Objects.equals(target.getFlowType(), 2))) {
            throw new BusinessValidationException("关联的应收应付流水不存在");
        }
        BigDecimal applyAmount = flow.getSettledAmount() == null || flow.getSettledAmount().signum() <= 0
                ? flow.getAmount() : flow.getSettledAmount();
        if (applyAmount == null || applyAmount.signum() <= 0) throw new BusinessValidationException("核销金额必须大于0");
        BigDecimal settled = target.getSettledAmount() == null ? BigDecimal.ZERO : target.getSettledAmount();
        BigDecimal unfinished = target.getAmount().subtract(settled);
        if (applyAmount.compareTo(unfinished) > 0) throw new BusinessValidationException("核销金额不能超过未结金额 " + unfinished);

        target.setSettledAmount(settled.add(applyAmount));
        target.setSettleStatus(target.getSettledAmount().compareTo(target.getAmount()) >= 0 ? 2 : 1);
        mapper.updateById(target);

        flow.setSettledAmount(applyAmount);
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        mapper.updateById(flow);

        if (flow.getFinPlanId() != null) {
            FinPlan plan = planMapper.selectById(flow.getFinPlanId());
            if (plan != null) {
                plan.setPaidAmount((plan.getPaidAmount() == null ? BigDecimal.ZERO : plan.getPaidAmount()).add(applyAmount));
                plan.setPaidDate(flow.getBizDate());
                plan.setStatus(plan.getPaidAmount().compareTo(plan.getPlanAmount()) >= 0
                        ? BizEnums.FinPlanStatus.SETTLED.getCode() : BizEnums.FinPlanStatus.PART.getCode());
                planMapper.updateById(plan);
            }
        }
        if (target.getFinSettleId() != null) {
            FinSettle settle = settleMapper.selectById(target.getFinSettleId());
            if (settle != null) {
                settle.setPaidAmount((settle.getPaidAmount() == null ? BigDecimal.ZERO : settle.getPaidAmount()).add(applyAmount));
                settle.setStatus(settle.getPaidAmount().compareTo(settle.getSettleAmount()) >= 0
                        ? BizEnums.FinSettleStatus.CONFIRMED.getCode() : BizEnums.FinSettleStatus.WAIT_CONFIRM.getCode());
                settleMapper.updateById(settle);
            }
        }
        log.info("[FIN][CONFIRM] flowId={} flowNo={} targetFlowId={} applyAmount={}",
                flowId, flow.getFlowNo(), target.getFlowNo(), applyAmount);
        return mapper.selectById(flowId);
    }
}
