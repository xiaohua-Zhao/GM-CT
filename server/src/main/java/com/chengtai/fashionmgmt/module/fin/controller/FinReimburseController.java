package com.chengtai.fashionmgmt.module.fin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.dto.FinPaymentFlowDetail;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseAttachmentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseInitResponse;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimbursePaymentRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseQuery;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRejectRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseRelationOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseSaveRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinReimburseFlowOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburse;
import com.chengtai.fashionmgmt.module.fin.entity.FinReimburseLog;
import com.chengtai.fashionmgmt.module.fin.service.FinReimburseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysAttach;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 财务报账管理接口。 */
@Tag(name = "报账管理")
@Slf4j
@RestController
@RequestMapping("/api/fin/reimbursements")
@RequiredArgsConstructor
public class FinReimburseController {
    private final FinReimburseService service;

    @GetMapping("/page")
    public Result<IPage<FinReimburse>> page(@ModelAttribute FinReimburseQuery query) {
        log.info("[CONTROLLER][报账管理][PAGE][IN] query={}", query);
        IPage<FinReimburse> result = service.pageReimbursements(query);
        log.info("[CONTROLLER][报账管理][PAGE][OUT] total={} pages={}", result.getTotal(), result.getPages());
        return Result.success(result);
    }

    @GetMapping("/init")
    public Result<FinReimburseInitResponse> init() {
        log.info("[CONTROLLER][报账管理][INIT][IN]");
        return Result.success(service.init());
    }

    @GetMapping("/relation-options")
    public Result<List<FinReimburseRelationOption>> relationOptions(@RequestParam Integer relatedType,
                                                                    @RequestParam(required = false) String keyword) {
        log.info("[CONTROLLER][报账管理][RELATION_OPTIONS][IN] relatedType={} keyword={}", relatedType, keyword);
        return Result.success(service.relationOptions(relatedType, keyword));
    }

    @GetMapping("/flow-options")
    public Result<List<FinReimburseFlowOption>> flowOptions() {
        log.info("[CONTROLLER][报账管理][FLOW_OPTIONS][IN]");
        List<FinReimburseFlowOption> result = service.flowOptions();
        log.info("[CONTROLLER][报账管理][FLOW_OPTIONS][OUT] count={}", result.size());
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<FinReimburse> detail(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][DETAIL][IN] id={}", id);
        return Result.success(service.detail(id));
    }

    @PostMapping
    public Result<FinReimburse> create(@RequestBody FinReimburseSaveRequest request) {
        log.info("[CONTROLLER][报账管理][CREATE][IN] request={}", request);
        return Result.success("报账单创建成功", service.create(request));
    }

    @PutMapping("/{id}")
    public Result<FinReimburse> update(@PathVariable Long id, @RequestBody FinReimburseSaveRequest request) {
        log.info("[CONTROLLER][报账管理][UPDATE][IN] id={} request={}", id, request);
        return Result.success("报账单修改成功", service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][DELETE][IN] id={}", id);
        service.delete(id);
        return Result.success("报账单已删除", null);
    }

    @PostMapping("/{id}/submit")
    public Result<FinReimburse> submit(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][SUBMIT][IN] id={}", id);
        return Result.success("报账单已递交审核", service.submit(id));
    }

    @PostMapping("/{id}/approve")
    public Result<FinReimburse> approve(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][APPROVE][IN] id={}", id);
        return Result.success("审核通过", service.approve(id));
    }

    @PostMapping("/{id}/reject")
    public Result<FinReimburse> reject(@PathVariable Long id, @RequestBody FinReimburseRejectRequest request) {
        log.info("[CONTROLLER][报账管理][REJECT][IN] id={} reason={}", id, request == null ? null : request.getReason());
        return Result.success("已驳回报账单", service.reject(id, request));
    }

    @PostMapping("/{id}/reimburse")
    public Result<FinReimburse> reimburse(@PathVariable Long id,
                                          @RequestBody(required = false) FinReimbursePaymentRequest request) {
        log.info("[CONTROLLER][报账管理][REIMBURSE][IN] id={}", id);
        return Result.success("已确认报销并生成付款流水", service.reimburse(id, request));
    }

    @GetMapping("/{id}/attachments")
    public Result<List<SysAttach>> attachments(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][ATTACHMENTS][IN] id={}", id);
        return Result.success(service.attachments(id));
    }

    @PostMapping("/{id}/attachments")
    public Result<List<SysAttach>> saveAttachments(@PathVariable Long id,
                                                   @RequestBody List<FinReimburseAttachmentRequest> requests) {
        log.info("[CONTROLLER][报账管理][ATTACHMENTS_SAVE][IN] id={} count={}", id,
                requests == null ? 0 : requests.size());
        return Result.success("附件上传成功", service.saveAttachments(id, requests));
    }

    @DeleteMapping("/{id}/attachments/{attachId}")
    public Result<Void> deleteAttachment(@PathVariable Long id, @PathVariable Long attachId) {
        log.info("[CONTROLLER][报账管理][ATTACHMENT_DELETE][IN] id={} attachId={}", id, attachId);
        service.deleteAttachment(id, attachId);
        return Result.success("附件已删除", null);
    }

    @GetMapping("/{id}/logs")
    public Result<List<FinReimburseLog>> logs(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][LOGS][IN] id={}", id);
        return Result.success(service.logs(id));
    }

    /** 管理员改派当前审批节点审批人。 */
    @PostMapping("/{id}/reassign")
    public Result<FinReimburse> reassign(@PathVariable Long id,
                                         @RequestBody com.chengtai.fashionmgmt.module.approval.dto.ApprovalReassignRequest request) {
        log.info("[CONTROLLER][报账管理][REASSIGN][IN] id={} request={}", id, request);
        FinReimburse result = service.reassign(id, request);
        log.info("[CONTROLLER][报账管理][REASSIGN][OUT] id={} status={}", id, result.getStatus());
        return Result.success("审批人已改派", result);
    }

    /** 报账单付款流水明细：按报账可见性校验返回付款流水和账户名称快照。 */
    @GetMapping("/{id}/payment-flow")
    public Result<FinPaymentFlowDetail> paymentFlow(@PathVariable Long id) {
        log.info("[CONTROLLER][报账管理][PAYMENT_FLOW][IN] id={}", id);
        return Result.success(service.paymentFlow(id));
    }
}
