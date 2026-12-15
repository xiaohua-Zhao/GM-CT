package com.chengtai.fashionmgmt.module.fin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
