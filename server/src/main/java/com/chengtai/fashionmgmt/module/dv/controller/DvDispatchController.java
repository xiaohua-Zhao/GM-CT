package com.chengtai.fashionmgmt.module.dv.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.dv.entity.DvDispatch;
import com.chengtai.fashionmgmt.module.dv.service.DvDispatchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 设备调度记录及调度/维修处理动作接口。 */
@Tag(name = "设备调度记录")
@RestController
@RequestMapping("/api/dv/dispatches")
@RequiredArgsConstructor
public class DvDispatchController {
    private final DvDispatchService service;

    @GetMapping("/page")
    public Result<IPage<DvDispatch>> page(@RequestParam(defaultValue = "1") long current,
                                          @RequestParam(defaultValue = "20") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Integer deliveryStatus,
                                          @RequestParam(required = false) Integer repairStatus,
                                          @RequestParam(required = false) Long companyId) {
        return Result.success(service.pageRecords(current, Math.min(size, 200), keyword, deliveryStatus, repairStatus, companyId));
    }

    @GetMapping("/target-options")
    public Result<Map<String, Object>> targetOptions() {
        return Result.success(service.listTargetOptions());
    }

    @GetMapping("/{id}")
    public Result<DvDispatch> detail(@PathVariable Long id) {
        return Result.success(service.findDetail(id));
    }

    @PostMapping
    public Result<DvDispatch> create(@RequestBody DvDispatch entity) {
        return Result.success(service.createDispatch(entity));
    }

    @PostMapping("/{id}/claim")
    public Result<DvDispatch> claim(@PathVariable Long id) {
        return Result.success(service.claim(id));
    }

    @PostMapping("/{id}/transfer")
    public Result<DvDispatch> transfer(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long repairerId = parseLong(body == null ? null : body.get("repairerId"));
        return Result.success(service.transfer(id, repairerId));
    }

    @PostMapping("/{id}/pickup")
    public Result<DvDispatch> pickup(@PathVariable Long id) {
        return Result.success(service.confirmPickup(id));
    }

    @PostMapping("/{id}/deliver")
    public Result<DvDispatch> deliver(@PathVariable Long id) {
        return Result.success(service.confirmDeliver(id));
    }

    @PostMapping("/{id}/complete")
    public Result<DvDispatch> complete(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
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