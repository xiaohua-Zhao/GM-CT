package com.chengtai.fashionmgmt.module.auth.security;

import java.util.ArrayList;
import java.util.List;

/**
 * 接口权限规则表，按声明顺序匹配，先匹配到的规则生效。
 *
 * <p>常规接口按模块前缀映射到页面资源；公开接口、共享只读、跨模块选单等例外显式列在前面。
 * 新增接口时优先在对应模块规则下确认是否被覆盖，避免直接往解析流程里写 if 分支。</p>
 */
public final class ApiPermissionRules {
    private static final String GET = "GET";

    private static final ApiPermissionSpec EXEMPT = new ApiPermissionSpec.Exempt();

    /** 登录前/系统级公开接口：任意方法直接放行。 */
    private static final List<String> PUBLIC_EXACT_APIS = List.of(
            "/api/health", "/api/auth/login", "/api/auth/register", "/api/auth/register/pinyin", "/api/auth/me", "/api/auth/logout", "/api/auth/password",
            "/api/sys/options", "/api/files/upload", "/api/files",
            "/api/ct/depts/options", "/api/ct/staffs/options"
    );

    /** 各业务页面下拉/选单共用的基础资料只读前缀：仅 GET 放行，写操作仍按基础资料页面权限校验。 */
    private static final List<String> SHARED_LOOKUP_READ_PREFIXES = List.of(
            "/api/sys/units", "/api/sys/suppliers", "/api/sys/banks", "/api/sys/commons",
            "/api/sys/styles", "/api/sys/processes", "/api/sys/materials",
            "/api/sys/style-processes", "/api/sys/style-materials",
            "/api/sys/approval-flows", "/api/sys/attachments"
    );

    /** 各业务模块订单/计划/仓库下拉专用只读选项接口：仅 GET 放行。 */
    private static final List<String> SHARED_LOOKUP_READ_EXACT_APIS = List.of(
            "/api/od/orders/options", "/api/pl/plans/options", "/api/pl/plans/dept-options", "/api/st/warehouses/options"
    );

    private static final List<String> PRODUCTION_STAGE_RESOURCES = List.of(
            "/production/cutting", "/production/sewing", "/production/trimming",
            "/production/ironing", "/production/packing", "/production/qc"
    );

    private ApiPermissionRules() {
    }

    /** 构建默认规则表。 */
    public static List<ApiRule> defaultRules() {
        List<ApiRule> rules = new ArrayList<>();

        // 1. 公开接口与共享只读下拉，必须在业务模块规则之前匹配。
        for (String pattern : PUBLIC_EXACT_APIS) {
            rules.add(ApiRule.anyMethod(pattern, EXEMPT));
        }
        for (String prefix : SHARED_LOOKUP_READ_PREFIXES) {
            rules.add(ApiRule.method(GET, prefix + "/**", EXEMPT));
        }
        for (String pattern : SHARED_LOOKUP_READ_EXACT_APIS) {
            rules.add(ApiRule.method(GET, pattern, EXEMPT));
        }

        // 2. 需要按当前业务页面或请求参数决定权限的规则。
        // 生产计划新增弹框的订单列表/订单明细：不单独校验订单查看权限，统一由「生产计划新增」控制。
        rules.add(ApiRule.anyMethod("/api/pl/plans/eligible-orders/**",
                new ApiPermissionSpec.StaticAccess("/production", "add")));
        // 财务应收/应付选单及结算明细：按 type（1 应收 / 2 应付）跟随对应财务页面查看权限。
        rules.add(ApiRule.anyMethod("/api/fin/ledger-sources/**",
                new ApiPermissionSpec.ByParam("type", "2",
                        "/finance?tab=finance-payables", "/finance?tab=finance-receivables")));
        rules.add(ApiRule.anyMethod("/api/fin/ledger-settlements/**",
                new ApiPermissionSpec.ByParam("type", "2",
                        "/finance?tab=finance-payables", "/finance?tab=finance-receivables")));
        // 采购详情页需要回显该采购单的付款计划和发票：有采购页面查看权限或有财务计划/发票查看权限均可读取，
        // 避免只授予采购页面的业务员打开采购详情时因跨模块财务接口返回 403 导致整页加载失败。
        List<String> purchaseReadResources = List.of("/purchases?tab=purchase-orders");
        rules.add(ApiRule.method(GET, "/api/fin/plans/by-purchase/**",
                new ApiPermissionSpec.StaticAccess("/finance?tab=finance-plans", purchaseReadResources)));
        rules.add(ApiRule.method(GET, "/api/fin/invoices/by-purchase/**",
                new ApiPermissionSpec.StaticAccess("/finance?tab=finance-invoices", purchaseReadResources)));
        // 采购详情页的到货记录只读回显：采购订单页签查看权限也可读取，避免整页因到货接口 403 丢失到货记录。
        rules.add(ApiRule.method(GET, "/api/pu/receipts/by-po/**",
                new ApiPermissionSpec.StaticAccess("/purchases?tab=purchase-receipts", purchaseReadResources)));
        // 各工序任务页共用同一套任务接口：有任意工序页面权限即可访问；生产计划页可读取本计划任务。
        List<String> byPlanResources = new ArrayList<>();
        byPlanResources.add("/production");
        byPlanResources.addAll(PRODUCTION_STAGE_RESOURCES);
        rules.add(ApiRule.anyMethod("/api/pl/tasks/by-plan/**",
                new ApiPermissionSpec.StaticAccess("/production/tasks", byPlanResources)));
        rules.add(ApiRule.anyMethod("/api/pl/tasks/**",
                new ApiPermissionSpec.StaticAccess("/production/tasks", PRODUCTION_STAGE_RESOURCES)));
        // 工序任务页的领料弹框：生产计划页或任意工序页面有权限即可查看/确认领料，具体数据权限由领料服务校验。
        List<String> taskMaterialResources = new ArrayList<>();
        taskMaterialResources.add("/production");
        taskMaterialResources.addAll(PRODUCTION_STAGE_RESOURCES);
        rules.add(ApiRule.anyMethod("/api/pl/plans/*/material-reqs/**",
                new ApiPermissionSpec.StaticAccess("/production/tasks", taskMaterialResources)));

        // 3. 常规模块前缀映射，顺序与历史前缀规则保持一致。
        addStaticModuleRules(rules);

        return List.copyOf(rules);
    }

    private static void addStaticModuleRules(List<ApiRule> rules) {
        // 组织与权限
        add(rules, "/api/ct/depts/**", "/organization?tab=depts");
        add(rules, "/api/ct/staffs/**", "/organization?tab=staffs");
        add(rules, "/api/ct/staff-depts/**", "/organization?tab=staff-depts");
        add(rules, "/api/ct/roles/**", "/organization?tab=roles");
        add(rules, "/api/ct/pages/**", "/organization?tab=pages");
        add(rules, "/api/ct/staff-roles/**", "/organization?tab=staff-roles");
        add(rules, "/api/ct/dept-roles/**", "/organization?tab=dept-roles");
        add(rules, "/api/ct/permissions/**", "/organization?tab=permissions");
        // 基础资料与系统配置
        add(rules, "/api/sys/approval-flows/**", "/basic?tab=approval-flows");
        add(rules, "/api/sys/code-rules/**", "/basic?tab=code-rules");
        add(rules, "/api/sys/config-defines/**", "/basic?tab=sys-config");
        add(rules, "/api/sys/config-values/**", "/basic?tab=sys-config");
        add(rules, "/api/sys/style-processes/**", "/basic?tab=style-processes");
        add(rules, "/api/sys/style-materials/**", "/basic?tab=style-materials");
        add(rules, "/api/sys/attachments/**", "/basic?tab=attachments");
        add(rules, "/api/sys/units/**", "/basic?tab=units");
        add(rules, "/api/sys/suppliers/**", "/basic?tab=suppliers");
        add(rules, "/api/sys/banks/**", "/basic?tab=banks");
        add(rules, "/api/sys/commons/**", "/basic?tab=commons");
        add(rules, "/api/sys/styles/**", "/basic?tab=styles");
        add(rules, "/api/sys/processes/**", "/basic?tab=processes");
        add(rules, "/api/sys/materials/**", "/basic?tab=materials");
        // 订单、样衣、采购、生产
        add(rules, "/api/od/**", "/orders");
        add(rules, "/api/orders/**", "/orders");
        add(rules, "/api/sm/samples/**", "/samples");
        add(rules, "/api/samples/**", "/samples");
        add(rules, "/api/sm/sample-*/**", "/samples");
        add(rules, "/api/pu/receipts/**", "/purchases?tab=purchase-receipts");
        add(rules, "/api/pu/**", "/purchases");
        // 扫码报工读取与确认/撤销：工人/组长在「我的报工」页面使用，权限口径与我的报工一致
        add(rules, "/api/pl/qr-codes/by-no/**", "/wage?tab=wage-my-report");
        add(rules, "/api/pl/qr-codes/scan/**", "/wage?tab=wage-my-report");
        add(rules, "/api/pl/qr-codes/revoke/**", "/wage?tab=wage-my-report");
        add(rules, "/api/pl/qr-codes/**", "/production/qr-codes");
        // 裁剪报工已并入「我的报工」页面，权限口径与工人自助报工保持一致
        add(rules, "/api/pl/cut/**", "/wage?tab=wage-reports");
        add(rules, "/api/pl/**", "/production");
        // 质检、发货、其他事项、委外
        add(rules, "/api/qc/**", "/quality");
        add(rules, "/api/sh/**", "/shipping");
        add(rules, "/api/ms/orders/**", "/misc?tab=misc-orders");
        add(rules, "/api/ms/order-items/**", "/misc?tab=misc-order-items");
        add(rules, "/api/ms/**", "/misc?tab=misc-orders");
        add(rules, "/api/oc/**", "/outsourcing");
        // 财务
        // 报账单管理：左侧独立菜单「报账单管理」与财务工作区「报账管理」是两个可独立授权的页面，接口任一个有权限即可访问。
        rules.add(ApiRule.anyMethod("/api/fin/reimbursements/**",
                new ApiPermissionSpec.StaticAccess("/finance?tab=finance-reimbursements",
                        List.of("/finance-reimbursements"))));
        add(rules, "/api/fin/receivables/**", "/finance?tab=finance-receivables");
        add(rules, "/api/fin/payables/**", "/finance?tab=finance-payables");
        add(rules, "/api/fin/settles/**", "/finance?tab=finance-settles");
        add(rules, "/api/fin/company-accounts/**", "/public-accounts");
        add(rules, "/api/fin/flows/**", "/finance?tab=finance-flows");
        add(rules, "/api/fin/plans/**", "/finance?tab=finance-plans");
        add(rules, "/api/fin/invoices/**", "/finance?tab=finance-invoices");
        // 工资与仓储
        add(rules, "/api/wg/finance-wages/**", "/finance?tab=finance-wage-bills");
        add(rules, "/api/wg/reports/entry-context/**", "/wage?tab=wage-report-entry");
        add(rules, "/api/wg/reports/batch/**", "/wage?tab=wage-report-entry");
        add(rules, "/api/wg/reports/**", "/wage?tab=wage-reports");
        add(rules, "/api/wg/bills/**", "/wage?tab=wage-bills");
        add(rules, "/api/wg/payment-batches/**", "/wage?tab=wage-batches");
        add(rules, "/api/wg/payment-items/**", "/wage?tab=wage-payment-items");
        add(rules, "/api/wg/**", "/wage");
        add(rules, "/api/st/warehouses/**", "/warehouse?tab=warehouses");
        add(rules, "/api/st/stocks/**", "/warehouse?tab=stocks");
        add(rules, "/api/st/flows/**", "/warehouse?tab=stock-flows");
        add(rules, "/api/st/**", "/warehouse");
        // 设备
        add(rules, "/api/dv/devices/**", "/equipment?tab=devices");
        add(rules, "/api/dv/device-logs/**", "/equipment?tab=device-logs");
        add(rules, "/api/dv/dispatches/**", "/equipment?tab=device-dispatches");
        add(rules, "/api/dv/repairs/**", "/equipment?tab=device-repairs");
    }

    private static void add(List<ApiRule> rules, String pattern, String resource) {
        rules.add(ApiRule.anyMethod(pattern, new ApiPermissionSpec.StaticAccess(resource)));
    }
}