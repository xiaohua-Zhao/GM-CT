package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtRoleService;
import org.springframework.stereotype.Service;

/**
 * 角色管理服务实现，通过 Mapper 操作 t_ct_role。
 *
 * <p>统一在这里把前端提交的授权范围（authScope 4 项单选）换算成 data_scope + cross_company，
 * 并校验两者组合合法，避免出现「跨公司 + 本部门/仅本人」这类语义冲突。</p>
 */
@Service
public class CtRoleServiceImpl extends AbstractBaseService<CtRoleMapper, CtRole> implements CtRoleService {

    /** 新增角色：换算授权范围并校验，其余沿用通用新增逻辑。 */
    @Override
    public boolean create(CtRole entity) {
        normalizeAuthScope(entity, null);
        return super.create(entity);
    }

    /** 修改角色：结合原记录补齐未提交字段后换算授权范围并校验。 */
    @Override
    public boolean update(CtRole entity) {
        CtRole existing = entity.getId() == null ? null : getById(entity.getId());
        if (existing == null) throw new BusinessValidationException("角色不存在或已删除");
        normalizeAuthScope(entity, existing);
        return super.update(entity);
    }

    /**
     * 把授权范围单选值（优先）或 data_scope/cross_company 旧字段归一化为两个存储字段。
     * <ul>
     *   <li>1 全公司 → data_scope=1, cross_company=1</li>
     *   <li>2 本公司全部 → data_scope=1, cross_company=0</li>
     *   <li>3 本部门及下级 → data_scope=2, cross_company=0</li>
     *   <li>4 仅本人 → data_scope=3, cross_company=0</li>
     * </ul>
     */
    private void normalizeAuthScope(CtRole entity, CtRole existing) {
        Integer authScope = entity.rawAuthScope();
        int dataScope;
        int crossCompany;
        if (authScope != null) {
            switch (authScope) {
                case CtRole.AUTH_SCOPE_ALL_COMPANY -> {
                    dataScope = 1;
                    crossCompany = 1;
                }
                case CtRole.AUTH_SCOPE_COMPANY_ALL -> {
                    dataScope = 1;
                    crossCompany = 0;
                }
                case CtRole.AUTH_SCOPE_DEPT_SUB -> {
                    dataScope = 2;
                    crossCompany = 0;
                }
                case CtRole.AUTH_SCOPE_SELF -> {
                    dataScope = 3;
                    crossCompany = 0;
                }
                default -> throw new BusinessValidationException("授权范围不合法：只能是「全公司 / 本公司全部 / 本部门及下级 / 仅本人」");
            }
        } else {
            Integer rawScope = entity.getDataScope() != null
                    ? entity.getDataScope()
                    : (existing != null ? existing.getDataScope() : null);
            Integer rawCross = entity.getCrossCompany() != null
                    ? entity.getCrossCompany()
                    : (existing != null ? existing.getCrossCompany() : null);
            dataScope = rawScope == null ? 2 : rawScope;
            crossCompany = rawCross == null ? 0 : rawCross;
            if (dataScope < 1 || dataScope > 3) {
                throw new BusinessValidationException("数据范围不合法：只能是 1 本公司全部 / 2 本部门及下级 / 3 仅本人");
            }
            if (crossCompany != 0 && crossCompany != 1) {
                throw new BusinessValidationException("跨公司授权标记不合法：只能是 0 或 1");
            }
            if (crossCompany == 1 && dataScope != 1) {
                throw new BusinessValidationException("跨公司授权只能与「全公司」授权范围搭配");
            }
        }
        entity.setDataScope(dataScope);
        entity.setCrossCompany(crossCompany);
        // 清空请求值，保存后的响应由 data_scope + cross_company 重新推导 authScope。
        entity.setAuthScope(null);
    }
}