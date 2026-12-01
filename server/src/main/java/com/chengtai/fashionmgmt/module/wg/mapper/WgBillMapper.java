package com.chengtai.fashionmgmt.module.wg.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.wg.entity.WgBill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 工资单持久层。 */
@Mapper
public interface WgBillMapper extends BaseMapper<WgBill> {

    /** 按「员工 + 工资月份」取一张未删除工资单（业务幂等键，保留等值匹配）。 */
    WgBill selectActiveByStaffPeriod(@Param("staffId") Long staffId, @Param("period") String period);
}
