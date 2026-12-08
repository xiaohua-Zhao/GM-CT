package com.chengtai.fashionmgmt.module.pu.controller;

import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.dto.FinProgressResponse;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.service.PuOrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 采购订单接口，调用链：Controller -> Service -> Mapper -> t_pu_order。
 */
@Slf4j
@Tag(name = "采购订单")
@RestController
@RequestMapping("/api/pu/orders")
@RequiredArgsConstructor
public class PuOrderController extends BaseCrudController<PuOrder> {
    private final PuOrderService service;
    private final FinFlowService finFlowService;
    private final BusinessLogJson logJson;

    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    @GetMapping("/eligible-orders")
    public Result<List<OdOrder>> eligibleOrders(@RequestParam(required = false) String customerKeyword,
                                                @RequestParam(required = false) String orderNoKeyword,
                                                @RequestParam(required = false) String orderNameKeyword) {
        return Result.success(service.listEligibleOrders(customerKeyword, orderNoKeyword, orderNameKeyword));
    }


    /** 查询采购单真实付款进度，仅供采购详情只读展示，财务操作入口不在此接口。 */
    @GetMapping("/{id}/finance-progress")
    public Result<FinProgressResponse> financeProgress(@PathVariable Long id) {
        log.info("[PU_ORDER][FINANCE_PROGRESS][IN] id={}", id);
        FinProgressResponse result = finFlowService.purchaseProgress(id);
        log.info("[PU_ORDER][FINANCE_PROGRESS][OUT] id={} result={}", id, logJson.toJson(result));
        return Result.success(result);
    }

    /**
     * 返回采购订单模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<PuOrder> service() { return service; }

    /**
     * 返回采购订单列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "po_no"; }

    /**
     * 返回“采购订单”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "采购订单"; }
}
