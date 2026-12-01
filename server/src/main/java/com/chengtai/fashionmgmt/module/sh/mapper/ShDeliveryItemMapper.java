package com.chengtai.fashionmgmt.module.sh.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sh.entity.ShDeliveryItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 成品发货明细持久层。 */
@Mapper
public interface ShDeliveryItemMapper extends BaseMapper<ShDeliveryItem> {

    /** 按发货单 ID 取全部未删除明细，按明细主键升序。 */
    List<ShDeliveryItem> listByDeliveryId(@Param("deliveryId") Long deliveryId);
}
