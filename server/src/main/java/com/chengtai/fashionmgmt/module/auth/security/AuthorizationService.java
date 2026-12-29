package com.chengtai.fashionmgmt.module.auth.security;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.Constants;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtDeptRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtPage;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPageMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPermissionMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一计算员工有效角色、页面动作权限和部门数据范围。
 *
 * <p>权限默认拒绝；只有 ADMIN 或 t_ct_permission 明确授予的资源动作才能访问。
 * 部门角色会沿部门树向上继承，人员级授权优先于部门授权，部门授权优先于角色授权。</p>
 */
@Service
@RequiredArgsConstructor
public class AuthorizationService {
    private static final String WILDCARD = Constants.Wildcard.ALL;
    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final CtRoleMapper roleMapper;
    private final CtStaffRoleMapper staffRoleMapper;
    private final CtDeptRoleMapper deptRoleMapper;
    private final CtPermissionMapper permissionMapper;
    private final CtPageMapper pageMapper;
    private final CompanyChildScope companyChildScope;

    /** 读取员工直接角色和沿部门树继承的角色，按角色ID去重。 */
    public List<CtRole> effectiveRoles(Long staffId) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null || !BizEnums.StaffStatus.isEmployed(staff.getStatus())) {
            return Collections.emptyList();
        }
        Set<Long> roleIds = new LinkedHashSet<>();
        staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>()
                        .eq("staff_id", staffId)
                        .eq("status", 1)
                        .eq("is_del", 0))
                .forEach(relation -> roleIds.add(relation.getRoleId()));

        Set<Long> deptIds = departmentChain(staff.getDeptId());
        if (!deptIds.isEmpty()) {
            Set<Long> inheritedRoleIds = deptRoleMapper.selectList(new QueryWrapper<CtDeptRole>()
                            .in("dept_id", deptIds)
                            .eq("status", 1)
                            .eq("is_del", 0))
                    .stream().map(CtDeptRole::getRoleId).collect(Collectors.toSet());
            if (!inheritedRoleIds.isEmpty()) {
                roleMapper.selectList(new QueryWrapper<CtRole>()
                                .in("role_id", inheritedRoleIds)
                                .eq("status", 1)
                                .eq("is_del", 0))
                        .stream()
                        .filter(role -> Objects.equals(role.getInheritDept(), 1)
                                || Objects.equals(role.getId(), directDeptRoleId(staff.getDeptId(), role.getId())))
                        .forEach(role -> roleIds.add(role.getId()));
            }
        }
        if (roleIds.isEmpty()) {
            return Collections.emptyList();
        }
        return roleMapper.selectList(new QueryWrapper<CtRole>()
                        .in("role_id", roleIds)
                        .eq("status", 1)
                        .eq("is_del", 0)
                        .orderByAsc("sort_no"))
                .stream().filter(role -> BizEnums.EnableStatus.ENABLED.matches(role.getStatus())).toList();
    }

    /**
     * 批量计算员工有效角色（直接角色 + 沿部门树继承的角色）。
     * 部门表、人员角色关系、部门角色关系各查一次，避免按员工逐个查询造成 N+1。
     */
    public Map<Long, List<CtRole>> effectiveRolesBatch(List<Long> staffIds) {
        if (staffIds == null || staffIds.isEmpty()) return Collections.emptyMap();
        List<CtStaff> staffs = staffMapper.selectBatchIds(staffIds).stream()
                .filter(staff -> BizEnums.StaffStatus.isEmployed(staff.getStatus()))
                .toList();
        if (staffs.isEmpty()) return Collections.emptyMap();
        List<Long> ids = staffs.stream().map(CtStaff::getId).toList();
        Map<Long, Set<Long>> staffRoleIds = new HashMap<>();
        staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>()
                        .in("staff_id", ids).eq("status", 1).eq("is_del", 0))
                .forEach(relation -> staffRoleIds.computeIfAbsent(relation.getStaffId(), key -> new LinkedHashSet<>())
                        .add(relation.getRoleId()));
        Map<Long, CtDept> deptMap = new HashMap<>();
        deptMapper.selectList(new QueryWrapper<CtDept>().eq("is_del", 0))
                .forEach(dept -> deptMap.put(dept.getId(), dept));
        Map<Long, Set<Long>> staffDeptChains = new HashMap<>();
        Set<Long> allDeptIds = new HashSet<>();
        for (CtStaff staff : staffs) {
            Set<Long> chain = new LinkedHashSet<>();
            Long current = staff.getDeptId();
            int guard = 0;
            while (current != null && guard++ < 50) {
                if (!chain.add(current)) break;
                allDeptIds.add(current);
                CtDept dept = deptMap.get(current);
                current = dept == null ? null : dept.getParentId();
            }
            staffDeptChains.put(staff.getId(), chain);
        }
        Map<Long, Set<Long>> deptRoleIds = new HashMap<>();
        if (!allDeptIds.isEmpty()) {
            deptRoleMapper.selectList(new QueryWrapper<CtDeptRole>()
                            .in("dept_id", allDeptIds).eq("status", 1).eq("is_del", 0))
                    .forEach(relation -> deptRoleIds.computeIfAbsent(relation.getDeptId(), key -> new HashSet<>())
                            .add(relation.getRoleId()));
        }
        Set<Long> candidateRoleIds = new HashSet<>();
        staffRoleIds.values().forEach(candidateRoleIds::addAll);
        deptRoleIds.values().forEach(candidateRoleIds::addAll);
        if (candidateRoleIds.isEmpty()) return Collections.emptyMap();
        List<CtRole> allRoles = roleMapper.selectList(new QueryWrapper<CtRole>()
                        .in("role_id", candidateRoleIds).eq("status", 1).eq("is_del", 0)
                        .orderByAsc("sort_no"))
                .stream().filter(role -> BizEnums.EnableStatus.ENABLED.matches(role.getStatus())).toList();
        Map<Long, CtRole> roleMap = new HashMap<>();
        allRoles.forEach(role -> roleMap.put(role.getId(), role));
        Map<Long, List<CtRole>> result = new HashMap<>();
        for (CtStaff staff : staffs) {
            Set<Long> roleIds = new LinkedHashSet<>(staffRoleIds.getOrDefault(staff.getId(), Collections.emptySet()));
            Set<Long> directDeptRoles = deptRoleIds.getOrDefault(staff.getDeptId(), Collections.emptySet());
            for (Long deptId : staffDeptChains.getOrDefault(staff.getId(), Collections.emptySet())) {
                for (Long roleId : deptRoleIds.getOrDefault(deptId, Collections.emptySet())) {
                    CtRole role = roleMap.get(roleId);
                    if (role == null) continue;
                    if (Objects.equals(role.getInheritDept(), 1) || directDeptRoles.contains(roleId)) {
                        roleIds.add(roleId);
                    }
                }
            }
            result.put(staff.getId(), allRoles.stream().filter(role -> roleIds.contains(role.getId())).toList());
        }
        return result;
    }

    /** 查询员工当前有效的页面动作权限集合，例如 /orders:view。未启用、离职、停用账号一律没有任何页面权限。 */
    public Set<String> permissions(Long staffId) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null || !BizEnums.StaffStatus.isEmployed(staff.getStatus())) return Collections.emptySet();
        List<CtRole> roles = effectiveRoles(staffId);
        if (roles.stream().anyMatch(role -> Constants.RoleCode.ADMIN.equals(role.getRoleCode()))) {
            return Set.of(WILDCARD + ":" + WILDCARD);
        }
        Set<Long> roleIds = roles.stream().map(CtRole::getId).collect(Collectors.toSet());
        Set<Long> deptIds = departmentChain(staff.getDeptId());

        // 主体条件先下推到 SQL：权限表只返回「能管到这个人」的记录，
        // 早期写法是把整张权限表拉回内存再逐条比对主体，鉴权在每次请求都会走，代价很高。
        QueryWrapper<CtPermission> permissionQuery = new QueryWrapper<CtPermission>()
                .eq("is_del", 0)
                .in("oper_state", List.of(0, 1));
        permissionQuery.and(subject -> {
            subject.eq("subject_type", 3).eq("subject_id", staff.getId());
            if (!roleIds.isEmpty()) {
                subject.or(role -> role.eq("subject_type", 1).in("subject_id", roleIds));
            }
            if (!deptIds.isEmpty()) {
                subject.or(dept -> dept.eq("subject_type", 2).in("subject_id", deptIds));
            }
        });
        List<CtPermission> permissions = permissionMapper.selectList(permissionQuery);
        if (permissions.isEmpty()) return Collections.emptySet();

        // 页面表也只取被权限引用到的那些，不再整表加载。
        Set<Long> pageIds = permissions.stream().map(CtPermission::getPageId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (pageIds.isEmpty()) return Collections.emptySet();
        Map<Long, CtPage> pageMap = pageMapper.selectList(new QueryWrapper<CtPage>()
                        .eq("status", 1).eq("is_del", 0).in("page_id", pageIds))
                .stream().collect(Collectors.toMap(CtPage::getId, page -> page, (left, right) -> left));

        Map<String, PermissionDecision> decisions = new HashMap<>();
        for (CtPermission permission : permissions) {
            if (!permissionActive(permission)) continue;
            int priority = subjectPriority(permission, staff, roleIds, deptIds);
            if (priority <= 0) continue;
            CtPage page = pageMap.get(permission.getPageId());
            if (page == null || !StringUtils.hasText(page.getRoutePath())) continue;
            String action = StringUtils.hasText(permission.getActionCode()) ? permission.getActionCode().trim() : Constants.PermissionAction.VIEW;
            String key = page.getRoutePath() + ":" + action;
            decisions.merge(key, new PermissionDecision(priority, Objects.equals(permission.getOperState(), 1)),
                    (left, right) -> right.priority() >= left.priority() ? right : left);
        }
        return decisions.entrySet().stream()
                .filter(entry -> entry.getValue().granted())
                .map(Map.Entry::getKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** 判断员工是否拥有指定页面动作权限；支持资源级和动作级通配。 */
    public boolean hasPermission(Long staffId, String resource, String action) {
        if (!StringUtils.hasText(resource) || !StringUtils.hasText(action)) return false;
        Set<String> granted = permissions(staffId);
        if (granted.contains(WILDCARD + Constants.Wildcard.COLON + WILDCARD)) return true;
        String normalizedResource = normalizeResource(resource);
        String baseResource = normalizedResource.contains("?") ? normalizedResource.substring(0, normalizedResource.indexOf('?')) : normalizedResource;
        return granted.contains(normalizedResource + ":" + action)
                || granted.contains(normalizedResource + Constants.Wildcard.COLON + WILDCARD)
                || granted.contains(baseResource + Constants.Wildcard.COLON + action)
                || granted.contains(baseResource + Constants.Wildcard.COLON + WILDCARD)
                || granted.contains(WILDCARD + Constants.Wildcard.COLON + action);
    }

    /** 计算员工可访问的部门范围与公司属性。 */
    public DataScope dataScope(Long staffId) {
        CtStaff staff = staffMapper.selectById(staffId);
        if (staff == null) return new DataScope(false, Collections.emptySet(), staffId, true, false, 0L);
        List<CtRole> roles = effectiveRoles(staffId);
        boolean crossCompany = roles.stream().anyMatch(role -> Objects.equals(role.getCrossCompany(), 1));
        Long homeCompanyId = resolveStaffCompany(staff);
        // 跨公司授权固定为「全公司」范围（授权校验保证 cross_company=1 只能搭配 data_scope=1）
        if (crossCompany) {
            return new DataScope(true, Collections.emptySet(), staffId, false, true, homeCompanyId);
        }
        if (roles.stream().anyMatch(role -> Objects.equals(role.getDataScope(), 1))) {
            return new DataScope(true, Collections.emptySet(), staffId, false, false, homeCompanyId);
        }
        if (roles.stream().anyMatch(role -> Objects.equals(role.getDataScope(), 2))) {
            return new DataScope(false, departmentSubtree(staff.getDeptId()), staffId, false, false, homeCompanyId);
        }
        if (roles.stream().anyMatch(role -> Objects.equals(role.getDataScope(), 3))) {
            Set<Long> ownDept = staff.getDeptId() == null ? Collections.emptySet() : Set.of(staff.getDeptId());
            return new DataScope(false, ownDept, staffId, true, false, homeCompanyId);
        }
        Set<Long> ownDept = staff.getDeptId() == null ? Collections.emptySet() : Set.of(staff.getDeptId());
        return new DataScope(false, ownDept, staffId, true, false, homeCompanyId);
    }

    /** 解析员工所属公司根部门ID（集团总部人员为 0）。 */
    public Long resolveStaffCompany(CtStaff staff) {
        if (staff == null || staff.getDeptId() == null) return 0L;
        Long current = staff.getDeptId();
        int guard = 0;
        while (current != null && current > 0 && guard++ < 30) {
            CtDept dept = deptMapper.selectById(current);
            if (dept == null) return 0L;
            if (Objects.equals(dept.getDeptType(), 2)) {
                // 公司根节点必须启用且未删除，否则视为未归属有效公司，避免前端携带失效公司ID。
                return Objects.equals(dept.getStatus(), 1) && Objects.equals(dept.getIsDel(), 0) ? dept.getId() : 0L;
            }
            if (dept.getCompanyId() != null && dept.getCompanyId() > 0) {
                CtDept company = deptMapper.selectById(dept.getCompanyId());
                if (company != null && Objects.equals(company.getDeptType(), 2)
                        && Objects.equals(company.getStatus(), 1) && Objects.equals(company.getIsDel(), 0)) {
                    return company.getId();
                }
            }
            current = dept.getParentId();
        }
        return 0L;
    }

    /** 判断员工是否可访问指定部门的数据。 */
    public boolean canAccessDept(Long staffId, Long deptId) {
        DataScope scope = dataScope(staffId);
        return scope.all() || deptId == null || scope.deptIds().contains(deptId);
    }

    /** 基于实体中的 companyId / deptId 字段进行详情和修改操作的兜底数据范围校验。 */
    public boolean canAccessEntity(Long staffId, Object entity) {
        if (entity == null) return false;
        // 基础资料/公共信息为全局共享数据，有对应页面/动作权限即可访问，不按部门范围拦截。
        if (SharedDataScope.isShared(entity.getClass())) return true;
        DataScope scope = dataScope(staffId);
        // 公司归属校验：优先使用当前请求公司上下文（已处理跨公司切换）
        if (entity instanceof com.chengtai.fashionmgmt.common.CompanyOwned owned) {
            Long filterCompanyId = CompanyContext.get() != null
                    ? CompanyContext.filterCompanyId()
                    : (scope.crossCompany() ? null : (scope.homeCompanyId() == null ? 0L : scope.homeCompanyId()));
            if (filterCompanyId != null) {
                Long entityCompanyId = owned.getCompanyId();
                if (entityCompanyId == null || !entityCompanyId.equals(filterCompanyId)) return false;
            }
        }
        // 无 company_id 的子表：按外键对应父单的公司归属校验
        if (companyChildScope.def(entity.getClass()) != null) {
            Long filterCompanyId = CompanyContext.get() != null
                    ? CompanyContext.filterCompanyId()
                    : (scope.crossCompany() ? null : (scope.homeCompanyId() == null ? 0L : scope.homeCompanyId()));
            if (!companyChildScope.parentInCompany(entity, filterCompanyId)) return false;
        }
        if (scope.all()) return true;
        Long deptId = readLongProperty(entity, "getDeptId");
        if (deptId != null && !scope.deptIds().contains(deptId)) return false;
        if (!scope.ownOnly()) return true;
        Long ownerId = firstNonNull(readLongProperty(entity, "getCreatedBy"),
                readLongProperty(entity, "getStaffId"),
                readLongProperty(entity, "getSalesmanId"),
                readLongProperty(entity, "getOperatorId"),
                readLongProperty(entity, "getUploaderId"));
        if (ownerId == null && "CtStaff".equals(entity.getClass().getSimpleName())) {
            ownerId = readLongProperty(entity, "getId");
        }
        return ownerId == null || Objects.equals(ownerId, staffId);
    }

    private int subjectPriority(CtPermission permission, CtStaff staff, Set<Long> roleIds, Set<Long> deptIds) {
        if (Objects.equals(permission.getSubjectType(), 3) && Objects.equals(permission.getSubjectId(), staff.getId())) return 3;
        if (Objects.equals(permission.getSubjectType(), 2) && deptIds.contains(permission.getSubjectId())) return 2;
        if (Objects.equals(permission.getSubjectType(), 1) && roleIds.contains(permission.getSubjectId())) return 1;
        return 0;
    }

    private boolean permissionActive(CtPermission permission) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime effective = parseTime(permission.getEffTime());
        LocalDateTime expires = parseTime(permission.getExpireTime());
        return (effective == null || !effective.isAfter(now)) && (expires == null || expires.isAfter(now));
    }

    private LocalDateTime parseTime(String value) {
        if (!StringUtils.hasText(value)) return null;
        try {
            return LocalDateTime.parse(value.trim().replace(' ', 'T'));
        } catch (Exception ignored) {
            return null;
        }
    }

    private Set<Long> departmentChain(Long deptId) {
        Set<Long> ids = new LinkedHashSet<>();
        Long current = deptId;
        int guard = 0;
        while (current != null && guard++ < 50) {
            if (!ids.add(current)) break;
            CtDept dept = deptMapper.selectOne(new QueryWrapper<CtDept>()
                    .eq("dept_id", current).eq("is_del", 0).last("LIMIT 1"));
            current = dept == null ? null : dept.getParentId();
        }
        return ids;
    }

    private Set<Long> departmentSubtree(Long deptId) {
        if (deptId == null) return Collections.emptySet();
        Set<Long> ids = new LinkedHashSet<>();
        ids.add(deptId);
        boolean changed = true;
        int guard = 0;
        while (changed && guard++ < 50) {
            changed = false;
            List<CtDept> depts = deptMapper.selectList(new QueryWrapper<CtDept>()
                    .in("parent_id", new ArrayList<>(ids)).eq("is_del", 0));
            for (CtDept dept : depts) {
                if (ids.add(dept.getId())) changed = true;
            }
        }
        return ids;
    }

    private Long directDeptRoleId(Long deptId, Long roleId) {
        if (deptId == null || roleId == null) return null;
        CtDeptRole relation = deptRoleMapper.selectOne(new QueryWrapper<CtDeptRole>()
                .eq("dept_id", deptId).eq("role_id", roleId).eq("status", 1).eq("is_del", 0).last("LIMIT 1"));
        return relation == null ? null : roleId;
    }

    private Long readLongProperty(Object entity, String methodName) {
        try {
            Method method = entity.getClass().getMethod(methodName);
            Object value = method.invoke(entity);
            return value instanceof Number number ? number.longValue() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private Long firstNonNull(Long... values) {
        for (Long value : values) if (value != null) return value;
        return null;
    }

    private String normalizeResource(String resource) {
        String value = resource.trim();
        return value.startsWith("/") ? value : "/" + value;
    }

    private record PermissionDecision(int priority, boolean granted) {}

    /** 数据范围快照：all=全公司授权范围（含跨公司）；crossCompany=跨公司权限；homeCompanyId=所属公司ID。 */
    public record DataScope(boolean all, Set<Long> deptIds, Long staffId, boolean ownOnly,
                            boolean crossCompany, Long homeCompanyId) {
        public DataScope {
            deptIds = deptIds == null ? Collections.emptySet() : Collections.unmodifiableSet(new HashSet<>(deptIds));
        }
    }
}
