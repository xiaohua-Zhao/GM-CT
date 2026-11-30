package com.chengtai.fashionmgmt.module.wg.service;

import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchResult;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportEntryContext;

/** 每日报工录入：上下文加载与批量提交。 */
public interface WgReportEntryService {

    /**
     * 加载组长当日可报工的订单/计划/工序/小工序清单。
     *
     * @param deptId 执行组，为空时返回全部已下发计划
     */
    WgReportEntryContext buildContext(Long deptId);

    /**
     * 提交一批每日工作量：自动取价、按计划创建顺序分配件数、回写工序任务与小工序、计算金额。
     */
    WgReportBatchResult createBatch(WgReportBatchRequest request);
}
