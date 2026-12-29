package com.chengtai.fashionmgmt.module.auth.jwt;

import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.auth.config.AuthLogProperties;
import com.chengtai.fashionmgmt.module.auth.config.JwtProperties;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import com.chengtai.fashionmgmt.module.auth.context.LoginUserContext;
import com.chengtai.fashionmgmt.module.auth.security.AuthorizationService;
import com.chengtai.fashionmgmt.module.ct.entity.CtStaff;
import com.chengtai.fashionmgmt.module.ct.mapper.CtStaffMapper;
import com.chengtai.fashionmgmt.module.ct.service.CompanyService;
import com.chengtai.fashionmgmt.module.file.security.FileAccessCookieService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * JWT 请求拦截器，并记录认证失败和可选访问日志。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {
    private static final String ACCESS_START_ATTR = JwtAuthInterceptor.class.getName() + ".start";

    private final JwtService jwtService;
    private final CtStaffMapper staffMapper;
    private final ObjectMapper objectMapper;
    private final JwtProperties jwtProperties;
    private final AuthLogProperties authLogProperties;
    private final FileAccessCookieService fileAccessCookieService;
    private final AuthorizationService authorizationService;
    private final CompanyService companyService;

    /**
     * 校验请求 JWT，解析登录用户并写入线程上下文；失败时返回未授权响应。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        request.setAttribute(ACCESS_START_ATTR, System.nanoTime());
        String authorization = request.getHeader(jwtProperties.getHeaderName());
        String prefix = jwtProperties.getTokenPrefix();
        if (!StringUtils.hasText(authorization) || !authorization.startsWith(prefix)) {
            log.warn("[AUTH][TOKEN_MISSING] uri={} method={} ip={}",
                    request.getRequestURI(), request.getMethod(), clientIp(request));
            writeUnauthorized(response, "请先登录", "AUTH_TOKEN_MISSING");
            return false;
        }

        String token = authorization.substring(prefix.length()).trim();
        try {
            Long staffId = jwtService.parseLoginToken(token);
            CtStaff staff = staffMapper.selectById(staffId);
            if (staff == null || !com.chengtai.fashionmgmt.common.enums.BizEnums.StaffStatus.isEmployed(staff.getStatus())) {
                log.warn("[AUTH][ACCOUNT_DISABLED_AFTER_LOGIN] staffId={} staffCode={} uri={} method={} ip={}",
                        staffId, staff == null ? null : staff.getStaffCode(),
                        request.getRequestURI(), request.getMethod(), clientIp(request));
                writeUnauthorized(response, "账号已停用或不存在", "AUTH_ACCOUNT_DISABLED");
                return false;
            }
            AuthorizationService.DataScope scope = authorizationService.dataScope(staff.getId());
            Long homeCompanyId = scope.homeCompanyId() == null ? 0L : scope.homeCompanyId();
            // 兜底处理历史脏数据：所属公司已删除/停用时不再作为默认公司上下文，避免所有请求被拦截。
            if (homeCompanyId > 0 && !companyService.isValidCompany(homeCompanyId)) {
                homeCompanyId = 0L;
            }
            Long selectedCompanyId = homeCompanyId;
            String companyHeader = request.getHeader(CompanyContext.HEADER);
            if (StringUtils.hasText(companyHeader)) {
                long parsedCompanyId;
                try {
                    parsedCompanyId = Long.parseLong(companyHeader.trim());
                } catch (NumberFormatException ex) {
                    writeForbidden(response, "公司参数格式不正确");
                    return false;
                }
                if (parsedCompanyId < 0) {
                    writeForbidden(response, "公司参数格式不正确");
                    return false;
                }
                if (parsedCompanyId == 0L) {
                    if (!scope.crossCompany()) {
                        writeForbidden(response, "当前账号未开通跨公司查看权限");
                        return false;
                    }
                    selectedCompanyId = 0L;
                } else {
                    if (!scope.crossCompany() && !Objects.equals(parsedCompanyId, homeCompanyId)) {
                        writeForbidden(response, "当前账号无权查看其他公司数据");
                        return false;
                    }
                    if (!companyService.isValidCompany(parsedCompanyId)) {
                        writeForbidden(response, "所选公司不存在或已停用");
                        return false;
                    }
                    selectedCompanyId = parsedCompanyId;
                }
            }
            CompanyContext.set(new CompanyContext.Snapshot(
                    staff.getId(), homeCompanyId, selectedCompanyId, scope.crossCompany(),
                    scope.all(), scope.ownOnly(), scope.deptIds()));
            LoginUserContext.set(new LoginUserContext.LoginUser(
                    staff.getId(), staff.getLoginName(), staff.getStaffName()));
            ensureFileAccessCookie(request, response, staff.getId());
            return true;
        } catch (ExpiredJwtException ex) {
            log.warn("[AUTH][TOKEN_EXPIRED] uri={} method={} ip={} expiredAt={}",
                    request.getRequestURI(), request.getMethod(), clientIp(request), ex.getClaims().getExpiration());
            writeUnauthorized(response, "登录已过期，请重新登录", "AUTH_TOKEN_EXPIRED");
            return false;
        } catch (JwtException | IllegalArgumentException ex) {
            if (authLogProperties.isTokenDebugEnabled()) {
                log.warn("[AUTH][TOKEN_INVALID] uri={} method={} ip={} errorType={} error={}",
                        request.getRequestURI(), request.getMethod(), clientIp(request),
                        ex.getClass().getSimpleName(), ex.getMessage());
            } else {
                log.warn("[AUTH][TOKEN_INVALID] uri={} method={} ip={}",
                        request.getRequestURI(), request.getMethod(), clientIp(request));
            }
            writeUnauthorized(response, "登录状态无效，请重新登录", "AUTH_TOKEN_INVALID");
            return false;
        }
    }

    /**
     * 请求结束后清理登录用户上下文和追踪信息，防止线程复用串数据。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        try {
            LoginUserContext.LoginUser user = LoginUserContext.get();
            if (authLogProperties.isAccessLogEnabled() && user != null && response.getStatus() < 400) {
                Object start = request.getAttribute(ACCESS_START_ATTR);
                long costMs = start instanceof Long ? (System.nanoTime() - (Long) start) / 1_000_000 : -1;
                log.info("[AUTH][ACCESS] staffId={} loginName={} method={} uri={} status={} costMs={} ip={}",
                        user.id(), user.loginName(), request.getMethod(), request.getRequestURI(),
                        response.getStatus(), costMs, clientIp(request));
            }
        } finally {
            CompanyContext.clear();
            LoginUserContext.clear();
        }
    }

    /**
     * 浏览器打开附件链接时带不了 Authorization 头，
     * 这里在每次登录态请求中补发一张只在 /files 路径生效的 HttpOnly Cookie。
     * 已存在时不重复下发，避免每个响应都多一个 Set-Cookie。
     */
    private void ensureFileAccessCookie(HttpServletRequest request, HttpServletResponse response, Long staffId) {
        if (!fileAccessCookieService.requireAuth()) return;
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (FileAccessCookieService.COOKIE_NAME.equals(cookie.getName())
                        && fileAccessCookieService.verify(cookie.getValue()) != null) {
                    return;
                }
            }
        }
        response.addHeader("Set-Cookie", fileAccessCookieService.buildSetCookieHeader(staffId, isSecure(request)));
    }

    /** 判断当前请求是否为 HTTPS（Nginx 反代场景看 X-Forwarded-Proto）。 */
    private boolean isSecure(HttpServletRequest request) {
        return request.isSecure() || "https".equalsIgnoreCase(request.getHeader("X-Forwarded-Proto"));
    }

    /**
     * 向客户端返回统一的 401 JSON 响应。
     */
    private void writeUnauthorized(HttpServletResponse response, String message, String failureCode) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("X-Auth-Failure-Code", failureCode);
        objectMapper.writeValue(response.getWriter(), Result.fail(401, message));
    }

    /** 向客户端返回统一的 403 JSON 响应（无权限访问所选公司）。 */
    private void writeForbidden(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), Result.fail(403, message));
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
