package com.chengtai.fashionmgmt.module.ms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 其他事项持久层。 */
@Mapper
public interface MsOrderMapper extends BaseMapper<MsOrder> {

    /** 按主键取单条未删除单据。 */
    MsOrder findByIdForBusiness(@Param("orderId") Long orderId);

    /** 事项分页列表，keyword 对 keywordColumn 做前后模糊，支持事项类型等筛选与可见人员过滤。 */
    IPage<MsOrder> pageOrders(IPage<MsOrder> page,
                              @Param("keyword") String keyword,
                              @Param("keywordColumn") String keywordColumn,
                              @Param("matterType") Integer matterType,
                              @Param("fixedExpense") Integer fixedExpense,
                              @Param("riskLevel") Integer riskLevel,
                              @Param("status") Integer status,
                              @Param("rectifyStatus") Integer rectifyStatus,
                              @Param("rectifyDeptId") Long rectifyDeptId,
                              @Param("viewerStaffId") Long viewerStaffId,
                              @Param("admin") boolean admin);

    /**
     * 执行其他事项自定义新增 SQL。
     */
    int insertBusiness(@Param("entity") MsOrder entity, @Param("createdBy") Long createdBy);

    /**
     * 执行其他事项自定义修改 SQL。
     */
    int updateBusiness(@Param("entity") MsOrder entity);

    /**
     * 检查其他单号是否重复。
     */
    int countByMiscNo(@Param("miscNo") String miscNo, @Param("excludeId") Long excludeId);

    /**
     * 根据其他事项明细汇总不含税金额和价税合计。
     */
    int recalculateTotals(@Param("msOrderId") Long msOrderId);

    /**
     * 逻辑删除其他事项。
     */
    int logicalDelete(@Param("msOrderId") Long msOrderId);
}
