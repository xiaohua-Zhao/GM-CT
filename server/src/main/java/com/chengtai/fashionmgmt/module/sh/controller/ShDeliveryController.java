package com.chengtai.fashionmgmt.module.sh.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.sh.dto.ShDeliveryCreateRequest;
import com.chengtai.fashionmgmt.module.sh.entity.ShDelivery;
import com.chengtai.fashionmgmt.module.sh.entity.ShDeliveryItem;
import com.chengtai.fashionmgmt.module.sh.service.ShDeliveryService;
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

/** 成品发货、出库和签收接口。 */
@Tag(name = "成品发货")
@RestController
@RequestMapping("/api/sh/deliveries")
@RequiredArgsConstructor
public class ShDeliveryController {
    private final ShDeliveryService service;

    @Operation(summary = "发货单分页")
    @GetMapping("/page")
    public Result<IPage<ShDelivery>> page(@RequestParam(defaultValue = "1") long current,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam Map<String, Object> filters) {
        return Result.success(service.pageWithFilters(current, size, keyword, "delivery_no", filters));
    }

    @Operation(summary = "发货单选择订单后读取订单明细")
    @GetMapping("/order-items/{orderId}")
    public Result<Map<String, Object>> orderDetail(@PathVariable Long orderId) {
        return Result.success(service.orderDetail(orderId));
    }

    @Operation(summary = "发货单详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        ShDelivery delivery = service.findById(id);
        if (delivery == null) throw new BusinessValidationException("发货单不存在");
        List<ShDeliveryItem> items = service.items(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("delivery", delivery);
        result.put("items", items);
        return Result.success(result);
    }

    @Operation(summary = "创建发货单草稿")
    @PostMapping
    public Result<ShDelivery> create(@RequestBody ShDeliveryCreateRequest request) {
        return Result.success("发货单已创建", service.createDraft(request));
    }

    @Operation(summary = "确认发货出库并生成应收")
    @PostMapping("/{id}/confirm")
    public Result<ShDelivery> confirm(@PathVariable Long id) {
        return Result.success("成品已出库，应收已生成", service.confirm(id));
    }

    @Operation(summary = "客户签收")
    @PostMapping("/{id}/sign")
    public Result<ShDelivery> sign(@PathVariable Long id) {
        return Result.success("客户签收已登记", service.sign(id));
    }
}
