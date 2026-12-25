package com.chengtai.fashionmgmt.module.auth.security;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 子表（订单明细、工资批次明细、样衣工序/日志等无 company_id 的明细表）的公司归属校验。
 *
 * <p>这些子表本身没有 company_id 字段，数据隔离依赖父单的 company_id。
 * 通用分页查询按父表公司追加 IN 子查询；详情/修改/删除接口校验外键对应的父单是否属于当前公司。</p>
 */
@Component
@RequiredArgsConstructor
public class CompanyChildScope {

    private final JdbcTemplate jdbcTemplate;

    /** 子表定义：子表外键列、实体外键 getter、父表名与父表主键列。 */
    public record ParentDef(String childTable, String fkColumn, String fkGetter,
                            String parentTable, String parentPk) {
    }

    private static final Map<String, ParentDef> DEFS = new HashMap<>();

    static {
        register("OdOrderItem", "ct_gm.t_od_order_item", "order_id", "getOrderId",
                "ct_gm.t_od_order", "order_id");
        register("MsOrderItem", "ct_gm.t_ms_order_item", "ms_order_id", "getMsOrderId",
                "ct_gm.t_ms_order", "ms_order_id");
        register("PuOrderItem", "ct_gm.t_pu_order_item", "po_id", "getPoId",
                "ct_gm.t_pu_order", "po_id");
        register("WgPaymentItem", "ct_gm.t_wg_payment_item", "payment_batch_id", "getPaymentBatchId",
                "ct_gm.t_wg_payment_batch", "payment_batch_id");
        register("SmSampleProcess", "ct_gm.t_sm_sample_process", "sample_id", "getSampleId",
                "ct_gm.t_sm_sample", "sample_id");
        register("SmSampleLog", "ct_gm.t_sm_sample_log", "sample_id", "getSampleId",
                "ct_gm.t_sm_sample", "sample_id");
    }

    private static void register(String entitySimpleName, String childTable, String fkColumn, String fkGetter,
                                 String parentTable, String parentPk) {
        DEFS.put(entitySimpleName, new ParentDef(childTable, fkColumn, fkGetter, parentTable, parentPk));
    }

    /** 返回子表定义，非受管子表返回 null。 */
    public ParentDef def(Class<?> entityClass) {
        return entityClass == null ? null : DEFS.get(entityClass.getSimpleName());
    }

    /**
     * 给子表的通用分页查询追加父单公司限制。
     * 未登录、无公司上下文、或处于跨公司「全部公司」视图时不追加。
     */
    public <T> void applyCompanyFilter(QueryWrapper<T> query, Class<T> entityClass) {
        ParentDef def = def(entityClass);
        if (def == null || query == null || !CompanyContext.available()) return;
        Long filterCompanyId = CompanyContext.filterCompanyId();
        if (filterCompanyId == null) return;
        query.inSql(def.fkColumn(), "SELECT " + def.parentPk() + " FROM " + def.parentTable()
                + " WHERE company_id = " + filterCompanyId + " AND is_del = 0");
    }

    /**
     * 校验子表实体外键对应的父单是否归属指定公司。
     * filterCompanyId 为 null（跨公司全部公司视图）时不限制，直接返回 true。
     */
    public boolean parentInCompany(Object entity, Long filterCompanyId) {
        if (filterCompanyId == null) return true;
        ParentDef def = def(entity == null ? null : entity.getClass());
        if (def == null) return true;
        Long fkValue = readLong(entity, def.fkGetter());
        if (fkValue == null) return false;
        String sql = "SELECT company_id FROM " + def.parentTable() + " WHERE " + def.parentPk()
                + " = ? AND is_del = 0 LIMIT 1";
        Long companyId = jdbcTemplate.query(sql, rs -> rs.next() ? rs.getLong(1) : null, fkValue);
        return companyId != null && companyId.equals(filterCompanyId);
    }

    private Long readLong(Object entity, String getter) {
        try {
            Method method = entity.getClass().getMethod(getter);
            Object value = method.invoke(entity);
            if (value == null) return null;
            if (value instanceof Number number) return number.longValue();
            return Long.valueOf(value.toString());
        } catch (Exception ignored) {
            return null;
        }
    }
}