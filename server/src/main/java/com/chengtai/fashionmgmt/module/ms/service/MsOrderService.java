package com.chengtai.fashionmgmt.module.ms.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationOption;
import com.chengtai.fashionmgmt.module.ms.dto.MatterRelationRequest;
import com.chengtai.fashionmgmt.module.ms.entity.MsOrder;

import java.util.List;
import java.util.Map;

/** 其他事项服务接口。 */
public interface MsOrderService extends BaseService<MsOrder> {
    /** 按事项类型、固定消费、风险等级、状态等条件分页查询。 */
    IPage<MsOrder> pageMatters(long current, long size, String keyword, Map<String, Object> filters);

    /** 查询可关联的财务单据（报账单/应收/应付）候选。 */
    List<MatterRelationOption> relationOptions(Integer targetType, String keyword);

    /** 查询某事项已关联的财务单据。 */
    List<MatterRelationOption> listRelations(Long matterId);

    /** 保存某事项关联的财务单据。 */
    List<MatterRelationOption> saveRelations(Long matterId, List<MatterRelationRequest> requests);

    /** 其他事项首页概览：总数、年度固定消费金额、风险事项数、到期提醒数。 */
    Map<String, Object> overview();
}