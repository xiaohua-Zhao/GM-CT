package com.chengtai.fashionmgmt.module.pu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.pu.entity.PuOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 采购明细持久层。 */
@Mapper
public interface PuOrderItemMapper extends BaseMapper<PuOrderItem> {

    /** 按采购单 ID 取全部未删除明细。 */
    List<PuOrderItem> listByPoId(@Param("poId") Long poId);

    /**
     * 执行采购明细自定义新增 SQL，并返回受影响行数。
     */
    int insertBusiness(@Param("entity") PuOrderItem entity, @Param("createdBy") Long createdBy);
    /**
     * 执行采购明细自定义修改 SQL，并返回受影响行数。
     */
    int updateBusiness(@Param("entity") PuOrderItem entity);

    /** 逻辑删除未到货采购明细。 */
    int deleteBusiness(@Param("id") Long id);
}
