package com.chengtai.fashionmgmt.module.ct.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordResetRequest;
import com.chengtai.fashionmgmt.module.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/** 管理员重置员工密码。 */
@Tag(name = "人员管理")
@RestController
@RequestMapping("/api/ct/staffs")
@RequiredArgsConstructor
public class CtStaffPasswordController {
    private final AuthService authService;

    @Operation(summary = "重置员工密码")
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordResetRequest request) {
        authService.resetPassword(id, request);
        return Result.success("密码重置成功", null);
    }
}
