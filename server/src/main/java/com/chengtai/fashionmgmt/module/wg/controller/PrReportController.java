package com.chengtai.fashionmgmt.module.wg.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.Result;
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

    /** 每日报工录入上下文：组长可选的订单、计划、工序任务与小工序进度。 */
    @Operation(summary = "每日报工录入上下文")
    @GetMapping("/entry-context")
    public Result<WgReportEntryContext> entryContext(@RequestParam(required = false) Long deptId) {
        return Result.success(entryService.buildContext(deptId));
    }

    /** 提交一批每日工作量：自动取价、按计划创建顺序分配、回写工序进度并生成计件工资明细。 */
    @Operation(summary = "提交每日报工")
    @PostMapping("/batch")
    public Result<WgReportBatchResult> batch(@RequestBody WgReportBatchRequest request) {
        return Result.success(entryService.createBatch(request));
    }
}
