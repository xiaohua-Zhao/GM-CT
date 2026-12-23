package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtPage;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPageMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtPageService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 页面管理服务实现，通过 Mapper 操作 t_ct_page。 */
@Service
public class CtPageServiceImpl extends AbstractBaseService<CtPageMapper, CtPage> implements CtPageService {

    /** 页面管理分页查询：页面名称、页面编码独立模糊匹配；关键字同时匹配名称或编码。 */
    @Override
    public IPage<CtPage> pagePages(long current, long size, String keyword, String keywordColumn,
                                   String pageName, String pageCode) {
        QueryWrapper<CtPage> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            query.and(wrapper -> wrapper.like("page_name", value).or().like("page_code", value));
        }
        if (StringUtils.hasText(pageName)) {
            query.like("page_name", pageName.trim());
        }
        if (StringUtils.hasText(pageCode)) {
            query.like("page_code", pageCode.trim());
        }
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        return page(new Page<>(current, size), query);
    }
}
