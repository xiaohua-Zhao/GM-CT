package com.chengtai.fashionmgmt.module.oc.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.oc.dto.OcActionRequest;
import com.chengtai.fashionmgmt.module.oc.dto.OcOutCreateRequest;
import com.chengtai.fashionmgmt.module.oc.entity.OcOutOrder;
import com.chengtai.fashionmgmt.module.oc.service.OcOutService;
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

/** 委外加工单接口：列表、新增、详情、回货、仓库联动。 */
@Tag(name = "委外加工")
@RestController
@RequestMapping("/api/oc/out-orders")
@RequiredArgsConstructor
public class OcOutOrderController {
    private final OcOutService service;

    @Operation(summary = "委外列表")
    @GetMapping("/list")
    public Result<List<OcOutOrder>> list(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String orderNo) {
        return Result.success(service.list(keyword, status, orderNo));
    }

    @Operation(summary = "新增委外单")
    @PostMapping
    public Result<OcOutOrder> create(@RequestBody OcOutCreateRequest request) {
        return Result.success("委外单创建成功", service.create(request));
    }

    @Operation(summary = "委外单详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    @Operation(summary = "回货登记")
    @PostMapping("/{id}/receive")
    public Result<OcOutOrder> receive(@PathVariable Long id, @RequestBody OcActionRequest request) {
        return Result.success("回货登记成功", service.receive(id, request));
    }

    @Operation(summary = "仓库联动（委外发料出库 / 委外回货入库）")
    @PostMapping("/{id}/warehouse")
    public Result<Map<String, Object>> warehouse(@PathVariable Long id, @RequestBody OcActionRequest request) {
        return Result.success("仓库单据已生成并入账", service.warehouseAction(id, request));
    }
}