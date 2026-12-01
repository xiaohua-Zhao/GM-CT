package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysProcess;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/** 工序字典持久层。 */
@Mapper
public interface SysProcessMapper extends BaseMapper<SysProcess> {

    /** 取该工序阶段的基础单价（启用且基础价大于 0 的第一条）。 */
    BigDecimal findBasePriceByStage(@Param("stage") int stage);
}
