package com.chengtai.fashionmgmt.module.fin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinLedgerCreateRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.dto.FinSettleActionRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinSettleOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinSourceOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 财务应收、应付列表接口。 */
@Tag(name = "应收应付")
@Slf4j
@RestController
@RequestMapping("/api/fin")
@RequiredArgsConstructor
public class FinLedgerController {
    private final FinFlowService service;

    /** 应收列表分页。 */
    @GetMapping("/receivables/page")
    public Result<IPage<FinFlow>> receivablePage(@ModelAttribute FinFlowQuery query) {
        return page(BizEnums.FinFlowType.RECEIVABLE.getCode(), query, "应收");
    }

    /** 应收列表汇总。 */
    @GetMapping("/receivables/summary")
    public Result<FinFlowSummary> receivableSummary(@ModelAttribute FinFlowQuery query) {
        return summary(BizEnums.FinFlowType.RECEIVABLE.getCode(), query, "应收");
    }

    /** 应付列表分页。 */
    @GetMapping("/payables/page")
    public Result<IPage<FinFlow>> payablePage(@ModelAttribute FinFlowQuery query) {
        return page(BizEnums.FinFlowType.PAYABLE.getCode(), query, "应付");
    }

    /** 应付列表汇总。 */
    @GetMapping("/payables/summary")
    public Result<FinFlowSummary> payableSummary(@ModelAttribute FinFlowQuery query) {
        return summary(BizEnums.FinFlowType.PAYABLE.getCode(), query, "应付");
    }

    private Result<IPage<FinFlow>> page(int flowType, FinFlowQuery query, String label) {
        query.setFlowType(flowType);
        query.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        log.info("[CONTROLLER][{}][PAGE][IN] query={}", label, query);
        IPage<FinFlow> result = service.pageLedger(query);
        log.info("[CONTROLLER][{}][PAGE][OUT] total={} pages={}", label, result.getTotal(), result.getPages());
        return Result.success(result);
    }

    private Result<FinFlowSummary> summary(int flowType, FinFlowQuery query, String label) {
        query.setFlowType(flowType);
        query.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        log.info("[CONTROLLER][{}][SUMMARY][IN] query={}", label, query);
        FinFlowSummary result = service.summarizeLedger(query);
        log.info("[CONTROLLER][{}][SUMMARY][OUT] result={}", label, result);
        return Result.success(result);
    }

    /**
     * 新增应收/应付弹窗选择结算单：type=1 查客户结算单（应收），type=2 查供应商/委外结算单（应付）。
     * partnerId 限定同一往来对象，keyword 按结算单号/往来对象名称模糊查询。
     */
    @GetMapping("/ledger-settlements")
    public Result<List<FinSettleOption>> ledgerSettlements(
            @RequestParam(defaultValue = "1") int type,
            @RequestParam(required = false) Long partnerId,
            @RequestParam(required = false) String keyword) {
        log.info("[CONTROLLER][关联结算单][LIST][IN] type={} partnerId={} keyword={}", type, partnerId, keyword);
        List<FinSettleOption> result = service.listLedgerSettlements(type, partnerId, keyword);
        log.info("[CONTROLLER][关联结算单][LIST][OUT] count={}", result.size());
        return Result.success(result);
    }

    /**
     * 新增应收/应付弹窗选择关联单据：type=1 查订单（应收），type=2 查采购单（应付）。
     * keyword 对客户/供应商编码、名称、单据号做模糊查询。
     */
    @GetMapping("/ledger-sources")
    public Result<IPage<FinSourceOption>> ledgerSources(
            @RequestParam(defaultValue = "1") int type,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long current,
            @RequestParam(defaultValue = "8") long size) {
        log.info("[CONTROLLER][关联单据][PAGE][IN] type={} keyword={} current={} size={}", type, keyword, current, size);
        IPage<FinSourceOption> result = service.pageLedgerSources(type, keyword, current, size);
        log.info("[CONTROLLER][关联单据][PAGE][OUT] total={} pages={}", result.getTotal(), result.getPages());
        return Result.success(result);
    }

    /** 手工新增应收：不走订单，直接生成一条已审应收流水。 */
    @PostMapping("/receivables")
    public Result<FinFlow> createReceivable(@RequestBody FinLedgerCreateRequest request) {
        log.info("[CONTROLLER][应收][CREATE][IN] request={}", request);
        FinFlow result = service.createLedger(BizEnums.FinFlowType.RECEIVABLE, request);
        log.info("[CONTROLLER][应收][CREATE][OUT] id={} flowNo={} amount={} tax={}",
                result.getId(), result.getFlowNo(), result.getAmount(), result.getTaxAmount());
        return Result.success("应收已新增", result);
    }

    /** 手工新增应付：不走采购单，直接生成一条已审应付流水。 */
    @PostMapping("/payables")
    public Result<FinFlow> createPayable(@RequestBody FinLedgerCreateRequest request) {
        log.info("[CONTROLLER][应付][CREATE][IN] request={}", request);
        FinFlow result = service.createLedger(BizEnums.FinFlowType.PAYABLE, request);
        log.info("[CONTROLLER][应付][CREATE][OUT] id={} flowNo={} amount={} tax={}",
                result.getId(), result.getFlowNo(), result.getAmount(), result.getTaxAmount());
        return Result.success("应付已新增", result);
    }

    /** 应收行上登记收款：生成收款流水并核销应收。 */
    @PostMapping("/receivables/{id}/receipt")
    public Result<FinFlow> receipt(@PathVariable Long id, @RequestBody FinSettleActionRequest request) {
        log.info("[CONTROLLER][应收][RECEIPT][IN] id={} request={}", id, request);
        FinFlow result = service.recordReceipt(id, request);
        log.info("[CONTROLLER][应收][RECEIPT][OUT] flowNo={} amount={}", result.getFlowNo(), result.getAmount());
        return Result.success("收款已登记并核销", result);
    }

    /** 应付行上登记付款：生成付款流水并核销应付。 */
    @PostMapping("/payables/{id}/payment")
    public Result<FinFlow> payment(@PathVariable Long id, @RequestBody FinSettleActionRequest request) {
        log.info("[CONTROLLER][应付][PAYMENT][IN] id={} request={}", id, request);
        FinFlow result = service.recordPayment(id, request);
        log.info("[CONTROLLER][应付][PAYMENT][OUT] flowNo={} amount={}", result.getFlowNo(), result.getAmount());
        return Result.success("付款已登记并核销", result);
    }
}
