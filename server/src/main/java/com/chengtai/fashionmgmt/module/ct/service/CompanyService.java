package com.chengtai.fashionmgmt.module.ct.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.common.CompanyOwned;
import com.chengtai.fashionmgmt.module.ct.entity.CtDept;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtDeptMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 公司（部门树中的公司根节点，dept_type=2）基础能力：
 * 公司列表、员工所属公司解析、公司名称回填与合法性校验。
 */
@Service
@RequiredArgsConstructor
public class CompanyService {
    public static final int TYPE_GROUP = 1;
    public static final int TYPE_COMPANY = 2;
    public static final int TYPE_DEPT = 3;
    public static final int TYPE_TEAM = 4;

    private final CtDeptMapper deptMapper;

    /** 启用的公司列表（公司根部门），按排序号、ID升序。 */
    public List<CtDept> listCompanies() {
        return deptMapper.selectList(new QueryWrapper<CtDept>()
                .eq("dept_type", TYPE_COMPANY)
                .eq("status", 1)
                .eq("is_del", 0)
                .orderByAsc("sort_no", "dept_id"));
    }

    /** 公司ID -> 公司名称字典。 */
    public Map<Long, String> companyNameMap() {
        Map<Long, String> map = new LinkedHashMap<>();
        for (CtDept company : listCompanies()) {
            map.put(company.getId(), company.getDeptName());
        }
        return map;
    }

    public String companyName(Long companyId) {
        if (companyId == null || companyId <= 0) return null;
        CtDept dept = deptMapper.selectById(companyId);
        if (dept == null || !Integer.valueOf(TYPE_COMPANY).equals(dept.getDeptType()) || !Integer.valueOf(0).equals(dept.getIsDel())) {
            return null;
        }
        return dept.getDeptName();
    }

    /** 公司是否有效（存在、启用、未删除、类型为公司根）。 */
    public boolean isValidCompany(Long companyId) {
        return findValidCompany(companyId) != null;
    }

    public CtDept findValidCompany(Long companyId) {
        if (companyId == null || companyId <= 0) return null;
        CtDept dept = deptMapper.selectById(companyId);
        if (dept == null || !Integer.valueOf(TYPE_COMPANY).equals(dept.getDeptType())
                || !Integer.valueOf(0).equals(dept.getIsDel()) || !Integer.valueOf(1).equals(dept.getStatus())) {
            return null;
        }
        return dept;
    }

    public CtDept requireCompany(Long companyId) {
        CtDept company = findValidCompany(companyId);
        if (company == null) {
            throw new BusinessValidationException("所选公司不存在或已停用");
        }
        return company;
    }

    /** 解析员工所属公司：从主部门沿父级向上找到的第一个公司根节点。 */
    public Long resolveStaffCompany(CtStaff staff) {
        if (staff == null) return 0L;
        return resolveDeptCompany(staff.getDeptId());
    }

    /** 解析部门所属公司：优先取部门上的 company_id，其次沿父级查找公司根节点。 */
    public Long resolveDeptCompany(Long deptId) {
        if (deptId == null) return 0L;
        Long current = deptId;
        int guard = 0;
        while (current != null && current > 0 && guard++ < 30) {
            CtDept dept = deptMapper.selectById(current);
            if (dept == null) return 0L;
            if (Integer.valueOf(TYPE_COMPANY).equals(dept.getDeptType())) return dept.getId();
            if (dept.getCompanyId() != null && dept.getCompanyId() > 0) return dept.getCompanyId();
            current = dept.getParentId();
        }
        return 0L;
    }

    /** 按 parent_id 逐层解析部门树中某节点的全部下级部门ID（含自身），不依赖 dept_path。 */
    public List<Long> deptSubtreeIds(Long deptId) {
        if (deptId == null) return Collections.emptyList();
        java.util.Set<Long> ids = new java.util.LinkedHashSet<>();
        ids.add(deptId);
        boolean changed = true;
        int guard = 0;
        while (changed && guard++ < 50) {
            changed = false;
            List<CtDept> children = deptMapper.selectList(new QueryWrapper<CtDept>()
                    .in("parent_id", new ArrayList<>(ids))
                    .eq("is_del", 0));
            for (CtDept dept : children) {
                if (ids.add(dept.getId())) changed = true;
            }
        }
        return new ArrayList<>(ids);
    }

    /** 为实现了 CompanyOwned 的实体回填 companyName（非表字段），批量查询公司字典避免 N+1。 */
    public void fillCompanyNames(List<?> records) {
        if (records == null || records.isEmpty()) return;
        Map<Long, String> names = null;
        for (Object record : records) {
            if (!(record instanceof CompanyOwned owned)) continue;
            Long companyId = owned.getCompanyId();
            if (companyId == null || companyId <= 0) continue;
            if (names == null) names = companyNameMap();
            String name = names.get(companyId);
            if (name != null) {
                try {
                    record.getClass().getMethod("setCompanyName", String.class).invoke(record, name);
                } catch (Exception ignored) {
                    // 实体未提供 companyName 字段时忽略
                }
            }
        }
    }

    public void fillCompanyName(Object record) {
        if (record == null) return;
        fillCompanyNames(Collections.singletonList(record));
    }
}