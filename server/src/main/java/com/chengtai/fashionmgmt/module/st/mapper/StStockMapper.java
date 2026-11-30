package com.chengtai.fashionmgmt.module.st.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.st.entity.StStock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/** 库存管理持久层。 */
@Mapper
public interface StStockMapper extends BaseMapper<StStock> {
    /**
     * 按 仓库 + 材料 + 颜色 查询一条材料库存（item_type=1 材料）。
     * 颜色为空时匹配 color 为空的库存行；用于下发前的可用量校验。
     */
    StStock selectByWarehouseMaterialColor(@Param("warehouseId") Long warehouseId,
                                           @Param("materialId") Long materialId,
                                           @Param("color") String color);

    /**
     * 原子扣减现存数量：仅当现存数量足够时扣减成功，返回受影响行数。
     * 受影响行数为 0 表示并发下库存不足，调用方需抛错回滚。
     */
    int deductOnHand(@Param("stockId") Long stockId, @Param("qty") BigDecimal qty);

    /**
     * 按 仓库 + 物品类型 + 物品ID + 颜色 查询库存行（材料与成品通用），颜色为空时匹配空颜色。
     * 出入库流水"确认出入库"时用它定位库存行。
     */
    StStock selectByWarehouseItem(@Param("warehouseId") Long warehouseId,
                                 @Param("itemType") Integer itemType,
                                 @Param("itemId") Long itemId,
                                 @Param("color") String color);

    /**
     * 入库确认：原子增加现存数量并刷新最后入库日，返回受影响行数。
     */
    int increaseOnHand(@Param("stockId") Long stockId, @Param("qty") BigDecimal qty);
}
