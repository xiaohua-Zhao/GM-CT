package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysStyleMaterial;
import com.chengtai.fashionmgmt.module.sys.mapper.SysStyleMaterialMapper;
import com.chengtai.fashionmgmt.module.sys.service.SysStyleMaterialService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 款式用料服务实现，通过 Mapper 操作 t_sys_style_material。
 */
@Service
public class SysStyleMaterialServiceImpl extends AbstractBaseService<SysStyleMaterialMapper, SysStyleMaterial>
        implements SysStyleMaterialService {

    /**
     * 按款式查询有效用料行，保持与页面录入一致的排序。
     */
    @Override
    public List<SysStyleMaterial> listByStyle(Long styleId) {
        QueryWrapper<SysStyleMaterial> query = new QueryWrapper<>();
        query.eq("style_id", styleId).eq("is_del", 0)
                .orderByAsc("seq_no").orderByAsc("style_material_id");
        return list(query);
    }
}
