package com.chengtai.fashionmgmt.module.dv.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.dv.entity.DvRepair;
import com.chengtai.fashionmgmt.module.dv.service.DvRepairService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 设备报修记录及维修处理动作接口。 */
@Tag(name = "设备报修记录")
@RestController
@RequestMapping("/api/dv/repairs")
@RequiredArgsConstructor
public class DvRepairController {
    private final DvRepairService service;

    @GetMapping("/page")
    public Result<IPage<DvRepair>> page(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "20") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Integer repairStatus,
                                        @RequestParam(required = false) Long companyId,
                                        @RequestParam(required = false) Integer bizType) {
        return Result.success(service.pageRecords(current, Math.min(size, 200), keyword, repairStatus, companyId, bizType));
    }

    @GetMapping("/{id}")
    public Result<DvRepair> detail(@PathVariable Long id) {
        return Result.success(service.findDetail(id));
    }

    @PostMapping
    public Result<DvRepair> create(@RequestBody DvRepair entity) {
        return Result.success(service.createRepair(entity));
    }

    @PostMapping("/{id}/claim")
    public Result<DvRepair> claim(@PathVariable Long id) {
        return Result.success(service.claim(id));
    }

    @PostMapping("/{id}/transfer")
    public Result<DvRepair> transfer(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long repairerId = parseLong(body == null ? null : body.get("repairerId"));
        return Result.success(service.transfer(id, repairerId));
    }

    @PostMapping("/{id}/complete")
    public Result<DvRepair> complete(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return Result.success(service.complete(id, body));
    }

    private static Long parseLong(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return null;
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}