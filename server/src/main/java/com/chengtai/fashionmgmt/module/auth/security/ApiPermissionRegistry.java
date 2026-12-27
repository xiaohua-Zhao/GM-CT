package com.chengtai.fashionmgmt.module.auth.security;

import com.chengtai.fashionmgmt.common.Constants;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;

import java.util.List;
import java.util.Set;

/** API 到页面资源的统一映射，未知 API 默认拒绝。规则集中在 {@link ApiPermissionRules} 中声明。 */
@Component
public class ApiPermissionRegistry {
    private static final Set<String> APPROVE_SUFFIXES = Set.of(
            "audit", "review", "approve", "confirm", "release", "reject", "close",
            "pickup", "finish", "sign", "settle", "cancel", "void", "reimburse"
    );

    private final List<ApiRule> rules;
    private final PathMatcher pathMatcher = new AntPathMatcher();

    public ApiPermissionRegistry() {
        this(ApiPermissionRules.defaultRules());
    }

    /** 供单元测试注入自定义规则表。 */
    ApiPermissionRegistry(List<ApiRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** 返回接口所需权限；免权限接口返回 null，未知接口返回显式拒绝资源。 */
    public RequiredPermission resolve(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        String action = actionOf(request);
        for (ApiRule rule : rules) {
            if (!rule.matches(method, uri, pathMatcher)) continue;
            return rule.spec().resolve(request, action);
        }
        return new RequiredPermission("__DENY__", "__DENY__");
    }

    private String actionOf(HttpServletRequest request) {
        String method = request.getMethod();
        if (HttpMethod.GET.matches(method) || HttpMethod.HEAD.matches(method)) return Constants.PermissionAction.VIEW;
        if (HttpMethod.DELETE.matches(method)) return Constants.PermissionAction.DELETE;
        String uri = request.getRequestURI().toLowerCase();
        // 计划进度批量查询虽然用 POST 传 id 列表，但本质是只读查询，按查看权限放行
        if (uri.endsWith("/progress-batch")) return Constants.PermissionAction.VIEW;
        // 角色授权批量保存沿用原逐条授权新增的权限口径，避免角色管理员因缺少权限页“修改”动作而无法保存
        if (uri.endsWith("/role-batch-save")) return Constants.PermissionAction.ADD;
        for (String suffix : APPROVE_SUFFIXES) {
            if (uri.endsWith("/" + suffix) || uri.endsWith("-" + suffix)) return Constants.PermissionAction.APPROVE;
        }
        if (HttpMethod.POST.matches(method)) {
            String[] segments = request.getRequestURI().split("/");
            return segments.length <= 4 ? Constants.PermissionAction.ADD : Constants.PermissionAction.EDIT;
        }
        return Constants.PermissionAction.EDIT;
    }
}