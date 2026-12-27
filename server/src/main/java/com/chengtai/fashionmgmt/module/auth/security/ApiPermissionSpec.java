package com.chengtai.fashionmgmt.module.auth.security;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/** 一条接口权限规则的解析方式：免鉴权、固定/推导页面权限，或按请求参数选择页面资源。 */
public sealed interface ApiPermissionSpec
        permits ApiPermissionSpec.Exempt, ApiPermissionSpec.StaticAccess, ApiPermissionSpec.ByParam {

    /** 解析当前接口所需权限；免鉴权返回 null。 */
    RequiredPermission resolve(HttpServletRequest request, String derivedAction);

    /** 免鉴权接口。 */
    record Exempt() implements ApiPermissionSpec {
        @Override
        public RequiredPermission resolve(HttpServletRequest request, String derivedAction) {
            return null;
        }
    }

    /**
     * 静态权限：资源固定，动作默认按 HTTP 方法/路径推导，也可指定固定动作；
     * alternatives 非空时任一候选资源拥有对应动作权限即可。
     */
    record StaticAccess(String resource, String fixedAction, List<String> alternatives) implements ApiPermissionSpec {
        public StaticAccess(String resource) {
            this(resource, null, List.of());
        }

        public StaticAccess(String resource, String fixedAction) {
            this(resource, fixedAction, List.of());
        }

        public StaticAccess(String resource, List<String> alternatives) {
            this(resource, null, alternatives);
        }

        @Override
        public RequiredPermission resolve(HttpServletRequest request, String derivedAction) {
            String action = fixedAction == null ? derivedAction : fixedAction;
            return new RequiredPermission(resource, action, alternatives);
        }
    }

    /** 按请求参数值选择页面资源，例如财务应收/应付选单按 type=1/2 跟随对应页面查看权限。 */
    record ByParam(String param, String expectedValue, String matchedResource, String fallbackResource)
            implements ApiPermissionSpec {
        @Override
        public RequiredPermission resolve(HttpServletRequest request, String derivedAction) {
            String resource = expectedValue.equals(request.getParameter(param)) ? matchedResource : fallbackResource;
            return new RequiredPermission(resource, derivedAction);
        }
    }
}