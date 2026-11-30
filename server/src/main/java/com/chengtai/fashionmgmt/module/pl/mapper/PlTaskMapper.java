package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 生产工序任务持久层。 */
@Mapper
public interface PlTaskMapper extends BaseMapper<PlTask> {
    /**
     * 执行工序任务自定义新增 SQL。
     */
    int insertBusiness(@Param("entity") PlTask entity, @Param("createdBy") Long createdBy);

    /**
     * 执行工序任务自定义修改 SQL。
     */
    int updateBusiness(@Param("entity") PlTask entity);

    /**
     * 检查工序任务号是否重复。
     */
    int countByTaskNo(@Param("taskNo") String taskNo, @Param("excludeId") Long excludeId);

    /**
     * 检查同一计划、工序、执行组下的拆分序号是否重复。
     */
    int countByPlanStageDeptSeq(@Param("prodPlanId") Long prodPlanId,
                                @Param("processStage") Integer processStage,
                                @Param("deptId") Long deptId,
                                @Param("seqNo") Integer seqNo,
                                @Param("excludeId") Long excludeId);

    /**
     * 获取同一计划、工序和执行组下的下一个拆分序号。
     */
    int nextSeqNo(@Param("prodPlanId") Long prodPlanId,
                  @Param("processStage") Integer processStage,
                  @Param("deptId") Long deptId);

    /**
     * 统计生产计划下的有效工序任务数量。
     */
    int countByPlanId(@Param("prodPlanId") Long prodPlanId);

    /**
     * 逻辑删除工序任务。
     */
    int logicalDelete(@Param("taskId") Long taskId);

    /**
     * 按计划与工序阶段查询一条工序任务（取拆分序号最小的一条），报工累计用。
     */
    PlTask selectByPlanStage(@Param("prodPlanId") Long prodPlanId, @Param("processStage") Integer processStage);

    /**
     * 回写工序任务累计完成件数与状态。
     */
    int updateQtyDone(@Param("taskId") Long taskId,
                      @Param("qtyDone") java.math.BigDecimal qtyDone,
                      @Param("status") Integer status);

    /**
     * 驳回某计划某工序下的工序任务：状态置 8，记录驳回原因、驳回人与时间。
     */
    int markRejectedByPlanStage(@Param("prodPlanId") Long prodPlanId,
                                @Param("processStage") Integer processStage,
                                @Param("reason") String reason,
                                @Param("rejectBy") Long rejectBy);

    /** 撤销驳回：把该计划下被驳回的任务按实际进度恢复（完工 5 / 生产中 4 / 待下发 1）。 */
    int restoreByPlan(@Param("prodPlanId") Long prodPlanId);

    /** 任务状态流转：领取 3 / 开工 4 / 完工 5，完工时写实际完成时间。 */
    int updateStatus(@Param("taskId") Long taskId,
                     @Param("status") Integer status,
                     @Param("finishTime") String finishTime);
}
