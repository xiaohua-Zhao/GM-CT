package com.chengtai.fashionmgmt.module.fin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.fin.entity.FinFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 资金流水持久层。 */
@Mapper
public interface FinFlowMapper extends BaseMapper<FinFlow> {
    /**
     * 按幂等业务键取已生成的流水，使用自定义 SQL。
     */
    FinFlow findByBusinessKey(@Param("businessKey") String businessKey);

    /** 按业务来源查询应收或应付流水。 */
    List<FinFlow> listClaimFlows(@Param("flowType") Integer flowType,
                                 @Param("sourceType") Integer sourceType,
                                 @Param("sourceId") Long sourceId);

    /** 按业务来源查询已关联到应收或应付的真实收款/付款流水。 */
    List<FinFlow> listActualFlows(@Param("actualFlowType") Integer actualFlowType,
                                  @Param("claimFlowType") Integer claimFlowType,
                                  @Param("sourceType") Integer sourceType,
                                  @Param("sourceId") Long sourceId);
}
