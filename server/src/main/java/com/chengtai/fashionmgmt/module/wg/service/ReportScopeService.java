package com.chengtai.fashionmgmt.module.wg.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 报工与工资单的数据范围解析。
 * <p>
 * 三条规则：
 * 1）生产部位置不写死：从字典 SYS_CONFIG / WAGE_PROD_DEPT 读取部门编码，读不到退化为名称「生产部」；
 * 2）小组不写死：以部门 parent_id 递归收全部子部门，以后新建小组自动纳入；
 * 3）角色按 t_ct_dept.leader_staff_id 判定——生产部负责人管全厂，小组负责人管本组及下级，其余为普通工人。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportScopeService {

    /** 生产部配置的字典键。 */
    private static final String CONFIG_TYPE = "SYS_CONFIG";
    private static final String CONFIG_PROD_DEPT = "WAGE_PROD_DEPT";
    private static final String DEFAULT_PROD_DEPT_CODE = "D1";
    private static final String FALLBACK_PROD_DEPT_NAME = "生产部";

    private final CtStaffMapper staffMapper;
    private final CtDeptMapper deptMapper;
    private final SysCommonMapper commonMapper;
    private final AuthorizationService authorizationService;

    /** 报工角色。 */
    public enum Role {
        /** 生产部负责人：看全部。 */
        PROD,
        /** 小组负责人（组长）：看本组及下级。 */
        LEADER,
        /** 普通工人：只看自己。 */
        WORKER
    }

    /**
     * 当前登录人的报工身份快照。
     *
     * @param staffId   员工ID
     * @param staffName 姓名
     * @param staffCode 工号
     * @param deptId    所属部门（即组别）
     * @param deptName  组别名称
     * @param role      角色
     * @param deptIds   部门可见集合（PROD 为生产部全树，LEADER 为本组全树，WORKER 为本部门）
     */
    public record Scope(Long staffId, String staffName, String staffCode, Long deptId, String deptName,
                        Role role, Set<Long> deptIds) {

        /** 是否具备确认/退回权限。 */
        public boolean canAudit() {
            return role == Role.PROD || role == Role.LEADER;
        }
    }

    /** 读取当前登录人的报工身份；未登录或找不到员工时抛业务异常。 */
    public Scope current() {
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null || user.id() == null) {
            throw new BusinessValidationException("登录状态已失效，请重新登录");
        }
        CtStaff staff = staffMapper.selectById(user.id());
        if (staff == null) {
            throw new BusinessValidationException("当前账号未关联员工档案，请联系管理员");
        }
        Long prodDeptId = prodDeptId();
        Long deptId = staff.getDeptId();
        Role role;
        Set<Long> deptIds;
        // 生产部负责人只认「生产部 leader_staff_id」本人：普通工人也可能直接挂在生产部下，
        // 若按「部门等于生产部」判定，会把工人误判成可确认、可看全厂的责任人。
        // 管理层（角色数据范围为「全部」）与生产部负责人同等看全厂：总经理、老板、系统管理员
        // 平时并不挂在生产部，如果只看自己会查不到任何报工。
        boolean allData = authorizationService.dataScope(staff.getId()).all();
        if (allData || Objects.equals(leaderOf(prodDeptId), staff.getId())) {
            role = Role.PROD;
            deptIds = deptSubtree(prodDeptId);
        } else if (isLeaderOfOwnTree(staff)) {
            role = Role.LEADER;
            deptIds = deptSubtree(deptId);
        } else {
            role = Role.WORKER;
            deptIds = deptId == null ? Set.of() : deptSubtree(deptId);
        }
        CtDept dept = deptId == null ? null : deptMapper.selectById(deptId);
        log.info("[WG_SCOPE] staffId={} deptId={} role={} deptCount={}",
                staff.getId(), deptId, role, deptIds.size());
        return new Scope(staff.getId(), staff.getStaffName(), staff.getStaffCode(), deptId,
                dept == null ? null : dept.getDeptName(), role, deptIds);
    }

    /** 生产部部门ID：先查字典配置的部门编码，再退化为名称匹配。 */
    public Long prodDeptId() {
        String code = configValue(CONFIG_PROD_DEPT, DEFAULT_PROD_DEPT_CODE);
        Long companyId = CompanyContext.available() ? CompanyContext.filterCompanyId() : null;
        CtDept dept = null;
        if (companyId != null && companyId > 0) {
            // 多公司：先按当前所选公司内查找配置编码的生产部，再按「生产部」名称兜底
            dept = findDeptByCode(code, companyId);
            if (dept == null) {
                dept = findDeptByName(FALLBACK_PROD_DEPT_NAME, companyId);
            }
            if (dept == null) {
                throw new BusinessValidationException("当前公司未找到生产部，请先在部门管理中配置（编码 "
                        + code + " 或名称「" + FALLBACK_PROD_DEPT_NAME + "」）");
            }
            return dept.getId();
        }
        dept = findDeptByCode(code, null);
        if (dept == null) {
            dept = findDeptByName(FALLBACK_PROD_DEPT_NAME, null);
        }
        if (dept == null) {
            throw new BusinessValidationException("未找到生产部，请检查部门配置（字典 SYS_CONFIG / WAGE_PROD_DEPT）");
        }
        return dept.getId();
    }

    /** 生产部下的全部小组（含生产部本身），供领取计划、生成工资单复用。 */
    public Set<Long> prodDeptSubtree() {
        return deptSubtree(prodDeptId());
    }

    /** 部门及其全部下级部门。 */
    public Set<Long> deptSubtree(Long deptId) {
        if (deptId == null) {
            return Set.of();
        }
        Set<Long> ids = new LinkedHashSet<>();
        ids.add(deptId);
        boolean changed = true;
        int guard = 0;
        while (changed && guard++ < 20) {
            changed = false;
            List<CtDept> children = deptMapper.selectList(new QueryWrapper<CtDept>()
                    .in("parent_id", new ArrayList<>(ids))
                    .eq("is_del", 0));
            for (CtDept child : children) {
                if (ids.add(child.getId())) {
                    changed = true;
                }
            }
        }
        return ids;
    }

    /** 部门负责人ID，供报工落 leader_id 使用。 */
    public Long leaderOfDept(Long deptId) {
        return leaderOf(deptId);
    }

    /** 校验某条报工/某笔业务是否落在当前人的可见范围内。 */
    public boolean inScope(Scope scope, Long deptId) {
        if (scope == null) {
            return false;
        }
        if (scope.role() == Role.PROD) {
            return true;
        }
        return deptId != null && scope.deptIds().contains(deptId);
    }

    /** 读取字典配置值，读不到返回默认值。 */
    public String configValue(String dictCode, String defaultValue) {
        SysCommon row = commonMapper.selectOne(new QueryWrapper<SysCommon>()
                .eq("dict_type", CONFIG_TYPE)
                .eq("dict_code", dictCode)
                .eq("status", 1)
                .eq("is_del", 0)
                .last("LIMIT 1"));
        if (row == null || !StringUtils.hasText(row.getExtValue())) {
            return defaultValue;
        }
        return row.getExtValue().trim();
    }

    /** 本人是否为「本人部门或其任一上级部门」的负责人。 */
    private boolean isLeaderOfOwnTree(CtStaff staff) {
        Long deptId = staff.getDeptId();
        if (deptId == null) {
            return false;
        }
        for (Long id : deptSubtree(deptId)) {
            if (Objects.equals(leaderOf(id), staff.getId())) {
                return true;
            }
        }
        return false;
    }

    private Long leaderOf(Long deptId) {
        if (deptId == null) {
            return null;
        }
        CtDept dept = deptMapper.selectById(deptId);
        return dept == null ? null : dept.getLeaderStaffId();
    }

    private CtDept findDeptByCode(String code, Long companyId) {
        if (!StringUtils.hasText(code)) {
            return null;
        }
        QueryWrapper<CtDept> query = new QueryWrapper<CtDept>()
                .eq("dept_code", code.trim())
                .eq("is_del", 0);
        if (companyId != null) {
            query.eq("company_id", companyId);
        }
        return deptMapper.selectOne(query.last("LIMIT 1"));
    }

    private CtDept findDeptByName(String name, Long companyId) {
        QueryWrapper<CtDept> query = new QueryWrapper<CtDept>()
                .eq("dept_name", name)
                .eq("is_del", 0);
        if (companyId != null) {
            query.eq("company_id", companyId);
        }
        return deptMapper.selectOne(query.last("LIMIT 1"));
    }
}