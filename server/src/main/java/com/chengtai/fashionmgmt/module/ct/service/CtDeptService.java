package com.chengtai.fashionmgmt.module.ct.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;

import java.util.List;

public interface CtDeptService extends BaseService<CtDept> {
    /** 部门分页查询：支持按上级部门筛选，parentId=0 表示只查顶级部门（无上级）。 */
    IPage<CtDept> pageDepts(long current, long size, String keyword, String keywordColumn, Long parentId);

    /** 业务表单下拉使用的启用部门选项：按当前公司上下文过滤，供各业务页共用，不依赖组织管理页面权限。 */
    List<CtDept> listLookupOptions();
}
