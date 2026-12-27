package com.chengtai.fashionmgmt.module.pl.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.pl.service.PlTaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 生产工序任务接口，按工序阶段提供裁剪、缝制、剪线、整烫和包装任务 CRUD。 */
@Tag(name = "生产工序任务")
@RestController
@RequestMapping("/api/pl/tasks")
@RequiredArgsConstructor
public class PlTaskController extends BaseCrudController<PlTask> {
    private final PlTaskService service;

    /**
     * 返回工序任务模块的业务 Service。
     */
    @Override
    protected BaseService<PlTask> service() {
        return service;
    }

    /**
     * 返回工序任务列表模糊查询使用的字段。
     */
    @Override
    protected String keywordField() {
        return "task_no";
    }

    /**
     * 返回工序任务模块名称，用于接口日志和 Swagger。
     */
    @Override
    protected String moduleName() {
        return "工序任务";
    }

    /**
     * 按工序阶段 stage 执行分页查询；stage 为空时查询全部工序任务。
     */
    @Override
    protected IPage<PlTask> pageData(long current, long size, String keyword, Integer stage) {
        return service.pageByStage(current, size, keyword, keywordField(), stage);
    }

    /** 工序任务分页：在阶段基础上支持生产计划号、订单号和计划起止日期区间筛选。 */
    @Override
    protected IPage<PlTask> pageData(long current, long size, String keyword, Integer stage,
                                     Map<String, Object> filters) {
        return service.pageByStage(current, size, keyword, keywordField(), stage, filters);
    }

    /** 工序任务编辑详情：返回任务、计划工序及小工序（含工序说明）。 */
    @Operation(summary = "工序任务编辑详情")
    @GetMapping("/{taskId}/detail")
    public Result<Map<String, Object>> detail(@PathVariable Long taskId) {
        return Result.success(service.taskDetail(taskId));
    }

    /**
     * 按生产计划 ID 查询全部工序任务。
     */
    @Operation(summary = "按生产计划查询工序任务")
    @GetMapping("/by-plan/{prodPlanId}")
    public Result<List<PlTask>> byPlan(@PathVariable Long prodPlanId) {
        return Result.success(service.listByPlanId(prodPlanId));
    }

    /** 组长领取任务：待下发 → 组长已领取。 */
    @Operation(summary = "组长领取任务")
    @PostMapping("/{taskId}/pickup")
    public Result<PlTask> pickup(@PathVariable Long taskId) {
        return Result.success("已领取", service.pickup(taskId));
    }

    /** 开工：待下发/已领取 → 生产中。 */
    @Operation(summary = "开工")
    @PostMapping("/{taskId}/start")
    public Result<PlTask> start(@PathVariable Long taskId) {
        return Result.success("已开工", service.start(taskId));
    }

    /** 完工：生产中 → 已完成。 */
    @Operation(summary = "完工")
    @PostMapping("/{taskId}/finish")
    public Result<PlTask> finish(@PathVariable Long taskId) {
        return Result.success("已完工", service.finish(taskId));
    }
}
