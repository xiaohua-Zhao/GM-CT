package com.chengtai.fashionmgmt.module.ms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseCrudController;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationOption;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationRequest;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrder;
import com.chengtai.fashionmgmt.module.ms.service.MsOrderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 其他事项接口，调用链：Controller -> Service -> Mapper -> ct_gm.t_ms_order。 */
@Slf4j
@Tag(name = "其他事项")
@RestController
@RequestMapping("/api/ms/orders")
@RequiredArgsConstructor
public class MsOrderController extends BaseCrudController<MsOrder> {
    private final MsOrderService service;

    /** 返回其他事项模块的业务 Service。 */
    @Override
    protected BaseService<MsOrder> service() {
        return service;
    }

    /** 返回其他事项列表模糊查询使用的字段。 */
    @Override
    protected String keywordField() {
        return "misc_no";
    }

    /** 返回其他事项模块名称，用于接口日志和 Swagger。 */
    @Override
    protected String moduleName() {
        return "其他事项";
    }

    /** 覆盖通用分页，支持事项类型、年度固定消费、风险等级、状态筛选。 */
    @Override
    protected IPage<MsOrder> pageData(long current, long size, String keyword, Integer stage, Map<String, Object> filters) {
        return service.pageMatters(current, size, keyword, filters);
    }

    /** 其他事项首页概览统计。 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        log.info("[CONTROLLER][其他事项][OVERVIEW][IN]");
        Map<String, Object> result = service.overview();
        log.info("[CONTROLLER][其他事项][OVERVIEW][OUT] result={}", result);
        return Result.success(result);
    }

    /** 查询可关联的财务单据候选：1 报账单、2 应收单、3 应付单。 */
    @GetMapping("/relation-options")
    public Result<List<MatterRelationOption>> relationOptions(@RequestParam Integer targetType,
                                                             @RequestParam(required = false) String keyword) {
        log.info("[CONTROLLER][其他事项][RELATION_OPTIONS][IN] targetType={} keyword={}", targetType, keyword);
        List<MatterRelationOption> result = service.relationOptions(targetType, keyword);
        log.info("[CONTROLLER][其他事项][RELATION_OPTIONS][OUT] count={}", result.size());
        return Result.success(result);
    }

    /** 查询某事项已关联的财务单据。 */
    @GetMapping("/{id}/relations")
    public Result<List<MatterRelationOption>> relations(@PathVariable Long id) {
        log.info("[CONTROLLER][其他事项][RELATIONS][IN] id={}", id);
        List<MatterRelationOption> result = service.listRelations(id);
        log.info("[CONTROLLER][其他事项][RELATIONS][OUT] id={} count={}", id, result.size());
        return Result.success(result);
    }

    /** 保存某事项关联的财务单据。 */
    @PutMapping("/{id}/relations")
    public Result<List<MatterRelationOption>> saveRelations(@PathVariable Long id,
                                                           @RequestBody List<MatterRelationRequest> requests) {
        log.info("[CONTROLLER][其他事项][RELATIONS_SAVE][IN] id={} count={}", id, requests == null ? 0 : requests.size());
        List<MatterRelationOption> result = service.saveRelations(id, requests);
        log.info("[CONTROLLER][其他事项][RELATIONS_SAVE][OUT] id={} count={}", id, result.size());
        return Result.success("关联单据已保存", result);
    }
}