package com.chengtai.fashionmgmt.module.fin.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettle;
import com.chengtai.fashionmgmt.module.fin.entity.FinSettleItem;
import com.chengtai.fashionmgmt.module.fin.service.FinSettleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 结算管理接口。 */
@Slf4j
@Tag(name = "结算管理")
@RestController
@RequestMapping("/api/fin/settles")
@RequiredArgsConstructor
public class FinSettleController extends CodeAwareCrudController<FinSettle> {
    private final FinSettleService service;

    /**
     * 返回结算管理业务服务。
     */
    @Override
    protected BaseService<FinSettle> service() { return service; }

    /**
     * 返回结算管理列表模糊查询字段。
     */
    @Override
    protected String keywordField() { return "settle_no"; }

    /**
     * 返回结算管理模块名称。
     */
    @Override
    protected String moduleName() { return "结算管理"; }

    /**
     * 返回结算管理自动编码业务类型。
     */
    @Override
    protected String codeBizType() { return "FIN_SETTLE"; }

    /**
     * 读取结算管理业务编码。
     */
    @Override
    protected String getBusinessCode(FinSettle entity) { return entity.getSettleNo(); }

    /**
     * 写回结算管理业务编码。
     */
    @Override
    protected void setBusinessCode(FinSettle entity, String code) { entity.setSettleNo(code); }

    /** 确认结算单。 */
    @PostMapping("/{id}/confirm")
    public Result<FinSettle> confirm(@PathVariable Long id) {
        log.info("[CONTROLLER][结算单][CONFIRM][IN] id={}", id);
        FinSettle result = service.confirm(id);
        log.info("[CONTROLLER][结算单][CONFIRM][OUT] settleNo={} status={}", result.getSettleNo(), result.getStatus());
        return Result.success("结算单已确认", result);
    }

    /** 作废结算单。 */
    @PostMapping("/{id}/void")
    public Result<FinSettle> voidSettle(@PathVariable Long id) {
        log.info("[CONTROLLER][结算单][VOID][IN] id={}", id);
        FinSettle result = service.voidSettle(id);
        log.info("[CONTROLLER][结算单][VOID][OUT] settleNo={} status={}", result.getSettleNo(), result.getStatus());
        return Result.success("结算单已作废", result);
    }

    /** 查询结算单明细。 */
    @GetMapping("/{id}/items")
    public Result<List<FinSettleItem>> items(@PathVariable Long id) {
        log.info("[CONTROLLER][结算单][ITEMS][IN] id={}", id);
        List<FinSettleItem> result = service.items(id);
        log.info("[CONTROLLER][结算单][ITEMS][OUT] id={} count={}", id, result.size());
        return Result.success(result);
    }
}
