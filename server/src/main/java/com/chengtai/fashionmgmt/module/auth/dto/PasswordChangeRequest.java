package com.chengtai.fashionmgmt.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 当前登录员工修改自己的密码。 */
@Data
public class PasswordChangeRequest {
    @NotBlank(message = "请输入原密码")
    private String oldPassword;
    @NotBlank(message = "请输入新密码")
    private String newPassword;
}
