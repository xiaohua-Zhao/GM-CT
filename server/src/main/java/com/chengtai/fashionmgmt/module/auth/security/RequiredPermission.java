package com.chengtai.fashionmgmt.module.auth.security;

import java.util.List;

/** 接口所需的页面资源与动作权限；alternatives 非空时任一资源满足即可。 */
public record RequiredPermission(String resource, String action, List<String> alternatives) {
    public RequiredPermission(String resource, String action) {
        this(resource, action, List.of());
    }

    /** 判断当前资源的候选列表（主资源在前，备选资源在后）。 */
    public List<String> candidateResources() {
        if (alternatives == null || alternatives.isEmpty()) return List.of(resource);
        java.util.ArrayList<String> list = new java.util.ArrayList<>();
        list.add(resource);
        list.addAll(alternatives);
        return list;
    }
}