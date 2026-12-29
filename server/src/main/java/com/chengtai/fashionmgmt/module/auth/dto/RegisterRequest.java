package com.chengtai.fashionmgmt.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 员工自助注册请求参数。
 */
@Data
public class RegisterRequest {
    @NotBlank(message = "请输入姓名")
    private String staffName;

    @NotBlank(message = "请输入手机号")
    private String phone;

    @NotBlank(message = "请输入身份证号")
    private String idCard;

    /** 登录名留空时默认取姓名拼音。 */
    private String loginName;

    @NotBlank(message = "请输入登录密码")
    private String password;

    @NotBlank(message = "请再次输入登录密码")
    private String confirmPassword;
}