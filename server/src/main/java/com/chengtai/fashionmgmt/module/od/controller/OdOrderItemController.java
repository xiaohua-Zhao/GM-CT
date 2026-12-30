package com.chengtai.fashionmgmt.module.od.controller;

import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.od.mapper.OdOrderMapper;
import com.chengtai.fashionmgmt.module.od.service.OdOrderItemService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 订单明细接口，调用链：Controller -> Service -> Mapper -> t_od_order_item。
 */
@Slf4j
@Tag(name = "订单明细")
@RestController
@RequestMapping("/api/od/order-items")
@RequiredArgsConstructor
public class OdOrderItemController extends BaseCrudController<OdOrderItem> {
    private final OdOrderItemService service;
    private final OdOrderMapper orderMapper;
    private final BusinessLogJson logJson;

    /**
     * 返回订单明细模块的业务 Service，供通用 CRUD 基类完成分层调用。
     */
    @Override
    protected BaseService<OdOrderItem> service() { return service; }

    /**
     * 返回订单明细列表模糊查询使用的数据库字段名。
     */
    @Override
    protected String keywordField() { return "style_code"; }

    /**
     * 返回“订单明细”模块名称，用于接口日志、Swagger 描述和错误提示。
     */
    @Override
    protected String moduleName() { return "订单明细"; }

    /** 按订单ID查询全部明细。 */
    /** 按订单查询明细，并记录订单ID和返回结果。 */
    @GetMapping("/by-order/{orderId}")
    public Result<java.util.List<OdOrderItem>> byOrder(@PathVariable Long orderId) {
        if (orderMapper.selectById(orderId) == null) {
            throw new BusinessValidationException("订单不存在或无权访问");
        }
        log.info("[CONTROLLER][订单明细][BY_ORDER][IN] class={} method={} orderId={}", getClass().getSimpleName(), "byOrder", orderId);
        java.util.List<OdOrderItem> result = service.listByOrderId(orderId);
        log.info("[CONTROLLER][订单明细][BY_ORDER][OUT] class={} method={} orderId={} count={} result={}", getClass().getSimpleName(), "byOrder", orderId, result.size(), logJson.toJson(result));
        return Result.success(result);
    }

    /** 订单详情-订单明细-修改款式明细：读取当前款式的工价列表和物料列表。 */
    @Operation(summary = "查询订单明细款式工价与物料", description = "返回订单明细对应款式的工序工价列表和物料列表")
    @GetMapping("/{itemId}/style-detail")
    public Result<Map<String, Object>> styleDetail(@PathVariable Long itemId) {
        log.info("[CONTROLLER][订单明细][STYLE_DETAIL][IN] class={} method={} itemId={}", getClass().getSimpleName(), "styleDetail", itemId);
        Map<String, Object> result = service.getStyleDetail(itemId);
        log.info("[CONTROLLER][订单明细][STYLE_DETAIL][OUT] itemId={} styleId={} processes={} materials={}",
                itemId, result.get("styleId"),
                result.get("processes") instanceof List<?> list ? list.size() : 0,
                result.get("materials") instanceof List<?> list ? list.size() : 0);
        return Result.success(result);
    }

    /** 订单详情-订单明细-修改款式明细：保存当前款式的工序工价和标准工时。 */
    @Operation(summary = "保存款式工序工价与工时", description = "按订单明细对应的款式更新工序计件工价和标准工时")
    @PutMapping("/{itemId}/style-processes")
    public Result<Map<String, Object>> updateStyleProcesses(@PathVariable Long itemId,
                                                            @RequestBody List<SysStyleProcess> rows) {
        log.info("[CONTROLLER][订单明细][STYLE_PROCESS_UPDATE][IN] class={} method={} itemId={} rows={}",
                getClass().getSimpleName(), "updateStyleProcesses", itemId, rows == null ? 0 : rows.size());
        Map<String, Object> result = service.updateStyleProcesses(itemId, rows);
        log.info("[CONTROLLER][订单明细][STYLE_PROCESS_UPDATE][OUT] itemId={} styleId={}", itemId, result.get("styleId"));
        return Result.success("款式工价和工时已保存", result);
    }
}
