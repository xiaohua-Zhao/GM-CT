package com.chengtai.fashionmgmt.module.auth.security;

import com.chengtai.fashionmgmt.common.Constants;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** API 到页面资源的统一映射，未知 API 默认拒绝。 */
@Component
public class ApiPermissionRegistry {
    private static final Set<String> EXEMPT_APIS = Set.of(
            "/api/health", "/api/auth/login", "/api/auth/me", "/api/auth/logout", "/api/auth/password",
            "/api/sys/options", "/api/files/upload", "/api/files",
            // 业务表单下拉专用只读接口：只返回精简选项数据，复用部门/员工管理页面权限会把普通业务角色挡在下拉之外
            "/api/ct/depts/options", "/api/ct/staffs/options"
    );
    private static final Set<String> APPROVE_SUFFIXES = Set.of(
            "audit", "review", "approve", "confirm", "release", "reject", "close",
            "pickup", "finish", "sign", "settle", "cancel", "void", "reimburse"
    );
    /** 各业务页面下拉/选单共用的基础资料只读前缀：登录后即可读取，写操作仍按对应基础资料页面权限校验。 */
    private static final List<String> SHARED_LOOKUP_READ_PREFIXES = List.of(
            "/api/sys/units", "/api/sys/suppliers", "/api/sys/banks", "/api/sys/commons",
            "/api/sys/styles", "/api/sys/processes", "/api/sys/materials",
            "/api/sys/style-processes", "/api/sys/style-materials",
            "/api/sys/approval-flows", "/api/sys/attachments"
    );
    private static final List<String> PRODUCTION_STAGE_RESOURCES = List.of(
            "/production/cutting", "/production/sewing", "/production/trimming",
            "/production/ironing", "/production/packing", "/production/qc"
    );

    /** 返回接口所需权限；免权限接口返回 null，未知接口返回显式拒绝资源。 */
    public RequiredPermission resolve(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (EXEMPT_APIS.contains(uri) || isSharedLookupRead(request)) return null;
        // 生产计划新增弹框的订单列表/订单明细：不单独校验订单查看权限，统一由「生产计划新增」控制。
        if (uri.startsWith("/api/pl/plans/eligible-orders")) {
            return new RequiredPermission("/production", Constants.PermissionAction.ADD);
        }
        // 财务应收/应付选单及结算明细：按 type（1 应收 / 2 应付）跟随对应财务页面查看权限。
        if (uri.startsWith("/api/fin/ledger-sources") || uri.startsWith("/api/fin/ledger-settlements")) {
            String type = request.getParameter("type");
            String tab = "2".equals(type) ? "finance-payables" : "finance-receivables";
            return new RequiredPermission("/finance?tab=" + tab, actionOf(request));
        }
        // 各工序任务页共用同一套任务接口，有任意工序页面权限即可访问；生产计划页可只读查看本计划任务。
        if (uri.startsWith("/api/pl/tasks")) {
            String action = actionOf(request);
            if (uri.startsWith("/api/pl/tasks/by-plan")) {
                java.util.ArrayList<String> resources = new java.util.ArrayList<>();
                resources.add("/production/tasks");
                resources.add("/production");
                resources.addAll(PRODUCTION_STAGE_RESOURCES);
                return new RequiredPermission("/production/tasks", action, resources);
            }
            return new RequiredPermission("/production/tasks", action, PRODUCTION_STAGE_RESOURCES);
        }
        String resource = resourceOf(uri);
        if (resource == null) return new RequiredPermission("__DENY__", "__DENY__");
        return new RequiredPermission(resource, actionOf(request));
    }

    /** 基础资料及各业务模块选单所需的只读下拉选项接口，不要求拥有该基础资料页面权限。 */
    private boolean isSharedLookupRead(HttpServletRequest request) {
        if (!HttpMethod.GET.matches(request.getMethod())) return false;
        String uri = request.getRequestURI();
        if (uri.equals("/api/od/orders/options")
                || uri.equals("/api/pl/plans/options")
                || uri.equals("/api/st/warehouses/options")) {
            return true;
        }
        for (String prefix : SHARED_LOOKUP_READ_PREFIXES) {
            if (uri.startsWith(prefix)) return true;
        }
        return false;
    }

    private String resourceOf(String uri) {
        if (uri.startsWith("/api/ct/depts")) return "/organization?tab=depts";
        if (uri.startsWith("/api/ct/staffs")) return "/organization?tab=staffs";
        if (uri.startsWith("/api/ct/staff-depts")) return "/organization?tab=staff-depts";
        if (uri.startsWith("/api/ct/roles")) return "/organization?tab=roles";
        if (uri.startsWith("/api/ct/pages")) return "/organization?tab=pages";
        if (uri.startsWith("/api/ct/staff-roles")) return "/organization?tab=staff-roles";
        if (uri.startsWith("/api/ct/dept-roles")) return "/organization?tab=dept-roles";
        if (uri.startsWith("/api/ct/permissions")) return "/organization?tab=permissions";
        if (uri.startsWith("/api/sys/approval-flows")) return "/basic?tab=approval-flows";
        if (uri.startsWith("/api/sys/code-rules")) return "/basic?tab=code-rules";
        if (uri.startsWith("/api/sys/config-defines") || uri.startsWith("/api/sys/config-values")) {
            return "/basic?tab=sys-config";
        }
        if (uri.startsWith("/api/sys/style-processes")) return "/basic?tab=style-processes";
        if (uri.startsWith("/api/sys/style-materials")) return "/basic?tab=style-materials";
        if (uri.startsWith("/api/sys/attachments")) return "/basic?tab=attachments";
        if (uri.startsWith("/api/sys/units")) return "/basic?tab=units";
        if (uri.startsWith("/api/sys/suppliers")) return "/basic?tab=suppliers";
        if (uri.startsWith("/api/sys/banks")) return "/basic?tab=banks";
        if (uri.startsWith("/api/sys/commons")) return "/basic?tab=commons";
        if (uri.startsWith("/api/sys/styles")) return "/basic?tab=styles";
        if (uri.startsWith("/api/sys/processes")) return "/basic?tab=processes";
        if (uri.startsWith("/api/sys/materials")) return "/basic?tab=materials";
        if (uri.startsWith("/api/od") || uri.startsWith("/api/orders")) return "/orders";
        if (uri.startsWith("/api/sm/samples") || uri.startsWith("/api/samples") || uri.startsWith("/api/sm/sample-")) return "/samples";
        if (uri.startsWith("/api/pu/receipts")) return "/purchases?tab=purchase-receipts";
        if (uri.startsWith("/api/pu")) return "/purchases";
                // 扫码报工读取与确认/撤销：工人/组长在「我的报工」页面使用，权限口径与我的报工一致
        if (uri.startsWith("/api/pl/qr-codes/by-no") || uri.startsWith("/api/pl/qr-codes/scan")
                || uri.startsWith("/api/pl/qr-codes/revoke")) {
            return "/wage?tab=wage-my-report";
        }
        if (uri.startsWith("/api/pl/qr-codes")) return "/production/qr-codes";
        // 裁剪报工已并入「我的报工」页面，权限口径与工人自助报工保持一致
        if (uri.startsWith("/api/pl/cut/")) return "/wage?tab=wage-reports";
        if (uri.startsWith("/api/pl/tasks")) return "/production/tasks";
        if (uri.startsWith("/api/pl")) return "/production";
        if (uri.startsWith("/api/qc")) return "/quality";
        if (uri.startsWith("/api/sh")) return "/shipping";
        if (uri.startsWith("/api/ms")) return "/misc";
        if (uri.startsWith("/api/oc")) return "/outsourcing";
        if (uri.startsWith("/api/fin/reimbursements")) return "/finance?tab=finance-reimbursements";
        if (uri.startsWith("/api/fin/receivables")) return "/finance?tab=finance-receivables";
        if (uri.startsWith("/api/fin/payables")) return "/finance?tab=finance-payables";
        if (uri.startsWith("/api/fin/settles")) return "/finance?tab=finance-settles";
        if (uri.startsWith("/api/fin/company-accounts")) return "/public-accounts";
        if (uri.startsWith("/api/fin/flows")) return "/finance?tab=finance-flows";
        if (uri.startsWith("/api/fin/plans")) return "/finance?tab=finance-plans";
        if (uri.startsWith("/api/fin/invoices")) return "/finance?tab=finance-invoices";
        if (uri.startsWith("/api/wg/finance-wages")) return "/finance?tab=finance-wage-bills";
        if (uri.startsWith("/api/wg/reports/entry-context") || uri.startsWith("/api/wg/reports/batch")) {
            return "/wage?tab=wage-report-entry";
        }
        if (uri.startsWith("/api/wg/reports")) return "/wage?tab=wage-reports";
        if (uri.startsWith("/api/wg/bills")) return "/wage?tab=wage-bills";
        if (uri.startsWith("/api/wg/payment-batches")) return "/wage?tab=wage-batches";
        if (uri.startsWith("/api/wg/payment-items")) return "/wage?tab=wage-payment-items";
        if (uri.startsWith("/api/wg")) return "/wage";
        if (uri.startsWith("/api/st/warehouses")) return "/warehouse?tab=warehouses";
        if (uri.startsWith("/api/st/stocks")) return "/warehouse?tab=stocks";
        if (uri.startsWith("/api/st/flows")) return "/warehouse?tab=stock-flows";
        if (uri.startsWith("/api/st")) return "/warehouse";
        if (uri.startsWith("/api/dv/devices")) return "/equipment?tab=devices";
        if (uri.startsWith("/api/dv/device-logs")) return "/equipment?tab=device-logs";
        return null;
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
            if (uri.endsWith("/" + suffix)) return Constants.PermissionAction.APPROVE;
        }
        if (HttpMethod.POST.matches(method)) {
            String[] segments = request.getRequestURI().split("/");
            return segments.length <= 4 ? Constants.PermissionAction.ADD : Constants.PermissionAction.EDIT;
        }
        return Constants.PermissionAction.EDIT;
    }
}
