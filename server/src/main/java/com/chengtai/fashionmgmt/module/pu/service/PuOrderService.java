package com.chengtai.fashionmgmt.module.pu.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;

import java.util.List;

/** 采购订单服务接口。 */
public interface PuOrderService extends BaseService<PuOrder> {
    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    List<OdOrder> listEligibleOrders(String customerKeyword, String orderNoKeyword, String orderNameKeyword);
}
