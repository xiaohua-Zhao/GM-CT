package com.chengtai.fashionmgmt.module.st.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.st.entity.StFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 出入库流水持久层。 */
@Mapper
public interface StFlowMapper extends BaseMapper<StFlow> {

    /** 按单号取整张出入库单的全部行，按行号升序。 */
    List<StFlow> listByFlowNo(@Param("flowNo") String flowNo);
}
