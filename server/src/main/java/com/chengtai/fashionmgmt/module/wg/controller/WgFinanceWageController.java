package com.chengtai.fashionmgmt.module.wg.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.wg.dto.FinanceWageBillRequest;
import com.chengtai.fashionmgmt.module.wg.dto.FinanceWageSaveRequest;
import com.chengtai.fashionmgmt.module.wg.service.WgFinanceWageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 财务工资单接口：双月周期、管理人员基础工资+绩效、工人订单计件工资。 */
@Slf4j
@Tag(name = "财务工资单")
@RestController
@RequestMapping("/api/wg/finance-wages")
@RequiredArgsConstructor
public class WgFinanceWageController {

    private final WgFinanceWageService service;

    /** 财务工资单总览：周期、管理人员工资（基础工资+绩效）、工人计件工资单与合计。 */
    @Operation(summary = "财务工资单总览")
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(@RequestParam(required = false) String cycleStart) {
        log.info("[CONTROLLER][财务工资单][OVERVIEW][IN] cycleStart={}", cycleStart);
        Map<String, Object> data = service.overview(cycleStart);
        log.info("[CONTROLLER][财务工资单][OVERVIEW][OUT] cycle={} management={} workers={}",
                data.get("cycle"), ((java.util.List<?>) data.get("management")).size(),
                ((java.util.List<?>) data.get("workers")).size());
        return Result.success(data);
    }

    /** 工人计件工资单明细：工资单信息 + 工资流水（报工明细）+ 发放记录。 */
    @Operation(summary = "工人工资单明细与工资流水")
    @GetMapping("/worker/{billId}/detail")
    public Result<Map<String, Object>> workerDetail(@PathVariable Long billId) {
        log.info("[CONTROLLER][财务工资单][WORKER_DETAIL][IN] billId={}", billId);
        Map<String, Object> data = service.workerDetail(billId);
        log.info("[CONTROLLER][财务工资单][WORKER_DETAIL][OUT] billNo={} reports={}",
                ((Map<?, ?>) data.get("bill")).get("billNo"), ((java.util.List<?>) data.get("reports")).size());
        return Result.success(data);
    }

    /** 保存管理人员本期绩效工资（没有工资单自动新建草稿）。 */
    @Operation(summary = "保存管理人员绩效工资")
    @PostMapping("/management/save")
    public Result<Map<String, Object>> saveManagement(@RequestBody FinanceWageSaveRequest request) {
        log.info("[CONTROLLER][财务工资单][SAVE_MGMT][IN] cycleStart={} items={}",
                request == null ? null : request.getCycleStart(),
                request == null || request.getItems() == null ? 0 : request.getItems().size());
        Map<String, Object> data = service.saveManagement(request);
        log.info("[CONTROLLER][财务工资单][SAVE_MGMT][OUT] saved={}", data.get("saved"));
        return Result.success("绩效已保存", data);
    }

    /** 财务核对确认工资单（草稿管理工资单 / 待财务核对的计件工资单 → 待发放）。 */
    @Operation(summary = "核对确认工资单")
    @PostMapping("/confirm")
    public Result<Integer> confirm(@RequestBody FinanceWageBillRequest request) {
        log.info("[CONTROLLER][财务工资单][CONFIRM][IN] billIds={}", request == null ? null : request.getBillIds());
        Integer count = service.confirm(request == null ? null : request.getBillIds());
        log.info("[CONTROLLER][财务工资单][CONFIRM][OUT] count={}", count);
        return Result.success("已核对确认", count);
    }

    /** 确认发放工资单（待发放 → 已发放）。 */
    @Operation(summary = "确认发放工资单")
    @PostMapping("/pay")
    public Result<Integer> pay(@RequestBody FinanceWageBillRequest request) {
        log.info("[CONTROLLER][财务工资单][PAY][IN] billIds={}", request == null ? null : request.getBillIds());
        Integer count = service.pay(request == null ? null : request.getBillIds());
        log.info("[CONTROLLER][财务工资单][PAY][OUT] count={}", count);
        return Result.success("已确认发放", count);
    }
}
