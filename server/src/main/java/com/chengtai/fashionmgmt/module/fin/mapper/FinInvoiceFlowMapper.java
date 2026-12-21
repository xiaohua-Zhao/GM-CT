package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.entity.FinInvoiceFlow;
import org.apache.ibatis.annotations.Mapper;

/** 发票与应收应付流水关联持久层。 */
@Mapper
public interface FinInvoiceFlowMapper extends BaseMapper<FinInvoiceFlow> {
}
