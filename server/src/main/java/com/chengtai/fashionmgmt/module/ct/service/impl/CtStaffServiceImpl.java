package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.ForbiddenException;
import com.chengtai.fashionmgmt.common.enums.BizEnums;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaffRole;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPermissionMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtStaffService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** 人员管理服务实现，通过 Mapper 操作 t_ct_staff。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CtStaffServiceImpl extends AbstractBaseService<CtStaffMapper, CtStaff> implements CtStaffService {
    /** 15 位或 18 位身份证号（18 位末位可为 X）。 */
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
            "^(?:[1-9]\\d{5}(?:18|19|20)\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]|\\d{15})$");
    /** 工资构成：底薪+绩效。 */
    private static final int SALARY_TYPE_BASE = 1;
    /** 工资构成：计件工。 */
    private static final int SALARY_TYPE_PIECE = 2;
    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = createPinyinFormat();

    private final CtStaffDeptMapper staffDeptMapper;
    private final CtStaffRoleMapper staffRoleMapper;
    private final CtRoleMapper roleMapper;
    private final CtPermissionMapper permissionMapper;
    private final CtDeptMapper deptMapper;

    @Override
    public List<CtStaff> listLookupOptions() {
        // 业务下拉可选员工统一为试用(1) + 在职(2)，离职、停用员工不参与业务选择。
        QueryWrapper<CtStaff> query = new QueryWrapper<>();
        query.in("status", BizEnums.StaffStatus.PROBATION.getCode(), BizEnums.StaffStatus.ACTIVE.getCode())
                .eq("is_del", 0).orderByAsc("staff_code", "staff_id");
        List<CtStaff> staffs = list(query);
        Long filterCompanyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        if (filterCompanyId == null) return staffs;
        List<CtDept> depts = deptMapper.selectList(new QueryWrapper<CtDept>().eq("is_del", 0));
        Map<Long, Long> deptCompanyMap = new HashMap<>();
        for (CtDept dept : depts) deptCompanyMap.put(dept.getId(), dept.getCompanyId());
        return staffs.stream()
                .filter(staff -> filterCompanyId.equals(deptCompanyMap.get(staff.getDeptId())))
                .toList();
    }

    @Override
    public IPage<CtStaff> pageStaffs(long current, long size, String keyword, String keywordColumn, Integer status) {
        QueryWrapper<CtStaff> query = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) query.like(keywordColumn, keyword.trim());
        if (status != null) query.eq("status", status);
        if (dataScopeService != null) dataScopeService.apply(query, CtStaff.class);
        query.orderByDesc("created_at");
        IPage<CtStaff> result = page(new Page<>(current, size), query);
        if (companyService != null) companyService.fillCompanyNames(result.getRecords());
        return result;
    }

    @Override
    public List<CtStaff> listLookupOptionsByRole(String roleCode) {
        if (!StringUtils.hasText(roleCode)) return List.of();
        CtRole role = roleMapper.selectOne(new QueryWrapper<CtRole>()
                .eq("role_code", roleCode.trim())
                .eq("status", 1)
                .eq("is_del", 0)
                .last("limit 1"));
        if (role == null) return List.of();
        List<CtStaffRole> relations = staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>()
                .eq("role_id", role.getId())
                .eq("status", 1)
                .eq("is_del", 0));
        if (relations.isEmpty()) return List.of();
        Set<Long> staffIds = relations.stream().map(CtStaffRole::getStaffId)
                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        if (staffIds.isEmpty()) return List.of();
        return listLookupOptions().stream().filter(staff -> staffIds.contains(staff.getId())).toList();
    }

    /**
     * 新增员工：补全默认登录名（姓名拼音）、入职日期（当天），并校验身份证号、登录名唯一和工资构成。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean create(CtStaff entity) {
        if (entity == null) return false;
        normalizeAndValidate(entity, null);
        // 入职日期默认创建当天且不可手工修改
        entity.setHireDate(LocalDate.now().toString());
        boolean success = super.create(entity);
        if (success) {
            syncRelations(entity);
            if (BizEnums.StaffStatus.UNENABLED.matches(entity.getStatus())) {
                disableAuthorizationRelations(entity.getId());
            } else if (isInactiveStatus(entity.getStatus())) {
                disableRelations(entity.getId());
            }
        }
        log.info("[STAFF][CREATE][OUT] staffId={} staffName={} loginName={} salaryType={} salary={} hireDate={}",
                entity.getId(), entity.getStaffName(), entity.getLoginName(), entity.getSalaryType(),
                entity.getSalary(), entity.getHireDate());
        return success;
    }

    /**
     * 更新员工：保留原入职日期，校验字段；状态变为离职或停用时同步冻结权限关系。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(CtStaff entity) {
        if (entity == null || entity.getId() == null) return false;
        CtStaff existing = getById(entity.getId());
        if (existing == null) return false;
        normalizeAndValidate(entity, existing);
        // 入职日期只读，编辑时始终保留原值
        entity.setHireDate(StringUtils.hasText(existing.getHireDate())
                ? existing.getHireDate() : LocalDate.now().toString());
        boolean success = super.update(entity);
        if (!success) return false;
        // 编辑页面直接维护员工部门关系；清空全部部门时同步清空主表默认部门。
        if (entity.getDeptIds() != null && entity.getDeptIds().isEmpty()) {
            baseMapper.update(null, new UpdateWrapper<CtStaff>()
                    .eq("staff_id", entity.getId())
                    .set("dept_id", null));
        }
        syncRelations(entity);
        // updateById 会忽略 null 字段，工资构成切到计件工时需要显式清空工资
        if (Integer.valueOf(SALARY_TYPE_PIECE).equals(entity.getSalaryType()) && entity.getSalary() == null) {
            baseMapper.update(null, new UpdateWrapper<CtStaff>()
                    .eq("staff_id", entity.getId())
                    .set("salary", null));
        }
        Integer status = entity.getStatus() == null ? existing.getStatus() : entity.getStatus();
        if (BizEnums.StaffStatus.UNENABLED.matches(status)) {
            // 未启用账号保留部门预绑定，但禁止保留/新增任何角色和直授权限，待管理员将状态改为试用/在职后再授权。
            disableAuthorizationRelations(entity.getId());
        } else if (isInactiveStatus(status)) {
            disableRelations(entity.getId());
        }
        log.info("[STAFF][UPDATE][OUT] staffId={} status={} loginName={} salaryType={} salary={}",
                entity.getId(), status, entity.getLoginName(), entity.getSalaryType(), entity.getSalary());
        return true;
    }

    /**
     * 删除员工；同时删除其人员部门关系和人员角色关系，避免关系列表残留孤立数据。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        if (id == null) return false;
        staffDeptMapper.delete(new QueryWrapper<CtStaffDept>().eq("staff_id", id));
        staffRoleMapper.delete(new QueryWrapper<CtStaffRole>().eq("staff_id", id));
        return super.delete(id);
    }

    /** 姓名转小写全拼，供新增员工时登录名默认值使用。 */
    @Override
    public String previewPinyin(String name) {
        if (!StringUtils.hasText(name)) return "";
        return pinyinOf(name.trim());
    }

    /**
     * 办理离职：状态改为离职、离职日期默认当天，并冻结部门关系、角色关系和员工直授权限。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CtStaff resign(Long id) {
        CtStaff staff = id == null ? null : getById(id);
        if (staff == null) throw new BusinessValidationException("员工不存在");
        if (dataScopeService != null && !dataScopeService.canAccess(staff)) {
            throw new ForbiddenException("无权操作该员工");
        }
        if (BizEnums.StaffStatus.RESIGNED.matches(staff.getStatus())) {
            throw new BusinessValidationException("该员工已是离职状态，无需重复操作");
        }
        CtStaff update = new CtStaff();
        update.setId(id);
        update.setStatus(BizEnums.StaffStatus.RESIGNED.getCode());
        update.setLeaveDate(LocalDate.now().toString());
        super.update(update);
        disableRelations(id);
        log.info("[STAFF][RESIGN][OUT] staffId={} staffCode={} staffName={} leaveDate={}",
                id, staff.getStaffCode(), staff.getStaffName(), update.getLeaveDate());
        return getById(id);
    }

    /**
     * 启动未启用账号：仅未启用状态可启动，启动后状态变为试用。
     * 角色和部门权限仍需管理员继续授权，未授权时登录后无法查看任何页面。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CtStaff activate(Long id) {
        CtStaff staff = id == null ? null : getById(id);
        if (staff == null) throw new BusinessValidationException("员工不存在");
        if (dataScopeService != null && !dataScopeService.canAccess(staff)) {
            throw new ForbiddenException("无权操作该员工");
        }
        if (!BizEnums.StaffStatus.UNENABLED.matches(staff.getStatus())) {
            throw new BusinessValidationException("仅未启用状态的员工可以启动");
        }
        CtStaff update = new CtStaff();
        update.setId(id);
        update.setStatus(BizEnums.StaffStatus.PROBATION.getCode());
        super.update(update);
        log.info("[STAFF][ACTIVATE][OUT] staffId={} staffCode={} staffName={} status={}",
                id, staff.getStaffCode(), staff.getStaffName(), update.getStatus());
        return getById(id);
    }

    /** 统一处理员工字段默认值、格式校验、登录名唯一性和工资字段联动。 */
    private void normalizeAndValidate(CtStaff entity, CtStaff existing) {
        String staffName = StringUtils.hasText(entity.getStaffName())
                ? entity.getStaffName().trim()
                : (existing == null ? null : existing.getStaffName());
        if (!StringUtils.hasText(staffName)) {
            throw new BusinessValidationException("员工姓名不能为空");
        }
        entity.setStaffName(staffName);

        // 登录名留空时默认取姓名拼音；编辑且未传登录名时保留原登录名
        String loginName = StringUtils.hasText(entity.getLoginName()) ? entity.getLoginName().trim() : null;
        if (!StringUtils.hasText(loginName)) {
            loginName = existing != null && StringUtils.hasText(existing.getLoginName())
                    ? existing.getLoginName() : pinyinOf(staffName);
        }
        if (!StringUtils.hasText(loginName)) {
            throw new BusinessValidationException("登录名不能为空，请手工填写");
        }
        if (loginName.length() > 50) {
            throw new BusinessValidationException("登录名不能超过50个字符");
        }
        QueryWrapper<CtStaff> duplicateQuery = new QueryWrapper<CtStaff>().eq("login_name", loginName);
        if (existing != null && existing.getId() != null) {
            duplicateQuery.ne("staff_id", existing.getId());
        }
        if (baseMapper.selectCount(duplicateQuery) > 0) {
            throw new BusinessValidationException("登录名已存在，请更换其他登录名");
        }
        entity.setLoginName(loginName);

        // 身份证号：非空时校验 15/18 位格式
        if (StringUtils.hasText(entity.getIdCard())) {
            String idCard = entity.getIdCard().trim().toUpperCase(Locale.ROOT);
            if (!ID_CARD_PATTERN.matcher(idCard).matches()) {
                throw new BusinessValidationException("身份证号格式不正确，应为15位或18位身份证号");
            }
            entity.setIdCard(idCard);
        }

        // 工资构成与工资联动：仅底薪+绩效允许填写工资
        if (entity.getSalaryType() == null) {
            entity.setSalaryType(existing != null && existing.getSalaryType() != null
                    ? existing.getSalaryType() : SALARY_TYPE_BASE);
        }
        if (entity.getSalaryType() != SALARY_TYPE_BASE && entity.getSalaryType() != SALARY_TYPE_PIECE) {
            throw new BusinessValidationException("工资构成不正确，可选：底薪+绩效、计件工");
        }
        if (entity.getSalaryType() == SALARY_TYPE_PIECE) {
            entity.setSalary(null);
        } else if (entity.getSalary() != null) {
            if (entity.getSalary().signum() < 0) {
                throw new BusinessValidationException("工资不能小于0");
            }
            entity.setSalary(entity.getSalary().setScale(2, RoundingMode.HALF_UP));
        }

        // 状态与离职日期联动：离职状态且未填离职日期时默认当天
        Integer status = entity.getStatus() == null
                ? (existing == null ? 1 : existing.getStatus()) : entity.getStatus();
        if (entity.getStatus() == null) entity.setStatus(status);
        if (Integer.valueOf(3).equals(status) && !StringUtils.hasText(entity.getLeaveDate())) {
            entity.setLeaveDate(LocalDate.now().toString());
        }

        // 编辑页提交的多部门以第一个选中部门作为 t_ct_staff.dept_id 主部门。
        if (entity.getDeptIds() != null) {
            List<Long> deptIds = normalizeIds(entity.getDeptIds());
            entity.setDeptIds(deptIds);
            if (!deptIds.isEmpty()) entity.setDeptId(deptIds.get(0));
        }
        // 角色授权只允许管理员在员工编辑页操作，非管理员即使绕过前端传参也直接拒绝。
        if (entity.getRoleIds() != null) {
            if (!isCurrentUserAdmin()) {
                throw new ForbiddenException("只有管理员可以授权角色");
            }
            entity.setRoleIds(normalizeIds(entity.getRoleIds()));
        }
        // 未启用状态不能新增角色授权；需先改为试用/在职，再绑定部门和角色。
        if (BizEnums.StaffStatus.UNENABLED.matches(status)
                && entity.getRoleIds() != null && !entity.getRoleIds().isEmpty()) {
            boolean wasEmployed = existing != null && BizEnums.StaffStatus.isEmployed(existing.getStatus());
            if (!wasEmployed) {
                throw new BusinessValidationException("未启用状态不能授权角色，请先将员工状态改为试用或在职，再绑定部门和角色");
            }
        }
    }

    /** 对 ID 集合去空、去重并保持页面选择顺序。 */
    private List<Long> normalizeIds(List<Long> ids) {
        Set<Long> result = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null && id > 0) result.add(id);
        }
        return List.copyOf(result);
    }

    /** 当前登录员工是否拥有系统管理员角色（t_ct_role.role_code = ADMIN）。 */
    private boolean isCurrentUserAdmin() {
        LoginUserContext.LoginUser current = LoginUserContext.get();
        if (current == null || current.id() == null) return false;
        List<CtStaffRole> currentRoles = staffRoleMapper.selectList(new QueryWrapper<CtStaffRole>()
                .eq("staff_id", current.id())
                .eq("status", 1)
                .eq("is_del", 0));
        if (currentRoles.isEmpty()) return false;
        List<Long> roleIds = currentRoles.stream().map(CtStaffRole::getRoleId)
                .filter(Objects::nonNull).distinct().toList();
        if (roleIds.isEmpty()) return false;
        return roleMapper.selectCount(new QueryWrapper<CtRole>()
                .in("role_id", roleIds)
                .eq("role_code", "ADMIN")) > 0;
    }

    /** 同步员工编辑页提交的部门关系和角色关系。 */
    private void syncRelations(CtStaff entity) {
        if (entity.getId() == null) return;
        if (entity.getDeptIds() != null) {
            syncDepartments(entity.getId(), entity.getDeptIds(), entity.getDeptId());
        }
        if (entity.getRoleIds() != null) {
            syncRoles(entity.getId(), entity.getRoleIds());
        }
    }

    /** 维护 t_ct_staff_dept：新增勾选部门，恢复已停用关系，未勾选的现有关系置停用。 */
    private void syncDepartments(Long staffId, List<Long> deptIds, Long primaryDeptId) {
        Set<Long> selected = new LinkedHashSet<>(deptIds);
        List<CtStaffDept> existingList = staffDeptMapper.selectList(
                new QueryWrapper<CtStaffDept>().eq("staff_id", staffId));
        Map<Long, CtStaffDept> existingByDept = new HashMap<>();
        for (CtStaffDept item : existingList) {
            existingByDept.putIfAbsent(item.getDeptId(), item);
        }
        for (CtStaffDept item : existingList) {
            boolean active = selected.contains(item.getDeptId());
            int status = active ? 1 : 0;
            int primary = active && Objects.equals(item.getDeptId(), primaryDeptId) ? 1 : 0;
            if (!Objects.equals(item.getStatus(), status) || !Objects.equals(item.getIsPrimary(), primary)) {
                staffDeptMapper.update(null, new UpdateWrapper<CtStaffDept>()
                        .eq("staff_dept_id", item.getId())
                        .set("status", status)
                        .set("is_primary", primary));
            }
        }
        for (Long deptId : selected) {
            if (existingByDept.containsKey(deptId)) continue;
            CtStaffDept relation = new CtStaffDept();
            relation.setStaffId(staffId);
            relation.setDeptId(deptId);
            relation.setIsPrimary(Objects.equals(deptId, primaryDeptId) ? 1 : 0);
            relation.setJoinDate(LocalDate.now().toString());
            relation.setStatus(1);
            relation.setRemark("员工编辑维护");
            staffDeptMapper.insert(relation);
        }
    }

    /** 维护 t_ct_staff_role：新增勾选角色，恢复已停用关系，未勾选的现有关系置停用。 */
    private void syncRoles(Long staffId, List<Long> roleIds) {
        Set<Long> selected = new LinkedHashSet<>(roleIds);
        List<CtStaffRole> existingList = staffRoleMapper.selectList(
                new QueryWrapper<CtStaffRole>().eq("staff_id", staffId));
        Map<Long, CtStaffRole> existingByRole = new HashMap<>();
        for (CtStaffRole item : existingList) {
            existingByRole.putIfAbsent(item.getRoleId(), item);
        }
        for (CtStaffRole item : existingList) {
            int status = selected.contains(item.getRoleId()) ? 1 : 0;
            if (!Objects.equals(item.getStatus(), status)) {
                staffRoleMapper.update(null, new UpdateWrapper<CtStaffRole>()
                        .eq("staff_role_id", item.getId())
                        .set("status", status));
            }
        }
        for (Long roleId : selected) {
            if (existingByRole.containsKey(roleId)) continue;
            CtStaffRole relation = new CtStaffRole();
            relation.setStaffId(staffId);
            relation.setRoleId(roleId);
            relation.setGrantType(1);
            relation.setStatus(1);
            relation.setRemark("员工编辑授权");
            staffRoleMapper.insert(relation);
        }
    }

    /** 把姓名转为小写全拼：汉字取无声调全拼，字母数字保留小写，其余符号忽略。 */
    private String pinyinOf(String name) {
        StringBuilder builder = new StringBuilder();
        for (char ch : name.toCharArray()) {
            if (Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN) {
                try {
                    String[] pinyins = PinyinHelper.toHanyuPinyinStringArray(ch, PINYIN_FORMAT);
                    if (pinyins != null && pinyins.length > 0) {
                        builder.append(pinyins[0]);
                    }
                } catch (BadHanyuPinyinOutputFormatCombination ignored) {
                    // 格式固定正确，忽略异常
                }
            } else if (Character.isLetterOrDigit(ch)) {
                builder.append(Character.toLowerCase(ch));
            }
        }
        return builder.toString().toLowerCase(Locale.ROOT);
    }

    private static HanyuPinyinOutputFormat createPinyinFormat() {
        HanyuPinyinOutputFormat format = new HanyuPinyinOutputFormat();
        format.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        format.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        format.setVCharType(HanyuPinyinVCharType.WITH_V);
        return format;
    }

    /** 员工状态 0 未启用、3 离职、4 停用视为不再生效。 */
    private boolean isInactiveStatus(Integer status) {
        return BizEnums.StaffStatus.UNENABLED.matches(status)
                || BizEnums.StaffStatus.RESIGNED.matches(status)
                || BizEnums.StaffStatus.DISABLED.matches(status);
    }

    /**
     * 冻结员工一切权限关系：部门关系、角色关系置为停用，员工直授权限置为拒绝。
     */
    private void disableRelations(Long staffId) {
        staffDeptMapper.update(null, new UpdateWrapper<CtStaffDept>()
                .eq("staff_id", staffId)
                .set("status", 0));
        disableAuthorizationRelations(staffId);
    }

    /** 未启用账号只冻结角色和直授权限，保留人员管理预先绑定的部门关系。 */
    private void disableAuthorizationRelations(Long staffId) {
        staffRoleMapper.update(null, new UpdateWrapper<CtStaffRole>()
                .eq("staff_id", staffId)
                .set("status", 0));
        permissionMapper.update(null, new UpdateWrapper<CtPermission>()
                .eq("subject_type", 3)
                .eq("subject_id", staffId)
                .eq("is_del", 0)
                .set("oper_state", 0));
    }
}
