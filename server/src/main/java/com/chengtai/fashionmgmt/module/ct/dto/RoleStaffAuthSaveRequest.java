package com.chengtai.fashionmgmt.module.ct.dto;

import java.util.List;

/**
 * 角色人员批量授权入参：提交该角色最终需要保留的完整员工 ID 集合。
 */
public record RoleStaffAuthSaveRequest(List<Long> staffIds) {
}