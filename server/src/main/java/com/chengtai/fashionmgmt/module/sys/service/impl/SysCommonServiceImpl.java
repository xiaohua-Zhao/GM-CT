package com.chengtai.fashionmgmt.module.sys.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.ColumnNames;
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
        return pageDicts(current, size, keyword, keywordColumn, null, null, null, null, null);
    }

    /** 公共信息分页查询：各筛选项分别做模糊匹配，多个条件同时生效。 */
    @Override
    public IPage<SysCommon> pageDicts(long current, long size, String keyword, String keywordColumn,
                                      String dictType, String dictCode, String dictName,
                                      String pageName, String pageCode) {
        return baseMapper.pageDicts(new Page<>(current, size),
                StringUtils.hasText(keyword) ? keyword.trim() : null,
                ColumnNames.check(keywordColumn),
                StringUtils.hasText(dictType) ? dictType.trim() : null,
                StringUtils.hasText(dictCode) ? dictCode.trim() : null,
                StringUtils.hasText(dictName) ? dictName.trim() : null,
                StringUtils.hasText(pageName) ? pageName.trim() : null,
                StringUtils.hasText(pageCode) ? pageCode.trim() : null);
    }
}
