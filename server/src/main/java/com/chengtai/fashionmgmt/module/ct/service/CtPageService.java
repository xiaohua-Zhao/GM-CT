package com.chengtai.fashionmgmt.module.ct.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtPage;

public interface CtPageService extends BaseService<CtPage> {
    /** 页面管理分页查询：关键字、页面名称、页面编码分别做模糊匹配，多个条件同时生效。 */
    IPage<CtPage> pagePages(long current, long size, String keyword, String keywordColumn,
                            String pageName, String pageCode);
}
