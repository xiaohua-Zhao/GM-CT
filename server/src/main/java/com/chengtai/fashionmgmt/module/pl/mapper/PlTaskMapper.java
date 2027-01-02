package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.auth.security.DataScopeFilter;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 生产工序任务持久层。 */
@Mapper
public interface PlTaskMapper extends BaseMapper<PlTask> {

    /** 取可质检的任务列表（需质检、状态 3/4/5），按创建时间倒序取前 200 条，按数据范围过滤。 */
    List<PlTask> listEligibleTasks(@Param("scope") DataScopeFilter scope);

    /** 取指定计划下的全部未删除工序任务，按工序阶段、序号升序。 */
    List<PlTask> listByPlanId(@Param("prodPlanId") Long prodPlanId);

    /** 工序任务分页列表，可按工序阶段、生产计划号、订单号和计划起止日期过滤。 */
    com.baomidou.mybatisplus.core.metadata.IPage<PlTask> pageTasks(
            com.baomidou.mybatisplus.core.metadata.IPage<PlTask> page,
            @Param("keyword") String keyword,
            @Param("keywordColumn") String keywordColumn,
            @Param("processStage") Integer processStage,
            @Param("prodPlanNo") String prodPlanNo,
            @Param("orderNo") String orderNo,
            @Param("startDateStart") String startDateStart,
            @Param("startDateEnd") String startDateEnd,
            @Param("endDateStart") String endDateStart,
            @Param("endDateEnd") String endDateEnd);

    /** 按主键取一条未删除工序任务。 */
    PlTask findByIdForBusiness(@Param("taskId") Long taskId);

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

    /** 任务状态流转：领取 3 / 开工 4 / 完工 5，完工时写实际完成时间，开工时补写实际开始时间。 */
    int updateStatus(@Param("taskId") Long taskId,
                     @Param("status") Integer status,
                     @Param("finishTime") String finishTime);

    /** 开工记录材料状态：0正常 1未领料 2部分领料 3欠料。 */
    int updateMaterialStart(@Param("taskId") Long taskId,
                            @Param("type") Integer type,
                            @Param("remark") String remark);

    /** 领取操作：写入领取人和领取时间。 */
    int markClaimed(@Param("taskId") Long taskId,
                    @Param("claimedBy") Long claimedBy,
                    @Param("claimedAt") String claimedAt);

    /** 领料确认：计划下任务写入领取人/领取时间，待领取任务同步推进为已领取。 */
    int markClaimedByPlan(@Param("prodPlanId") Long prodPlanId,
                          @Param("claimedBy") Long claimedBy,
                          @Param("claimedAt") String claimedAt);
}
