package com.chengtai.fashionmgmt.module.ct.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.dto.RoleStaffAuthResponse;
import com.chengtai.fashionmgmt.module.ct.entity.CtRole;

import java.util.List;

public interface CtRoleService extends BaseService<CtRole> {
    /** 读取角色人员批量授权弹框所需数据。 */
    RoleStaffAuthResponse getRoleStaffAuth(Long roleId);

    /** 按员工 ID 集合批量维护角色人员关系，返回本次发生变化的关联数量。 */
    int saveRoleStaffAuth(Long roleId, List<Long> staffIds);
}