package com.chengtai.fashionmgmt.module.ct.service.impl;

import com.chengtai.fashionmgmt.common.AbstractBaseService;
import com.chengtai.fashionmgmt.common.BusinessValidationException;
import com.chengtai.fashionmgmt.module.ct.dto.RolePermissionSaveRequest;
import com.chengtai.fashionmgmt.module.ct.entity.CtPermission;
import com.chengtai.fashionmgmt.module.ct.mapper.CtPermissionMapper;
import com.chengtai.fashionmgmt.module.ct.mapper.CtRoleMapper;
import com.chengtai.fashionmgmt.module.ct.service.CtPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 权限管理服务实现，通过 Mapper 操作 t_ct_permission。
 */
@Service
@RequiredArgsConstructor
public class CtPermissionServiceImpl extends AbstractBaseService<CtPermissionMapper, CtPermission> implements CtPermissionService {
    private static final int SUBJECT_ROLE = 1;
    private static final Set<String> VALID_ACTIONS = Set.of("view", "add", "edit", "delete", "approve", "export", "print");

    private final CtRoleMapper roleMapper;

    /**
     * 整体替换角色页面动作授权：先清空该角色旧授权，再一条 SQL 批量写入新授权。
     * 整个操作在同一事务内完成，前端只需一次请求，避免逐条新增/删除造成大量接口调用。
     */
    @Override
    @Transactional
    public int saveRolePermissions(RolePermissionSaveRequest request) {
        if (request == null || request.roleId() == null || request.roleId() <= 0) {
            throw new BusinessValidationException("角色ID不能为空");
        }
        Long roleId = request.roleId();
        if (roleMapper.selectById(roleId) == null) {
            throw new BusinessValidationException("角色不存在或已删除");
        }
        Set<RolePermissionKey> desired = new LinkedHashSet<>();
        if (request.permissions() != null) {
            for (RolePermissionSaveRequest.PermissionItem item : request.permissions()) {
                if (item == null || item.pageId() == null || item.pageId() <= 0) {
                    throw new BusinessValidationException("授权页面ID不合法");
                }
                String action = item.actionCode() == null ? "" : item.actionCode().trim().toLowerCase();
                if (!VALID_ACTIONS.contains(action)) {
                    throw new BusinessValidationException("授权动作不合法：" + item.actionCode());
                }
                desired.add(new RolePermissionKey(item.pageId(), action));
            }
        }

        baseMapper.deleteBySubject(SUBJECT_ROLE, roleId);
        if (desired.isEmpty()) return 0;

        List<CtPermission> rows = new ArrayList<>(desired.size());
        for (RolePermissionKey key : desired) {
            CtPermission permission = new CtPermission();
            permission.setSubjectType(SUBJECT_ROLE);
            permission.setSubjectId(roleId);
            permission.setPageId(key.pageId());
            permission.setActionCode(key.actionCode());
            permission.setOperState(1);
            permission.setGrantSource(1);
            permission.setRemark("角色页面动作授权");
            rows.add(permission);
        }
        baseMapper.insertBatch(rows);
        return rows.size();
    }

    private record RolePermissionKey(Long pageId, String actionCode) {
    }
}