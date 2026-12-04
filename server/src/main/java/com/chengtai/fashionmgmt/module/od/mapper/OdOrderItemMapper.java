package com.chengtai.fashionmgmt.module.od.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 订单明细持久层。 */
@Mapper
public interface OdOrderItemMapper extends BaseMapper<OdOrderItem> {
    /**
     * 执行订单明细自定义新增 SQL，并返回受影响行数。
     */
    int insertBusiness(@Param("entity") OdOrderItem entity, @Param("createdBy") Long createdBy);
    /**
     * 执行订单明细自定义修改 SQL，并返回受影响行数。
     */
    int updateBusiness(@Param("entity") OdOrderItem entity);
    /**
     * 检查同一订单下订单明细序号是否重复。
     */
    int countByItemNo(@Param("orderId") Long orderId, @Param("itemNo") Integer itemNo, @Param("excludeId") Long excludeId);
    /** 为当前订单明细行号临时偏移，避免重排行触发唯一键冲突。 */
    int offsetItemNos(@Param("orderId") Long orderId);

    /** 逻辑删除订单明细。 */
    int logicalDelete(@Param("itemId") Long itemId);

    /** 逻辑删除订单下全部明细。 */
    int logicalDeleteByOrderId(@Param("orderId") Long orderId);
    /** 按订单汇总款式 BOM 物料成本。 */
    java.math.BigDecimal selectMaterialCostByOrderId(@Param("orderId") Long orderId);

    /** 按订单汇总款式工序用工成本。 */
    java.math.BigDecimal selectLaborCostByOrderId(@Param("orderId") Long orderId);

    /** 按款式汇总单件 BOM 物料成本。 */
    java.math.BigDecimal selectMaterialCostByStyleId(@Param("styleId") Long styleId);

    /** 按款式汇总单件工序用工成本。 */
    java.math.BigDecimal selectLaborCostByStyleId(@Param("styleId") Long styleId);

    /** 按订单 ID 取全部未删除明细，按行号升序。 */
    List<OdOrderItem> listByOrderId(@Param("orderId") Long orderId);

    /** 按订单 ID + 明细主键集合勾选明细。 */
    List<OdOrderItem> listByOrderIdAndItemIds(@Param("orderId") Long orderId, @Param("itemIds") List<Long> itemIds);

    /** 统计订单下未删除明细条数。 */
    Long countByOrderId(@Param("orderId") Long orderId);

    /** 校验某款式是否属于该订单明细（存在性校验）。 */
    int countByOrderAndStyle(@Param("orderId") Long orderId, @Param("styleId") Long styleId);
}
