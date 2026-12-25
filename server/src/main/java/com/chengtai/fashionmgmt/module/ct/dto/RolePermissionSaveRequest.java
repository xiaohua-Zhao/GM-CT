package com.chengtai.fashionmgmt.module.ct.dto;

import java.util.List;

/** 角色页面动作授权批量保存入参：一次提交该角色当前完整授权集合，由后端整体替换。 */
public record RolePermissionSaveRequest(Long roleId, List<PermissionItem> permissions) {
    /** 单个页面动作授权项。 */
    public record PermissionItem(Long pageId, String actionCode) {
    }
}