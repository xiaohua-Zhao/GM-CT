package com.chengtai.fashionmgmt.module.od.service;

import com.chengtai.fashionmgmt.module.od.dto.OrderTrackingVO;

/** 订单跟踪聚合服务：按订单汇总采购、委外、生产三类执行进度。 */
public interface OdOrderTrackingService {

    /** 查询订单跟踪数据，复用订单数据权限校验。 */
    OrderTrackingVO tracking(Long orderId);
}