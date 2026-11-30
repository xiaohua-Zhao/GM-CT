package com.chengtai.fashionmgmt.module.pl.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pl.entity.PlTaskSub;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/** 生产小工序任务持久层。 */
@Mapper
public interface PlTaskSubMapper extends BaseMapper<PlTaskSub> {

    /** 新增小工序任务。 */
    int insertBusiness(@Param("entity") PlTaskSub entity, @Param("createdBy") Long createdBy);

    /** 回写小工序累计完成件数与状态。 */
    int updateDone(@Param("subId") Long subId,
                   @Param("qtyDone") BigDecimal qtyDone,
                   @Param("status") Integer status);
}
