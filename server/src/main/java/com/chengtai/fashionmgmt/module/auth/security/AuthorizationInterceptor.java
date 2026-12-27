package com.chengtai.fashionmgmt.module.auth.security;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 在 JWT 认证之后执行页面动作权限校验。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthorizationInterceptor implements HandlerInterceptor {
    private final ApiPermissionRegistry permissionRegistry;
    private final AuthorizationService authorizationService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true;
        RequiredPermission required = permissionRegistry.resolve(request);
        if (required == null) return true;
        LoginUserContext.LoginUser user = LoginUserContext.get();
        if (user == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "AUTH_TOKEN_MISSING", "请先登录");
            return false;
        }
        boolean allowed = required.candidateResources().stream()
                .anyMatch(resource -> authorizationService.hasPermission(user.id(), resource, required.action()));
        if (allowed) return true;

        log.warn("[AUTH][FORBIDDEN] staffId={} loginName={} method={} uri={} resource={} action={}",
                user.id(), user.loginName(), request.getMethod(), request.getRequestURI(),
                required.resource(), required.action());
        writeError(response, HttpServletResponse.SC_FORBIDDEN, "AUTH_FORBIDDEN", "无权执行该操作");
        return false;
    }

    private void writeError(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("X-Auth-Failure-Code", code);
        objectMapper.writeValue(response.getWriter(), Result.fail(status, message));
    }
}
