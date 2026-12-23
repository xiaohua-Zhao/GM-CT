package com.chengtai.fashionmgmt.module.fin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountFlowPage;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountTransferRejectRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinAccountTransferRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinApprovalFlowOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountOption;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinCompanyAccountStat;
import com.chengtai.fashionmgmt.module.fin.dto.FinManagerOption;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransfer;
import com.chengtai.fashionmgmt.module.fin.service.FinCompanyAccountService;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 公司内部账户接口：账户维护、下拉选项、账户流水与资金调度。 */
@Tag(name = "公司内部账户")
@Slf4j
@RestController
@RequestMapping("/api/fin/company-accounts")
@RequiredArgsConstructor
public class FinCompanyAccountController {
    private final FinCompanyAccountService service;

    /** 账户列表（含实时余额、管理人员、当月/上月收支统计）。 */
    @GetMapping
    public Result<List<FinCompanyAccountStat>> list() {
        log.info("[CONTROLLER][内部账户][LIST][IN]");
        List<FinCompanyAccountStat> result = service.list();
        log.info("[CONTROLLER][内部账户][LIST][OUT] count={}", result.size());
        return Result.success(result);
    }

    /** 启用的公司内部账户下拉选项。 */
    @GetMapping("/options")
    public Result<List<FinCompanyAccountOption>> options() {
        log.info("[CONTROLLER][内部账户][OPTIONS][IN]");
        List<FinCompanyAccountOption> result = service.options();
        log.info("[CONTROLLER][内部账户][OPTIONS][OUT] count={}", result.size());
        return Result.success(result);
    }

    /** 公共账户账户管理人员候选项（权限跟随公共账户页面，供选择弹框使用）。 */
    @GetMapping("/manager-options")
    public Result<List<FinManagerOption>> managerOptions() {
        log.info("[CONTROLLER][内部账户][MANAGER_OPTIONS][IN]");
        List<FinManagerOption> result = service.managerOptions();
        log.info("[CONTROLLER][内部账户][MANAGER_OPTIONS][OUT] count={}", result.size());
        return Result.success(result);
    }

    /** 新增公司内部账户。 */
    @PostMapping
    public Result<SysBank> create(@RequestBody FinCompanyAccountRequest request) {
        log.info("[CONTROLLER][内部账户][CREATE][IN] request={}", request);
        SysBank result = service.create(request);
        log.info("[CONTROLLER][内部账户][CREATE][OUT] id={} accountName={}", result.getId(), result.getAccountName());
        return Result.success("账户已新增", result);
    }

    /** 编辑公司内部账户。 */
    @PutMapping("/{id}")
    public Result<SysBank> update(@PathVariable Long id, @RequestBody FinCompanyAccountRequest request) {
        log.info("[CONTROLLER][内部账户][UPDATE][IN] id={} request={}", id, request);
        SysBank result = service.update(id, request);
        log.info("[CONTROLLER][内部账户][UPDATE][OUT] id={} accountName={}", result.getId(), result.getAccountName());
        return Result.success("账户已保存", result);
    }

    /** 删除公司内部账户（已有流水时禁止删除，只能停用）。 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("[CONTROLLER][内部账户][DELETE][IN] id={}", id);
        service.delete(id);
        log.info("[CONTROLLER][内部账户][DELETE][OUT] id={}", id);
        return Result.success("账户已删除", null);
    }

    /** 账户流水分页查询。 */
    @GetMapping("/{id}/flows")
    public Result<FinAccountFlowPage> flows(@PathVariable Long id,
                                            @RequestParam(required = false) String month,
                                            @RequestParam(required = false) String direction,
                                            @RequestParam(required = false) Integer flowType,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long current,
                                            @RequestParam(defaultValue = "10") long size) {
        log.info("[CONTROLLER][内部账户][FLOWS][IN] id={} month={} direction={} flowType={} status={} keyword={} current={} size={}",
                id, month, direction, flowType, status, keyword, current, size);
        FinAccountFlowPage result = service.flows(id, month, direction, flowType, status, keyword, current, size);
        log.info("[CONTROLLER][内部账户][FLOWS][OUT] id={} total={}", id, result.getTotal());
        return Result.success(result);
    }

    /** 公共账户调度可选审批流（已启用、使用类型为公共账户）。 */
    @GetMapping("/transfer-flow-options")
    public Result<List<FinApprovalFlowOption>> transferFlowOptions() {
        log.info("[CONTROLLER][账户调度][FLOW_OPTIONS][IN]");
        List<FinApprovalFlowOption> result = service.transferFlowOptions();
        log.info("[CONTROLLER][账户调度][FLOW_OPTIONS][OUT] count={}", result.size());
        return Result.success(result);
    }

    /** 提交账户资金调度申请（按所选审批流审批，审批通过后再生成调度流水）。 */
    @PostMapping("/transfers")
    public Result<FinAccountTransfer> createTransfer(@RequestBody FinAccountTransferRequest request) {
        log.info("[CONTROLLER][账户调度][CREATE][IN] request={}", request);
        FinAccountTransfer result = service.createTransfer(request);
        log.info("[CONTROLLER][账户调度][CREATE][OUT] id={} transferNo={} amount={} flowId={}",
                result.getId(), result.getTransferNo(), result.getAmount(), result.getFlowId());
        return Result.success("资金调度申请已提交，等待审批", result);
    }

    /** 资金调度申请记录分页查询（scope：全部 / mine 我的申请 / todo 待我审批）。 */
    @GetMapping("/transfers")
    public Result<IPage<FinAccountTransfer>> pageTransfers(@RequestParam(required = false) Long accountId,
                                                           @RequestParam(required = false) Integer status,
                                                           @RequestParam(required = false) String keyword,
                                                           @RequestParam(required = false) String scope,
                                                           @RequestParam(defaultValue = "1") long current,
                                                           @RequestParam(defaultValue = "10") long size) {
        log.info("[CONTROLLER][账户调度][PAGE][IN] accountId={} status={} keyword={} scope={} current={} size={}",
                accountId, status, keyword, scope, current, size);
        IPage<FinAccountTransfer> result = service.pageTransfers(accountId, status, keyword, scope, current, size);
        log.info("[CONTROLLER][账户调度][PAGE][OUT] total={}", result.getTotal());
        return Result.success(result);
    }

    /** 调度申请详情（含审批节点进度和已生成流水单号）。 */
    @GetMapping("/transfers/{id}")
    public Result<FinAccountTransfer> transferDetail(@PathVariable Long id) {
        log.info("[CONTROLLER][账户调度][DETAIL][IN] id={}", id);
        FinAccountTransfer result = service.detailTransfer(id);
        log.info("[CONTROLLER][账户调度][DETAIL][OUT] id={} status={}", id, result.getStatus());
        return Result.success(result);
    }

    /** 审批通过当前节点。 */
    @PostMapping("/transfers/{id}/approve")
    public Result<FinAccountTransfer> approveTransfer(@PathVariable Long id) {
        log.info("[CONTROLLER][账户调度][APPROVE][IN] id={}", id);
        FinAccountTransfer result = service.approveTransfer(id);
        log.info("[CONTROLLER][账户调度][APPROVE][OUT] id={} status={} outFlowId={} inFlowId={}",
                id, result.getStatus(), result.getOutFlowId(), result.getInFlowId());
        return Result.success("审核通过", result);
    }

    /** 驳回调度申请。 */
    @PostMapping("/transfers/{id}/reject")
    public Result<FinAccountTransfer> rejectTransfer(@PathVariable Long id,
                                                     @RequestBody FinAccountTransferRejectRequest request) {
        log.info("[CONTROLLER][账户调度][REJECT][IN] id={} request={}", id, request);
        FinAccountTransfer result = service.rejectTransfer(id, request);
        log.info("[CONTROLLER][账户调度][REJECT][OUT] id={} status={}", id, result.getStatus());
        return Result.success("调度申请已驳回", result);
    }

    /** 申请人重新提交已驳回的调度申请。 */
    @PostMapping("/transfers/{id}/resubmit")
    public Result<FinAccountTransfer> resubmitTransfer(@PathVariable Long id,
                                                       @RequestBody FinAccountTransferRequest request) {
        log.info("[CONTROLLER][账户调度][RESUBMIT][IN] id={} request={}", id, request);
        FinAccountTransfer result = service.resubmitTransfer(id, request);
        log.info("[CONTROLLER][账户调度][RESUBMIT][OUT] id={} status={} flowId={}", id, result.getStatus(), result.getFlowId());
        return Result.success("调度申请已重新提交，等待审批", result);
    }

    /** 管理员改派调度申请当前审批节点审批人。 */
    @PostMapping("/transfers/{id}/reassign")
    public Result<FinAccountTransfer> reassignTransfer(@PathVariable Long id,
                                                       @RequestBody com.chengtai.fashionmgmt.module.approval.dto.ApprovalReassignRequest request) {
        log.info("[CONTROLLER][账户调度][REASSIGN][IN] id={} request={}", id, request);
        FinAccountTransfer result = service.reassignTransfer(id, request);
        log.info("[CONTROLLER][账户调度][REASSIGN][OUT] id={} status={}", id, result.getStatus());
        return Result.success("审批人已改派", result);
    }

    /** 申请人撤回审批中的调度申请。 */
    @PostMapping("/transfers/{id}/cancel")
    public Result<FinAccountTransfer> cancelTransfer(@PathVariable Long id) {
        log.info("[CONTROLLER][账户调度][CANCEL][IN] id={}", id);
        FinAccountTransfer result = service.cancelTransfer(id);
        log.info("[CONTROLLER][账户调度][CANCEL][OUT] id={} status={}", id, result.getStatus());
        return Result.success("调度申请已撤回", result);
    }
}
