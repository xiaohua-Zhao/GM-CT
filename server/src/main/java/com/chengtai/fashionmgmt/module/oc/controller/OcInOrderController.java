package com.chengtai.fashionmgmt.module.oc.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.oc.dto.OcActionRequest;
import com.chengtai.fashionmgmt.module.oc.dto.OcInCreateRequest;
import com.chengtai.fashionmgmt.module.oc.entity.OcInOrder;
import com.chengtai.fashionmgmt.module.oc.service.OcInService;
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

/** 受托加工单接口：列表、新增、详情、交付、仓库联动。 */
@Tag(name = "受托加工")
@RestController
@RequestMapping("/api/oc/in-orders")
@RequiredArgsConstructor
public class OcInOrderController {
    private final OcInService service;

    @Operation(summary = "受托列表")
    @GetMapping("/list")
    public Result<List<OcInOrder>> list(@RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Integer status) {
        return Result.success(service.list(keyword, status));
    }

    @Operation(summary = "新增受托单")
    @PostMapping
    public Result<OcInOrder> create(@RequestBody OcInCreateRequest request) {
        return Result.success("受托单创建成功", service.create(request));
    }

    @Operation(summary = "受托单详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    @Operation(summary = "成品交付登记")
    @PostMapping("/{id}/deliver")
    public Result<OcInOrder> deliver(@PathVariable Long id, @RequestBody OcActionRequest request) {
        return Result.success("成品交付登记成功", service.deliver(id, request));
    }

    @Operation(summary = "仓库联动（客户来料入库 / 生产领料出库 / 成品交付出库）")
    @PostMapping("/{id}/warehouse")
    public Result<Map<String, Object>> warehouse(@PathVariable Long id, @RequestBody OcActionRequest request) {
        return Result.success("仓库单据已生成并入账", service.warehouseAction(id, request));
    }
}