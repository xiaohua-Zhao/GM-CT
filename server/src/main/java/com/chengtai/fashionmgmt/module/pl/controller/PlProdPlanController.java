package com.chengtai.fashionmgmt.module.pl.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pl.dto.PlanProgress;
import com.chengtai.fashionmgmt.module.pl.dto.PlMatReqTemplateItem;
import com.chengtai.fashionmgmt.module.pl.dto.PlMaterialReqGroup;
import com.chengtai.fashionmgmt.module.pl.dto.PlPlanRejectRequest;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import com.chengtai.fashionmgmt.module.pl.service.PlMaterialReqService;
import com.chengtai.fashionmgmt.module.pl.service.PlProdPlanService;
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

/** 生产计划接口，调用链：Controller -> Service -> Mapper -> ct_gm.t_pl_prod_plan。 */
@Tag(name = "生产计划")
@RestController
@RequestMapping("/api/pl/plans")
@RequiredArgsConstructor
public class PlProdPlanController extends BaseCrudController<PlProdPlan> {
    private final PlProdPlanService service;
    private final PlMaterialReqService materialReqService;

    @Override
    protected BaseService<PlProdPlan> service() {
        return service;
    }

    @Override
    protected String keywordField() {
        return "prod_plan_no";
    }

    @Override
    protected String moduleName() {
        return "生产计划";
    }

    /**
     * 分页查询支持按生产工序（stage=1~6）筛选，
     * 让裁剪、缝制、剪线、整烫、包装各自的流程页只看到本工序的计划。
     */
    @Override
    protected IPage<PlProdPlan> pageData(long current, long size, String keyword, Integer stage) {
        return service.page(current, size, keyword, keywordField(), stage);
    }

    /** 生产计划列表：除关键字和生产工序外，支持订单号、客户、归属部门、日期区间、状态、下达人/下达时间筛选。 */
    @Override
    protected IPage<PlProdPlan> pageData(long current, long size, String keyword, Integer stage,
                                         java.util.Map<String, Object> filters) {
        return service.page(current, size, keyword, keywordField(), stage, filters);
    }

    /** 生产计划下拉/关联展示通用只读选项，不要求生产计划页面权限。 */
    @GetMapping("/options")
    public Result<List<PlProdPlan>> options() {
        return Result.success(service.page(1, 1000, null, "prod_plan_no", null).getRecords());
    }

    /** 生产计划归属部门选项：只返回生产部下面的启用子部门。 */
    @Operation(summary = "查询生产计划归属部门选项")
    @GetMapping("/dept-options")
    public Result<List<CtDept>> deptOptions(@RequestParam(required = false) Long companyId) {
        return Result.success(service.listProductionDeptOptions(companyId));
    }

    @Operation(summary = "查询可排产订单")
    @GetMapping("/eligible-orders")
    public Result<IPage<OdOrder>> eligibleOrders(@RequestParam(defaultValue = "1") long current,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) Long unitId,
                                                  @RequestParam(required = false) String orderDateStart,
                                                  @RequestParam(required = false) String orderDateEnd,
                                                  @RequestParam(required = false) String deliveryDateStart,
                                                  @RequestParam(required = false) String deliveryDateEnd,
                                                  @RequestParam(required = false) Integer prodProcess) {
        return Result.success(service.pageEligibleOrders(current, size, keyword, unitId,
                orderDateStart, orderDateEnd, deliveryDateStart, deliveryDateEnd, prodProcess));
    }

    /** 新增生产计划选择订单后加载订单明细，权限跟随生产计划新增，不要求订单查看权限。 */
    @Operation(summary = "查询可排产订单明细")
    @GetMapping("/eligible-orders/{orderId}/detail")
    public Result<java.util.Map<String, Object>> eligibleOrderDetail(@PathVariable Long orderId,
                                                                    @RequestParam(required = false) Integer prodProcess) {
        return Result.success(service.eligibleOrderDetail(orderId, prodProcess));
    }

    /** 查询某生产计划的工序清单（t_pl_plan_process）。 */
    @Operation(summary = "查询计划工序")
    @GetMapping("/{prodPlanId}/processes")
    public Result<List<PlPlanProcess>> processes(@PathVariable Long prodPlanId) {
        return Result.success(service.listProcesses(prodPlanId));
    }

    /** 保存某生产计划的工序清单：整体覆盖，有报工进度的工序不允许调整。 */
    @Operation(summary = "保存计划工序")
    @PostMapping("/{prodPlanId}/processes")
    public Result<List<PlPlanProcess>> saveProcesses(@PathVariable Long prodPlanId,
                                                     @RequestBody List<PlPlanProcess> rows) {
        return Result.success("保存成功", service.saveProcesses(prodPlanId, rows));
    }

    /** 查询某生产计划下的全部领料单（同一 req_no 的多行明细聚合成一张单）。 */
    @Operation(summary = "查询计划领料单")
    @GetMapping("/{prodPlanId}/material-reqs")
    public Result<List<PlMaterialReqGroup>> materialReqs(@PathVariable Long prodPlanId) {
        return Result.success(materialReqService.listByPlan(prodPlanId));
    }

    /** 按订单款式用料生成领料明细模板。 */
    @Operation(summary = "领料明细模板")
    @GetMapping("/{prodPlanId}/material-req/template")
    public Result<List<PlMatReqTemplateItem>> materialReqTemplate(@PathVariable Long prodPlanId) {
        PlProdPlan plan = service.findById(prodPlanId);
        if (plan == null) {
            return Result.success(List.of());
        }
        return Result.success(materialReqService.buildTemplate(prodPlanId));
    }

    /** 保存领料单（新增生成单号，覆盖复用原单号），只登记不扣库存。 */
    @Operation(summary = "保存领料单")
    @PostMapping("/{prodPlanId}/material-req")
    public Result<PlMaterialReqGroup> saveMaterialReq(@PathVariable Long prodPlanId,
                                                      @RequestBody PlMaterialReqGroup request) {
        return Result.success(materialReqService.save(prodPlanId, request));
    }

    /** 组长/生产主管确认领料：按领料单生成出库单并扣库存；库存不足时可选择登记欠料。 */
    @Operation(summary = "确认领料")
    @PostMapping("/{prodPlanId}/material-reqs/confirm-pick")
    public Result<PlMaterialReqGroup> confirmPick(@PathVariable Long prodPlanId,
                                                  @RequestParam String reqNo,
                                                  @RequestParam(defaultValue = "false") boolean allowShortage) {
        return Result.success(materialReqService.confirmPick(prodPlanId, reqNo, allowShortage));
    }

    /** 继续领料：复制原领料单物料明细生成新领料单，需求数量由操作人填写。 */
    @Operation(summary = "继续领料")
    @PostMapping("/{prodPlanId}/material-reqs/continue")
    public Result<PlMaterialReqGroup> continueReq(@PathVariable Long prodPlanId,
                                                  @RequestParam String reqNo) {
        return Result.success(materialReqService.continueReq(prodPlanId, reqNo));
    }

    /** 补发欠料：按领料明细行补发出库，生成领料出库单并核销对应欠料。 */
    @Operation(summary = "补发欠料")
    @PostMapping("/{prodPlanId}/material-shortages/{materialReqId}/issue")
    public Result<PlMaterialReqGroup> issueShortage(@PathVariable Long prodPlanId,
                                                    @PathVariable Long materialReqId,
                                                    @RequestParam java.math.BigDecimal qty) {
        return Result.success(materialReqService.issueShortage(prodPlanId, materialReqId, qty));
    }

    /** 核销/关闭欠料：生产主管确认不再补发。 */
    @Operation(summary = "核销欠料")
    @PostMapping("/{prodPlanId}/material-shortages/{materialReqId}/close")
    public Result<PlMaterialReqGroup> closeShortage(@PathVariable Long prodPlanId,
                                                    @PathVariable Long materialReqId,
                                                    @RequestParam(required = false) String remark) {
        return Result.success(materialReqService.closeShortage(prodPlanId, materialReqId, remark));
    }

    /** 退料：按领料明细行生成退料入库单并回加库存。 */
    @Operation(summary = "生产退料")
    @PostMapping("/{prodPlanId}/material-reqs/{materialReqId}/return")
    public Result<PlMaterialReqGroup> returnMaterial(@PathVariable Long prodPlanId,
                                                     @PathVariable Long materialReqId,
                                                     @RequestParam java.math.BigDecimal qty,
                                                     @RequestParam(required = false) String remark) {
        return Result.success(materialReqService.returnMaterial(prodPlanId, materialReqId, qty, remark));
    }

    /** 作废领料单（已发料/部分发料不可作废）。 */
    @Operation(summary = "作废领料单")
    @PostMapping("/{prodPlanId}/material-reqs/void")
    public Result<PlMaterialReqGroup> voidMaterialReq(@PathVariable Long prodPlanId,
                                                      @RequestParam String reqNo) {
        return Result.success(materialReqService.voidReq(prodPlanId, reqNo));
    }

    /** 工序组长批量确认领料：每张都必须已出库，任一张不合格整批回滚。 */
    @Operation(summary = "批量确认领料")
    @PostMapping("/{prodPlanId}/material-reqs/batch-confirm")
    public Result<List<PlMaterialReqGroup>> confirmPickBatch(@PathVariable Long prodPlanId,
                                                             @RequestBody List<String> reqNos) {
        return Result.success("确认成功", materialReqService.confirmPickBatch(prodPlanId, reqNos));
    }

    /**
     * 工序组长驳回生产计划：计划置已驳回，该工序的计划工序与工序任务同步置驳回，并记录原因。
     */
    @Operation(summary = "驳回生产计划")
    @PostMapping("/{prodPlanId}/reject")
    public Result<PlProdPlan> reject(@PathVariable Long prodPlanId,
                                     @RequestBody PlPlanRejectRequest request) {
        return Result.success("已驳回", service.reject(prodPlanId,
                request == null ? null : request.getProcessStage(),
                request == null ? null : request.getReason()));
    }

    /** 撤销驳回：计划回到待下发/待生产，工序行与任务按实际进度还原。 */
    @Operation(summary = "撤销驳回")
    @PostMapping("/{prodPlanId}/reopen")
    public Result<PlProdPlan> reopen(@PathVariable Long prodPlanId) {
        return Result.success("已撤销驳回", service.reopen(prodPlanId));
    }

    /** 下发生产：只生成待确认的出库流水并把计划置待生产，不校验、不扣库存。 */
    @Operation(summary = "下发生产")
    @PostMapping("/{prodPlanId}/release")
    public Result<PlProdPlan> release(@PathVariable Long prodPlanId) {
        return Result.success(service.release(prodPlanId));
    }

    /** 批量查询计划进度：总完成率与每道工序、每道小工序的累计完成量。 */
    @Operation(summary = "批量查询计划进度")
    @PostMapping("/progress-batch")
    public Result<List<PlanProgress>> progressBatch(@RequestBody List<Long> prodPlanIds) {
        return Result.success(service.progressBatch(prodPlanIds));
    }
}
