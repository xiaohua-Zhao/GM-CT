package com.chengtai.fashionmgmt.module.wg.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.wg.dto.GenerateBillByOrderRequest;
import com.chengtai.fashionmgmt.module.wg.dto.SubmitFinanceRequest;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import com.chengtai.fashionmgmt.module.wg.service.WgBillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 工资单接口。 */
@Tag(name = "工资单")
@RestController
@RequestMapping("/api/wg/bills")
@RequiredArgsConstructor
public class WgBillController extends CodeAwareCrudController<WgBill> {
    private final WgBillService service;

    /**
     * 返回工资单业务服务。
     */
    @Override
    protected BaseService<WgBill> service() { return service; }

    /**
     * 返回工资单列表模糊查询字段。
     */
    @Override
    protected String keywordField() { return "bill_no"; }

    /**
     * 返回工资单模块名称。
     */
    @Override
    protected String moduleName() { return "工资单"; }

    /**
     * 返回工资单自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "WAGE_BILL"; }

    /**
     * 读取工资单业务编码。
     */
    @Override
    protected String getBusinessCode(WgBill entity) { return entity.getBillNo(); }

    /**
     * 写回工资单业务编码。
     */
    @Override
    protected void setBusinessCode(WgBill entity, String code) { entity.setBillNo(code); }

    /** 按工资月份把报工流水汇总成工资单（计件口径，已发放的工资单跳过）。 */
    @Operation(summary = "按月汇总生成工资单")
    @PostMapping("/generate")
    public Result<Integer> generateByPeriod(@RequestParam String period,
                                            @RequestParam(required = false) Long deptId) {
        return Result.success("已汇总", service.generateByPeriod(period, deptId));
    }

    /** 按订单生成工资单的候选已完工/已关闭订单，权限跟随工资单页面。 */
    @Operation(summary = "查询可生成工资单的订单")
    @GetMapping("/eligible-orders")
    public Result<List<OdOrder>> eligibleOrders() {
        return Result.success(service.eligibleOrders());
    }

    /** 按订单汇总已确认报工生成工资单（唯一累计点，生成后报工置为已结算）。 */
    @Operation(summary = "按订单生成工资单")
    @PostMapping("/generate-by-order")
    public Result<Map<String, Object>> generateByOrder(@RequestBody GenerateBillByOrderRequest request) {
        return Result.success("已生成", service.generateByOrder(request.getOrderId(), request.getRemark()));
    }

    /** 把选中的草稿工资单打包成发放批次，提交财务申请工资。 */
    @Operation(summary = "工资单提交财务")
    @PostMapping("/submit-finance")
    public Result<Map<String, Object>> submitFinance(@RequestBody SubmitFinanceRequest request) {
        return Result.success("已提交财务", service.submitFinance(request.getBillIds()));
    }
}
