package com.chengtai.fashionmgmt.module.auth.security;

import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;

/** 一条“HTTP 方法 + 路径模式 → 权限规格”的接口鉴权规则。 */
public record ApiRule(String method, String pattern, ApiPermissionSpec spec) {

    /** 判断规则是否匹配当前请求；method 为 null 表示不限制方法。 */
    public boolean matches(String requestMethod, String path, PathMatcher pathMatcher) {
        if (method != null && !method.equalsIgnoreCase(requestMethod)) return false;
        // 末尾 /** 同时覆盖前缀自身和所有子路径，例如 /api/sys/units/** 也匹配 /api/sys/units。
        if (pattern.endsWith("/**")) {
            String base = pattern.substring(0, pattern.length() - 3);
            if (path.equals(base)) return true;
        }
        return pathMatcher.match(pattern, path);
    }

    public static ApiRule anyMethod(String pattern, ApiPermissionSpec spec) {
        return new ApiRule(null, pattern, spec);
    }

    public static ApiRule method(String method, String pattern, ApiPermissionSpec spec) {
        return new ApiRule(method, pattern, spec);
    }
}