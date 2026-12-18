package com.chengtai.fashionmgmt.module.pu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptCreateRequest;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptRecordVO;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceipt;
import com.chengtai.fashionmgmt.module.pu.service.PuReceiptService;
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

import java.util.List;
import java.util.Map;

/** 采购到货（到货记录）与采购入库接口。 */
@Tag(name = "采购到货记录")
@RestController
@RequestMapping("/api/pu/receipts")
@RequiredArgsConstructor
public class PuReceiptController {
    private final PuReceiptService service;

    @Operation(summary = "到货记录分页")
    @GetMapping("/page")
    public Result<IPage<PuReceiptRecordVO>> page(@RequestParam(defaultValue = "1") long current,
                                                 @RequestParam(defaultValue = "10") long size,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) Long supplierId,
                                                 @RequestParam(required = false) String dateFrom,
                                                 @RequestParam(required = false) String dateTo) {
        return Result.success(service.pageRecords(current, size, keyword, status, supplierId, dateFrom, dateTo));
    }

    @Operation(summary = "到货单详情（含采购单、明细、入库流水）")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    @Operation(summary = "按采购单查到货记录")
    @GetMapping("/by-po/{poId}")
    public Result<List<PuReceipt>> listByPo(@PathVariable Long poId) {
        return Result.success(service.listByPo(poId));
    }

    @Operation(summary = "采购到货登记（生成到货记录+待确认入库单）")
    @PostMapping
    public Result<PuReceipt> create(@RequestBody PuReceiptCreateRequest request) {
        return Result.success("到货登记成功，已生成到货记录和待确认入库单", service.createAndConfirm(request));
    }

    @Operation(summary = "确认采购入库")
    @PostMapping("/{id}/confirm")
    public Result<PuReceipt> confirm(@PathVariable Long id) {
        return Result.success("采购入库成功", service.confirm(id));
    }
}