package com.chengtai.fashionmgmt.module.sys.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;

public interface SysCommonService extends BaseService<SysCommon> {
    /** 公共信息分页查询：支持字典类型、字典编码、字典名称、页面名称、页面编码分别模糊查询。 */
    IPage<SysCommon> pageDicts(long current, long size, String keyword, String keywordColumn,
                               String dictType, String dictCode, String dictName,
                               String pageName, String pageCode);
}