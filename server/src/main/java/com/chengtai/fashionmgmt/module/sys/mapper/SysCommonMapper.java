package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 公共信息（字典）持久层。 */
@Mapper
public interface SysCommonMapper extends BaseMapper<SysCommon> {

    /** 取全部启用字典项（前端下拉数据源），排序 dict_type → sort_no → dict_id。 */
    List<SysCommon> listEnabledDicts();

    /** 按「字典类型 + 字典编码」取一条启用字典项（业务键，等值匹配）。 */
    SysCommon findByTypeAndCode(@Param("dictType") String dictType, @Param("dictCode") String dictCode);

    /** 字典维护页分页列表，支持按字典类型、编码、名称、页面名称、页面编码分别模糊查询。 */
    IPage<SysCommon> pageDicts(IPage<SysCommon> page,
                               @Param("keyword") String keyword,
                               @Param("keywordColumn") String keywordColumn,
                               @Param("dictType") String dictType,
                               @Param("dictCode") String dictCode,
                               @Param("dictName") String dictName,
                               @Param("pageName") String pageName,
                               @Param("pageCode") String pageCode);
}