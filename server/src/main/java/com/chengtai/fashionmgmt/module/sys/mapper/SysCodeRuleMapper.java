package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysCodeRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 编码规则持久层。 */
@Mapper
public interface SysCodeRuleMapper extends BaseMapper<SysCodeRule> {

    /** 按业务类型取一条未删除编码规则。 */
    SysCodeRule findByBizType(@Param("bizType") String bizType);
}
