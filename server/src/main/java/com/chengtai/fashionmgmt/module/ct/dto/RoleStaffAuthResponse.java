package com.chengtai.fashionmgmt.module.ct.dto;

import java.util.List;

/**
 * 角色人员授权弹框数据：角色信息、当前有效授权人员 ID 以及可选员工清单。
 */
public record RoleStaffAuthResponse(
        Long roleId,
        String roleCode,
        String roleName,
        Integer authScope,
        List<Long> grantedStaffIds,
        List<StaffItem> staffs
) {
    /** 单个员工的可授权信息和当前角色标签。 */
    public record StaffItem(
            Long id,
            String staffCode,
            String staffName,
            String loginName,
            Integer status,
            Long deptId,
            String deptName,
            String phone,
            String post,
            List<String> roleNames,
            boolean granted
    ) {
    }
}