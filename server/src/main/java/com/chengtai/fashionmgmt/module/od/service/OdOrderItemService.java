package com.chengtai.fashionmgmt.module.od.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrderItem;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleProcess;
import java.util.List;
import java.util.Map;

/** 订单明细服务接口。 */
public interface OdOrderItemService extends BaseService<OdOrderItem> {
    /**
     * 按订单 ID 查询订单明细列表。
     */
    List<OdOrderItem> listByOrderId(Long orderId);

    /** 查询订单明细所关联款式的工价（工序）列表和物料列表，供订单详情弹框维护。 */
    Map<String, Object> getStyleDetail(Long itemId);

    /** 保存订单明细当前款式的工序工价和标准工时，返回保存后的款式明细。 */
    Map<String, Object> updateStyleProcesses(Long itemId, List<SysStyleProcess> rows);
}
