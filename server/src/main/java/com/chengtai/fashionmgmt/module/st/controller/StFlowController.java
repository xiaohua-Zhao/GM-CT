package com.chengtai.fashionmgmt.module.st.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import com.chengtai.fashionmgmt.module.st.service.StFlowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 出入库流水接口。 */
@Tag(name = "出入库流水")
@RestController
@RequestMapping("/api/st/flows")
@RequiredArgsConstructor
public class StFlowController extends CodeAwareCrudController<StFlow> {
    private final StFlowService service;

    /**
     * 返回出入库流水业务服务。
     */
    @Override
    protected BaseService<StFlow> service() { return service; }

    /**
     * 返回出入库流水列表模糊查询字段。
     */
    @Override
    protected String keywordField() { return "item_name"; }

    /**
     * 返回出入库流水模块名称。
     */
    @Override
    protected String moduleName() { return "出入库流水"; }

    /**
     * 返回出入库流水自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "STOCK_FLOW"; }

    /**
     * 读取出入库流水业务编码。
     */
    @Override
    protected String getBusinessCode(StFlow entity) { return entity.getFlowNo(); }

    /**
     * 写回出入库流水业务编码。
     */
    @Override
    protected void setBusinessCode(StFlow entity, String code) { entity.setFlowNo(code); }

    /**
     * 确认出入库单：同一单号全部明细整体过账。
     * 出库时整单校验库存，不足则整单拒绝、不扣减；入库时增加或新建库存行。
     */
    @Operation(summary = "确认出入库")
    @PostMapping("/{flowNo}/confirm")
    public Result<Void> confirm(@PathVariable String flowNo) {
        service.confirm(flowNo);
        return Result.success("确认成功", null);
    }

    /** 批量确认出入库单：请求体为出入库单号数组。 */
    @Operation(summary = "批量确认出入库")
    @PostMapping("/batch-confirm")
    public Result<Void> batchConfirm(@org.springframework.web.bind.annotation.RequestBody java.util.List<String> flowNos) {
        service.batchConfirm(flowNos);
        return Result.success("批量确认成功", null);
    }
}
