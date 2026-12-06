package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysSupplier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysSupplierMapper extends BaseMapper<SysSupplier> {
    /** 查询启用供应商，支持名称与编码模糊过滤。 */
    List<SysSupplier> listEnabled(@Param("nameKeyword") String nameKeyword,
                                  @Param("codeKeyword") String codeKeyword);
}
