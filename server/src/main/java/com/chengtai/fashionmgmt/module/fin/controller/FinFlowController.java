package com.chengtai.fashionmgmt.module.fin.controller;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.common.CodeAwareCrudController;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinInvoice;
import com.chengtai.fashionmgmt.module.fin.service.FinFlowService;
import com.chengtai.fashionmgmt.common.Result;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.fin.dto.FinAdjustRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinBatchInvoiceRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowDetailResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinFlowSummary;
import com.chengtai.fashionmgmt.module.fin.dto.FinInvoiceRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinQuickRecordRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
        // 资金流水列表固定带 scope=flows，走通用字段筛选（支持流水类型、结清状态、审核状态、业务日期区间）。
        if (filters != null && "flows".equals(String.valueOf(filters.get("scope")))) {
            return super.pageData(current, size, keyword, stage, filters);
        }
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

    /** 应收/应付开票：登记发票并回写已开票金额。 */
    @PostMapping("/{id}/invoice")
    public Result<FinFlow> issueInvoice(@PathVariable Long id, @RequestBody FinInvoiceRequest request) {
        log.info("[CONTROLLER][流水][INVOICE][IN] id={} request={}", id, request);
        FinFlow result = service.issueInvoice(id, request);
        log.info("[CONTROLLER][流水][INVOICE][OUT] flowNo={} invoiceNo={} invoicedAmount={}",
                result.getFlowNo(), result.getInvoiceNo(), result.getInvoicedAmount());
        return Result.success("开票已登记", result);
    }

    /** 应收/应付多行合并开票：勾选多条同一往来单位的应收或应付，生成一张发票并分摊回写已开票金额。 */
    @PostMapping("/batch-invoice")
    public Result<FinInvoice> issueBatchInvoice(@RequestBody FinBatchInvoiceRequest request) {
        log.info("[CONTROLLER][流水][BATCH_INVOICE][IN] request={}", request);
        FinInvoice result = service.issueBatchInvoice(request);
        log.info("[CONTROLLER][流水][BATCH_INVOICE][OUT] invoiceId={} invoiceNo={} totalAmount={}",
                result.getId(), result.getInvoiceNo(), result.getTotalAmount());
        return Result.success("发票已生成", result);
    }

    /** 应收/应付金额调整。 */
    @PostMapping("/{id}/adjust")
    public Result<FinFlow> adjust(@PathVariable Long id, @RequestBody FinAdjustRequest request) {
        log.info("[CONTROLLER][流水][ADJUST][IN] id={} request={}", id, request);
        FinFlow result = service.adjust(id, request);
        log.info("[CONTROLLER][流水][ADJUST][OUT] flowNo={} amount={} taxAmount={}",
                result.getFlowNo(), result.getAmount(), result.getTaxAmount());
        return Result.success("金额已调整", result);
    }

    /** 应收/应付明细：本单 + 收付款记录 + 发票记录。 */
    @GetMapping("/{id}/detail")
    public Result<FinFlowDetailResponse> detail(@PathVariable Long id) {
        log.info("[CONTROLLER][流水][DETAIL][IN] id={}", id);
        FinFlowDetailResponse result = service.detail(id);
        log.info("[CONTROLLER][流水][DETAIL][OUT] flowNo={} receipts={} invoices={}",
                result.getFlow().getFlowNo(), result.getReceipts().size(), result.getInvoices().size());
        return Result.success(result);
    }

    /** 收付款流水快捷登记（收款/付款/费用/其他收入）。 */
    @PostMapping("/quick-record")
    public Result<FinFlow> quickRecord(@RequestBody FinQuickRecordRequest request) {
        log.info("[CONTROLLER][流水][QUICK][IN] request={}", request);
        FinFlow result = service.quickRecord(request);
        log.info("[CONTROLLER][流水][QUICK][OUT] flowNo={} flowType={} amount={}",
                result.getFlowNo(), result.getFlowType(), result.getAmount());
        return Result.success("流水已登记", result);
    }
}
