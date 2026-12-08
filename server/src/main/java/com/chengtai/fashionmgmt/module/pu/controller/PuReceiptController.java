package com.chengtai.fashionmgmt.module.pu.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pu.dto.PuReceiptCreateRequest;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceipt;
import com.chengtai.fashionmgmt.module.pu.entity.PuReceiptItem;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 采购到货与入库接口。 */
@Tag(name = "采购入库")
@RestController
@RequestMapping("/api/pu/receipts")
@RequiredArgsConstructor
public class PuReceiptController {
    private final PuReceiptService service;

    @Operation(summary = "采购入库分页")
    @GetMapping("/page")
    public Result<IPage<PuReceipt>> page(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword) {
        return Result.success(service.page(current, size, keyword, "receipt_no"));
    }

    @Operation(summary = "采购入库详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        PuReceipt receipt = service.findById(id);
        if (receipt == null) throw new BusinessValidationException("采购到货单不存在");
        List<PuReceiptItem> items = service.items(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("receipt", receipt);
        result.put("items", items);
        return Result.success(result);
    }

    @Operation(summary = "登记采购到货并生成待确认入库单")
    @PostMapping
    public Result<PuReceipt> create(@RequestBody PuReceiptCreateRequest request) {
        return Result.success("到货登记成功，已生成待确认入库单", service.createAndConfirm(request));
    }

    @Operation(summary = "确认采购入库")
    @PostMapping("/{id}/confirm")
    public Result<PuReceipt> confirm(@PathVariable Long id) {
        return Result.success("采购入库成功", service.confirm(id));
    }
}
