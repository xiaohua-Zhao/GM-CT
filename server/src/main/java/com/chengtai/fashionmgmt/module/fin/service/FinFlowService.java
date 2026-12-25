package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeFilter;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.fin.config.FinPaymentProperties;
import com.chengtai.fashionmgmt.module.fin.dto.FinAdjustRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinBatchInvoiceRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowDetailResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinInvoiceRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinLedgerCreateRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinProgressResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinQuickRecordRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinSettleActionRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinSettleOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinSourceOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlowAllocation;
import com.chengtai.fashionmgmt.module.fin.entity.FinInvoice;
import com.chengtai.fashionmgmt.module.fin.entity.FinInvoiceFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowAllocationMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinInvoiceFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinInvoiceMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinPlanMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSourceMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysBankMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** 资金流水业务服务。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinFlowService extends AbstractBaseService<FinFlowMapper, FinFlow> {
    private final FinFlowMapper mapper;
    private final FinFlowAllocationMapper allocationMapper;
    private final FinPlanMapper planMapper;
    private final FinSettleMapper settleMapper;
    private final FinInvoiceMapper invoiceMapper;
    private final FinInvoiceFlowMapper invoiceFlowMapper;
    private final CtStaffMapper staffMapper;
    private final OdOrderMapper orderMapper;
    private final PuOrderMapper purchaseOrderMapper;
    private final SysUnitMapper unitMapper;
    private final SysSupplierMapper supplierMapper;
    private final SysBankMapper bankMapper;
    private final FinSourceMapper sourceMapper;
    private final FinPlanFlowRelationService planFlowRelationService;
    private final CodeGeneratorService codeGeneratorService;
    private final FinCompanyAccountService companyAccountService;
    private final FinPaymentProperties finPaymentProperties;

    /** 通用新增流水：收支类流水必须选择启用的公司内部账户，禁止手工新增账户调度流水。 */
    @Override
    public boolean create(FinFlow entity) {
        validateFlowWrite(entity, null);
        return super.create(entity);
    }

    /** 通用编辑流水：业务生成的流水（调度、报账付款、收付款核销）不可经通用接口修改。 */
    @Override
    public boolean update(FinFlow entity) {
        FinFlow existing = entity == null || entity.getId() == null ? null : mapper.selectById(entity.getId());
        requireEditableFlow(existing, "编辑");
        validateFlowWrite(entity, existing);
        return super.update(entity);
    }

    /** 通用删除流水：业务生成的流水（调度、报账付款、收付款核销）不可经通用接口删除。 */
    @Override
    public boolean delete(Long id) {
        FinFlow existing = id == null ? null : mapper.selectById(id);
        requireEditableFlow(existing, "删除");
        return super.delete(id);
    }

    /**
     * 业务来源流水保护：
     * 账户调度(flow_type=7)、报账付款(REIMBURSE:PAY:*)、收付款核销(SETTLE:*)流水与业务单据强关联，
     * 通用接口直接改/删会导致报账付款流水悬空或应收应付核销、结算单金额不同步，必须走对应业务接口。
     */
    private void requireEditableFlow(FinFlow existing, String action) {
        if (existing == null) return;
        if (BizEnums.FinFlowType.TRANSFER.matches(existing.getFlowType())) {
            throw new BusinessValidationException("账户调度流水不可编辑或删除");
        }
        String key = existing.getBusinessKey();
        if (StringUtils.hasText(key) && (key.startsWith("REIMBURSE:PAY:") || key.startsWith("SETTLE:"))) {
            throw new BusinessValidationException("该流水由报账或收付款核销业务生成，不可" + action + "，请在对应业务单据中处理");
        }
    }

    /** 校验流水写入时内部账户绑定规则。 */
    private void validateFlowWrite(FinFlow entity, FinFlow existing) {
        if (entity == null) return;
        Integer flowType = entity.getFlowType() != null ? entity.getFlowType()
                : (existing == null ? null : existing.getFlowType());
        if (flowType == null) return;
        if (BizEnums.FinFlowType.TRANSFER.matches(flowType)) {
            throw new BusinessValidationException("账户调度流水只能通过资金调度生成");
        }
        Long accountId = entity.getAccountId();
        if (accountId == null && existing != null && flowType.equals(existing.getFlowType())) {
            accountId = existing.getAccountId();
            entity.setAccountId(accountId);
        }
        companyAccountService.validateFlowAccount(flowType, accountId);
        validatePaymentBalance(flowType, accountId, entity, existing);
    }

    /**
     * 付款/费用支出必须校验账户余额，避免绕过快捷记账与结算接口直接写流水把账户付成负数。
     * <p>新增按全额校验；修改时只校验新增支出部分（新金额 - 原金额），换账户则按全额校验。</p>
     */
    private void validatePaymentBalance(Integer flowType, Long accountId, FinFlow entity, FinFlow existing) {
        if (!finPaymentProperties.isPaymentBalanceCheck()) return;
        BigDecimal amount = entity.getAmount();
        if (amount == null) return;
        boolean sameAccount = existing != null && Objects.equals(existing.getAccountId(), accountId);
        BigDecimal additional = amount;
        if (sameAccount) {
            BigDecimal oldAmount = existing.getAmount() == null ? BigDecimal.ZERO : existing.getAmount();
            additional = amount.subtract(oldAmount);
            if (additional.signum() <= 0) return;
        }
        companyAccountService.validateSufficientBalance(flowType, accountId, additional);
    }

    /**
     * 新增应收/应付时选择关联单据：应收查订单、应付查采购单。
     * 关键字同时模糊匹配往来对象编码、往来对象名称、单据号；返回结果带 ledgerNo 标识是否已生成过应收/应付。
     */
    public IPage<FinSourceOption> pageLedgerSources(int flowType, String keyword, long current, long size) {
        long pageNo = current <= 0 ? 1 : current;
        long pageSize = size <= 0 ? 10 : Math.min(size, 100);
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        log.info("[FIN][SOURCE][PAGE][IN] flowType={} keyword={} current={} size={}", flowType, kw, pageNo, pageSize);
        Page<FinSourceOption> page = new Page<>(pageNo, pageSize);
        IPage<FinSourceOption> result = flowType == BizEnums.FinFlowType.PAYABLE.getCode()
                ? sourceMapper.pagePurchaseSources(page, kw)
                : sourceMapper.pageOrderSources(page, kw);
        log.info("[FIN][SOURCE][PAGE][OUT] flowType={} keyword={} total={}", flowType, kw, result.getTotal());
        return result;
    }

    /**
     * 新增应收/应付时选择结算单：应收查客户结算单（1），应付查供应商/委外结算单（2、3）。
     * 仅返回同一往来对象名下未作废的结算单。
     */
    public List<FinSettleOption> listLedgerSettlements(int flowType, Long partnerId, String keyword) {
        List<Integer> settleTypes = flowType == BizEnums.FinFlowType.PAYABLE.getCode()
                ? List.of(2, 3) : List.of(1);
        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        log.info("[FIN][SETTLE_OPTIONS][IN] flowType={} partnerId={} keyword={}", flowType, partnerId, kw);
        List<FinSettleOption> result = sourceMapper.listSettleOptions(settleTypes, partnerId, kw);
        log.info("[FIN][SETTLE_OPTIONS][OUT] flowType={} partnerId={} count={}", flowType, partnerId, result.size());
        return result;
    }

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
        return count != null && count >= 11;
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
        BigDecimal settled = money(target.getSettledAmount());
        BigDecimal total = taxInclusive(target);
        BigDecimal unfinished = total.subtract(settled);
        if (applyAmount.compareTo(unfinished) > 0) throw new BusinessValidationException("核销金额不能超过未结金额 " + unfinished);

        target.setSettledAmount(settled.add(applyAmount));
        target.setSettleStatus(target.getSettledAmount().compareTo(total) >= 0
                ? BizEnums.FinFlowSettleStatus.SETTLED.getCode() : BizEnums.FinFlowSettleStatus.PART.getCode());
        mapper.updateById(target);
        refreshOrderDeposit(target);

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
                BigDecimal paid = money(settle.getPaidAmount()).add(applyAmount);
                settle.setPaidAmount(paid);
                settle.setStatus(paid.compareTo(money(settle.getSettleAmount())) >= 0
                        ? BizEnums.FinSettleStatus.SETTLED.getCode() : BizEnums.FinSettleStatus.PART_PAID.getCode());
                settleMapper.updateById(settle);
            }
        }
        log.info("[FIN][CONFIRM] flowId={} flowNo={} targetFlowId={} applyAmount={}",
                flowId, flow.getFlowNo(), target.getFlowNo(), applyAmount);
        return mapper.selectById(flowId);
    }

    /** 应收收款核销：在应收行上登记收款，生成已审收款流水并回写核销。 */
    @Transactional
    public FinFlow recordReceipt(Long receivableId, FinSettleActionRequest request) {
        log.info("[FIN][RECEIPT][IN] receivableId={} request={}", receivableId, request);
        FinFlow target = requireLedger(receivableId, BizEnums.FinFlowType.RECEIVABLE, "应收");
        FinFlow flow = recordSettle(target, request, BizEnums.FinFlowType.RECEIPT);
        log.info("[FIN][RECEIPT][OUT] receivableId={} flowNo={} amount={} settled={} settleStatus={}",
                receivableId, flow.getFlowNo(), flow.getAmount(), target.getSettledAmount(), target.getSettleStatus());
        return flow;
    }

    /** 应付付款核销：在应付行上登记付款，生成已审付款流水并回写核销。 */
    @Transactional
    public FinFlow recordPayment(Long payableId, FinSettleActionRequest request) {
        log.info("[FIN][PAYMENT][IN] payableId={} request={}", payableId, request);
        FinFlow target = requireLedger(payableId, BizEnums.FinFlowType.PAYABLE, "应付");
        FinFlow flow = recordSettle(target, request, BizEnums.FinFlowType.PAYMENT);
        log.info("[FIN][PAYMENT][OUT] payableId={} flowNo={} amount={} settled={} settleStatus={}",
                payableId, flow.getFlowNo(), flow.getAmount(), target.getSettledAmount(), target.getSettleStatus());
        return flow;
    }

    /**
     * 收付款核销核心逻辑：生成收付款流水并回写应收/应付、收付款计划、结算单。
     * 核销口径为价税合计（amount + taxAmount），超出未结余额不拦截，超出部分在备注标明。
     */
    private FinFlow recordSettle(FinFlow target, FinSettleActionRequest request, BizEnums.FinFlowType actualType) {
        if (request == null || request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new BusinessValidationException("收付款金额必须大于0");
        }
        if (!BizEnums.FinFlowStatus.AUDITED.matches(target.getStatus())) {
            throw new BusinessValidationException("只有已审核的应收/应付可以登记收付款");
        }
        companyAccountService.validateFlowAccount(actualType.getCode(), request.getAccountId());
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        companyAccountService.validateSufficientBalance(actualType.getCode(), request.getAccountId(), amount);
        BigDecimal total = taxInclusive(target);
        BigDecimal settled = money(target.getSettledAmount());
        BigDecimal unfinished = total.subtract(settled).max(BigDecimal.ZERO);
        String bizDate = StringUtils.hasText(request.getBizDate()) ? request.getBizDate().trim() : LocalDate.now().toString();
        int payMethod = request.getPayMethod() == null ? 1 : request.getPayMethod();

        FinFlow actual = new FinFlow();
        actual.setDeptId(target.getDeptId());
        actual.setFlowNo(codeGeneratorService.generate("FIN_FLOW").getPreviewCode());
        actual.setBusinessKey("SETTLE:" + actualType.getCode() + ":" + target.getId() + ":" + actual.getFlowNo());
        actual.setFlowType(actualType.getCode());
        actual.setFlowCategory(0);
        actual.setPartnerType(target.getPartnerType());
        actual.setPartnerId(target.getPartnerId());
        actual.setPartnerName(target.getPartnerName());
        actual.setSourceType(target.getSourceType());
        actual.setSourceId(target.getSourceId());
        actual.setSourceNo(target.getSourceNo());
        actual.setBizDate(bizDate);
        actual.setDueDate(bizDate);
        actual.setAmount(amount);
        actual.setTaxRate(BigDecimal.ZERO);
        actual.setTaxAmount(BigDecimal.ZERO);
        actual.setSettledAmount(amount);
        actual.setSettleStatus(BizEnums.FinFlowSettleStatus.SETTLED.getCode());
        actual.setSourceFlowId(target.getId());
        actual.setFinSettleId(target.getFinSettleId());
        actual.setFinPlanId(request.getFinPlanId());
        actual.setAccountId(request.getAccountId());
        actual.setPayMethod(payMethod);
        actual.setOperatorId(currentUserId());
        actual.setSalesmanId(target.getSalesmanId());
        actual.setSalesmanName(target.getSalesmanName());
        actual.setInvoicedAmount(BigDecimal.ZERO);
        actual.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        String baseRemark = BizEnums.FinFlowType.RECEIPT.equals(actualType) ? "应收收款核销" : "应付付款核销";
        String remark = StringUtils.hasText(request.getRemark()) ? baseRemark + "：" + request.getRemark().trim() : baseRemark;
        if (amount.compareTo(unfinished) > 0) {
            remark = remark + "；超出未结余额 " + unfinished.stripTrailingZeros().toPlainString()
                    + "，超出部分记为" + (BizEnums.FinFlowType.RECEIPT.equals(actualType) ? "预收款" : "预付款");
        }
        actual.setRemark(truncate(remark, 200));
        actual.setCompanyId(target.getCompanyId() != null && target.getCompanyId() > 0
                ? target.getCompanyId() : com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        Integer columns = mapper.countLedgerColumns();
        mapper.insertLedgerFlow(actual, columns != null && columns >= 11);
        FinFlow saved = mapper.findByBusinessKey(actual.getBusinessKey());
        if (saved == null) saved = actual;

        BigDecimal newSettled = settled.add(amount);
        target.setSettledAmount(newSettled);
        target.setSettleStatus(newSettled.compareTo(total) >= 0
                ? BizEnums.FinFlowSettleStatus.SETTLED.getCode() : BizEnums.FinFlowSettleStatus.PART.getCode());
        mapper.updateById(target);
        refreshOrderDeposit(target);

        if (request.getFinPlanId() != null) {
            FinPlan plan = planMapper.selectById(request.getFinPlanId());
            if (plan != null) {
                plan.setPaidAmount(money(plan.getPaidAmount()).add(amount));
                plan.setPaidDate(bizDate);
                plan.setStatus(plan.getPaidAmount().compareTo(money(plan.getPlanAmount())) >= 0
                        ? BizEnums.FinPlanStatus.SETTLED.getCode() : BizEnums.FinPlanStatus.PART.getCode());
                planMapper.updateById(plan);
            }
        }
        if (target.getFinSettleId() != null) {
            FinSettle settle = settleMapper.selectById(target.getFinSettleId());
            if (settle != null) {
                BigDecimal paid = money(settle.getPaidAmount()).add(amount);
                settle.setPaidAmount(paid);
                settle.setStatus(paid.compareTo(money(settle.getSettleAmount())) >= 0
                        ? BizEnums.FinSettleStatus.SETTLED.getCode() : BizEnums.FinSettleStatus.PART_PAID.getCode());
                settleMapper.updateById(settle);
            }
        }
        log.info("[FIN][SETTLE][OUT] type={} targetId={} flowNo={} amount={} settled={} settleStatus={}",
                actualType.getLabel(), target.getId(), saved.getFlowNo(), amount, newSettled, target.getSettleStatus());
        return saved.getId() == null ? saved : mapper.selectById(saved.getId());
    }

    /**
     * 财务应收收款后，按订单下全部已审核应收的已收金额（含税）合计回填订单“已收定金”。
     * 只处理来源为销售订单的应收流水，应付/采购及其他来源直接跳过。
     */
    private void refreshOrderDeposit(FinFlow target) {
        if (target == null || !BizEnums.FinFlowType.RECEIVABLE.matches(target.getFlowType())) return;
        if (!Objects.equals(target.getSourceType(), 1) || target.getSourceId() == null) return;
        Long orderId = target.getSourceId();
        BigDecimal received = money(mapper.sumOrderReceivableSettled(orderId));
        int affected = orderMapper.updateDepositAmount(orderId, received);
        log.info("[FIN][ORDER_DEPOSIT][SYNC] orderId={} received={} affected={}", orderId, received, affected);
    }

    /**
     * 应收应付金额调整：按价税合计差额调整，未税金额与税额按原税率反算，保持总额精确。
     */
    @Transactional
    public FinFlow adjust(Long flowId, FinAdjustRequest request) {
        log.info("[FIN][ADJUST][IN] flowId={} request={}", flowId, request);
        FinFlow flow = requireLedger(flowId, null, "应收应付");
        if (!BizEnums.FinFlowStatus.AUDITED.matches(flow.getStatus())) {
            throw new BusinessValidationException("只有已审核的应收应付可以调整金额");
        }
        if (request == null || request.getAdjustAmount() == null || request.getAdjustAmount().signum() == 0) {
            throw new BusinessValidationException("调整金额不能为0");
        }
        BigDecimal oldTotal = taxInclusive(flow);
        BigDecimal newTotal = oldTotal.add(request.getAdjustAmount()).setScale(2, RoundingMode.HALF_UP);
        if (newTotal.signum() <= 0) throw new BusinessValidationException("调整后金额必须大于0");
        BigDecimal rate = flow.getTaxRate() == null ? BigDecimal.ZERO : flow.getTaxRate();
        BigDecimal newAmount = rate.signum() > 0
                ? newTotal.divide(BigDecimal.ONE.add(rate), 2, RoundingMode.HALF_UP)
                : newTotal;
        BigDecimal newTax = newTotal.subtract(newAmount);
        flow.setAmount(newAmount);
        flow.setTaxAmount(newTax);
        BigDecimal settled = money(flow.getSettledAmount());
        flow.setSettleStatus(settled.compareTo(newTotal) >= 0
                ? BizEnums.FinFlowSettleStatus.SETTLED.getCode()
                : (settled.signum() > 0 ? BizEnums.FinFlowSettleStatus.PART.getCode() : BizEnums.FinFlowSettleStatus.UNSETTLED.getCode()));
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        String note = "调整" + (request.getAdjustAmount().signum() > 0 ? "+" : "")
                + request.getAdjustAmount().stripTrailingZeros().toPlainString()
                + (StringUtils.hasText(reason) ? "：" + reason : "");
        flow.setRemark(truncate((flow.getRemark() == null || flow.getRemark().isEmpty() ? "" : flow.getRemark() + "；") + note, 200));
        mapper.updateById(flow);
        log.info("[FIN][ADJUST][OUT] flowId={} oldTotal={} newTotal={} amount={} tax={} settleStatus={}",
                flowId, oldTotal, newTotal, newAmount, newTax, flow.getSettleStatus());
        return mapper.selectById(flowId);
    }

    /**
     * 应收应付开票：登记发票并回写已开票金额（价税合计），发票号重复直接拦截。
     */
    @Transactional
    public FinFlow issueInvoice(Long flowId, FinInvoiceRequest request) {
        log.info("[FIN][INVOICE][IN] flowId={} request={}", flowId, request);
        FinFlow flow = requireLedger(flowId, null, "应收应付");
        boolean receivable = BizEnums.FinFlowType.RECEIVABLE.matches(flow.getFlowType());
        boolean payable = BizEnums.FinFlowType.PAYABLE.matches(flow.getFlowType());
        if (!receivable && !payable) throw new BusinessValidationException("只有应收或应付可以开票");
        if (request == null || !StringUtils.hasText(request.getInvoiceNo())) {
            throw new BusinessValidationException("请填写发票号码");
        }
        String invoiceNo = request.getInvoiceNo().trim();
        Integer exists = invoiceMapper.countByInvoiceNo(invoiceNo, null);
        if (exists != null && exists > 0) throw new BusinessValidationException("发票号码已存在：" + invoiceNo);

        BigDecimal total = taxInclusive(flow);
        BigDecimal invoiced = money(flow.getInvoicedAmount());
        BigDecimal remain = total.subtract(invoiced).max(BigDecimal.ZERO);
        BigDecimal amount = request.getAmount() == null ? remain : request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) throw new BusinessValidationException("开票金额必须大于0");
        BigDecimal rate = flow.getTaxRate() == null ? BigDecimal.ZERO : flow.getTaxRate();
        BigDecimal netAmount = rate.signum() > 0 ? amount.divide(BigDecimal.ONE.add(rate), 2, RoundingMode.HALF_UP) : amount;
        BigDecimal tax = amount.subtract(netAmount);
        String invoiceDate = StringUtils.hasText(request.getInvoiceDate())
                ? request.getInvoiceDate().trim() : LocalDate.now().toString();

        FinInvoice invoice = new FinInvoice();
        invoice.setDeptId(flow.getDeptId());
        invoice.setInvoiceNo(invoiceNo);
        invoice.setInvoiceType(receivable ? 1 : 2);
        invoice.setInvoiceKind(request.getInvoiceKind() == null ? 1 : request.getInvoiceKind());
        invoice.setInvoiceTitle(flow.getPartnerName() == null ? "未知往来单位" : flow.getPartnerName());
        invoice.setPartnerType(flow.getPartnerType());
        invoice.setPartnerId(flow.getPartnerId());
        invoice.setPartnerName(flow.getPartnerName());
        if (receivable) {
            invoice.setOrderId(flow.getSourceId());
            invoice.setOrderNo(flow.getSourceNo());
        } else {
            invoice.setPoId(flow.getSourceId());
            invoice.setPoNo(flow.getSourceNo());
        }
        invoice.setFinSettleId(flow.getFinSettleId());
        invoice.setFinFlowId(flow.getId());
        invoice.setAmount(netAmount);
        invoice.setTaxRate(rate);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(amount);
        invoice.setInvoiceDate(invoiceDate);
        invoice.setStatus(BizEnums.FinInvoiceStatus.ISSUED.getCode());
        invoice.setRemark(request.getRemark());
        invoice.setCompanyId(flow.getCompanyId() != null && flow.getCompanyId() > 0
                ? flow.getCompanyId() : com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        invoiceMapper.insertBusiness(invoice, currentUserId());

        flow.setInvoicedAmount(invoiced.add(amount));
        flow.setInvoiceNo(invoiceNo);
        mapper.updateById(flow);
        log.info("[FIN][INVOICE][OUT] flowId={} invoiceNo={} totalAmount={} netAmount={} tax={} invoicedAmount={}",
                flowId, invoiceNo, amount, netAmount, tax, flow.getInvoicedAmount());
        return mapper.selectById(flowId);
    }

    /**
     * 应收/应付多行合并开票：勾选同一往来单位的多条应收或应付，生成一张发票，
     * 按所选顺序把开票金额分摊回写到各条流水的已开票金额，并记录发票-流水关联。
     */
    @Transactional
    public FinInvoice issueBatchInvoice(FinBatchInvoiceRequest request) {
        log.info("[FIN][BATCH_INVOICE][IN] request={}", request);
        if (request == null || request.getFlowIds() == null || request.getFlowIds().isEmpty()) {
            throw new BusinessValidationException("请先勾选需要开票的应收或应付记录");
        }
        if (!StringUtils.hasText(request.getInvoiceNo())) throw new BusinessValidationException("请填写发票号码");
        String invoiceNo = request.getInvoiceNo().trim();
        Integer exists = invoiceMapper.countByInvoiceNo(invoiceNo, null);
        if (exists != null && exists > 0) throw new BusinessValidationException("发票号码已存在：" + invoiceNo);

        // 去重并保持勾选顺序
        List<Long> flowIds = new ArrayList<>();
        for (Long id : request.getFlowIds()) {
            if (id != null && !flowIds.contains(id)) flowIds.add(id);
        }
        if (flowIds.isEmpty()) throw new BusinessValidationException("请先勾选需要开票的应收或应付记录");

        // 第一遍：校验流水类型、往来单位、税率一致
        List<FinFlow> flows = new ArrayList<>();
        FinFlow first = null;
        for (Long flowId : flowIds) {
            FinFlow flow = requireLedger(flowId, null, "应收应付");
            if (first == null) {
                first = flow;
            } else {
                boolean receivable = BizEnums.FinFlowType.RECEIVABLE.matches(flow.getFlowType());
                boolean firstReceivable = BizEnums.FinFlowType.RECEIVABLE.matches(first.getFlowType());
                if (receivable != firstReceivable) throw new BusinessValidationException("应收和应付不能合并开票");
                if (!Objects.equals(flow.getPartnerType(), first.getPartnerType())
                        || !Objects.equals(flow.getPartnerId(), first.getPartnerId())) {
                    throw new BusinessValidationException("所选单据往来单位不一致，不能合并开票");
                }
                BigDecimal rate = flow.getTaxRate() == null ? BigDecimal.ZERO : flow.getTaxRate();
                BigDecimal firstRate = first.getTaxRate() == null ? BigDecimal.ZERO : first.getTaxRate();
                if (rate.compareTo(firstRate) != 0) throw new BusinessValidationException("所选单据税率不一致，不能合并开票");
            }
            flows.add(flow);
        }
        // 第二遍：校验每条流水都有剩余可开票金额，并汇总剩余合计
        List<BigDecimal> remains = new ArrayList<>();
        BigDecimal totalRemain = BigDecimal.ZERO;
        for (FinFlow flow : flows) {
            BigDecimal remain = taxInclusive(flow).subtract(money(flow.getInvoicedAmount())).max(BigDecimal.ZERO);
            if (remain.signum() <= 0) {
                throw new BusinessValidationException("单据【" + flow.getFlowNo() + "】已开票完成，不能重复开票");
            }
            remains.add(remain);
            totalRemain = totalRemain.add(remain);
        }

        BigDecimal amount = request.getAmount() == null
                ? totalRemain
                : request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) throw new BusinessValidationException("开票金额必须大于0");
        if (amount.compareTo(totalRemain) > 0) {
            throw new BusinessValidationException("开票金额不能超过所选单据剩余可开票金额合计 " + totalRemain.toPlainString());
        }

        boolean receivable = BizEnums.FinFlowType.RECEIVABLE.matches(first.getFlowType());
        BigDecimal rate = first.getTaxRate() == null ? BigDecimal.ZERO : first.getTaxRate();
        BigDecimal netAmount = rate.signum() > 0 ? amount.divide(BigDecimal.ONE.add(rate), 2, RoundingMode.HALF_UP) : amount;
        BigDecimal tax = amount.subtract(netAmount);
        String invoiceDate = StringUtils.hasText(request.getInvoiceDate())
                ? request.getInvoiceDate().trim() : LocalDate.now().toString();

        // 多行来源一致时才回填订单/采购单/结算单，否则只通过关联表建立关系
        final FinFlow head = first;
        boolean sameSource = flows.stream().allMatch(f -> Objects.equals(f.getSourceId(), head.getSourceId())
                && Objects.equals(f.getSourceNo(), head.getSourceNo()));
        boolean sameSettle = flows.stream().allMatch(f -> Objects.equals(f.getFinSettleId(), head.getFinSettleId()));

        FinInvoice invoice = new FinInvoice();
        invoice.setDeptId(first.getDeptId());
        invoice.setInvoiceNo(invoiceNo);
        invoice.setInvoiceType(receivable ? 1 : 2);
        invoice.setInvoiceKind(request.getInvoiceKind() == null ? 1 : request.getInvoiceKind());
        invoice.setInvoiceTitle(first.getPartnerName() == null ? "未知往来单位" : first.getPartnerName());
        invoice.setPartnerType(first.getPartnerType());
        invoice.setPartnerId(first.getPartnerId());
        invoice.setPartnerName(first.getPartnerName());
        if (sameSource) {
            if (receivable) {
                invoice.setOrderId(first.getSourceId());
                invoice.setOrderNo(first.getSourceNo());
            } else {
                invoice.setPoId(first.getSourceId());
                invoice.setPoNo(first.getSourceNo());
            }
        }
        if (sameSettle) invoice.setFinSettleId(first.getFinSettleId());
        invoice.setFinFlowId(first.getId());
        invoice.setAmount(netAmount);
        invoice.setTaxRate(rate);
        invoice.setTaxAmount(tax);
        invoice.setTotalAmount(amount);
        invoice.setInvoiceDate(invoiceDate);
        invoice.setStatus(BizEnums.FinInvoiceStatus.ISSUED.getCode());
        invoice.setRemark(request.getRemark());
        invoice.setCompanyId(first.getCompanyId() != null && first.getCompanyId() > 0
                ? first.getCompanyId() : com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        invoiceMapper.insertBusiness(invoice, currentUserId());

        // 按勾选顺序分摊开票金额，每行最多分摊到剩余可开票金额
        BigDecimal left = amount;
        for (int i = 0; i < flows.size() && left.signum() > 0; i++) {
            FinFlow flow = flows.get(i);
            BigDecimal remain = remains.get(i);
            BigDecimal allocated = left.min(remain);
            if (allocated.signum() <= 0) continue;
            FinInvoiceFlow relation = new FinInvoiceFlow();
            relation.setInvoiceId(invoice.getId());
            relation.setFinFlowId(flow.getId());
            relation.setAmount(allocated);
            relation.setIsDel(0);
            relation.setCreatedBy(currentUserId());
            invoiceFlowMapper.insert(relation);

            flow.setInvoicedAmount(money(flow.getInvoicedAmount()).add(allocated));
            flow.setInvoiceNo(invoiceNo);
            mapper.updateById(flow);
            left = left.subtract(allocated);
        }
        log.info("[FIN][BATCH_INVOICE][OUT] invoiceId={} invoiceNo={} totalAmount={} flowCount={}",
                invoice.getId(), invoiceNo, amount, flows.size());
        return invoice;
    }

    /** 应收应付明细：本单信息 + 收付款核销记录 + 发票记录。 */
    public FinFlowDetailResponse detail(Long flowId) {
        log.info("[FIN][DETAIL][IN] flowId={}", flowId);
        FinFlow flow = flowId == null ? null : mapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException("应收应付流水不存在");
        // selectById 不带 SQL 计算列，这里补齐含税合计与含税余额供前端明细展示
        BigDecimal total = taxInclusive(flow);
        flow.setTaxInclusive(total);
        flow.setBalance(total.subtract(money(flow.getSettledAmount())).max(BigDecimal.ZERO));
        FinFlowDetailResponse response = new FinFlowDetailResponse();
        response.setFlow(flow);
        response.setAccountName(companyAccountService.accountName(flow.getAccountId()));
        response.setReceipts(flow.getFlowType() != null
                && (flow.getFlowType() == BizEnums.FinFlowType.RECEIVABLE.getCode()
                || flow.getFlowType() == BizEnums.FinFlowType.PAYABLE.getCode())
                ? mapper.listActualFlowsBySourceFlowId(flowId,
                        flow.getFlowType() == BizEnums.FinFlowType.RECEIVABLE.getCode()
                                ? BizEnums.FinFlowType.RECEIPT.getCode() : BizEnums.FinFlowType.PAYMENT.getCode())
                : new ArrayList<>());
        // 发票记录：本单直接关联 + 合并开票通过关联表分摊到本单的发票
        List<FinInvoiceFlow> relations = invoiceFlowMapper.selectList(new QueryWrapper<FinInvoiceFlow>()
                .eq("fin_flow_id", flowId).eq("is_del", 0));
        List<Long> relatedInvoiceIds = new ArrayList<>();
        java.util.Map<Long, BigDecimal> allocatedByInvoice = new java.util.HashMap<>();
        for (FinInvoiceFlow relation : relations) {
            relatedInvoiceIds.add(relation.getInvoiceId());
            allocatedByInvoice.merge(relation.getInvoiceId(), money(relation.getAmount()), BigDecimal::add);
        }
        QueryWrapper<FinInvoice> invoiceQuery = new QueryWrapper<FinInvoice>().eq("is_del", 0);
        if (relatedInvoiceIds.isEmpty()) {
            invoiceQuery.eq("fin_flow_id", flowId);
        } else {
            invoiceQuery.and(w -> w.eq("fin_flow_id", flowId).or().in("fin_invoice_id", relatedInvoiceIds));
        }
        List<FinInvoice> invoices = invoiceMapper.selectList(invoiceQuery.orderByDesc("fin_invoice_id"));
        for (FinInvoice invoice : invoices) {
            if (allocatedByInvoice.containsKey(invoice.getId())) {
                invoice.setAllocatedAmount(allocatedByInvoice.get(invoice.getId()));
            }
        }
        response.setInvoices(invoices);
        // 应收/应付补充关联的收付款计划与结算单号
        boolean ledger = flow.getFlowType() != null
                && (flow.getFlowType() == BizEnums.FinFlowType.RECEIVABLE.getCode()
                || flow.getFlowType() == BizEnums.FinFlowType.PAYABLE.getCode());
        if (ledger) {
            response.setPlans(planFlowRelationService.listByFlowId(flowId));
            if (flow.getFinSettleId() != null) {
                FinSettle settle = settleMapper.selectById(flow.getFinSettleId());
                response.setSettleNo(settle == null ? null : settle.getSettleNo());
            }
        }
        log.info("[FIN][DETAIL][OUT] flowId={} receipts={} invoices={} plans={} settleNo={}",
                flowId, response.getReceipts().size(), response.getInvoices().size(),
                response.getPlans() == null ? 0 : response.getPlans().size(), response.getSettleNo());
        return response;
    }

    /**
     * 收付款流水统一登记：收款/付款/费用/其他收入。
     * 收款/付款支持一笔金额同时核销多张应收/应付单据（allocations），未分配部分自动作为预收款/预付款。
     * 兼容旧调用：只传 sourceFlowId 时按单张单据核销，金额超过未结余额的部分作为预收/预付款。
     */
    @Transactional
    public FinFlow quickRecord(FinQuickRecordRequest request) {
        log.info("[FIN][QUICK][IN] request={}", request);
        if (request == null || request.getFlowType() == null) throw new BusinessValidationException("请选择流水类型");
        int flowType = request.getFlowType();
        boolean receipt = flowType == BizEnums.FinFlowType.RECEIPT.getCode();
        boolean payment = flowType == BizEnums.FinFlowType.PAYMENT.getCode();
        boolean receiptOrPayment = receipt || payment;
        if (!receiptOrPayment && flowType != BizEnums.FinFlowType.EXPENSE.getCode()
                && flowType != BizEnums.FinFlowType.OTHER_INCOME.getCode()) {
            throw new BusinessValidationException("只能登记收款、付款、费用支出或其他收入");
        }
        if (request.getAmount() == null || request.getAmount().signum() <= 0) {
            throw new BusinessValidationException("金额必须大于0");
        }
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) throw new BusinessValidationException("金额必须大于0");
        String bizDate = StringUtils.hasText(request.getBizDate()) ? request.getBizDate().trim() : LocalDate.now().toString();
        try {
            LocalDate.parse(bizDate);
        } catch (Exception e) {
            throw new BusinessValidationException("业务日期格式应为 yyyy-MM-dd");
        }
        companyAccountService.validateFlowAccount(flowType, request.getAccountId());
        companyAccountService.validateSufficientBalance(flowType, request.getAccountId(), amount);

        // 1. 整理并校验核销分摊明细
        List<QuickAllocation> allocationPlans = new ArrayList<>();
        String partnerLabel = receipt ? "应收" : "应付";
        if (receiptOrPayment) {
            BizEnums.FinFlowType expectedType = receipt ? BizEnums.FinFlowType.RECEIVABLE : BizEnums.FinFlowType.PAYABLE;
            Set<Long> seenTargetIds = new HashSet<>();
            BigDecimal totalAllocated = BigDecimal.ZERO;
            List<FinQuickRecordRequest.Allocation> requested = request.getAllocations();
            boolean hasExplicitAllocations = requested != null && !requested.isEmpty();
            if (hasExplicitAllocations) {
                for (FinQuickRecordRequest.Allocation item : requested) {
                    if (item == null || item.getSourceFlowId() == null) {
                        throw new BusinessValidationException("核销单据不能为空");
                    }
                    if (item.getAmount() == null || item.getAmount().signum() <= 0) continue;
                    BigDecimal allocAmount = item.getAmount().setScale(2, RoundingMode.HALF_UP);
                    if (!seenTargetIds.add(item.getSourceFlowId())) {
                        throw new BusinessValidationException("同一张单据不能重复核销");
                    }
                    FinFlow target = requireLedger(item.getSourceFlowId(), expectedType, partnerLabel);
                    validateQuickTarget(target, request, partnerLabel);
                    BigDecimal unfinished = taxInclusive(target).subtract(money(target.getSettledAmount())).max(BigDecimal.ZERO);
                    if (allocAmount.compareTo(unfinished) > 0) {
                        throw new BusinessValidationException("单据 " + target.getFlowNo() + " 本次核销金额不能超过未结余额 " + unfinished.toPlainString());
                    }
                    totalAllocated = totalAllocated.add(allocAmount);
                    allocationPlans.add(new QuickAllocation(target, allocAmount));
                }
            } else if (request.getSourceFlowId() != null) {
                FinFlow target = requireLedger(request.getSourceFlowId(), expectedType, partnerLabel);
                validateQuickTarget(target, request, partnerLabel);
                BigDecimal unfinished = taxInclusive(target).subtract(money(target.getSettledAmount())).max(BigDecimal.ZERO);
                if (unfinished.signum() <= 0) {
                    throw new BusinessValidationException("单据 " + target.getFlowNo() + " 已结清，不能再核销");
                }
                BigDecimal allocAmount = amount.min(unfinished).setScale(2, RoundingMode.HALF_UP);
                if (allocAmount.signum() > 0) {
                    totalAllocated = totalAllocated.add(allocAmount);
                    allocationPlans.add(new QuickAllocation(target, allocAmount));
                }
            }
            if (totalAllocated.compareTo(amount) > 0) {
                throw new BusinessValidationException("核销金额合计 " + totalAllocated.toPlainString()
                        + " 不能超过本次" + (receipt ? "收款" : "付款") + "金额 " + amount.toPlainString());
            }
        }

        BigDecimal totalAllocated = allocationPlans.stream()
                .map(QuickAllocation::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        FinFlow firstTarget = allocationPlans.isEmpty() ? null : allocationPlans.get(0).target();

        // 2. 写入收付款流水主记录（一笔收付款只生成一条流水）
        FinFlow flow = new FinFlow();
        flow.setDeptId(request.getDeptId() != null ? request.getDeptId() : currentDeptId());
        flow.setFlowNo(codeGeneratorService.generate("FIN_FLOW").getPreviewCode());
        flow.setBusinessKey((totalAllocated.signum() > 0 && firstTarget != null
                ? "SETTLE:" + flowType + ":" + firstTarget.getId() + ":"
                : "QUICK:" + flowType + ":") + flow.getFlowNo());
        flow.setFlowType(flowType);
        flow.setFlowCategory(0);
        Integer partnerType = request.getPartnerType();
        if (partnerType == null && firstTarget != null) partnerType = firstTarget.getPartnerType();
        if (partnerType == null) partnerType = 4;
        Long partnerId = request.getPartnerId();
        if (partnerId == null && firstTarget != null) partnerId = firstTarget.getPartnerId();
        String partnerName = StringUtils.hasText(request.getPartnerName()) ? request.getPartnerName().trim()
                : (firstTarget == null ? null : firstTarget.getPartnerName());
        if (!StringUtils.hasText(partnerName)) {
            partnerName = StringUtils.hasText(request.getCategoryName()) ? request.getCategoryName().trim() : "其他";
        }
        flow.setPartnerType(partnerType);
        // t_fin_flow.partner_id 为 NOT NULL，费用等无具体往来对象时用 0 占位
        flow.setPartnerId(partnerId == null ? 0L : partnerId);
        flow.setPartnerName(truncate(partnerName, 80));
        flow.setContactName(truncate(request.getContactName(), 30));
        flow.setContactPhone(truncate(request.getContactPhone(), 20));
        if (firstTarget != null) {
            flow.setSourceType(firstTarget.getSourceType() == null ? 6 : firstTarget.getSourceType());
            flow.setSourceId(firstTarget.getSourceId());
            String sourceNo = firstTarget.getSourceNo();
            if (allocationPlans.size() > 1) {
                sourceNo = StringUtils.hasText(sourceNo)
                        ? sourceNo + " 等" + allocationPlans.size() + "张"
                        : "核销" + allocationPlans.size() + "张";
            }
            flow.setSourceNo(truncate(sourceNo, 30));
            flow.setSourceFlowId(firstTarget.getId());
            boolean sameSettle = allocationPlans.stream().allMatch(p -> Objects.equals(p.target().getFinSettleId(), firstTarget.getFinSettleId()));
            if (sameSettle) flow.setFinSettleId(firstTarget.getFinSettleId());
        } else {
            flow.setSourceType(6); // 手工新增
        }
        flow.setBizDate(bizDate);
        flow.setDueDate(bizDate);
        flow.setAmount(amount);
        flow.setTaxRate(BigDecimal.ZERO);
        flow.setTaxAmount(BigDecimal.ZERO);
        flow.setSettledAmount(totalAllocated.setScale(2, RoundingMode.HALF_UP));
        if (totalAllocated.signum() <= 0) {
            flow.setSettleStatus(BizEnums.FinFlowSettleStatus.UNSETTLED.getCode());
        } else if (totalAllocated.compareTo(amount) >= 0) {
            flow.setSettleStatus(BizEnums.FinFlowSettleStatus.SETTLED.getCode());
        } else {
            flow.setSettleStatus(BizEnums.FinFlowSettleStatus.PART.getCode());
        }
        flow.setAccountId(request.getAccountId());
        flow.setPayMethod(request.getPayMethod() == null ? 1 : request.getPayMethod());
        flow.setInvoiceNo(truncate(request.getInvoiceNo() == null ? null : request.getInvoiceNo().trim(), 40));
        flow.setOperatorId(currentUserId());
        flow.setInvoicedAmount(BigDecimal.ZERO);
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        String categoryName = StringUtils.hasText(request.getCategoryName()) ? request.getCategoryName().trim() : null;
        String description = StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : categoryName;
        flow.setDescription(truncate(description, 200));
        String remark = StringUtils.hasText(request.getRemark()) ? request.getRemark().trim() : null;
        if (receiptOrPayment) {
            String prepayLabel = receipt ? "预收款" : "预付款";
            if (totalAllocated.signum() <= 0) {
                remark = appendRemark(remark, "本次不核销" + partnerLabel + "单据，作为" + prepayLabel + "处理");
            } else if (totalAllocated.compareTo(amount) < 0) {
                BigDecimal unallocated = amount.subtract(totalAllocated).setScale(2, RoundingMode.HALF_UP);
                remark = appendRemark(remark, "未分配金额 " + unallocated.toPlainString() + " 作为" + prepayLabel + "处理");
            }
        }
        flow.setRemark(truncate(remark, 200));
        if (firstTarget != null) {
            Long targetCompanyId = firstTarget.getCompanyId();
            if (targetCompanyId == null || targetCompanyId <= 0) {
                throw new BusinessValidationException("被核销的单据未归属公司，无法登记收付款");
            }
            for (QuickAllocation plan : allocationPlans) {
                if (!Objects.equals(targetCompanyId, plan.target().getCompanyId())) {
                    throw new BusinessValidationException("所选核销单据必须属于同一公司，请切换公司后分别处理");
                }
            }
            flow.setCompanyId(targetCompanyId);
        }
        if (flow.getCompanyId() == null || flow.getCompanyId() <= 0) {
            flow.setCompanyId(com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        }
        Integer columns = mapper.countLedgerColumns();
        boolean withLedgerFields = columns != null && columns >= 11;
        mapper.insertLedgerFlow(flow, withLedgerFields);
        FinFlow saved = mapper.findByBusinessKey(flow.getBusinessKey());
        if (saved == null) saved = flow;
        if (saved.getId() == null) throw new BusinessValidationException("登记资金流水失败");

        // 3. 回写各张应收/应付单据核销金额，并记录分摊明细
        for (QuickAllocation plan : allocationPlans) {
            applyQuickAllocation(saved.getId(), plan.target(), plan.amount());
        }
        log.info("[FIN][QUICK][OUT] flowNo={} flowType={} amount={} settled={} allocationCount={}",
                saved.getFlowNo(), flowType, amount, totalAllocated, allocationPlans.size());
        return mapper.selectById(saved.getId());
    }

    /** 校验被核销单据：已审核、与本次往来对象一致。 */
    private void validateQuickTarget(FinFlow target, FinQuickRecordRequest request, String label) {
        if (!BizEnums.FinFlowStatus.AUDITED.matches(target.getStatus())) {
            throw new BusinessValidationException("只有已审核的" + label + "单据可以核销");
        }
        if (request.getPartnerId() != null && target.getPartnerId() != null
                && !Objects.equals(request.getPartnerId(), target.getPartnerId())) {
            throw new BusinessValidationException("核销单据与当前往来对象不一致");
        }
    }

    /** 记录一张应收/应付单据的核销分摊并回写单据余额、订单定金、结算单已付金额。 */
    private void applyQuickAllocation(Long actualFlowId, FinFlow target, BigDecimal allocAmount) {
        FinFlowAllocation relation = new FinFlowAllocation();
        relation.setActualFlowId(actualFlowId);
        relation.setTargetFlowId(target.getId());
        relation.setAmount(allocAmount.setScale(2, RoundingMode.HALF_UP));
        relation.setIsDel(0);
        relation.setCreatedBy(currentUserId());
        allocationMapper.insert(relation);

        BigDecimal total = taxInclusive(target);
        BigDecimal newSettled = money(target.getSettledAmount()).add(allocAmount).setScale(2, RoundingMode.HALF_UP);
        target.setSettledAmount(newSettled);
        target.setSettleStatus(newSettled.compareTo(total) >= 0
                ? BizEnums.FinFlowSettleStatus.SETTLED.getCode() : BizEnums.FinFlowSettleStatus.PART.getCode());
        mapper.updateById(target);
        refreshOrderDeposit(target);

        if (target.getFinSettleId() != null) {
            FinSettle settle = settleMapper.selectById(target.getFinSettleId());
            if (settle != null) {
                BigDecimal paid = money(settle.getPaidAmount()).add(allocAmount);
                settle.setPaidAmount(paid);
                settle.setStatus(paid.compareTo(money(settle.getSettleAmount())) >= 0
                        ? BizEnums.FinSettleStatus.SETTLED.getCode() : BizEnums.FinSettleStatus.PART_PAID.getCode());
                settleMapper.updateById(settle);
            }
        }
    }

    /** 拼接备注，空备注时直接返回追加内容。 */
    private String appendRemark(String remark, String extra) {
        if (!StringUtils.hasText(extra)) return remark;
        return StringUtils.hasText(remark) ? remark + "；" + extra : extra;
    }

    /** 快捷登记的核销计划：目标应收/应付单据 + 本次核销金额。 */
    private record QuickAllocation(FinFlow target, BigDecimal amount) {
    }

    /**
     * 手工新增应收/应付：应收必须关联订单，应付必须关联采购单。
     * 往来对象、联系人、联系方式、银行账户、金额、税率、业务员、账期均从关联单据及往来档案带出；
     * 同一订单/采购单只允许一条有效应收/应付，重复新增直接拦截。
     */
    @Transactional
    public FinFlow createLedger(BizEnums.FinFlowType ledgerType, FinLedgerCreateRequest request) {
        log.info("[FIN][LEDGER][CREATE][IN] type={} request={}", ledgerType, request);
        if (ledgerType == null || (!BizEnums.FinFlowType.RECEIVABLE.equals(ledgerType)
                && !BizEnums.FinFlowType.PAYABLE.equals(ledgerType))) {
            throw new BusinessValidationException("只能新增应收或应付");
        }
        boolean receivable = BizEnums.FinFlowType.RECEIVABLE.equals(ledgerType);
        if (request == null || request.getSourceId() == null) {
            throw new BusinessValidationException(receivable ? "请选择关联订单" : "请选择关联采购单");
        }

        // 关联单据与往来档案
        Long partnerId;
        String partnerName;
        String sourceNo;
        int sourceType;
        int defaultCategory;
        BigDecimal defaultAmount;
        BigDecimal defaultTaxRate;
        Long salesmanId;
        Integer archiveCreditDays;
        String archiveContact;
        String archivePhone;
        if (receivable) {
            OdOrder order = orderMapper.selectOne(new QueryWrapper<OdOrder>()
                    .eq("order_id", request.getSourceId()).eq("is_del", 0).last("LIMIT 1"));
            if (order == null) throw new BusinessValidationException("关联订单不存在或已删除");
            SysUnit unit = order.getUnitId() == null ? null : unitMapper.selectOne(new QueryWrapper<SysUnit>()
                    .eq("unit_id", order.getUnitId()).eq("is_del", 0).last("LIMIT 1"));
            if (unit == null) throw new BusinessValidationException("订单未关联有效的客户档案");
            partnerId = unit.getId();
            partnerName = unit.getUnitName();
            sourceNo = order.getOrderNo();
            sourceType = 1; // 销售订单
            defaultCategory = Integer.valueOf(2).equals(order.getOrderType()) ? 2 : 1;
            defaultAmount = order.getAmountTotal();
            defaultTaxRate = order.getTaxRate();
            salesmanId = order.getSalesmanId();
            archiveCreditDays = unit.getCreditDays();
            archiveContact = unit.getContact();
            archivePhone = unit.getPhone();
        } else {
            PuOrder po = purchaseOrderMapper.selectOne(new QueryWrapper<PuOrder>()
                    .eq("po_id", request.getSourceId()).eq("is_del", 0).last("LIMIT 1"));
            if (po == null) throw new BusinessValidationException("关联采购单不存在或已删除");
            SysSupplier supplier = po.getSupplierId() == null ? null : supplierMapper.selectOne(new QueryWrapper<SysSupplier>()
                    .eq("supplier_id", po.getSupplierId()).eq("is_del", 0).last("LIMIT 1"));
            if (supplier == null) throw new BusinessValidationException("采购单未关联有效的供应商档案");
            partnerId = supplier.getId();
            partnerName = supplier.getSupName();
            sourceNo = po.getPoNo();
            sourceType = 2; // 采购单
            defaultCategory = payableCategory(po.getPoType());
            defaultAmount = po.getAmount();
            defaultTaxRate = po.getTaxRate();
            salesmanId = po.getBuyerId();
            archiveCreditDays = supplier.getCreditDays();
            archiveContact = supplier.getContact();
            archivePhone = supplier.getPhone();
        }

        // 同一订单/采购单允许多笔应收/应付（如定金、尾款、补款），不再拦截重复新增

        int flowCategory = request.getFlowCategory() == null ? defaultCategory : request.getFlowCategory();
        int maxCategory = receivable ? 3 : 6;
        if (flowCategory < 1 || flowCategory > maxCategory) {
            throw new BusinessValidationException(receivable ? "应收类别不正确" : "应付类别不正确");
        }
        BigDecimal amount = request.getAmount() == null ? defaultAmount : request.getAmount();
        if (amount == null || amount.signum() <= 0) throw new BusinessValidationException("未税金额必须大于0");
        amount = amount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxRate = request.getTaxRate() == null
                ? (defaultTaxRate == null ? BigDecimal.ZERO : defaultTaxRate) : request.getTaxRate();
        if (taxRate.signum() < 0 || taxRate.compareTo(BigDecimal.ONE) >= 0) {
            throw new BusinessValidationException("税率应在 0 到 1 之间，如 0.07 表示 7%");
        }
        taxRate = taxRate.setScale(4, RoundingMode.HALF_UP);
        BigDecimal taxAmount = amount.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        // 款项类型：取 FIN_PLAN_NODE 字典 1~9，可不填
        Integer nodeType = request.getNodeType();
        if (nodeType != null && (nodeType < 1 || nodeType > 9)) {
            throw new BusinessValidationException("款项类型不正确");
        }
        String description = StringUtils.hasText(request.getDescription())
                ? truncate(request.getDescription().trim(), 200) : null;

        // 关联结算单（可选）：必须是同一往来对象名下未作废的对应结算单
        FinSettle settle = null;
        if (request.getFinSettleId() != null) {
            settle = settleMapper.selectById(request.getFinSettleId());
            if (settle == null || Integer.valueOf(1).equals(settle.getIsDel())) {
                throw new BusinessValidationException("关联的结算单不存在或已删除");
            }
            if (BizEnums.FinSettleStatus.VOID.matches(settle.getStatus())) {
                throw new BusinessValidationException("关联的结算单已作废，不能关联");
            }
            boolean settleTypeOk = receivable
                    ? Integer.valueOf(1).equals(settle.getSettleType())
                    : (Integer.valueOf(2).equals(settle.getSettleType()) || Integer.valueOf(3).equals(settle.getSettleType()));
            if (!settleTypeOk) {
                throw new BusinessValidationException(receivable ? "应收只能关联客户结算单" : "应付只能关联供应商或委外结算单");
            }
            if (partnerId != null && !partnerId.equals(settle.getPartnerId())) {
                throw new BusinessValidationException("关联的结算单与客户/供应商不一致");
            }
        }

        int creditDays = archiveCreditDays == null || archiveCreditDays <= 0 ? 30 : archiveCreditDays;
        String bizDate = StringUtils.hasText(request.getBizDate()) ? request.getBizDate().trim() : LocalDate.now().toString();
        LocalDate bizLocalDate;
        try {
            bizLocalDate = LocalDate.parse(bizDate);
        } catch (Exception e) {
            throw new BusinessValidationException("业务日期格式应为 yyyy-MM-dd");
        }
        String dueDate;
        if (StringUtils.hasText(request.getDueDate())) {
            dueDate = request.getDueDate().trim();
            try {
                LocalDate.parse(dueDate);
            } catch (Exception e) {
                throw new BusinessValidationException("到期日期格式应为 yyyy-MM-dd");
            }
        } else {
            dueDate = bizLocalDate.plusDays(creditDays).toString();
        }

        // 联系人、联系方式、银行账户：请求传了（含清空为空串）就用请求值，没传（null）取档案默认
        String contactName = request.getContactName() == null ? archiveContact : truncate(request.getContactName().trim(), 30);
        String contactPhone = request.getContactPhone() == null ? archivePhone : truncate(request.getContactPhone().trim(), 20);
        String bankName = request.getBankName();
        String bankAccount = request.getBankAccount();
        if (bankName == null || bankAccount == null) {
            SysBank defaultBank = defaultBank(receivable ? 1 : 2, partnerId);
            if (bankName == null) bankName = defaultBank == null ? null : defaultBank.getBankName();
            if (bankAccount == null) bankAccount = defaultBank == null ? null : defaultBank.getAccountNo();
        }
        bankName = truncate(bankName, 60);
        bankAccount = truncate(bankAccount, 40);

        String flowNo = codeGeneratorService.generate("FIN_FLOW").getPreviewCode();
        FinFlow flow = new FinFlow();
        flow.setDeptId(currentDeptId());
        flow.setFlowNo(flowNo);
        flow.setBusinessKey((receivable ? "MANUAL:AR:" : "MANUAL:AP:") + flowNo);
        flow.setFlowType(ledgerType.getCode());
        flow.setFlowCategory(flowCategory);
        flow.setNodeType(nodeType);
        flow.setPartnerType(receivable ? 1 : 2);
        flow.setPartnerId(partnerId == null ? 0L : partnerId);
        flow.setPartnerName(partnerName);
        flow.setContactName(contactName);
        flow.setContactPhone(contactPhone);
        flow.setBankName(bankName);
        flow.setBankAccount(bankAccount);
        flow.setSourceType(sourceType);
        flow.setSourceId(request.getSourceId());
        flow.setSourceNo(truncate(sourceNo, 30));
        flow.setBizDate(bizDate);
        flow.setDueDate(dueDate);
        flow.setAmount(amount);
        flow.setTaxRate(taxRate);
        flow.setTaxAmount(taxAmount);
        flow.setSettledAmount(BigDecimal.ZERO);
        flow.setSettleStatus(BizEnums.FinFlowSettleStatus.UNSETTLED.getCode());
        flow.setPayMethod(1); // t_fin_flow.pay_method 为 NOT NULL，默认银行转账
        flow.setOperatorId(currentUserId());
        flow.setSalesmanId(salesmanId);
        if (salesmanId != null) {
            CtStaff staff = staffMapper.selectById(salesmanId);
            flow.setSalesmanName(staff == null ? null : staff.getStaffName());
        }
        flow.setInvoicedAmount(BigDecimal.ZERO);
        flow.setCreditDays(creditDays);
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode()); // 手工新增保存即生效，不走审批
        flow.setDescription(description);
        flow.setFinSettleId(settle == null ? null : settle.getId());
        // 备注：传了备注用备注，否则有描述用描述，都没有给默认文案
        flow.setRemark(StringUtils.hasText(request.getRemark())
                ? truncate(request.getRemark().trim(), 200)
                : (description != null ? description : (receivable ? "手工新增应收" : "手工新增应付")));
        if (flow.getCompanyId() == null || flow.getCompanyId() <= 0) {
            flow.setCompanyId(com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        }
        Integer columns = mapper.countLedgerColumns();
        mapper.insertLedgerFlow(flow, columns != null && columns >= 11);
        FinFlow saved = mapper.findByBusinessKey(flow.getBusinessKey());
        if (saved == null) saved = flow;
        FinFlow result = saved.getId() == null ? saved : mapper.selectById(saved.getId());

        // 关联收付款计划（可选、可多选）：复用计划关联服务校验归属单据、收付方向与计划/流水额度
        List<FinPlanFlowRelationRequest> planRequests = new ArrayList<>();
        if (request.getPlanAllocations() != null) {
            for (FinLedgerCreateRequest.PlanAllocation allocation : request.getPlanAllocations()) {
                if (allocation == null || allocation.getFinPlanId() == null) continue;
                FinPlanFlowRelationRequest relationRequest = new FinPlanFlowRelationRequest();
                relationRequest.setFinPlanId(allocation.getFinPlanId());
                relationRequest.setAllocatedAmount(allocation.getAllocatedAmount());
                planRequests.add(relationRequest);
            }
        }
        if (!planRequests.isEmpty()) {
            planFlowRelationService.replaceForFlow(result.getId(), planRequests);
        }

        // 关联结算单：累加结算单笔数与金额（价税合计口径），结算金额 = 合计 - 折让
        if (settle != null) {
            BigDecimal inclusive = amount.add(taxAmount).setScale(2, RoundingMode.HALF_UP);
            BigDecimal amountTotal = (settle.getAmountTotal() == null ? BigDecimal.ZERO : settle.getAmountTotal())
                    .add(inclusive).setScale(2, RoundingMode.HALF_UP);
            BigDecimal discount = settle.getDiscountAmount() == null ? BigDecimal.ZERO : settle.getDiscountAmount();
            settle.setFlowCnt((settle.getFlowCnt() == null ? 0 : settle.getFlowCnt()) + 1);
            settle.setAmountTotal(amountTotal);
            settle.setSettleAmount(amountTotal.subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
            settleMapper.updateById(settle);
        }

        log.info("[FIN][LEDGER][CREATE][OUT] id={} flowNo={} type={} sourceNo={} partnerName={} amount={} tax={} dueDate={}"
                        + " nodeType={} settleId={} planCount={}",
                result.getId(), result.getFlowNo(), result.getFlowType(), result.getSourceNo(), result.getPartnerName(),
                result.getAmount(), result.getTaxAmount(), result.getDueDate(),
                nodeType, settle == null ? null : settle.getId(), planRequests.size());
        return result;
    }

    /** 采购类型转应付类别：1面料→1，2辅料/3包装→2，4外协→3，其他→6。 */
    private int payableCategory(Integer poType) {
        if (poType == null) return 6;
        return switch (poType) {
            case 1 -> 1;
            case 2, 3 -> 2;
            case 4 -> 3;
            default -> 6;
        };
    }

    /** 取往来对象默认银行账户：优先 is_default=1，其次第一条启用账户。 */
    private SysBank defaultBank(int ownerType, Long ownerId) {
        if (ownerId == null) return null;
        List<SysBank> banks = bankMapper.selectList(new QueryWrapper<SysBank>()
                .eq("owner_type", ownerType).eq("owner_id", ownerId)
                .eq("status", 1).eq("is_del", 0)
                .orderByDesc("is_default").orderByAsc("bank_id"));
        return banks.isEmpty() ? null : banks.get(0);
    }

    /** 取应收/应付流水并校验类型，expected 为空时只要求是应收或应付。 */
    private FinFlow requireLedger(Long flowId, BizEnums.FinFlowType expected, String label) {
        FinFlow flow = flowId == null ? null : mapper.selectById(flowId);
        if (flow == null) throw new BusinessValidationException(label + "流水不存在");
        boolean receivable = BizEnums.FinFlowType.RECEIVABLE.matches(flow.getFlowType());
        boolean payable = BizEnums.FinFlowType.PAYABLE.matches(flow.getFlowType());
        if (expected == null) {
            if (!receivable && !payable) throw new BusinessValidationException("只有应收或应付可以执行此操作");
        } else if (!expected.matches(flow.getFlowType())) {
            throw new BusinessValidationException("该流水不是" + label + "，不能执行此操作");
        }
        return flow;
    }

    /** 价税合计 = 未税金额 + 税额。 */
    private BigDecimal taxInclusive(FinFlow flow) {
        return money(flow.getAmount()).add(money(flow.getTaxAmount()));
    }

    private Long currentUserId() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        return user == null ? null : user.id();
    }

    private Long currentDeptId() {
        Long userId = currentUserId();
        if (userId == null) return null;
        CtStaff staff = staffMapper.selectById(userId);
        return staff == null ? null : staff.getDeptId();
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return null;
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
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
            // 与应收/应付列表、核销、开票、订单定金回填保持一致，统一使用价税合计口径
            BigDecimal amount = taxInclusive(claim);
            BigDecimal settledAmount = money(claim.getSettledAmount());
            BigDecimal outstanding = amount.subtract(settledAmount).max(BigDecimal.ZERO);
            total = total.add(amount);
            settled = settled.add(settledAmount);
            if (settledAmount.compareTo(amount) < 0 && isOverdue(claim.getDueDate(), today)) {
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

    /** 判断到期日是否早于今天：兼容 yyyy-MM-dd 与带时间的字符串，格式异常按未逾期处理。 */
    private boolean isOverdue(String dueDate, LocalDate today) {
        if (!StringUtils.hasText(dueDate)) return false;
        String text = dueDate.trim();
        try {
            LocalDate due = LocalDate.parse(text.length() >= 10 ? text.substring(0, 10) : text);
            return due.isBefore(today);
        } catch (Exception e) {
            log.warn("[FIN][PROGRESS][DUE_DATE_INVALID] dueDate={}", dueDate);
            return false;
        }
    }

    /** 空金额统一按 0 处理，避免汇总出现空指针。 */
    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
