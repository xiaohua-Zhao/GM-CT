package com.chengtai.fashionmgmt.module.wg.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.wg.dto.MyReportContext;
import com.chengtai.fashionmgmt.module.wg.dto.MyReportSubmitRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportActionRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchResult;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportEntryContext;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;
import com.chengtai.fashionmgmt.module.wg.service.PrReportService;
import com.chengtai.fashionmgmt.module.wg.service.WgReportEntryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 报工流水接口。 */
@Tag(name = "报工流水")
@RestController
@RequestMapping("/api/wg/reports")
@RequiredArgsConstructor
public class PrReportController extends CodeAwareCrudController<PrReport> {
    private final PrReportService service;
    private final WgReportEntryService entryService;

    /**
     * 返回报工流水业务服务。
     */
    @Override
    protected BaseService<PrReport> service() { return service; }

    /**
     * 返回报工流水列表模糊查询字段。
     */
    @Override
    protected String keywordField() { return "report_no"; }

    /**
     * 返回报工流水模块名称。
     */
    @Override
    protected String moduleName() { return "报工流水"; }

    /**
     * 返回报工流水自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "PIECE_REPORT"; }

    /**
     * 读取报工流水业务编码。
     */
    @Override
    protected String getBusinessCode(PrReport entity) { return entity.getReportNo(); }

    /**
     * 写回报工流水业务编码。
     */
    @Override
    protected void setBusinessCode(PrReport entity, String code) { entity.setReportNo(code); }

    /** 分页：按当前登录人角色自动收窄部门范围，并支持日期、部门、工人、状态筛选。 */
    @Override
    protected IPage<PrReport> pageData(long current, long size, String keyword, Integer stage,
                                       Map<String, Object> filters) {
        return service.pageScoped(current, size, keyword, stage, filters);
    }

    /** 报工流水汇总：条数、件数、金额与按部门小计，筛选条件与分页一致。 */
    @Operation(summary = "报工流水汇总")
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer stage,
                                               @RequestParam(required = false) Map<String, Object> filters) {
        return Result.success(service.summarize(keyword, stage, filters));
    }

    /** 每日报工录入上下文：组长可选的订单、计划、工序任务与小工序进度。 */
    @Operation(summary = "每日报工录入上下文")
    @GetMapping("/entry-context")
    public Result<WgReportEntryContext> entryContext(@RequestParam(required = false) Long deptId) {
        return Result.success(entryService.buildContext(deptId));
    }

    /** 提交一批每日工作量：落「待确认」，不推进进度、不生成工资单。 */
    @Operation(summary = "提交每日报工")
    @PostMapping("/batch")
    public Result<WgReportBatchResult> batch(@RequestBody WgReportBatchRequest request) {
        return Result.success(entryService.createBatch(request));
    }

    /** 我的报工上下文：打开页面即调，返回本人身份与本组在产计划工序。 */
    @Operation(summary = "我的报工上下文")
    @GetMapping("/my-context")
    public Result<MyReportContext> myContext() {
        return Result.success(entryService.myContext());
    }

    /** 工人自助报工：单条提交，落「待确认」。 */
    @Operation(summary = "提交我的报工")
    @PostMapping("/my-submit")
    public Result<PrReport> mySubmit(@RequestBody MyReportSubmitRequest request) {
        return Result.success("已提交，等待确认", entryService.mySubmit(request));
    }

    /** 本人历史报工记录，可按日期区间筛选。 */
    @Operation(summary = "我的历史报工")
    @GetMapping("/my-history")
    public Result<IPage<PrReport>> myHistory(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String dateFrom,
                                             @RequestParam(required = false) String dateTo) {
        return Result.success(entryService.myHistory(current, size, dateFrom, dateTo));
    }

    /** 确认报工：置「已确认」并推进计划工序进度。 */
    @Operation(summary = "确认报工")
    @PostMapping("/confirm")
    public Result<Integer> confirm(@RequestBody WgReportActionRequest request) {
        int count = entryService.confirm(request);
        return Result.success("已确认 " + count + " 条", count);
    }

    /** 退回报工：置「已退回」并写原因，余量释放。 */
    @Operation(summary = "退回报工")
    @PostMapping("/reject")
    public Result<Integer> reject(@RequestBody WgReportActionRequest request) {
        int count = entryService.reject(request);
        return Result.success("已退回 " + count + " 条", count);
    }

    /** 撤销确认：已确认且未结算的报工回退为待确认，并回退进度。 */
    @Operation(summary = "撤销确认")
    @PostMapping("/revoke-confirm")
    public Result<Integer> revokeConfirm(@RequestBody WgReportActionRequest request) {
        int count = entryService.revokeConfirm(request);
        return Result.success("已撤销 " + count + " 条", count);
    }
}