package com.chengtai.fashionmgmt.module.ct.service;

import com.chengtai.fashionmgmt.common.BaseService;
import com.chengtai.fashionmgmt.module.ct.dto.RolePermissionSaveRequest;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;

/**
 * 权限管理服务接口。
 */
public interface CtPermissionService extends BaseService<CtPermission> {
    /** 整体替换角色页面动作授权，返回最终保存的授权数量。 */
    int saveRolePermissions(RolePermissionSaveRequest request);
}
