package com.chengtai.fashionmgmt.config;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.chengtai.fashionmgmt.module.auth.context.CompanyContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 统一数据权限处理器（公司隔离 + 数据范围）。
 *
 * <p>对所有含 company_id 的业务主表，自动在 SELECT / UPDATE / DELETE 上追加条件：
 * 1) 公司维度：非跨公司用户只能看所属公司；跨公司用户在「全部公司」视图不限制，选中某公司时限制该公司；
 * 2) 数据范围（仅非跨公司角色）：本公司全部不加部门条件；本部门及下级追加 dept_id IN (...)；
 * 仅本人追加责任人字段 = 当前员工。</p>
 *
 * <p>公共表（部门、员工、系统字典、审批流配置、公共账户等）不在此处隔离，按各自业务规则处理。</p>
 */
public class CompanyDataPermissionHandler implements MultiDataPermissionHandler {

    /** 含 company_id 的业务主表及「仅本人」范围对应的责任人字段。 */
    private static final Map<String, String> OWN_COLUMNS = Map.ofEntries(
            Map.entry("t_od_order", "salesman_id"),
            Map.entry("t_ms_order", "applicant_id"),
            Map.entry("t_pu_order", "buyer_id"),
            Map.entry("t_pu_receipt", "created_by"),
            Map.entry("t_pl_prod_plan", "planner_id"),
            Map.entry("t_pl_task", "leader_id"),
            Map.entry("t_pl_material_req", "applicant_id"),
            Map.entry("t_oc_out_order", "created_by"),
            Map.entry("t_oc_in_order", "created_by"),
            Map.entry("t_fin_flow", "operator_id"),
            Map.entry("t_fin_reimburse", "applicant_id"),
            Map.entry("t_fin_settle", "created_by"),
            Map.entry("t_fin_invoice", "created_by"),
            Map.entry("t_fin_plan", "created_by"),
            Map.entry("t_st_stock", "created_by"),
            Map.entry("t_st_flow", "operator_id"),
            Map.entry("t_st_warehouse", "manager_id"),
            Map.entry("t_wg_bill", "staff_id"),
            Map.entry("t_wg_payment_batch", "created_by"),
            Map.entry("t_dv_device", "created_by"),
            Map.entry("t_dv_device_log", "created_by"),
            Map.entry("t_sh_delivery", "created_by"),
            Map.entry("t_sm_sample", "created_by"),
            Map.entry("t_pr_report", "staff_id"),
            Map.entry("t_qc_record", "created_by"),
            Map.entry("t_qc_repair", "created_by")
    );

    public static final Set<String> COMPANY_TABLES = OWN_COLUMNS.keySet();

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        if (table == null) return null;
        String name = normalizeTableName(table.getName());
        if (!COMPANY_TABLES.contains(name)) return null;

        CompanyContext.Snapshot ctx = CompanyContext.get();
        // 非 Web 请求（启动初始化、定时任务等）不做用户数据范围过滤
        if (ctx == null) return null;

        String qualifier = table.getAlias() != null && StringUtils.hasText(table.getAlias().getName())
                ? table.getAlias().getName() : table.getName();
        List<String> conditions = new ArrayList<>();

        // 1) 公司隔离
        Long filterCompanyId = CompanyContext.filterCompanyId();
        if (filterCompanyId != null) {
            conditions.add(qualifier + ".company_id = " + filterCompanyId);
        }

        // 2) 数据范围（跨公司角色固定为全公司范围，不再叠加部门/本人限制）
        if (!ctx.crossCompany()) {
            if (ctx.deptWide()) {
                // 本公司全部：只加公司条件即可
            } else if (ctx.ownOnly()) {
                String ownColumn = OWN_COLUMNS.get(name);
                if (ownColumn != null) {
                    conditions.add(qualifier + "." + ownColumn + " = " + ctx.staffId());
                } else if (!ctx.deptIds().isEmpty()) {
                    conditions.add(qualifier + ".dept_id IN (" + joinIds(ctx.deptIds()) + ")");
                } else {
                    conditions.add("1 = 0");
                }
            } else {
                if (ctx.deptIds().isEmpty()) {
                    conditions.add("1 = 0");
                } else {
                    conditions.add(qualifier + ".dept_id IN (" + joinIds(ctx.deptIds()) + ")");
                }
            }
        }

        if (conditions.isEmpty()) return null;
        try {
            Expression result = CCJSqlParserUtil.parseCondExpression(conditions.get(0));
            for (int i = 1; i < conditions.size(); i++) {
                result = new AndExpression(result, CCJSqlParserUtil.parseCondExpression(conditions.get(i)));
            }
            return result;
        } catch (Exception ex) {
            // 条件拼装异常时拒绝访问，避免因解析失败放大数据范围
            try {
                return CCJSqlParserUtil.parseCondExpression("1 = 0");
            } catch (Exception ignored) {
                throw new IllegalStateException("数据权限条件解析失败", ex);
            }
        }
    }

    /** 去掉 schema 前缀，兼容 ct_gm.t_xxx 写法。 */
    private static String normalizeTableName(String name) {
        if (!StringUtils.hasText(name)) return "";
        String value = name.replace("`", "").replace("\"", "");
        int dot = value.lastIndexOf('.');
        return (dot >= 0 ? value.substring(dot + 1) : value).toLowerCase();
    }

    private static String joinIds(Set<Long> ids) {
        StringBuilder sb = new StringBuilder();
        for (Long id : ids) {
            if (id == null) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        return sb.length() == 0 ? "-1" : sb.toString();
    }
}