package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.entity.FinAccountTransfer;
import org.apache.ibatis.annotations.Mapper;

/** 公司内部账户资金调度单持久层。 */
@Mapper
public interface FinAccountTransferMapper extends BaseMapper<FinAccountTransfer> {
}
