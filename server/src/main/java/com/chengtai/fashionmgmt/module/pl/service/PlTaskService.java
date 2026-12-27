package com.chengtai.fashionmgmt.module.pl.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;

import java.util.List;
import java.util.Map;

/** 生产工序任务服务接口。 */
public interface PlTaskService extends BaseService<PlTask> {
    /**
     * 按工序阶段分页查询生产任务；阶段为空时查询全部任务。
     */
    IPage<PlTask> pageByStage(long current, long size, String keyword, String keywordColumn, Integer processStage);

    /** 按工序阶段 + 业务筛选条件（生产计划号、订单号、计划起止日期区间）分页查询生产任务。 */
    IPage<PlTask> pageByStage(long current, long size, String keyword, String keywordColumn,
                              Integer processStage, Map<String, Object> filters);

    /** 工序任务编辑详情：任务本身、计划工序及小工序（含工序说明）。 */
    Map<String, Object> taskDetail(Long taskId);

    /**
     * 按生产计划 ID 查询全部有效工序任务。
     */
    List<PlTask> listByPlanId(Long prodPlanId);

    /** 组长领取任务：待下发(1) → 组长已领取(3)。 */
    PlTask pickup(Long taskId);

    /** 开工：待下发/已领取(1/3) → 生产中(4)。 */
    PlTask start(Long taskId);

    /** 完工：生产中(4) → 已完成(5)，写实际完成时间。 */
    PlTask finish(Long taskId);
}
