package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import com.chengtai.fashionmgmt.module.sys.service.SysCommonService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 公共信息服务实现，通过 Mapper 操作 t_sys_common。 */
@Service
public class SysCommonServiceImpl extends AbstractBaseService<SysCommonMapper, SysCommon> implements SysCommonService {

    /**
     * 字典列表按字典类型、排序号升序展示，便于在「公共信息」页面按类型维护同一组值集。
     */
    @Override
    public IPage<SysCommon> page(long current, long size, String keyword, String keywordColumn) {
        QueryWrapper<SysCommon> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like(keywordColumn, keyword.trim());
        }
        query.orderByAsc("dict_type").orderByAsc("sort_no").orderByAsc("dict_id");
        return page(new Page<>(current, size), query);
    }
}
