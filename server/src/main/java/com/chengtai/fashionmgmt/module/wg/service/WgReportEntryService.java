package com.chengtai.fashionmgmt.module.wg.service;

import com.chengtai.fashionmgmt.module.wg.dto.MyReportContext;
import com.chengtai.fashionmgmt.module.wg.dto.MyReportSubmitRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportActionRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchRequest;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportBatchResult;
import com.chengtai.fashionmgmt.module.wg.dto.WgReportEntryContext;
import com.chengtai.fashionmgmt.module.wg.entity.PrReport;

/**
 * 报工业务：
 * 1）组长代录（entry-context / batch）；
 * 2）工人自助（my-context / my-submit / my-history）；
 * 3）确认、退回、撤销确认——只有这组动作才会推进计划进度。
 */
public interface WgReportEntryService {

    /**
     * 加载组长当日可报工的订单/计划/工序/小工序清单。
     *
     * @param deptId 执行组，为空时返回全部已下发计划
     */
    WgReportEntryContext buildContext(Long deptId);

    /**
     * 提交一批每日工作量：自动取价、按计划创建顺序分配件数、计算金额。
     * 落库状态为「待确认」，不推进进度、不生成工资单。
     */
    WgReportBatchResult createBatch(WgReportBatchRequest request);

    /** 工人自助报工上下文：本人身份 + 本组在产计划 + 可报工序。 */
    MyReportContext myContext();

    /** 工人提交一条报工：落「待确认」，不推进进度、不动工资单。 */
    PrReport mySubmit(MyReportSubmitRequest request);

    /** 本人历史报工记录。 */
    com.baomidou.mybatisplus.core.metadata.IPage<PrReport> myHistory(long current, long size,
                                                                    String dateFrom, String dateTo);

    /** 组长/生产部确认报工：置「已确认」，并推进计划工序进度。 */
    int confirm(WgReportActionRequest request);

    /** 组长/生产部退回报工：置「已退回」并写原因，余量释放。 */
    int reject(WgReportActionRequest request);

    /** 撤销确认：已确认且未结算的报工回退为待确认，并回退进度。 */
    int revokeConfirm(WgReportActionRequest request);
}