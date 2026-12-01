package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlPlanProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/** 生产计划工序持久层。 */
@Mapper
public interface PlPlanProcessMapper extends BaseMapper<PlPlanProcess> {

    /** 新增一条计划工序。 */
    int insertBusiness(@Param("entity") PlPlanProcess entity, @Param("createdBy") Long createdBy);

    /** 回写工序累计完成件数与状态。 */
    int updateDone(@Param("planProcessId") Long planProcessId,
                   @Param("qtyDone") BigDecimal qtyDone,
                   @Param("status") Integer status);

    /** 物理删除计划下没有报工进度的工序行，用于重建工序清单（有进度的行不动）。 */
    int deleteWithoutProgress(@Param("prodPlanId") Long prodPlanId);

    /** 驳回某大工序下的计划工序行：状态置 4，记录驳回原因与时间。 */
    int markRejectedByStage(@Param("prodPlanId") Long prodPlanId,
                            @Param("processStage") Integer processStage,
                            @Param("reason") String reason);

    /** 撤销驳回：把该计划下被驳回的工序行按实际进度恢复（完工 3 / 生产中 2 / 待生产 1）。 */
    int restoreByPlan(@Param("prodPlanId") Long prodPlanId);

    /** 按生产计划取工序行，按工序顺序、主键升序。 */
    List<PlPlanProcess> listByPlanId(@Param("prodPlanId") Long prodPlanId);

    /** 按生产计划 + 工序阶段取工序行，供驳回前报工进度校验。 */
    List<PlPlanProcess> listByPlanStage(@Param("prodPlanId") Long prodPlanId,
                                        @Param("processStage") Integer processStage);

    /** 存在性计数：计划下有效工序行条数。 */
    int countByPlanId(@Param("prodPlanId") Long prodPlanId);
}
