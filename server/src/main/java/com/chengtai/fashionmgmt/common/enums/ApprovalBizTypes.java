package com.chengtai.fashionmgmt.common.enums;

import org.springframework.util.StringUtils;

/**
 * 审批业务类型编码常量与兼容工具。
 * 业务模块识别审批流类型统一使用 biz_type_code，不再直接依赖字典数值 flow_type；
 * flow_type 仅保留用于字典展示和审批编码前缀生成。
 */
public final class ApprovalBizTypes {
    public static final String REIMBURSE = "REIMBURSE";
    public static final String FINANCE = "FINANCE";
    public static final String ORDER_RECORD = "ORDER_RECORD";
    public static final String PUBLIC_ACCOUNT = "PUBLIC_ACCOUNT";

    private ApprovalBizTypes() {
    }

    /** 按字典值推导业务编码（仅用于历史兼容与新类型兜底）。 */
    public static String fromFlowType(Integer flowType) {
        if (flowType == null) return null;
        return switch (flowType) {
            case 1 -> REIMBURSE;
            case 2 -> FINANCE;
            case 3 -> ORDER_RECORD;
            case 4 -> PUBLIC_ACCOUNT;
            default -> "TYPE_" + flowType;
        };
    }

    /** 判断审批流是否属于指定业务类型：优先比较 biz_type_code，为空时按 flow_type 兼容。 */
    public static boolean matches(String bizTypeCode, Integer flowType, String expectedCode) {
        if (!StringUtils.hasText(expectedCode)) return false;
        if (StringUtils.hasText(bizTypeCode)) return expectedCode.equalsIgnoreCase(bizTypeCode.trim());
        return expectedCode.equals(fromFlowType(flowType));
    }

    /** 规范化业务类型编码，非法字符或空值返回 null。 */
    public static String normalize(String code) {
        if (!StringUtils.hasText(code)) return null;
        String value = code.trim().toUpperCase();
        return value.matches("[A-Z0-9_]{2,40}") ? value : null;
    }
}
