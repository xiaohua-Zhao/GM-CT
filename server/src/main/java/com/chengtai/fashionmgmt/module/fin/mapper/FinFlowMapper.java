package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 资金流水持久层。 */
@Mapper
public interface FinFlowMapper extends BaseMapper<FinFlow> {
    /**
     * 按幂等业务键取已生成的流水，使用自定义 SQL。
     */
    FinFlow findByBusinessKey(@Param("businessKey") String businessKey);
}
