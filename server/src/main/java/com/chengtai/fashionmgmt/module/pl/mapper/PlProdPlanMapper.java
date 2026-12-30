package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pl.entity.PlProdPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 生产计划持久层。 */
@Mapper
public interface PlProdPlanMapper extends BaseMapper<PlProdPlan> {
    /**
     * 分页查询可创建生产计划的订单。
     * SQL 见 PlProdPlanMapper.xml，筛选条件为：未删除、评审通过、样衣已放行、
     * 待生产、未关闭且尚未创建有效生产计划。
     *
     * @param page              分页参数，由 MyBatis-Plus 分页插件拦截并改写 SQL
     * @param keyword           关键字，模糊匹配订单号/合同号/客户单位名称，可为空
     * @param unitId            客户单位 ID，可为空
     * @param orderDateStart    下单日期起始（含），可为空
     * @param orderDateEnd      下单日期结束（含），可为空
     * @param deliveryDateStart 预计交期起始（含），可为空
     * @param deliveryDateEnd   预计交期结束（含），可为空
     * @return 可排产订单分页结果
     */
    IPage<OdOrder> pageEligibleOrders(IPage<OdOrder> page,
                                      @Param("keyword") String keyword,
                                      @Param("unitId") Long unitId,
                                      @Param("orderDateStart") String orderDateStart,
                                      @Param("orderDateEnd") String orderDateEnd,
                                      @Param("deliveryDateStart") String deliveryDateStart,
                                      @Param("deliveryDateEnd") String deliveryDateEnd,
                                      @Param("prodProcess") Integer prodProcess);

    /**
     * 执行生产计划自定义新增 SQL。
     */
    int insertBusiness(@Param("entity") PlProdPlan entity, @Param("createdBy") Long createdBy);

    /**
     * 执行生产计划自定义修改 SQL。
     */
    int updateBusiness(@Param("entity") PlProdPlan entity);

    /**
     * 检查生产计划单号是否重复。
     */
    int countByPlanNo(@Param("prodPlanNo") String prodPlanNo, @Param("excludeId") Long excludeId);

    /**
     * 检查订单是否已经存在有效生产计划。
     */
    int countByOrderId(@Param("orderId") Long orderId, @Param("excludeId") Long excludeId);

    /**
     * 检查同一订单的同一工序是否已经存在有效生产计划（一个计划只走一道工序）。
     */
    int countByOrderProcess(@Param("orderId") Long orderId,
                            @Param("prodProcess") Integer prodProcess,
                            @Param("excludeId") Long excludeId);

    /**
     * 逻辑删除生产计划。
     */
    int logicalDelete(@Param("prodPlanId") Long prodPlanId);

    /**
     * 驳回生产计划：状态置 7，并记录驳回工序、原因、驳回人与时间。
     */
    int markRejected(@Param("prodPlanId") Long prodPlanId,
                     @Param("rejectStage") Integer rejectStage,
                     @Param("reason") String reason,
                     @Param("rejectBy") Long rejectBy);

    /**
     * 撤销驳回：已下达计划回"待生产"，未下达计划回"待下发"，并清空驳回留痕。
     */
    int markReopened(@Param("prodPlanId") Long prodPlanId);

    /**
     * 计划完工：全部工序达到计划量后置"已完工"。
     */
    int markFinished(@Param("prodPlanId") Long prodPlanId);

    /**
     * 查询同一订单下已下发（待生产/生产中）的生产计划，按创建先后排序。
     * 报工累计按此顺序先填满先创建的计划。
     */
    java.util.List<PlProdPlan> selectReleasedByOrderId(@Param("orderId") Long orderId);

    /**
     * 取全部「已下发/生产中」计划，可按部门过滤，按创建先后排序（报工录入页上下文）。
     */
    java.util.List<PlProdPlan> listReleased(@Param("deptId") Long deptId);

    /**
     * 取同一订单下全部未删除计划（不限状态），用于判断该订单所有计划是否都已完工。
     */
    java.util.List<PlProdPlan> listByOrderId(@Param("orderId") Long orderId);

    /** 订单详情页：取该订单全部生产计划，按创建时间倒序。 */
    java.util.List<PlProdPlan> listByOrderIdDesc(@Param("orderId") Long orderId);

    /** 生产计划分页列表，可按生产工序及列表筛选条件过滤。 */
    com.baomidou.mybatisplus.core.metadata.IPage<PlProdPlan> pagePlans(
            com.baomidou.mybatisplus.core.metadata.IPage<PlProdPlan> page,
            @Param("keyword") String keyword,
            @Param("keywordColumn") String keywordColumn,
            @Param("prodProcess") Integer prodProcess,
            @Param("quarter") Integer quarter,
            @Param("orderNo") String orderNo,
            @Param("unitId") Long unitId,
            @Param("deptId") Long deptId,
            @Param("startDateStart") String startDateStart,
            @Param("startDateEnd") String startDateEnd,
            @Param("endDateStart") String endDateStart,
            @Param("endDateEnd") String endDateEnd,
            @Param("status") Integer status,
            @Param("releaseBy") Long releaseBy,
            @Param("releaseTimeStart") String releaseTimeStart,
            @Param("releaseTimeEnd") String releaseTimeEnd);

    /** 按主键取一条未删除生产计划。 */
    PlProdPlan findByIdForBusiness(@Param("prodPlanId") Long prodPlanId);

    /** 汇总订单指定生产工序已建有效计划的生产数量（排除取消和当前计划）。 */
    java.math.BigDecimal sumPlanQtyByOrderProcess(@Param("orderId") Long orderId,
                                                  @Param("prodProcess") Integer prodProcess,
                                                  @Param("excludePlanId") Long excludePlanId);

    /** 按订单款式汇总指定生产工序已建有效计划的数量：同一计划同一款式多道小工序只取最大数量，避免重复计算。 */
    java.util.List<com.chengtai.fashionmgmt.module.pl.dto.PlanStyleQty> listIssuedStyleQty(
            @Param("orderId") Long orderId,
            @Param("prodProcess") Integer prodProcess,
            @Param("excludePlanId") Long excludePlanId);
}
