package com.chengtai.fashionmgmt.module.pl.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pl.dto.CutPackageSplitRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportContext;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportRequest;
import com.chengtai.fashionmgmt.module.pl.dto.CutReportResult;
import com.chengtai.fashionmgmt.module.pl.entity.PlCutPackage;
import com.chengtai.fashionmgmt.module.pl.service.PlCutPackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 裁剪报工与裁片包接口。 */
@Tag(name = "裁剪报工与裁片包")
@RestController
@RequestMapping("/api/pl")
@RequiredArgsConstructor
public class PlCutPackageController {

    private final PlCutPackageService service;

    /** 裁剪报工页初始化数据。 */
    @Operation(summary = "裁剪报工页初始化")
    @GetMapping("/cut/report-context")
    public Result<CutReportContext> context() {
        return Result.success(service.context());
    }

    /** 提交裁剪报工（多行规格），保存同时生成裁片包。 */
    @Operation(summary = "提交裁剪报工")
    @PostMapping("/cut/reports")
    public Result<CutReportResult> submit(@RequestBody CutReportRequest request) {
        return Result.success(service.submit(request));
    }

    /** 裁片包分页。 */
    @Operation(summary = "裁片包分页")
    @GetMapping("/cut-packages/page")
    public Result<IPage<PlCutPackage>> page(@RequestParam(defaultValue = "1") long current,
                                            @RequestParam(defaultValue = "20") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Long prodPlanId,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String dateFrom,
                                            @RequestParam(required = false) String dateTo) {
        return Result.success(service.page(current, size, keyword, prodPlanId, status, dateFrom, dateTo));
    }

    /** 裁片包详情。 */
    @Operation(summary = "裁片包详情")
    @GetMapping("/cut-packages/{id}")
    public Result<PlCutPackage> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    /** 拆分裁片包。 */
    @Operation(summary = "拆分裁片包")
    @PostMapping("/cut-packages/split")
    public Result<List<PlCutPackage>> split(@RequestBody CutPackageSplitRequest request) {
        return Result.success(service.split(request));
    }

    /** 扫码领料。 */
    @Operation(summary = "扫码领料")
    @PostMapping("/cut-packages/issue")
    public Result<PlCutPackage> issue(@RequestBody Map<String, Object> body) {
        String packageNo = body.get("packageNo") == null ? null : String.valueOf(body.get("packageNo"));
        BigDecimal issueQty = toDecimal(body.get("issueQty"));
        BigDecimal shortQty = toDecimal(body.get("shortQty"));
        return Result.success(service.issue(packageNo, issueQty, shortQty));
    }

    /** 包完工。 */
    @Operation(summary = "包完工")
    @PostMapping("/cut-packages/finish")
    public Result<PlCutPackage> finish(@RequestBody Map<String, Object> body) {
        String packageNo = body.get("packageNo") == null ? null : String.valueOf(body.get("packageNo"));
        return Result.success(service.finish(packageNo));
    }

    /** 标签打印数据。 */
    @Operation(summary = "标签打印数据")
    @GetMapping("/cut-packages/labels")
    public Result<List<PlCutPackage>> labels(@RequestParam String ids) {
        List<Long> idList = new java.util.ArrayList<>();
        for (String part : ids.split(",")) {
            String v = part.trim();
            if (!v.isEmpty()) {
                idList.add(Long.valueOf(v));
            }
        }
        return Result.success(service.labels(idList));
    }

    /** 扫码解析包信息。 */
    @Operation(summary = "扫码解析包信息")
    @GetMapping("/cut-packages/by-code")
    public Result<PlCutPackage> byCode(@RequestParam String code) {
        return Result.success(service.findByCode(code));
    }

    /** 规格字典。 */
    @Operation(summary = "规格字典")
    @GetMapping("/cut-packages/sizes")
    public Result<List<String>> sizes() {
        return Result.success(service.sizes());
    }

    /** 维护规格。 */
    @Operation(summary = "维护规格")
    @PostMapping("/cut-packages/sizes")
    public Result<List<String>> addSize(@RequestBody Map<String, Object> body) {
        String sizeCode = body.get("sizeCode") == null ? null : String.valueOf(body.get("sizeCode"));
        return Result.success(service.addSize(sizeCode));
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}