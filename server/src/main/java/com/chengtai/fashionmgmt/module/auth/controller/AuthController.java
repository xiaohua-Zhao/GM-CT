package com.chengtai.fashionmgmt.module.auth.controller;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.dto.LoginRequest;
import com.chengtai.fashionmgmt.module.auth.dto.LoginResponse;
import com.chengtai.fashionmgmt.module.auth.dto.LoginUserInfo;
import com.chengtai.fashionmgmt.module.auth.dto.PasswordChangeRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterRequest;
import com.chengtai.fashionmgmt.module.auth.dto.RegisterResponse;
import com.chengtai.fashionmgmt.module.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录认证接口。
 */
@Slf4j
@Tag(name = "登录认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    /**
     * 注册登录名预览：根据姓名返回拼音，作为登录名默认值。
     */
    @Operation(summary = "注册登录名拼音预览", description = "根据姓名生成注册登录名默认值")
    @GetMapping("/register/pinyin")
    public Result<String> registerPinyin(@RequestParam(required = false) String name) {
        return Result.success(authService.previewRegisterLoginName(name));
    }

    /**
     * 员工自助注册：创建未启用状态账号，需管理员在人员管理中绑定部门和角色后启用。
     */
    @Operation(summary = "员工注册", description = "自助注册员工账号，初始为未启用状态，不分配部门和角色")
    @PostMapping("/register")
    public Result<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success("注册成功，请联系管理员在人员管理中分配部门和角色并启用账号", authService.register(request));
    }

    /**
     * 登录接口：接收账号密码并返回 JWT 和登录用户信息。
     */
    @Operation(summary = "登录", description = "校验员工账号密码并签发 JWT")
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return Result.success("登录成功", authService.login(request, httpRequest));
    }

    /**
     * 获取当前 JWT 对应的登录用户信息，供前端恢复会话。
     */
    @Operation(summary = "当前用户", description = "根据 JWT 查询当前登录员工资料")
    @GetMapping("/me")
    public Result<LoginUserInfo> me() {
        LoginUserContext.LoginUser current = LoginUserContext.get();
        return Result.success(authService.getUserInfo(current.id()));
    }

    /**
     * 退出登录并记录当前用户、IP 和客户端信息。
     */
    @Operation(summary = "退出登录", description = "记录退出操作，客户端同时删除本地 Token")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        LoginUserContext.LoginUser current = LoginUserContext.get();
        log.info("[AUTH][LOGOUT] staffId={} loginName={} ip={} userAgent={}",
                current.id(), current.loginName(), clientIp(request), request.getHeader("User-Agent"));
        return Result.success("退出成功", null);
    }

    /** 当前员工修改自己的登录密码。 */
    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordChangeRequest request) {
        authService.changePassword(LoginUserContext.get().id(), request);
        return Result.success("密码修改成功，请使用新密码重新登录", null);
    }

    /**
     * 获取客户端真实 IP，优先读取代理转发头。
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        return StringUtils.hasText(realIp) ? realIp : request.getRemoteAddr();
    }
}
