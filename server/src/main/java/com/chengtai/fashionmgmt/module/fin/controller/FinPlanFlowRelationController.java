package com.chengtai.fashionmgmt.module.fin.controller;

import com.chengtai.fashionmgmt.common.BusinessLogJson;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationView;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.service.FinPlanFlowRelationService;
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

/** 收付款计划与应收/应付多对多关联接口。 */
@Slf4j
@RestController
@RequestMapping("/api/fin")
@RequiredArgsConstructor
public class FinPlanFlowRelationController {
    private final FinPlanFlowRelationService service;
    private final BusinessLogJson logJson;

    /** 查询计划已关联的应收/应付。 */
    @GetMapping("/plans/{planId}/flow-relations")
    public Result<List<FinPlanFlowRelationView>> byPlan(@PathVariable Long planId) {
        log.info("[FIN_PLAN_FLOW][BY_PLAN][IN] planId={}", planId);
        List<FinPlanFlowRelationView> result = service.listByPlanId(planId);
        log.info("[FIN_PLAN_FLOW][BY_PLAN][OUT] planId={} count={}", planId, result.size());
        return Result.success(result);
    }

    /** 查询计划可关联的应收/应付候选。 */
    @GetMapping("/plans/{planId}/flow-options")
    public Result<List<FinFlow>> planOptions(@PathVariable Long planId,
                                             @RequestParam(required = false) String keyword) {
        log.info("[FIN_PLAN_FLOW][PLAN_OPTIONS][IN] planId={} keyword={}", planId, keyword);
        List<FinFlow> result = service.optionsForPlan(planId, keyword);
        log.info("[FIN_PLAN_FLOW][PLAN_OPTIONS][OUT] planId={} count={}", planId, result.size());
        return Result.success(result);
    }

    /** 整组保存计划的关联关系。 */
    @PutMapping("/plans/{planId}/flow-relations")
    public Result<Void> saveByPlan(@PathVariable Long planId,
                                   @RequestBody List<FinPlanFlowRelationRequest> requests) {
        log.info("[FIN_PLAN_FLOW][SAVE_BY_PLAN][IN] planId={} requests={}", planId, logJson.toJson(requests));
        service.replaceForPlan(planId, requests);
        log.info("[FIN_PLAN_FLOW][SAVE_BY_PLAN][OUT] planId={}", planId);
        return Result.success("计划关联已保存", null);
    }

    /** 查询应收/应付已关联的计划。 */
    @GetMapping("/flows/{flowId}/plan-relations")
    public Result<List<FinPlanFlowRelationView>> byFlow(@PathVariable Long flowId) {
        log.info("[FIN_PLAN_FLOW][BY_FLOW][IN] flowId={}", flowId);
        List<FinPlanFlowRelationView> result = service.listByFlowId(flowId);
        log.info("[FIN_PLAN_FLOW][BY_FLOW][OUT] flowId={} count={}", flowId, result.size());
        return Result.success(result);
    }

    /** 查询应收/应付可关联的计划候选。 */
    @GetMapping("/flows/{flowId}/plan-options")
    public Result<List<FinPlan>> flowOptions(@PathVariable Long flowId,
                                             @RequestParam(required = false) String keyword) {
        log.info("[FIN_PLAN_FLOW][FLOW_OPTIONS][IN] flowId={} keyword={}", flowId, keyword);
        List<FinPlan> result = service.optionsForFlow(flowId, keyword);
        log.info("[FIN_PLAN_FLOW][FLOW_OPTIONS][OUT] flowId={} count={}", flowId, result.size());
        return Result.success(result);
    }

    /** 整组保存应收/应付的计划关联。 */
    @PutMapping("/flows/{flowId}/plan-relations")
    public Result<Void> saveByFlow(@PathVariable Long flowId,
                                   @RequestBody List<FinPlanFlowRelationRequest> requests) {
        log.info("[FIN_PLAN_FLOW][SAVE_BY_FLOW][IN] flowId={} requests={}", flowId, logJson.toJson(requests));
        service.replaceForFlow(flowId, requests);
        log.info("[FIN_PLAN_FLOW][SAVE_BY_FLOW][OUT] flowId={}", flowId);
        return Result.success("流水关联已保存", null);
    }
}