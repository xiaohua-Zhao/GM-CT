-- ============================================================
-- 应收应付列表改造
-- 适用：ct_gm，MySQL 5.7+
-- 本脚本包含 ALTER TABLE，只允许执行一次。
-- ============================================================
SET NAMES utf8mb4;

-- 1. 财务流水增加应收应付分类、税额和业务员快照字段。
-- 兼容已有库和由更新版 00-full-ddl.sql 新建的库，重复执行不会重复加列/索引。
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_flow_receivable_payable;
DELIMITER $$
CREATE PROCEDURE ct_gm.gmct_add_fin_flow_receivable_payable()
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='flow_category'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow
      ADD COLUMN flow_category tinyint(4) NOT NULL DEFAULT 0
        COMMENT '往来类别 应收:1货款 2加工费 3其他收入；应付:1面料 2辅料 3委外加工 4工资 5费用 6其他' AFTER flow_type;
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_rate'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow
      ADD COLUMN tax_rate decimal(5,4) NOT NULL DEFAULT 0.0000
        COMMENT '税率 0.13=13%，按未税金额计算税额' AFTER amount;
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='tax_amount'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow
      ADD COLUMN tax_amount decimal(14,2) NOT NULL DEFAULT 0.00
        COMMENT '税额，不含税金额=amount，价税合计=amount+tax_amount' AFTER tax_rate;
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_id'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow
      ADD COLUMN salesman_id bigint(20) DEFAULT NULL
        COMMENT '业务员/采购员 关联 t_ct_staff' AFTER operator_id;
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND COLUMN_NAME='salesman_name'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow
      ADD COLUMN salesman_name varchar(40) DEFAULT NULL
        COMMENT '业务员/采购员姓名快照' AFTER salesman_id;
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND INDEX_NAME='idx_fin_flow_ledger'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow ADD KEY idx_fin_flow_ledger (flow_type, status, biz_date);
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND INDEX_NAME='idx_fin_flow_due'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow ADD KEY idx_fin_flow_due (flow_type, status, settle_status, due_date);
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND INDEX_NAME='idx_fin_flow_category'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow ADD KEY idx_fin_flow_category (flow_type, flow_category, status);
  END IF;
  IF NOT EXISTS (
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_fin_flow' AND INDEX_NAME='idx_fin_flow_salesman'
  ) THEN
    ALTER TABLE ct_gm.t_fin_flow ADD KEY idx_fin_flow_salesman (salesman_id);
  END IF;
END$$
DELIMITER ;
CALL ct_gm.gmct_add_fin_flow_receivable_payable();
DROP PROCEDURE IF EXISTS ct_gm.gmct_add_fin_flow_receivable_payable;

-- 2. 存量应收应付数据回填：金额保持现有未税口径，税额按未税金额乘税率计算。
UPDATE ct_gm.t_fin_flow f
SET f.flow_category = 1
WHERE f.flow_type IN (1, 2) AND f.is_del = 0;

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

-- 3. 应收、应付分类字典。使用两个字典，避免同一编码表示两种业务含义。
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

-- 4. 财务工作区新增应收、应付页面。
INSERT INTO ct_gm.t_ct_page
  (page_code, page_name, module_code, route_path, page_type, parent_page_id, is_menu, icon, sort_no, status, remark, created_at, updated_at, is_del)
VALUES
  ('fin.receivable', '应收管理', 'finance', '/finance?tab=finance-receivables', 1, NULL, 0, 'CreditCard', 224, 1, '应收账龄与收款进度', NOW(), NOW(), 0),
  ('fin.payable', '应付管理', 'finance', '/finance?tab=finance-payables', 1, NULL, 0, 'Document', 225, 1, '应付账龄与付款进度', NOW(), NOW(), 0)
ON DUPLICATE KEY UPDATE
  page_name = VALUES(page_name), module_code = VALUES(module_code), route_path = VALUES(route_path),
  page_type = VALUES(page_type), is_menu = VALUES(is_menu), icon = VALUES(icon), sort_no = VALUES(sort_no),
  status = 1, remark = VALUES(remark), updated_at = NOW(), is_del = 0;

-- 5. 管理员默认拥有新增页面全部动作，财务/出纳角色默认拥有只读权限。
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
