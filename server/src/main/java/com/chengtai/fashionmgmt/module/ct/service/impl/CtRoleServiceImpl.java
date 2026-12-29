package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.dto.RoleStaffAuthResponse;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色管理服务实现，通过 Mapper 操作 t_ct_role。
 *
 * <p>统一在这里把前端提交的授权范围（authScope 4 项单选）换算成 data_scope + cross_company，
 * 并校验两者组合合法，避免出现「跨公司 + 本部门/仅本人」这类语义冲突。</p>
 */
@Service
@RequiredArgsConstructor
public class CtRoleServiceImpl extends AbstractBaseService<CtRoleMapper, CtRole> implements CtRoleService {
    private final CtStaffMapper staffMapper;
    private final CtStaffRoleMapper staffRoleMapper;
    private final CtDeptMapper deptMapper;
    private final AuthorizationService authorizationService;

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
     * 读取角色人员授权弹框数据：包含当前有效授权员工 ID 和当前可选择的员工清单。
     * 清单按当前顶栏所选公司过滤，未选择具体公司（全部公司）时返回所有非删除员工。
     */
    @Override
    public RoleStaffAuthResponse getRoleStaffAuth(Long roleId) {
        CtRole role = requireActiveRole(roleId);
        List<CtDept> depts = deptMapper.selectList(new QueryWrapper<CtDept>().eq("is_del", 0));
        Map<Long, CtDept> deptMap = depts.stream()
                .collect(Collectors.toMap(CtDept::getId, dept -> dept, (left, right) -> left));

        List<CtStaff> allStaffs = staffMapper.selectList(new QueryWrapper<CtStaff>()
                .eq("is_del", 0)
                .orderByAsc("staff_code", "staff_id"));
        Set<Long> existingStaffIds = allStaffs.stream().map(CtStaff::getId).collect(Collectors.toSet());
        List<CtStaff> staffs = allStaffs;
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        if (filterCompanyId != null) {
            staffs = staffs.stream()
                    .filter(staff -> belongsToCompany(staff, deptMap, filterCompanyId))
                    .toList();
        }

        List<CtStaffRole> allRelations = staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>());
        List<Long> grantedStaffIds = allRelations.stream()
                .filter(relation -> Objects.equals(relation.getRoleId(), roleId))
                .filter(this::isActiveRelation)
                .map(CtStaffRole::getStaffId)
                .filter(staffId -> staffId != null && existingStaffIds.contains(staffId))
                .distinct()
                .toList();
        Set<Long> grantedSet = new LinkedHashSet<>(grantedStaffIds);

        List<CtRole> roles = roleMapper().selectList(new QueryWrapper<CtRole>()
                .eq("status", 1)
                .eq("is_del", 0)
                .orderByAsc("sort_no", "role_id"));
        Map<Long, String> roleNameMap = new HashMap<>();
        Map<Long, Integer> roleOrderMap = new HashMap<>();
        for (int i = 0; i < roles.size(); i++) {
            CtRole item = roles.get(i);
            roleNameMap.put(item.getId(), item.getRoleName());
            roleOrderMap.put(item.getId(), i);
        }
        Map<Long, Set<Long>> staffRoleMap = new HashMap<>();
        for (CtStaffRole relation : allRelations) {
            if (!isActiveRelation(relation)) continue;
            if (!roleNameMap.containsKey(relation.getRoleId())) continue;
            staffRoleMap.computeIfAbsent(relation.getStaffId(), key -> new LinkedHashSet<>())
                    .add(relation.getRoleId());
        }

        List<RoleStaffAuthResponse.StaffItem> items = new ArrayList<>(staffs.size());
        for (CtStaff staff : staffs) {
            CtDept dept = staff.getDeptId() == null ? null : deptMap.get(staff.getDeptId());
            List<String> staffRoleNames = staffRoleMap.getOrDefault(staff.getId(), Set.of()).stream()
                    .sorted(Comparator.comparingInt(roleIdValue -> roleOrderMap.getOrDefault(roleIdValue, Integer.MAX_VALUE)))
                    .map(roleNameMap::get)
                    .filter(StringUtils::hasText)
                    .toList();
            items.add(new RoleStaffAuthResponse.StaffItem(
                    staff.getId(),
                    staff.getStaffCode(),
                    staff.getStaffName(),
                    staff.getLoginName(),
                    staff.getStatus(),
                    staff.getDeptId(),
                    dept == null ? null : (StringUtils.hasText(dept.getDeptName()) ? dept.getDeptName() : dept.getShortName()),
                    staff.getPhone(),
                    staff.getPost(),
                    staffRoleNames,
                    grantedSet.contains(staff.getId())
            ));
        }
        return new RoleStaffAuthResponse(
                role.getId(),
                role.getRoleCode(),
                role.getRoleName(),
                role.getAuthScope(),
                grantedStaffIds,
                items
        );
    }

    /**
     * 批量保存角色人员授权：提交的是该角色最终保留的员工 ID 集合，
     * 在一个事务内新增、恢复或解除 t_ct_staff_role 关系，不影响员工的其他角色。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveRoleStaffAuth(Long roleId, List<Long> staffIds) {
        CtRole role = requireActiveRole(roleId);
        boolean adminRole = Constants.RoleCode.ADMIN.equalsIgnoreCase(role.getRoleCode());
        LoginUserContext.LoginUser currentUser = LoginUserContext.get();
        if (adminRole && !isCurrentUserAdmin(currentUser)) {
            throw new BusinessValidationException("只有系统管理员可以维护系统管理员角色的人员");
        }

        Set<Long> desired = new LinkedHashSet<>();
        if (staffIds != null) {
            for (Long staffId : staffIds) {
                if (staffId == null || staffId <= 0) {
                    throw new BusinessValidationException("员工ID不合法");
                }
                desired.add(staffId);
            }
        }

        List<CtStaffRole> existingRows = staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>()
                .eq("role_id", roleId));
        Map<Long, CtStaffRole> existingByStaff = new LinkedHashMap<>();
        Set<Long> currentActive = new LinkedHashSet<>();
        for (CtStaffRole relation : existingRows) {
            if (relation.getStaffId() == null) continue;
            existingByStaff.putIfAbsent(relation.getStaffId(), relation);
            if (isActiveRelation(relation)) currentActive.add(relation.getStaffId());
        }

        List<CtDept> depts = desired.isEmpty()
                ? List.of()
                : deptMapper.selectList(new QueryWrapper<CtDept>().eq("is_del", 0));
        Map<Long, CtDept> deptMap = depts.stream()
                .collect(Collectors.toMap(CtDept::getId, dept -> dept, (left, right) -> left));
        Map<Long, CtStaff> desiredStaffMap = desired.isEmpty()
                ? Map.of()
                : staffMapper.selectList(new QueryWrapper<CtStaff>()
                        .in("staff_id", desired)
                        .eq("is_del", 0))
                .stream().collect(Collectors.toMap(CtStaff::getId, staff -> staff, (left, right) -> left));
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        for (Long staffId : desired) {
            CtStaff staff = desiredStaffMap.get(staffId);
            if (staff == null) {
                throw new BusinessValidationException("员工不存在或已删除（ID=" + staffId + "）");
            }
            boolean alreadyGranted = currentActive.contains(staffId);
            if (!alreadyGranted) {
                if (!BizEnums.StaffStatus.isEmployed(staff.getStatus())) {
                    throw new BusinessValidationException("员工「" + staff.getStaffName() + "」不是试用/在职状态，不能授予角色");
                }
                if (filterCompanyId != null && !belongsToCompany(staff, deptMap, filterCompanyId)) {
                    throw new BusinessValidationException("无权授权其他公司的员工「" + staff.getStaffName() + "」");
                }
            }
        }

        if (adminRole) {
            Long currentStaffId = currentUser == null ? null : currentUser.id();
            if (currentStaffId != null && currentActive.contains(currentStaffId) && !desired.contains(currentStaffId)) {
                throw new BusinessValidationException("不能解除当前登录管理员自己的系统管理员角色");
            }
            long activeAdminCount = desired.stream()
                    .map(desiredStaffMap::get)
                    .filter(Objects::nonNull)
                    .filter(staff -> BizEnums.StaffStatus.isEmployed(staff.getStatus()))
                    .count();
            if (activeAdminCount == 0) {
                throw new BusinessValidationException("系统至少需要保留一个试用或在职状态的系统管理员账号");
            }
        }

        int changed = 0;
        for (CtStaffRole relation : existingRows) {
            if (relation.getStaffId() == null) continue;
            boolean keep = desired.contains(relation.getStaffId());
            boolean active = isActiveRelation(relation);
            if (keep && !active) {
                staffRoleMapper.update(null, new UpdateWrapper<CtStaffRole>()
                        .eq("staff_role_id", relation.getId())
                        .set("status", 1)
                        .set("is_del", 0)
                        .set("grant_type", 1)
                        .set("remark", "角色人员批量授权"));
                changed++;
            } else if (!keep && active) {
                staffRoleMapper.update(null, new UpdateWrapper<CtStaffRole>()
                        .eq("staff_role_id", relation.getId())
                        .set("status", 0));
                changed++;
            }
        }
        for (Long staffId : desired) {
            if (existingByStaff.containsKey(staffId)) continue;
            CtStaffRole relation = new CtStaffRole();
            relation.setStaffId(staffId);
            relation.setRoleId(roleId);
            relation.setGrantType(1);
            relation.setStatus(1);
            relation.setIsDel(0);
            relation.setRemark("角色人员批量授权");
            staffRoleMapper.insert(relation);
            changed++;
        }
        return changed;
    }

    private CtRoleMapper roleMapper() {
        return baseMapper;
    }

    private CtRole requireActiveRole(Long roleId) {
        if (roleId == null || roleId <= 0) throw new BusinessValidationException("角色ID不能为空");
        CtRole role = baseMapper.selectOne(new QueryWrapper<CtRole>()
                .eq("role_id", roleId)
                .eq("is_del", 0)
                .last("limit 1"));
        if (role == null) throw new BusinessValidationException("角色不存在或已删除");
        return role;
    }

    private boolean isActiveRelation(CtStaffRole relation) {
        return relation != null
                && Objects.equals(relation.getStatus(), 1)
                && Objects.equals(relation.getIsDel(), 0);
    }

    private boolean belongsToCompany(CtStaff staff, Map<Long, CtDept> deptMap, Long companyId) {
        if (staff == null || staff.getDeptId() == null || companyId == null) return false;
        CtDept dept = deptMap.get(staff.getDeptId());
        return dept != null && Objects.equals(dept.getCompanyId(), companyId);
    }

    private boolean isCurrentUserAdmin(LoginUserContext.LoginUser currentUser) {
        if (currentUser == null || currentUser.id() == null) return false;
        return authorizationService.effectiveRoles(currentUser.id()).stream()
                .anyMatch(role -> Constants.RoleCode.ADMIN.equalsIgnoreCase(role.getRoleCode()));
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