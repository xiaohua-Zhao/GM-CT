package com.chengtai.fashionmgmt.module.pu.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.od.entity.OdOrder;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrder;

import java.util.List;

/** 采购订单服务接口。 */
public interface PuOrderService extends BaseService<PuOrder> {
    /** 采购订单列表分页：支持采购单号、供应商、状态、关联订单、采购类型和采购日期区间筛选。 */
    com.baomidou.mybatisplus.core.metadata.IPage<PuOrder> pageOrders(long current, long size, String keyword,
                                                                   String keywordColumn, java.util.Map<String, Object> filters);

    /** 查询采购单可关联订单：评审可做且尚未进入生产中。 */
    List<OdOrder> listEligibleOrders(String customerKeyword, String orderNoKeyword, String orderNameKeyword);

    /** 采购详情回显已关联订单（可能已不满足可关联条件），权限跟随采购页面。 */
    OdOrder relatedOrder(Long orderId);

    /** 流程 A：提交（或重新提交）评审，指定评审人，状态回到 10 待评审。 */
    PuOrder submitReview(Long id, Long reviewerId);

    /** 流程 B：采购员/创建人本人直接评审通过，状态 20 评审通过（采购中）。 */
    PuOrder selfApprove(Long id);

    /** 评审人评审：result=1 通过（20），result=2 不通过（15，必须填写原因）。 */
    PuOrder review(Long id, Integer result, String reason);

    /** 撤回已提交的评审（10 且未评审前），清空指定评审人。 */
    PuOrder withdrawReview(Long id);

    /** 关闭采购单：10/15/20 且无到货记录时 → 90 已关闭。 */
    PuOrder close(Long id);
}
