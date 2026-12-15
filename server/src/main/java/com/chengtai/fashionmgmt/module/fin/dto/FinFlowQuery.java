package com.chengtai.fashionmgmt.module.fin.dto;

import lombok.Data;

import java.util.Map;
import java.util.Set;

/**
 * 应收应付列表查询条件。
 * 同时用于 Controller 的查询对象绑定和兼容旧分页接口的 Map 参数转换。
 */
@Data
public class FinFlowQuery {
    private long current = 1;
    private long size = 10;
    private String keyword;
    private Integer flowType;
    private Integer flowCategory;
    private Integer settleStatus;
    private Integer status;
    private Long partnerId;
    private String partnerName;
    private Long salesmanId;
    private String dateFrom;
    private String dateTo;
    private Boolean overdueOnly;

    private static final Set<String> LEDGER_FILTER_KEYS = Set.of(
            "flowType", "flowCategory", "settleStatus", "status", "partnerId",
            "partnerName", "salesmanId", "dateFrom", "dateTo", "overdueOnly"
    );

    /** 判断 Map 参数中是否包含应收应付列表专用条件，避免影响原资金流水分页。 */
    public static boolean hasLedgerFilter(Map<String, Object> filters) {
        if (filters == null || filters.isEmpty()) return false;
        return LEDGER_FILTER_KEYS.stream().anyMatch(key -> filters.get(key) != null);
    }

    /** 将通用分页接口收到的请求参数转换为强类型查询对象。 */
    public static FinFlowQuery fromMap(Map<String, Object> filters) {
        FinFlowQuery query = new FinFlowQuery();
        if (filters == null) return query;
        query.setCurrent(longValue(filters.get("current"), 1L));
        query.setSize(longValue(filters.get("size"), 10L));
        query.setKeyword(text(filters.get("keyword")));
        query.setFlowType(integerValue(filters.get("flowType")));
        query.setFlowCategory(integerValue(filters.get("flowCategory")));
        query.setSettleStatus(integerValue(filters.get("settleStatus")));
        query.setStatus(integerValue(filters.get("status")));
        query.setPartnerId(longObject(filters.get("partnerId")));
        query.setPartnerName(text(filters.get("partnerName")));
        query.setSalesmanId(longObject(filters.get("salesmanId")));
        query.setDateFrom(text(filters.get("dateFrom")));
        query.setDateTo(text(filters.get("dateTo")));
        query.setOverdueOnly(booleanValue(filters.get("overdueOnly")));
        return query;
    }

    private static String text(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static Integer integerValue(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return null;
        try {
            return Integer.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long longObject(Object value) {
        if (value == null || String.valueOf(value).isBlank()) return null;
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static long longValue(Object value, long defaultValue) {
        Long parsed = longObject(value);
        return parsed == null ? defaultValue : parsed;
    }

    private static Boolean booleanValue(Object value) {
        if (value == null) return Boolean.FALSE;
        if (value instanceof Boolean booleanValue) return booleanValue;
        String text = String.valueOf(value).trim();
        return "true".equalsIgnoreCase(text) || "1".equals(text);
    }
}
