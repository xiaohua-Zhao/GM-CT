package com.chengtai.fashionmgmt.module.pu.controller;

import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.dto.FinProgressResponse;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pu.dto.PuReviewRequest;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;
import com.chengtai.fashionmgmt.module.pu.service.PuOrderService;
import com.chengtai.fashionmgmt.module.pu.service.PuReceiptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    private final PuReceiptService receiptService;
    private final FinFlowService finFlowService;
    private final BusinessLogJson logJson;

    /** 流程 A：提交评审，指定评审人。 */
    @Operation(summary = "提交评审")
    @PostMapping("/{id}/submit-review")
    public Result<PuOrder> submitReview(@PathVariable Long id, @RequestBody(required = false) PuReviewRequest body) {
        log.info("[PU_ORDER][SUBMIT_REVIEW][IN] id={} body={}", id, logJson.toJson(body));
        PuOrder result = service.submitReview(id, body == null ? null : body.getReviewerId());
        return Result.success("已提交评审", result);
    }

    /** 流程 B：本人直接评审通过，进入采购中。 */
    @Operation(summary = "本人直接评审通过")
    @PostMapping("/{id}/self-approve")
    public Result<PuOrder> selfApprove(@PathVariable Long id) {
        log.info("[PU_ORDER][SELF_APPROVE][IN] id={}", id);
        return Result.success("评审通过，已进入采购中", service.selfApprove(id));
    }

    /** 评审人评审：通过或填写原因不通过。 */
    @Operation(summary = "评审人评审")
    @PostMapping("/{id}/review")
    public Result<PuOrder> review(@PathVariable Long id, @RequestBody PuReviewRequest body) {
        log.info("[PU_ORDER][REVIEW][IN] id={} body={}", id, logJson.toJson(body));
        PuOrder result = service.review(id, body == null ? null : body.getResult(), body == null ? null : body.getReason());
        return Result.success(Integer.valueOf(2).equals(body == null ? null : body.getResult()) ? "评审不通过，已退回修改" : "评审通过，已进入采购中", result);
    }

    /** 撤回已提交的评审。 */
    @Operation(summary = "撤回评审")
    @PostMapping("/{id}/withdraw-review")
    public Result<PuOrder> withdrawReview(@PathVariable Long id) {
        log.info("[PU_ORDER][WITHDRAW_REVIEW][IN] id={}", id);
        return Result.success("已撤回评审", service.withdrawReview(id));
    }

    /** 关闭采购单（仅评审阶段且无到货记录）。 */
    @Operation(summary = "关闭采购单")
    @PostMapping("/{id}/close")
    public Result<PuOrder> close(@PathVariable Long id) {
        log.info("[PU_ORDER][CLOSE][IN] id={}", id);
        return Result.success("采购单已关闭", service.close(id));
    }

    /** 手动确认到货完成（部分到货且无待入库确认的到货单时）。 */
    @Operation(summary = "确认到货完成")
    @PostMapping("/{id}/arrive-finish")
    public Result<PuOrder> arriveFinish(@PathVariable Long id) {
        log.info("[PU_ORDER][ARRIVE_FINISH][IN] id={}", id);
        return Result.success("已确认到货完成", receiptService.finishArrival(id));
    }

    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    @GetMapping("/eligible-orders")
    public Result<List<OdOrder>> eligibleOrders(@RequestParam(required = false) String customerKeyword,
                                                @RequestParam(required = false) String orderNoKeyword,
                                                @RequestParam(required = false) String orderNameKeyword) {
        return Result.success(service.listEligibleOrders(customerKeyword, orderNoKeyword, orderNameKeyword));
    }


    /** 采购详情回显已关联订单，权限跟随采购页面，不要求订单查看权限。 */
    @GetMapping("/related-order/{orderId}")
    public Result<OdOrder> relatedOrder(@PathVariable Long orderId) {
        return Result.success(service.relatedOrder(orderId));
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
     * 采购订单列表：支持采购单号关键字、供应商、状态、关联订单、采购类型和采购日期区间筛选。
     */
    @Override
    protected com.baomidou.mybatisplus.core.metadata.IPage<PuOrder> pageData(
            long current, long size, String keyword, Integer stage, java.util.Map<String, Object> filters) {
        return service.pageOrders(current, size, keyword, keywordField(), filters);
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
