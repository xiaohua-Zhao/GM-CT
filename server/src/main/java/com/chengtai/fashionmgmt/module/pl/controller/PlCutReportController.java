package com.chengtai.fashionmgmt.module.pl.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;
import com.chengtai.fashionmgmt.module.pl.service.PlCutReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 裁剪报工接口。 */
@Tag(name = "裁剪报工")
@RestController
@RequestMapping("/api/pl")
@RequiredArgsConstructor
public class PlCutReportController {

    private final PlCutReportService service;

    /** 裁剪报工页初始化数据。 */
    @Operation(summary = "裁剪报工页初始化")
    @GetMapping("/cut/report-context")
    public Result<CutReportContext> context() {
        return Result.success(service.context());
    }

    /** 提交裁剪报工（多行规格）。 */
    @Operation(summary = "提交裁剪报工")
    @PostMapping("/cut/reports")
    public Result<CutReportResult> submit(@RequestBody CutReportRequest request) {
        return Result.success(service.submit(request));
    }
}