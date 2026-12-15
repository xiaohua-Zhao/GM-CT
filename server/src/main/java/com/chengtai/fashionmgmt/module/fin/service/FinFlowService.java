package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeFilter;
import com.chengtai.fashionmgmt.module.fin.dto.FinProgressResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** 资金流水业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinFlowService extends AbstractBaseService<FinFlowMapper, FinFlow> {
    private final FinFlowMapper mapper;
    private final FinPlanMapper planMapper;
    private final FinSettleMapper settleMapper;

    /** 应收应付账龄分页查询，数据范围由 DataScopeFilter 统一限制。 */
    public IPage<FinFlow> pageLedger(FinFlowQuery query) {
        FinFlowQuery normalized = normalize(query);
        if (normalized.getStatus() == null) {
            normalized.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        }
        DataScopeFilter scope = dataScopeService.filter(FinFlow.class, "f");
        boolean withLedgerFields = ledgerFieldsAvailable();
        log.info("[FIN][LEDGER][PAGE][IN] query={} scope={}", normalized, scope);
        IPage<FinFlow> result = mapper.pageLedger(new Page<>(normalized.getCurrent(), normalized.getSize()),
                normalized, scope, BizEnums.FinFlowStatus.AUDITED.getCode(),
                BizEnums.FinFlowSettleStatus.SETTLED.getCode(), withLedgerFields);
        log.info("[FIN][LEDGER][PAGE][OUT] total={} pages={}", result.getTotal(), result.getPages());
        return result;
    }

    /** 应收应付汇总查询，过滤条件与分页接口保持一致。 */
    public FinFlowSummary summarizeLedger(FinFlowQuery query) {
        FinFlowQuery normalized = normalize(query);
        if (normalized.getStatus() == null) {
            normalized.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        }
        DataScopeFilter scope = dataScopeService.filter(FinFlow.class, "f");
        boolean withLedgerFields = ledgerFieldsAvailable();
        log.info("[FIN][LEDGER][SUMMARY][IN] query={} scope={}", normalized, scope);
        FinFlowSummary result = mapper.summarizeLedger(normalized, scope,
                BizEnums.FinFlowStatus.AUDITED.getCode(), BizEnums.FinFlowSettleStatus.SETTLED.getCode(),
                withLedgerFields);
        log.info("[FIN][LEDGER][SUMMARY][OUT] result={}", result);
        return result;
    }

    private FinFlowQuery normalize(FinFlowQuery query) {
        FinFlowQuery normalized = query == null ? new FinFlowQuery() : query;
        if (normalized.getCurrent() < 1) normalized.setCurrent(1);
        if (normalized.getSize() < 1) normalized.setSize(10);
        if (normalized.getSize() > 200) normalized.setSize(200);
        return normalized;
    }

    /** 每次查询前检查扩展列；数据库迁移完成后无需重启即可自动启用扩展字段。 */
    private boolean ledgerFieldsAvailable() {
        Integer count = mapper.countLedgerColumns();
        return count != null && count >= 5;
    }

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
        target.setSettleStatus(target.getSettledAmount().compareTo(target.getAmount()) >= 0
                ? BizEnums.FinFlowSettleStatus.SETTLED.getCode() : BizEnums.FinFlowSettleStatus.PART.getCode());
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
    /** 查询订单真实收款进度：应收来自财务，实收来自已关联的收款流水。 */
    public FinProgressResponse orderProgress(Long orderId) {
        log.info("[FIN][PROGRESS][ORDER][IN] orderId={}", orderId);
        FinProgressResponse result = buildProgress(1, 3, 1, orderId);
        log.info("[FIN][PROGRESS][ORDER][OUT] orderId={} total={} settled={} actualCount={}",
                orderId, result.getTotalAmount(), result.getSettledAmount(), result.getActualFlows().size());
        return result;
    }

    /** 查询采购单真实付款进度：应付来自财务，实付来自已关联的付款流水。 */
    public FinProgressResponse purchaseProgress(Long poId) {
        log.info("[FIN][PROGRESS][PURCHASE][IN] poId={}", poId);
        FinProgressResponse result = buildProgress(2, 4, 2, poId);
        log.info("[FIN][PROGRESS][PURCHASE][OUT] poId={} total={} settled={} actualCount={}",
                poId, result.getTotalAmount(), result.getSettledAmount(), result.getActualFlows().size());
        return result;
    }

    /** 根据应收/应付明细汇总真实进度，不读取收付款计划金额。 */
    private FinProgressResponse buildProgress(Integer claimFlowType, Integer actualFlowType,
                                              Integer sourceType, Long sourceId) {
        FinProgressResponse response = new FinProgressResponse();
        if (sourceId == null) return response;
        List<FinFlow> claims = mapper.listClaimFlows(claimFlowType, sourceType, sourceId);
        List<FinFlow> actualFlows = mapper.listActualFlows(actualFlowType, claimFlowType, sourceType, sourceId);
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal settled = BigDecimal.ZERO;
        BigDecimal overdue = BigDecimal.ZERO;
        LocalDate today = LocalDate.now();
        for (FinFlow claim : claims) {
            BigDecimal amount = money(claim.getAmount());
            BigDecimal settledAmount = money(claim.getSettledAmount());
            BigDecimal outstanding = amount.subtract(settledAmount).max(BigDecimal.ZERO);
            total = total.add(amount);
            settled = settled.add(settledAmount);
            if (settledAmount.compareTo(amount) < 0 && claim.getDueDate() != null
                    && LocalDate.parse(claim.getDueDate()).isBefore(today)) {
                overdue = overdue.add(outstanding);
            }
        }
        BigDecimal outstanding = total.subtract(settled).max(BigDecimal.ZERO);
        BigDecimal rate = total.signum() <= 0 ? BigDecimal.ZERO
                : settled.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP).min(BigDecimal.valueOf(100));
        response.setTotalAmount(total);
        response.setSettledAmount(settled);
        response.setOutstandingAmount(outstanding);
        response.setOverdueAmount(overdue);
        response.setProgressRate(rate);
        response.setClaimFlows(claims);
        response.setActualFlows(actualFlows);
        return response;
    }

    /** 空金额统一按 0 处理，避免汇总出现空指针。 */
    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
