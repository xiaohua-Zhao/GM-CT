package com.chengtai.fashionmgmt.module.auth.dto;

/**
 * 员工自助注册结果，仅返回账号标识和待启用状态，不返回密码等敏感信息。
 */
public record RegisterResponse(Long staffId, String staffCode, String staffName, String loginName, Integer status) {
}