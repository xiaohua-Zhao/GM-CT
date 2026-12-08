package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.dto.FinPlanFlowRelationView;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlan;
import com.chengtai.fashionmgmt.module.fin.entity.FinPlanFlowRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** 收付款计划与应收/应付关联持久层。 */
@Mapper
public interface FinPlanFlowRelationMapper extends BaseMapper<FinPlanFlowRelation> {
    /** 查询一个计划已关联的应收/应付。 */
    List<FinPlanFlowRelationView> listByPlanId(@Param("planId") Long planId);

    /** 查询一个应收/应付已关联的计划。 */
    List<FinPlanFlowRelationView> listByFlowId(@Param("flowId") Long flowId);

    /** 查询指定方向可关联的应收/应付，支持单号、往来对象和来源单号模糊查询。 */
    List<FinFlow> listEligibleFlows(@Param("flowType") Integer flowType, @Param("keyword") String keyword);

    /** 查询指定方向可关联的计划，支持计划单号、来源单号和往来对象模糊查询。 */
    List<FinPlan> listEligiblePlans(@Param("direction") Integer direction, @Param("keyword") String keyword);

    /** 新增一条关联。 */
    int insertBusiness(@Param("entity") FinPlanFlowRelation entity, @Param("createdBy") Long createdBy);

    /** 物理删除一个计划的全部关联，便于整组替换并避免唯一索引冲突。 */
    int deleteByPlanId(@Param("planId") Long planId);

    /** 物理删除一个应收/应付的全部关联。 */
    int deleteByFlowId(@Param("flowId") Long flowId);

    /** 汇总一个应收/应付已分配的金额，可排除当前正在替换的计划。 */
    BigDecimal sumAllocatedByFlow(@Param("flowId") Long flowId, @Param("excludePlanId") Long excludePlanId);

    /** 汇总一个计划已分配的金额，可排除当前正在替换的应收/应付。 */
    BigDecimal sumAllocatedByPlan(@Param("planId") Long planId, @Param("excludeFlowId") Long excludeFlowId);
}