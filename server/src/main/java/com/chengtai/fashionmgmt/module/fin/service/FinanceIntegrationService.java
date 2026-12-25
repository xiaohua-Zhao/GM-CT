package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.mapper.PuOrderMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import com.chengtai.fashionmgmt.module.sys.entity.SysUnit;
import com.chengtai.fashionmgmt.module.sys.mapper.SysSupplierMapper;
import com.chengtai.fashionmgmt.module.sys.mapper.SysUnitMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** 把采购入库、成品发货等业务事件转换为应收、应付数据。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceIntegrationService {
    private final FinFlowMapper flowMapper;
    private final CodeGeneratorService codeGeneratorService;
    private final OdOrderMapper orderMapper;
    private final PuOrderMapper purchaseOrderMapper;
    private final CtStaffMapper staffMapper;
    private final SysUnitMapper unitMapper;
    private final SysSupplierMapper supplierMapper;

    /** 默认账期：往来档案未设置账期时按 30 天。 */
    private static final int DEFAULT_CREDIT_DAYS = 30;

    /**
     * 发货确认时生成应收流水。
     * 金额口径：amount 为未税金额，税额 = amount × 税率，页面展示价税合计。
     */
    @Transactional
    public FinFlow createReceivable(Long deptId, Long orderId, String orderNo, Long unitId, String unitName,
                                    String bizDate, BigDecimal amount, String sourceNo) {
        log.info("[FIN][AR][IN] deptId={} orderId={} unitId={} bizDate={} amount={} sourceNo={}",
                deptId, orderId, unitId, bizDate, amount, sourceNo);
        OdOrder order = orderId == null ? null : orderMapper.selectById(orderId);
        Integer flowCategory = order != null && Integer.valueOf(2).equals(order.getOrderType()) ? 2 : 1;
        BigDecimal taxRate = order == null ? BigDecimal.ZERO : safeRate(order.getTaxRate());
        Long salesmanId = order == null ? null : order.getSalesmanId();
        SysUnit unit = unitId == null ? null : unitMapper.selectById(unitId);
        int[] days = resolveCreditDays(unit == null ? null : unit.getCreditDays());
        int creditDays = days[0];

        FinFlow flow = createBusinessFlow(BizEnums.FinFlowType.RECEIVABLE.getCode(), 1, unitId, unitName, 1,
                orderId, sourceNo, "AR:ORDER:" + orderId + ":" + sourceNo, deptId, bizDate, amount, 1,
                flowCategory, taxRate, calculateTax(amount, taxRate), salesmanId, staffName(salesmanId), creditDays, days[1],
                order == null ? null : order.getCompanyId());
        log.info("[FIN][AR][OUT] flowNo={} amount={} tax={} dueDate={} creditDays={}",
                flow.getFlowNo(), flow.getAmount(), flow.getTaxAmount(), flow.getDueDate(), creditDays);
        return flow;
    }

    /**
     * 采购入库确认时生成应付流水。
     * 金额口径：amount 为未税金额，税额 = amount × 税率，页面展示价税合计。
     */
    @Transactional
    public FinFlow createPayable(Long deptId, Long poId, String poNo, Long supplierId, String supplierName,
                                 String bizDate, BigDecimal amount, String sourceNo) {
        log.info("[FIN][AP][IN] deptId={} poId={} supplierId={} bizDate={} amount={} sourceNo={}",
                deptId, poId, supplierId, bizDate, amount, sourceNo);
        PuOrder purchaseOrder = poId == null ? null : purchaseOrderMapper.selectById(poId);
        Integer flowCategory = payableCategory(purchaseOrder == null ? null : purchaseOrder.getPoType());
        BigDecimal taxRate = purchaseOrder == null ? BigDecimal.ZERO : safeRate(purchaseOrder.getTaxRate());
        Long salesmanId = purchaseOrder == null ? null : purchaseOrder.getBuyerId();
        SysSupplier supplier = supplierId == null ? null : supplierMapper.selectById(supplierId);
        int[] days = resolveCreditDays(supplier == null ? null : supplier.getCreditDays());
        int creditDays = days[0];

        FinFlow flow = createBusinessFlow(BizEnums.FinFlowType.PAYABLE.getCode(), 2, supplierId, supplierName, 2,
                poId, sourceNo, "AP:PURCHASE:" + poId + ":" + sourceNo, deptId, bizDate, amount, 2,
                flowCategory, taxRate, calculateTax(amount, taxRate), salesmanId, staffName(salesmanId), creditDays, days[1],
                purchaseOrder == null ? null : purchaseOrder.getCompanyId());
        log.info("[FIN][AP][OUT] flowNo={} amount={} tax={} dueDate={} creditDays={}",
                flow.getFlowNo(), flow.getAmount(), flow.getTaxAmount(), flow.getDueDate(), creditDays);
        return flow;
    }

    /** 按业务幂等键取已生成的流水，走自定义 SQL（唯一命中，等值匹配）。 */
    public FinFlow findByBusinessKey(String businessKey) {
        return flowMapper.findByBusinessKey(businessKey);
    }

    /**
     * 生成应收/应付流水。
     * 结算单不再随业务自动生成：flow.fin_settle_id 初始为 NULL，月末合并或对账导入时才回填。
     */
    private FinFlow createBusinessFlow(int flowType, int partnerType, Long partnerId, String partnerName,
                                       int sourceType, Long sourceId, String sourceNo, String businessKey,
                                       Long deptId, String bizDate, BigDecimal amount, int settleType,
                                       Integer flowCategory, BigDecimal taxRate, BigDecimal taxAmount,
                                       Long salesmanId, String salesmanName, int creditDays, int creditFallback,
                                   Long sourceCompanyId) {
        FinFlow existing = findByBusinessKey(businessKey);
        if (existing != null) {
            log.info("[FIN][AUTO_GENERATE][SKIP] businessKey={} exists flowNo={}", businessKey, existing.getFlowNo());
            return existing;
        }
        if (amount == null || amount.signum() <= 0) throw new BusinessValidationException("财务金额必须大于0");

        FinFlow flow = new FinFlow();
        flow.setDeptId(deptId);
        flow.setFlowNo(codeGeneratorService.generate("FIN_FLOW").getPreviewCode());
        flow.setBusinessKey(businessKey);
        flow.setFlowType(flowType);
        flow.setFlowCategory(flowCategory);
        flow.setPartnerType(partnerType);
        flow.setPartnerId(partnerId);
        flow.setPartnerName(partnerName);
        flow.setSourceType(sourceType);
        flow.setSourceId(sourceId);
        flow.setSourceNo(sourceNo);
        flow.setBizDate(bizDate);
        // 到期日取往来档案账期，不再写死 +30 天
        flow.setDueDate(LocalDate.parse(bizDate).plusDays(creditDays).toString());
        flow.setAmount(amount);
        flow.setTaxRate(taxRate);
        flow.setTaxAmount(taxAmount);
        flow.setSettledAmount(BigDecimal.ZERO);
        flow.setSettleStatus(BizEnums.FinFlowSettleStatus.UNSETTLED.getCode());
        flow.setPayMethod(1); // 默认银行转账；t_fin_flow.pay_method 为 NOT NULL，必须显式赋值
        // 不自动建结算单，留空待结算动作回填
        flow.setFinSettleId(null);
        flow.setSalesmanId(salesmanId);
        flow.setSalesmanName(salesmanName);
        flow.setCreditDays(creditDays);
        flow.setInvoicedAmount(BigDecimal.ZERO);
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        flow.setRemark(creditFallback == 1 ? "业务单据自动生成；账期未设置，按30天" : "业务单据自动生成");
        // 自动流水归属来源单据的公司；来源单据缺失公司时才回退到当前写入公司
        flow.setCompanyId(sourceCompanyId != null && sourceCompanyId > 0
                ? sourceCompanyId : com.chengtai.fashionmgmt.module.auth.context.CompanyContext.requireWriteCompanyId());
        Integer ledgerColumns = flowMapper.countLedgerColumns();
        flowMapper.insertLedgerFlow(flow, ledgerColumns != null && ledgerColumns >= 9);
        log.info("[FIN][AUTO_GENERATE][OUT] type={} sourceNo={} amount={} tax={} flowNo={} dueDate={} ledgerColumns={}",
                flowType, sourceNo, amount, taxAmount, flow.getFlowNo(), flow.getDueDate(), ledgerColumns);
        return flow;
    }

    /** 应付按采购类型区分面料、辅料和委外加工。 */
    private Integer payableCategory(Integer poType) {
        if (poType == null) return 6;
        return switch (poType) {
            case 1 -> 1;
            case 2, 3 -> 2;
            case 4 -> 3;
            default -> 6;
        };
    }

    private BigDecimal safeRate(BigDecimal rate) {
        return rate == null ? BigDecimal.ZERO : rate;
    }

    /**
     * 账期解析：空值、0 或负数统一兜底 30 天。
     * 往来档案的 credit_days 是 NOT NULL DEFAULT 30，正常不会为空，这里做防御。
     * @return 账期天数数组：[0]=实际天数，[1]=是否使用了兜底（1 是，0 否）
     */
    private int[] resolveCreditDays(Integer creditDays) {
        if (creditDays == null || creditDays <= 0) {
            return new int[]{DEFAULT_CREDIT_DAYS, 1};
        }
        return new int[]{creditDays, 0};
    }

    /**
     * 税额按未税金额计算：tax = amount × rate。
     * 与订单 amount_total、发票 amount、流水 amount 的未税口径一致。
     */
    private BigDecimal calculateTax(BigDecimal amount, BigDecimal rate) {
        return amount == null ? BigDecimal.ZERO : amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private String staffName(Long staffId) {
        if (staffId == null) return null;
        CtStaff staff = staffMapper.selectById(staffId);
        return staff == null ? null : staff.getStaffName();
    }
}
