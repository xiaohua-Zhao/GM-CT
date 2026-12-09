package com.chengtai.fashionmgmt.module.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysBank;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 银行账户持久层，对应 t_sys_bank。 */
@Mapper
public interface SysBankMapper extends BaseMapper<SysBank> {
    /** 查询单位或供应商名下的全部有效银行账户。 */
    List<SysBank> listByOwner(@Param("ownerType") Integer ownerType, @Param("ownerId") Long ownerId);

    /** 新增银行账户并回填主键。 */
    @Options(useGeneratedKeys = true, keyProperty = "entity.id")
    int insertBusiness(@Param("entity") SysBank entity, @Param("createdBy") Long createdBy);

    /** 修改指定单位或供应商名下的银行账户。 */
    int updateBusiness(@Param("entity") SysBank entity);

    /** 逻辑删除指定单位或供应商名下的银行账户。 */
    int deleteBusiness(@Param("id") Long id, @Param("ownerType") Integer ownerType, @Param("ownerId") Long ownerId);
}