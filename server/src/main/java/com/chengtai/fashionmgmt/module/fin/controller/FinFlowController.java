package com.chengtai.fashionmgmt.module.fin.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import com.chengtai.fashionmgmt.common.Result;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 资金流水接口。 */
@Tag(name = "资金流水")
@Slf4j
@RestController
@RequestMapping("/api/fin/flows")
@RequiredArgsConstructor
public class FinFlowController extends CodeAwareCrudController<FinFlow> {
    private final FinFlowService service;

    /**
     * 返回资金流水业务服务。
     */
    @Override
    protected BaseService<FinFlow> service() { return service; }

    /**
     * 返回资金流水列表模糊查询字段。
     */
    @Override
    protected String keywordField() { return "flow_no"; }

    /**
     * 返回资金流水模块名称。
     */
    @Override
    protected String moduleName() { return "资金流水"; }

    /**
     * 返回资金流水自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "FIN_FLOW"; }

    /**
     * 读取资金流水业务编码。
     */
    @Override
    protected String getBusinessCode(FinFlow entity) { return entity.getFlowNo(); }

    /**
     * 写回资金流水业务编码。
     */
    @Override
    protected void setBusinessCode(FinFlow entity, String code) { entity.setFlowNo(code); }

    /** 兼容应收应付列表的自定义筛选参数，原资金流水分页仍走通用查询。 */
    @Override
    protected IPage<FinFlow> pageData(long current, long size, String keyword, Integer stage,
                                      Map<String, Object> filters) {
        if (!FinFlowQuery.hasLedgerFilter(filters)) {
            return super.pageData(current, size, keyword, stage);
        }
        FinFlowQuery query = FinFlowQuery.fromMap(filters);
        query.setCurrent(current);
        query.setSize(size);
        if (keyword != null && !keyword.isBlank()) query.setKeyword(keyword);
        return service.pageLedger(query);
    }

    /** 资金流水通用汇总接口，供兼容旧调用方使用。 */
    @GetMapping("/summary")
    public Result<FinFlowSummary> summary(@RequestParam Map<String, Object> filters) {
        FinFlowQuery query = FinFlowQuery.fromMap(filters);
        query.setStatus(BizEnums.FinFlowStatus.AUDITED.getCode());
        log.info("[CONTROLLER][资金流水][SUMMARY][IN] filters={}", filters);
        FinFlowSummary result = service.summarizeLedger(query);
        log.info("[CONTROLLER][资金流水][SUMMARY][OUT] result={}", result);
        return Result.success(result);
    }

    /** 财务确认收款或付款流水并完成核销。 */
    @PostMapping("/{id}/confirm")
    public Result<FinFlow> confirm(@PathVariable Long id) {
        return Result.success("流水已确认并完成核销", service.confirm(id));
    }
}
