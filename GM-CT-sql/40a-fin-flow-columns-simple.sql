-- ============================================================
-- 应收应付字段补充（简单版，不使用 DELIMITER/存储过程）
-- 适用：当前 ct_gm.t_fin_flow 还没有以下 5 个字段的已有数据库
-- 只执行一次；执行前请确认连接的是应用实际使用的 ct_gm
-- ============================================================
SET NAMES utf8mb4;

ALTER TABLE ct_gm.t_fin_flow
  ADD COLUMN flow_category tinyint(4) NOT NULL DEFAULT 0
    COMMENT '往来类别 应收:1货款 2加工费 3其他收入；应付:1面料 2辅料 3委外加工 4工资 5费用 6其他' AFTER flow_type,
  ADD COLUMN tax_rate decimal(5,4) NOT NULL DEFAULT 0.0000
    COMMENT '税率 0.13=13%，按未税金额计算税额' AFTER amount,
  ADD COLUMN tax_amount decimal(14,2) NOT NULL DEFAULT 0.00
    COMMENT '税额，不含税金额=amount，价税合计=amount+tax_amount' AFTER tax_rate,
  ADD COLUMN salesman_id bigint(20) DEFAULT NULL
    COMMENT '业务员/采购员 关联 t_ct_staff' AFTER operator_id,
  ADD COLUMN salesman_name varchar(40) DEFAULT NULL
    COMMENT '业务员/采购员姓名快照' AFTER salesman_id,
  ADD KEY idx_fin_flow_ledger (flow_type, status, biz_date),
  ADD KEY idx_fin_flow_due (flow_type, status, settle_status, due_date),
  ADD KEY idx_fin_flow_category (flow_type, flow_category, status),
  ADD KEY idx_fin_flow_salesman (salesman_id);

UPDATE ct_gm.t_fin_flow
SET flow_category = 1
WHERE flow_type IN (1, 2) AND is_del = 0;

UPDATE ct_gm.t_fin_flow f
LEFT JOIN ct_gm.t_od_order o
  ON f.source_type = 1 AND f.source_id = o.order_id AND o.is_del = 0
LEFT JOIN ct_gm.t_ct_staff s
  ON s.staff_id = o.salesman_id AND s.is_del = 0
SET f.flow_category = CASE WHEN o.order_type = 2 THEN 2 ELSE 1 END,
    f.tax_rate = COALESCE(o.tax_rate, 0),
    f.tax_amount = ROUND(f.amount * COALESCE(o.tax_rate, 0), 2),
    f.salesman_id = o.salesman_id,
    f.salesman_name = s.staff_name
WHERE f.flow_type = 1 AND f.is_del = 0;

UPDATE ct_gm.t_fin_flow f
LEFT JOIN ct_gm.t_pu_order po
  ON f.source_type = 2 AND f.source_id = po.po_id AND po.is_del = 0
LEFT JOIN ct_gm.t_ct_staff s
  ON s.staff_id = po.buyer_id AND s.is_del = 0
SET f.flow_category = CASE
        WHEN po.po_type = 1 THEN 1
        WHEN po.po_type IN (2, 3) THEN 2
        WHEN po.po_type = 4 THEN 3
        ELSE 6
    END,
    f.tax_rate = COALESCE(po.tax_rate, 0),
    f.tax_amount = ROUND(f.amount * COALESCE(po.tax_rate, 0), 2),
    f.salesman_id = po.buyer_id,
    f.salesman_name = s.staff_name
WHERE f.flow_type = 2 AND f.is_del = 0;

INSERT INTO ct_gm.t_sys_common
  (dict_type, dict_code, dict_name, sort_no, is_system, status, remark, created_at, updated_at, is_del)
VALUES
  ('FIN_AR_CATEGORY', '1', '货款', 10, 1, 1, '应收类别', NOW(), NOW(), 0),
  ('FIN_AR_CATEGORY', '2', '加工费', 20, 1, 1, '应收类别', NOW(), NOW(), 0),
  ('FIN_AR_CATEGORY', '3', '其他收入', 30, 1, 1, '应收类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '1', '面料', 10, 1, 1, '应付类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '2', '辅料', 20, 1, 1, '应付类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '3', '委外加工', 30, 1, 1, '应付类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '4', '工资', 40, 1, 1, '应付类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '5', '费用', 50, 1, 1, '应付类别', NOW(), NOW(), 0),
  ('FIN_AP_CATEGORY', '6', '其他', 60, 1, 1, '应付类别', NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE
  dict_name = VALUES(dict_name), sort_no = VALUES(sort_no), status = 1,
  remark = VALUES(remark), updated_at = NOW(), is_del = 0;

INSERT INTO ct_gm.t_ct_page
  (page_code, page_name, module_code, route_path, page_type, parent_page_id, is_menu, icon, sort_no, status, remark, created_at, updated_at, is_del)
VALUES
  ('fin.receivable', '应收管理', 'finance', '/finance?tab=finance-receivables', 1, NULL, 0, 'CreditCard', 224, 1, '应收账龄与收款进度', NOW(), NOW(), 0),
  ('fin.payable', '应付管理', 'finance', '/finance?tab=finance-payables', 1, NULL, 0, 'Document', 225, 1, '应付账龄与付款进度', NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE
  page_name = VALUES(page_name), module_code = VALUES(module_code), route_path = VALUES(route_path),
  page_type = VALUES(page_type), is_menu = VALUES(is_menu), icon = VALUES(icon), sort_no = VALUES(sort_no),
  status = 1, remark = VALUES(remark), updated_at = NOW(), is_del = 0;

INSERT IGNORE INTO ct_gm.t_ct_permission
  (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark, created_at, updated_at, is_del)
SELECT 1, r.role_id, p.page_id, a.action_code, 1, 3, '应收应付默认授权', NOW(), NOW(), 0
FROM ct_gm.t_ct_role r
JOIN ct_gm.t_ct_page p ON p.page_code IN ('fin.receivable', 'fin.payable') AND p.status = 1 AND p.is_del = 0
JOIN (
  SELECT 'view' action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit'
  UNION ALL SELECT 'delete' UNION ALL SELECT 'approve'
) a
WHERE r.role_code IN ('ADMIN', 'BOSS') AND r.status = 1 AND r.is_del = 0;

INSERT IGNORE INTO ct_gm.t_ct_permission
  (subject_type, subject_id, page_id, action_code, oper_state, grant_source, remark, created_at, updated_at, is_del)
SELECT 1, r.role_id, p.page_id, 'view', 1, 3, '应收应付只读权限', NOW(), NOW(), 0
FROM ct_gm.t_ct_role r
JOIN ct_gm.t_ct_page p ON p.page_code IN ('fin.receivable', 'fin.payable') AND p.status = 1 AND p.is_del = 0
WHERE r.role_code IN ('FIN', 'BANK_CASHIER', 'CASH_CASHIER') AND r.status = 1 AND r.is_del = 0;

SELECT 'flow_category' AS item, COUNT(*) AS total FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='flow_category'
UNION ALL
SELECT 'tax_rate', COUNT(*) FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_rate'
UNION ALL
SELECT 'tax_amount', COUNT(*) FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_amount'
UNION ALL
SELECT 'salesman_id', COUNT(*) FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_id'
UNION ALL
SELECT 'salesman_name', COUNT(*) FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_name';
