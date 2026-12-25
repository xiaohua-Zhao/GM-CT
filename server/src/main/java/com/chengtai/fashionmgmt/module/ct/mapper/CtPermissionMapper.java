package com.chengtai.fashionmgmt.module.ct.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 权限管理持久层，对应表 t_ct_permission。
 */
@Mapper
public interface CtPermissionMapper extends BaseMapper<CtPermission> {
    /** 删除某个授权主体（角色/部门/人员）名下的全部权限行，供整体替换授权使用。 */
    int deleteBySubject(@Param("subjectType") Integer subjectType, @Param("subjectId") Long subjectId);

    /** 批量插入页面动作授权行，一条 SQL 完成角色全部授权落库。 */
    int insertBatch(@Param("items") List<CtPermission> items);
}
