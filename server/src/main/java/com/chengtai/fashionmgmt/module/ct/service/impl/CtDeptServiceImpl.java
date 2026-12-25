package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtDeptService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/** 部门管理服务实现，通过 Mapper 操作 t_ct_dept。 */
@Service
public class CtDeptServiceImpl extends AbstractBaseService<CtDeptMapper, CtDept> implements CtDeptService {

    private static final int TYPE_GROUP = 1;
    private static final int TYPE_COMPANY = 2;
    private static final int TYPE_DEPT = 3;
    private static final int TYPE_TEAM = 4;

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

    @Override
    public List<CtDept> listLookupOptions() {
        QueryWrapper<CtDept> query = new QueryWrapper<>();
        query.eq("status", 1).eq("is_del", 0);
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        if (filterCompanyId != null) query.eq("company_id", filterCompanyId);
        query.orderByAsc("dept_level", "sort_no", "dept_id");
        return list(query);
    }

    /** 新增部门：公司根节点必须挂在集团总部下并归属自身；普通部门继承上级所属公司。 */
    @Override
    public boolean create(CtDept entity) {
        if (entity == null) return false;
        entity.setId(null);
        entity.setCompanyId(0L);
        int deptType = entity.getDeptType() == null ? TYPE_DEPT : entity.getDeptType();
        if (deptType < TYPE_GROUP || deptType > TYPE_TEAM) {
            throw new BusinessValidationException("部门类型不正确");
        }
        if (deptType == TYPE_GROUP) {
            throw new BusinessValidationException("集团总部只能存在一个，不能重复创建");
        }
        String code = entity.getDeptCode() == null ? "" : entity.getDeptCode().trim();
        if (!StringUtils.hasText(code)) {
            throw new BusinessValidationException("请填写部门编码");
        }
        entity.setDeptCode(code);
        if (deptType == TYPE_COMPANY) {
            CtDept group = findGroup();
            if (group == null) throw new BusinessValidationException("请先创建集团总部根部门");
            if (entity.getParentId() != null && entity.getParentId() > 0 && !Objects.equals(entity.getParentId(), group.getId())) {
                throw new BusinessValidationException("公司根部门必须挂在集团总部下面");
            }
            entity.setParentId(group.getId());
            entity.setDeptLevel((group.getDeptLevel() == null ? 1 : group.getDeptLevel()) + 1);
            entity.setDeptPath(joinPath(group.getDeptPath(), code));
            entity.setDeptType(TYPE_COMPANY);
            entity.setCompanyId(0L);
            boolean ok = save(entity);
            if (ok && entity.getId() != null) {
                // 仅回填 company_id=自身ID，不能 new CtDept() 后 updateById：
                // 实体字段带默认值（deptType=3、deptPath="/"、deptLevel=1 等），会把刚保存的公司根节点覆盖成普通部门。
                getBaseMapper().update(null, new UpdateWrapper<CtDept>()
                        .eq("dept_id", entity.getId())
                        .set("company_id", entity.getId()));
                entity.setCompanyId(entity.getId());
            }
            return ok;
        }
        CtDept parent = requireParent(entity.getParentId());
        if (Integer.valueOf(TYPE_GROUP).equals(parent.getDeptType())) {
            throw new BusinessValidationException("普通部门必须挂在公司或公司下级部门下面");
        }
        entity.setParentId(parent.getId());
        entity.setDeptType(deptType);
        entity.setCompanyId(resolveParentCompany(parent));
        entity.setDeptLevel((parent.getDeptLevel() == null ? 1 : parent.getDeptLevel()) + 1);
        entity.setDeptPath(joinPath(parent.getDeptPath(), code));
        return save(entity);
    }

    /** 修改部门：不允许把普通部门改成公司根/集团，公司归属由上级决定。 */
    @Override
    public boolean update(CtDept entity) {
        if (entity == null || entity.getId() == null) return false;
        CtDept existing = getById(entity.getId());
        if (existing == null) throw new BusinessValidationException("部门不存在或已删除");
        int existingType = existing.getDeptType() == null ? TYPE_DEPT : existing.getDeptType();
        if (existingType == TYPE_GROUP) {
            entity.setDeptType(TYPE_GROUP);
            entity.setParentId(null);
            entity.setCompanyId(0L);
            entity.setDeptLevel(1);
            entity.setDeptPath("/");
            return updateById(entity);
        }
        int targetType = entity.getDeptType() == null ? existingType : entity.getDeptType();
        if (targetType != existingType) {
            throw new BusinessValidationException("不允许修改部门类型（集团总部/公司根/部门）");
        }
        String code = StringUtils.hasText(entity.getDeptCode()) ? entity.getDeptCode().trim()
                : existing.getDeptCode();
        entity.setDeptCode(code);
        if (existingType == TYPE_COMPANY) {
            CtDept group = findGroup();
            if (group == null) throw new BusinessValidationException("集团总部不存在，无法保存公司根部门");
            if (entity.getParentId() != null && entity.getParentId() > 0 && !Objects.equals(entity.getParentId(), group.getId())) {
                throw new BusinessValidationException("公司根部门必须挂在集团总部下面");
            }
            entity.setParentId(group.getId());
            entity.setDeptType(TYPE_COMPANY);
            entity.setCompanyId(existing.getId());
            entity.setDeptLevel((group.getDeptLevel() == null ? 1 : group.getDeptLevel()) + 1);
            entity.setDeptPath(joinPath(group.getDeptPath(), code));
            return updateWithSubtree(entity, existing);
        }
        Long parentId = entity.getParentId() == null ? existing.getParentId() : entity.getParentId();
        CtDept parent = requireParent(parentId);
        if (Integer.valueOf(TYPE_GROUP).equals(parent.getDeptType())) {
            throw new BusinessValidationException("普通部门必须挂在公司或公司下级部门下面");
        }
        if (Objects.equals(parent.getId(), existing.getId())) {
            throw new BusinessValidationException("上级部门不能是自己");
        }
        // 防止把部门挂到自己的子孙节点形成环
        if (StringUtils.hasText(existing.getDeptPath()) && !"/".equals(existing.getDeptPath())
                && StringUtils.hasText(parent.getDeptPath())) {
            String parentPath = parent.getDeptPath();
            if (Objects.equals(parentPath, existing.getDeptPath())
                    || parentPath.startsWith(existing.getDeptPath() + "/")) {
                throw new BusinessValidationException("上级部门不能是自己的下级部门");
            }
        }
        entity.setParentId(parent.getId());
        entity.setCompanyId(resolveParentCompany(parent));
        entity.setDeptLevel((parent.getDeptLevel() == null ? 1 : parent.getDeptLevel()) + 1);
        entity.setDeptPath(joinPath(parent.getDeptPath(), code));
        return updateWithSubtree(entity, existing);
    }

    /**
     * 保存部门并级联同步子孙部门：部门编码/上级变化会改变 dept_path，
     * 跨公司移动会改变整棵子树的 company_id 与层级，必须一并更新，否则子部门仍挂旧公司导致数据归属错乱。
     */
    private boolean updateWithSubtree(CtDept entity, CtDept existing) {
        String oldPath = existing.getDeptPath();
        Integer oldLevel = existing.getDeptLevel();
        Long oldCompany = existing.getCompanyId();
        boolean ok = updateById(entity);
        if (!ok) return false;
        String newPath = entity.getDeptPath();
        Long newCompany = entity.getCompanyId();
        Integer newLevel = entity.getDeptLevel();
        boolean pathChanged = StringUtils.hasText(oldPath) && !"/".equals(oldPath)
                && StringUtils.hasText(newPath) && !Objects.equals(oldPath, newPath);
        boolean companyChanged = newCompany != null && !Objects.equals(oldCompany, newCompany);
        if (!pathChanged && !companyChanged) return true;
        QueryWrapper<CtDept> query = new QueryWrapper<CtDept>().eq("is_del", 0);
        if (pathChanged) {
            query.likeRight("dept_path", oldPath + "/");
        } else {
            query.eq("company_id", oldCompany);
        }
        java.util.List<CtDept> descendants = getBaseMapper().selectList(query);
        int levelDelta = (newLevel == null ? 0 : newLevel) - (oldLevel == null ? 0 : oldLevel);
        for (CtDept child : descendants) {
            if (Objects.equals(child.getId(), existing.getId())) continue;
            // 只更新真正变化的列，避免部分实体默认值覆盖子部门的类型、状态、排序等字段
            UpdateWrapper<CtDept> update = new UpdateWrapper<CtDept>().eq("dept_id", child.getId());
            boolean changed = false;
            if (pathChanged && StringUtils.hasText(child.getDeptPath())) {
                update.set("dept_path", newPath + child.getDeptPath().substring(oldPath.length()));
                changed = true;
            }
            if (newCompany != null) {
                update.set("company_id", newCompany);
                changed = true;
            }
            if (child.getDeptLevel() != null && levelDelta != 0) {
                update.set("dept_level", child.getDeptLevel() + levelDelta);
                changed = true;
            }
            if (changed) {
                getBaseMapper().update(null, update);
            }
        }
        return true;
    }

    private CtDept findGroup() {
        return getBaseMapper().selectOne(new QueryWrapper<CtDept>()
                .eq("dept_type", TYPE_GROUP).eq("is_del", 0).orderByAsc("dept_id").last("LIMIT 1"));
    }

    private CtDept requireParent(Long parentId) {
        if (parentId == null || parentId <= 0) {
            throw new BusinessValidationException("请选择上级部门");
        }
        CtDept parent = getBaseMapper().selectById(parentId);
        if (parent == null || !Objects.equals(parent.getIsDel(), 0)) {
            throw new BusinessValidationException("上级部门不存在或已删除");
        }
        return parent;
    }

    private Long resolveParentCompany(CtDept parent) {
        if (Integer.valueOf(TYPE_COMPANY).equals(parent.getDeptType())) return parent.getId();
        if (parent.getCompanyId() != null && parent.getCompanyId() > 0) return parent.getCompanyId();
        throw new BusinessValidationException("上级部门未归属任何公司，请先选择公司根部门");
    }

    private String joinPath(String parentPath, String code) {
        if (!StringUtils.hasText(parentPath) || "/".equals(parentPath)) return "/" + code;
        return (parentPath.endsWith("/") ? parentPath.substring(0, parentPath.length() - 1) : parentPath) + "/" + code;
    }
}