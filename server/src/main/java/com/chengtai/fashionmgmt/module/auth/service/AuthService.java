package com.chengtai.fashionmgmt.module.auth.service;

import com.chengtai.fashionmgmt.module.auth.dto.LoginRequest;
import com.chengtai.fashionmgmt.module.auth.dto.LoginResponse;
import com.chengtai.fashionmgmt.module.auth.dto.LoginUserInfo;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordChangeRequest;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordResetRequest;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 登录认证服务。
 */
public interface AuthService {
    /**
     * 校验账号、密码和员工状态，成功后生成 JWT 并记录登录日志。
     */
    LoginResponse login(LoginRequest request, HttpServletRequest httpRequest);

    /**
     * 根据员工 ID 加载部门、角色和权限，组装登录用户信息。
     */
    LoginUserInfo getUserInfo(Long staffId);

    /** 当前员工校验原密码后修改密码。 */
    void changePassword(Long staffId, PasswordChangeRequest request);

    /** 管理员为指定员工重置密码。 */
    void resetPassword(Long staffId, PasswordResetRequest request);
}
