package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysStyleMapper extends BaseMapper<SysStyle> {
    /** 根据工序说明汇总结果回写款式主档工艺说明。 */
    @Update("UPDATE ct_gm.t_sys_style SET tech_desc = #{techDesc}, updated_at = NOW() WHERE style_id = #{styleId}")
    int updateTechDesc(@Param("styleId") Long styleId, @Param("techDesc") String techDesc);
}
