package com.chengtai.fashionmgmt.module.fin.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.mapper.FinFlowMapper;
import com.chengtai.fashionmgmt.module.fin.mapper.FinSettleMapper;
import com.chengtai.fashionmgmt.module.sys.service.CodeGeneratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 把采购入库、成品发货等业务事件转换为应收、应付、结算和核销数据。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FinanceIntegrationService {
    private final FinFlowMapper flowMapper;
    private final FinSettleMapper settleMapper;
    private final CodeGeneratorService codeGeneratorService;

    @Transactional
    public FinFlow createReceivable(Long deptId, Long orderId, String orderNo, Long unitId, String unitName,
                                    String bizDate, BigDecimal amount, String sourceNo) {
        return createBusinessFlow(BizEnums.FinFlowType.RECEIVABLE.getCode(), 1, unitId, unitName, 1, orderId, sourceNo,
                "AR:ORDER:" + orderId + ":" + sourceNo, deptId, bizDate, amount, 1);
    }

    @Transactional
    public FinFlow createPayable(Long deptId, Long poId, String poNo, Long supplierId, String supplierName,
                                 String bizDate, BigDecimal amount, String sourceNo) {
        return createBusinessFlow(BizEnums.FinFlowType.PAYABLE.getCode(), 2, supplierId, supplierName, 2, poId, sourceNo,
                "AP:PURCHASE:" + poId + ":" + sourceNo, deptId, bizDate, amount, 2);
    }

    public FinFlow findByBusinessKey(String businessKey) {
        return flowMapper.selectOne(new QueryWrapper<FinFlow>()
                .eq("business_key", businessKey).eq("is_del", 0).last("LIMIT 1"));
    }

    private FinFlow createBusinessFlow(int flowType, int partnerType, Long partnerId, String partnerName,
                                       int sourceType, Long sourceId, String sourceNo, String businessKey,
                                       Long deptId, String bizDate, BigDecimal amount, int settleType) {
        FinFlow existing = findByBusinessKey(businessKey);
        if (existing != null) return existing;
        if (amount == null || amount.signum() <= 0) throw new BusinessValidationException("财务金额必须大于0");

        FinSettle settle = new FinSettle();
        settle.setDeptId(deptId);
        settle.setSettleNo(codeGeneratorService.generate("FIN_SETTLE").getPreviewCode());
        settle.setSettleType(settleType);
        settle.setPartnerType(partnerType);
        settle.setPartnerId(partnerId);
        settle.setPartnerName(partnerName);
        settle.setPeriodStart(bizDate);
        settle.setPeriodEnd(bizDate);
        settle.setFlowCnt(1);
        settle.setAmountTotal(amount);
        settle.setDiscountAmount(BigDecimal.ZERO);
        settle.setSettleAmount(amount);
        settle.setPaidAmount(BigDecimal.ZERO);
        settle.setSettleDate(bizDate);
        settle.setStatus(BizEnums.FinSettleStatus.WAIT_CONFIRM.getCode());
        settle.setRemark("业务单据自动生成");
        settleMapper.insert(settle);

        FinFlow flow = new FinFlow();
        flow.setDeptId(deptId);
        flow.setFlowNo(codeGeneratorService.generate("FIN_FLOW").getPreviewCode());
        flow.setBusinessKey(businessKey);
        flow.setFlowType(flowType);
        flow.setPartnerType(partnerType);
        flow.setPartnerId(partnerId);
        flow.setPartnerName(partnerName);
        flow.setSourceType(sourceType);
        flow.setSourceId(sourceId);
        flow.setSourceNo(sourceNo);
        flow.setBizDate(bizDate);
        flow.setDueDate(LocalDate.now().plusDays(30).toString());
        flow.setAmount(amount);
        flow.setSettledAmount(BigDecimal.ZERO);
        flow.setSettleStatus(0);
        flow.setFinSettleId(settle.getId());
        flow.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        flow.setRemark("业务单据自动生成");
        flowMapper.insert(flow);
        log.info("[FIN][AUTO_GENERATE] type={} sourceNo={} amount={} flowNo={} settleNo={}",
                flowType, sourceNo, amount, flow.getFlowNo(), settle.getSettleNo());
        return flow;
    }
}
