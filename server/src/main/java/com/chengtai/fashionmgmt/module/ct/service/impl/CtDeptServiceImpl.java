package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtDeptService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 部门管理服务实现，通过 Mapper 操作 t_ct_dept。 */
@Service
public class CtDeptServiceImpl extends AbstractBaseService<CtDeptMapper, CtDept> implements CtDeptService {

    /**
     * 部门分页查询：按关键字模糊匹配部门名称，并支持按上级部门筛选；
     * parentId 为 0 时查询没有上级的顶级部门（兼容 parent_id 为空或 0 的历史数据）。
     */
    @Override
    public IPage<CtDept> pageDepts(long current, long size, String keyword, String keywordColumn, Long parentId) {
        QueryWrapper<CtDept> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            query.like(keywordColumn, keyword.trim());
        }
        if (parentId != null) {
            if (parentId == 0L) {
                query.and(wrapper -> wrapper.isNull("parent_id").or().eq("parent_id", 0L));
            } else {
                query.eq("parent_id", parentId);
            }
        }
        if (dataScopeService != null) dataScopeService.apply(query, getEntityClass());
        query.orderByDesc("created_at");
        return page(new Page<>(current, size), query);
    }
}
