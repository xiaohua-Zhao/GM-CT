package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlowAllocation;
import org.apache.ibatis.annotations.Mapper;

/** 收付款与应收应付核销分摊明细持久层。 */
@Mapper
public interface FinFlowAllocationMapper extends BaseMapper<FinFlowAllocation> {
}