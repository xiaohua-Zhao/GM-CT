package com.chengtai.fashionmgmt.common;

/**
 * 公司归属业务实体标记：实现该接口的实体表含 company_id 字段，
 * 新增自动填入当前公司，查询/修改/删除由数据权限统一追加公司范围。
 */
public interface CompanyOwned {
    Long getCompanyId();

    void setCompanyId(Long companyId);
}