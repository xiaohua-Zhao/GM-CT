package com.chengtai.fashionmgmt.module.fin.service;

import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationRequest;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationView;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;

import java.util.List;

/** 收付款计划与应收/应付多对多关联服务。 */
public interface FinPlanFlowRelationService {
    /** 查询计划已关联的应收/应付。 */
    List<FinPlanFlowRelationView> listByPlanId(Long planId);

    /** 查询应收/应付已关联的计划。 */
    List<FinPlanFlowRelationView> listByFlowId(Long flowId);

    /** 查询计划可关联的应收/应付候选。 */
    List<FinFlow> optionsForPlan(Long planId, String keyword);

    /** 查询应收/应付可关联的计划候选。 */
    List<FinPlan> optionsForFlow(Long flowId, String keyword);

    /** 整组替换一个计划的关联。 */
    void replaceForPlan(Long planId, List<FinPlanFlowRelationRequest> requests);

    /** 整组替换一个应收/应付的关联。 */
    void replaceForFlow(Long flowId, List<FinPlanFlowRelationRequest> requests);
}