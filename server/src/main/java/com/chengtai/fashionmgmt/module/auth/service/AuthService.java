package com.chengtai.fashionmgmt.module.auth.service;

import com.chengtai.fashionmgmt.module.auth.dto.LoginRequest;
import com.chengtai.fashionmgmt.module.auth.dto.LoginResponse;
import com.chengtai.fashionmgmt.module.auth.dto.LoginUserInfo;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordChangeRequest;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordResetRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterResponse;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 登录认证服务。
 */
public interface AuthService {
    /**
     * 自助注册员工账号：创建未启用状态、无部门和角色的员工档案，待管理员在人员管理中启用并分配权限。
     */
    RegisterResponse register(RegisterRequest request);

    /** 根据姓名生成注册登录名默认值（姓名拼音）。 */
    String previewRegisterLoginName(String name);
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
