package com.chengtai.fashionmgmt.module.sh.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sh.entity.ShDelivery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 成品发货单持久层。 */
@Mapper
public interface ShDeliveryMapper extends BaseMapper<ShDelivery> {

    /** 按订单 ID 取该订单的全部发货单，按主键升序。 */
    List<ShDelivery> listByOrderId(@Param("orderId") Long orderId);
}
