package com.chengtai.fashionmgmt.module.auth.security;

/** 接口所需的页面资源与动作权限。 */
public record RequiredPermission(String resource, String action) {
}
