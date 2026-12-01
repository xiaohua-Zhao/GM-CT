package com.chengtai.fashionmgmt.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** 管理员为员工重置临时密码。 */
@Data
public class PasswordResetRequest {
    @NotBlank(message = "请输入新密码")
    private String newPassword;
}
