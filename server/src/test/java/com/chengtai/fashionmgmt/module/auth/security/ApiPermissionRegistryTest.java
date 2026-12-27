package com.chengtai.fashionmgmt.module.auth.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 接口权限规则表回归测试：覆盖公开接口、共享只读、弹框选单例外和模块前缀顺序。 */
class ApiPermissionRegistryTest {
    private final ApiPermissionRegistry registry = new ApiPermissionRegistry();

    private static MockHttpServletRequest req(String method, String uri) {
        return new MockHttpServletRequest(method, uri);
    }

    private RequiredPermission resolve(String method, String uri) {
        return registry.resolve(req(method, uri));
    }

    @Test
    void publicApisAreExempt() {
        assertNull(resolve("GET", "/api/health"));
        assertNull(resolve("POST", "/api/auth/login"));
        assertNull(resolve("GET", "/api/ct/depts/options"));
        assertNull(resolve("GET", "/api/ct/staffs/options"));
        assertNull(resolve("GET", "/api/sys/options"));
    }

    @Test
    void sharedLookupReadsAreExemptOnlyForGet() {
        assertNull(resolve("GET", "/api/sys/units"));
        assertNull(resolve("GET", "/api/sys/units/page"));
        assertNull(resolve("GET", "/api/sys/styles"));
        assertNull(resolve("GET", "/api/sys/suppliers/1"));
        assertNull(resolve("GET", "/api/sys/approval-flows/options"));
        assertNull(resolve("GET", "/api/od/orders/options"));
        assertNull(resolve("GET", "/api/pl/plans/options"));
        assertNull(resolve("GET", "/api/st/warehouses/options"));

        RequiredPermission writeStyles = resolve("POST", "/api/sys/styles");
        assertNotNull(writeStyles);
        assertEquals("/basic?tab=styles", writeStyles.resource());
        assertEquals("add", writeStyles.action());
        assertEquals("/basic?tab=suppliers", resolve("PUT", "/api/sys/suppliers/1").resource());
    }

    @Test
    void productionEligibleOrdersFollowProductionAdd() {
        RequiredPermission permission = resolve("GET", "/api/pl/plans/eligible-orders/38/detail");
        assertNotNull(permission);
        assertEquals("/production", permission.resource());
        assertEquals("add", permission.action());
        assertEquals("/production", resolve("GET", "/api/pl/plans/eligible-orders").resource());
    }

    @Test
    void financeLedgerSourcesChooseResourceByType() {
        MockHttpServletRequest payable = req("GET", "/api/fin/ledger-sources");
        payable.addParameter("type", "2");
        RequiredPermission payablePermission = registry.resolve(payable);
        assertEquals("/finance?tab=finance-payables", payablePermission.resource());
        assertEquals("view", payablePermission.action());

        MockHttpServletRequest receivable = req("GET", "/api/fin/ledger-settlements");
        receivable.addParameter("type", "1");
        assertEquals("/finance?tab=finance-receivables", registry.resolve(receivable).resource());

        assertEquals("/finance?tab=finance-receivables", resolve("GET", "/api/fin/ledger-sources").resource());
    }

    @Test
    void productionTaskRoutesAllowAnyStagePermission() {
        RequiredPermission task = resolve("GET", "/api/pl/tasks/page");
        assertNotNull(task);
        assertEquals("/production/tasks", task.resource());
        assertEquals("view", task.action());
        assertTrue(task.candidateResources().contains("/production/tasks"));
        assertTrue(task.candidateResources().contains("/production/sewing"));
        assertFalse(task.candidateResources().contains("/production"));

        RequiredPermission byPlan = resolve("GET", "/api/pl/tasks/by-plan/9");
        assertEquals("/production/tasks", byPlan.resource());
        assertTrue(byPlan.candidateResources().contains("/production"));
    }

    @Test
    void productionQrCodeAndCutRoutesKeepOriginalPermissionBoundaries() {
        assertEquals("/wage?tab=wage-my-report", resolve("GET", "/api/pl/qr-codes/by-no").resource());
        assertEquals("/wage?tab=wage-my-report", resolve("POST", "/api/pl/qr-codes/scan").resource());
        assertEquals("/production/qr-codes", resolve("GET", "/api/pl/qr-codes/page").resource());
        assertEquals("/wage?tab=wage-reports", resolve("POST", "/api/pl/cut/report").resource());
        assertEquals("/production", resolve("GET", "/api/pl/plans/page").resource());
    }

    @Test
    void modulePrefixRulesKeepOrdering() {
        assertEquals("/purchases?tab=purchase-receipts", resolve("GET", "/api/pu/receipts/page").resource());
        assertEquals("/purchases", resolve("GET", "/api/pu/orders/related-order/1").resource());
        assertEquals("/warehouse?tab=warehouses", resolve("GET", "/api/st/warehouses/page").resource());
        assertEquals("/warehouse?tab=stocks", resolve("GET", "/api/st/stocks/page").resource());
        assertEquals("/finance?tab=finance-wage-bills", resolve("GET", "/api/wg/finance-wages/page").resource());
        assertEquals("/wage?tab=wage-report-entry", resolve("GET", "/api/wg/reports/entry-context").resource());
        assertEquals("/wage?tab=wage-reports", resolve("GET", "/api/wg/reports/page").resource());
        assertEquals("/wage?tab=wage-bills", resolve("GET", "/api/wg/bills/eligible-orders").resource());
        assertEquals("/samples", resolve("GET", "/api/sm/sample-processes/page").resource());
        assertEquals("/samples", resolve("GET", "/api/sm/samples/order-detail/1").resource());
        assertEquals("/orders", resolve("GET", "/api/orders/1/actions").resource());
        assertEquals("/quality", resolve("GET", "/api/qc/tasks/eligible").resource());
        assertEquals("/shipping", resolve("GET", "/api/sh/deliveries/order-items/1").resource());
        assertEquals("/equipment?tab=devices", resolve("GET", "/api/dv/devices/page").resource());
    }

    @Test
    void actionDerivationKeepsExistingSpecialCases() {
        assertEquals("approve", resolve("POST", "/api/pu/orders/1/review").action());
        assertEquals("view", resolve("POST", "/api/pl/plans/progress-batch").action());
        assertEquals("add", resolve("POST", "/api/ct/roles/1/role-batch-save").action());
        assertEquals("edit", resolve("POST", "/api/wg/bills/generate").action());
        assertEquals("edit", resolve("PUT", "/api/wg/bills/1").action());
        assertEquals("delete", resolve("DELETE", "/api/wg/bills/1").action());
        assertEquals("approve", resolve("POST", "/api/st/flows/batch-confirm").action());
        assertEquals("approve", resolve("POST", "/api/st/flows/IO202612270001/confirm").action());
        assertEquals("/warehouse?tab=stock-flows", resolve("GET", "/api/st/flows/page").resource());
    }

    @Test
    void financeReimbursementAllowsStandaloneAndWorkspacePages() {
        RequiredPermission permission = resolve("GET", "/api/fin/reimbursements/page");
        assertEquals("/finance?tab=finance-reimbursements", permission.resource());
        assertTrue(permission.candidateResources().contains("/finance-reimbursements"));
        assertTrue(permission.candidateResources().contains("/finance?tab=finance-reimbursements"));
    }

    @Test
    void unknownApiIsDenied() {
        RequiredPermission permission = resolve("GET", "/api/not-registered/foo");
        assertEquals("__DENY__", permission.resource());
        assertEquals("__DENY__", permission.action());
    }
}