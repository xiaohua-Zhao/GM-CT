package com.chengtai.fashionmgmt.module.pl.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeDetail;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeGenerateRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeOptions;
import com.chengtai.fashionmgmt.module.pl.dto.QrCodeRow;
import com.chengtai.fashionmgmt.module.pl.dto.QrRevokeRequest;
import com.chengtai.fashionmgmt.module.pl.dto.QrScanRequest;
import com.chengtai.fashionmgmt.module.pl.entity.PlQrCode;
import com.chengtai.fashionmgmt.module.pl.service.PlQrCodeService;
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

/** 扫码计件二维码接口。 */
@Tag(name = "扫码计件二维码")
@RestController
@RequestMapping("/api/pl/qr-codes")
@RequiredArgsConstructor
public class PlQrCodeController {

    private final PlQrCodeService service;

    @Operation(summary = "二维码分页列表")
    @GetMapping("/page")
    public Result<IPage<QrCodeRow>> page(@RequestParam(defaultValue = "1") long current,
                                         @RequestParam(defaultValue = "20") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String dateFrom,
                                         @RequestParam(required = false) String dateTo) {
        return Result.success(service.page(current, size, keyword, status, dateFrom, dateTo));
    }

    @Operation(summary = "可生成二维码的订单与款式选项")
    @GetMapping("/options")
    public Result<QrCodeOptions> options() {
        return Result.success(service.options());
    }

    @Operation(summary = "生产订单弹框分页查询")
    @GetMapping("/eligible-orders")
    public Result<IPage<QrCodeOptions.OrderOption>> eligibleOrders(@RequestParam(defaultValue = "1") long current,
                                                                   @RequestParam(defaultValue = "10") long size,
                                                                   @RequestParam(required = false) String keyword,
                                                                   @RequestParam(required = false) Integer status,
                                                                   @RequestParam(required = false) Long unitId,
                                                                   @RequestParam(required = false) String orderDateStart,
                                                                   @RequestParam(required = false) String orderDateEnd,
                                                                   @RequestParam(required = false) String deliveryDateStart,
                                                                   @RequestParam(required = false) String deliveryDateEnd) {
        return Result.success(service.orderPage(current, size, keyword, status, unitId,
                orderDateStart, orderDateEnd, deliveryDateStart, deliveryDateEnd));
    }

    @Operation(summary = "生成二维码")
    @PostMapping("/generate")
    public Result<QrCodeDetail> generate(@RequestBody QrCodeGenerateRequest request) {
        return Result.success("二维码已生成", service.generate(request));
    }

    @Operation(summary = "二维码详情与工序进度")
    @GetMapping("/{id}")
    public Result<QrCodeDetail> detail(@PathVariable Long id) {
        return Result.success(service.detail(id));
    }

    @Operation(summary = "扫码页按二维码编号读取")
    @GetMapping("/by-no/{qrNo}")
    public Result<QrCodeDetail> byNo(@PathVariable String qrNo) {
        return Result.success(service.byNo(qrNo));
    }

    @Operation(summary = "扫码确认报工（固定扣一包）")
    @PostMapping("/scan")
    public Result<QrCodeDetail> scan(@RequestBody QrScanRequest request) {
        return Result.success("已记录报工，等待组长确认", service.scan(request));
    }

    @Operation(summary = "组长撤销扫码记录")
    @PostMapping("/revoke")
    public Result<QrCodeDetail> revoke(@RequestBody QrRevokeRequest request) {
        return Result.success("已撤销扫码记录", service.revoke(request));
    }

    @Operation(summary = "作废二维码")
    @PostMapping("/{id}/void")
    public Result<QrCodeDetail> voidQr(@PathVariable Long id) {
        return Result.success("二维码已作废", service.voidQr(id));
    }

    @Operation(summary = "标签打印数据")
    @GetMapping("/labels")
    public Result<List<PlQrCode>> labels(@RequestParam String ids) {
        return Result.success(service.labels(ids));
    }
}