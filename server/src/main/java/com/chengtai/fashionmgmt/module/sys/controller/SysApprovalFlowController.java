package com.chengtai.fashionmgmt.module.sys.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowOptionResponse;
import com.chengtai.fashionmgmt.module.sys.dto.ApprovalFlowSaveRequest;
import com.chengtai.fashionmgmt.module.sys.entity.SysApprovalFlow;
import com.chengtai.fashionmgmt.module.sys.service.SysApprovalFlowService;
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

/** 审批流配置接口（基础信息管理 → 审批流配置）。 */
@Tag(name = "审批流配置")
@Slf4j
@RestController
@RequestMapping("/api/sys/approval-flows")
@RequiredArgsConstructor
public class SysApprovalFlowController {
    private final SysApprovalFlowService service;

    @GetMapping("/page")
    public Result<IPage<SysApprovalFlow>> page(@RequestParam(defaultValue = "1") long current,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer flowType,
                                               @RequestParam(required = false) Integer status,
                                               @RequestParam(required = false) Long companyId) {
        log.info("[CONTROLLER][审批流配置][PAGE][IN] current={} size={} keyword={} flowType={} status={} companyId={}",
                current, size, keyword, flowType, status, companyId);
        IPage<SysApprovalFlow> result = service.pageFlows(current, size, keyword, flowType, status, companyId);
        log.info("[CONTROLLER][审批流配置][PAGE][OUT] total={} pages={}", result.getTotal(), result.getPages());
        return Result.success(result);
    }

    @GetMapping("/options")
    public Result<ApprovalFlowOptionResponse> options() {
        log.info("[CONTROLLER][审批流配置][OPTIONS][IN]");
        ApprovalFlowOptionResponse result = service.options();
        log.info("[CONTROLLER][审批流配置][OPTIONS][OUT] roles={} staffs={}", result.getRoles().size(), result.getStaffs().size());
        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<SysApprovalFlow> detail(@PathVariable Long id) {
        log.info("[CONTROLLER][审批流配置][DETAIL][IN] id={}", id);
        return Result.success(service.detail(id));
    }

    @PostMapping
    public Result<SysApprovalFlow> create(@RequestBody ApprovalFlowSaveRequest request) {
        log.info("[CONTROLLER][审批流配置][CREATE][IN] request={}", request);
        SysApprovalFlow result = service.create(request);
        log.info("[CONTROLLER][审批流配置][CREATE][OUT] id={} code={}", result.getId(), result.getFlowCode());
        return Result.success("审批流创建成功", result);
    }

    @PutMapping("/{id}")
    public Result<SysApprovalFlow> update(@PathVariable Long id, @RequestBody ApprovalFlowSaveRequest request) {
        log.info("[CONTROLLER][审批流配置][UPDATE][IN] id={} request={}", id, request);
        SysApprovalFlow result = service.update(id, request);
        log.info("[CONTROLLER][审批流配置][UPDATE][OUT] id={} nodes={}", id, result.getNodes().size());
        return Result.success("审批流修改成功", result);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        log.info("[CONTROLLER][审批流配置][DELETE][IN] id={}", id);
        service.delete(id);
        log.info("[CONTROLLER][审批流配置][DELETE][OUT] id={}", id);
        return Result.success("审批流已删除", null);
    }

    @PostMapping("/{id}/enable")
    public Result<SysApprovalFlow> enable(@PathVariable Long id) {
        log.info("[CONTROLLER][审批流配置][ENABLE][IN] id={}", id);
        SysApprovalFlow result = service.enable(id);
        log.info("[CONTROLLER][审批流配置][ENABLE][OUT] id={} status={}", id, result.getStatus());
        return Result.success("审批流已启用", result);
    }

    @PostMapping("/{id}/disable")
    public Result<SysApprovalFlow> disable(@PathVariable Long id) {
        log.info("[CONTROLLER][审批流配置][DISABLE][IN] id={}", id);
        SysApprovalFlow result = service.disable(id);
        log.info("[CONTROLLER][审批流配置][DISABLE][OUT] id={} status={}", id, result.getStatus());
        return Result.success("审批流已停用", result);
    }
}
