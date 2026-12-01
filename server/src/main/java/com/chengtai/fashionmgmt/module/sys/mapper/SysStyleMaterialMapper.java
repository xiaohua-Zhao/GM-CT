package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 款式用料持久层，对应表 t_sys_style_material。
 */
@Mapper
public interface SysStyleMaterialMapper extends BaseMapper<SysStyleMaterial> {

    /** 按款式取有效用料行，按序号、主键升序。 */
    List<SysStyleMaterial> listByStyle(@Param("styleId") Long styleId);
}
