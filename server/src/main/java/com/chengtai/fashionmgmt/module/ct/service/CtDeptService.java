package com.chengtai.fashionmgmt.module.ct.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;

public interface CtDeptService extends BaseService<CtDept> {
    /** 部门分页查询：支持按上级部门筛选，parentId=0 表示只查顶级部门（无上级）。 */
    IPage<CtDept> pageDepts(long current, long size, String keyword, String keywordColumn, Long parentId);
}
