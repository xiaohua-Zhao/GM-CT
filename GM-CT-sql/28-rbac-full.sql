-- ============================================================
-- 全量页面、动作权限与管理员初始化
-- 适用：ct_gm，MySQL 5.7+
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

UPDATE ct_gm.t_ct_page SET route_path='/organization?tab=depts' WHERE page_code='system.dept';
UPDATE ct_gm.t_ct_page SET route_path='/organization?tab=staffs' WHERE page_code='system.employee';
UPDATE ct_gm.t_ct_page SET route_path='/organization?tab=roles' WHERE page_code='system.role';
UPDATE ct_gm.t_ct_page SET route_path='/organization?tab=pages' WHERE page_code='system.page';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=units' WHERE page_code='base.unit';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=suppliers' WHERE page_code='base.supplier';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=banks' WHERE page_code='base.bank';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=commons' WHERE page_code='base.common';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=styles' WHERE page_code='base.style';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=processes' WHERE page_code='base.process';
UPDATE ct_gm.t_ct_page SET route_path='/basic?tab=materials' WHERE page_code='base.material';

INSERT INTO ct_gm.t_ct_page
(page_code,page_name,module_code,route_path,page_type,parent_page_id,is_menu,icon,sort_no,status,remark,created_at,updated_at,is_del)
VALUES
('system.staff-dept','人员部门关系','系统','/organization?tab=staff-depts',1,NULL,0,'Connection',41,1,'员工部门关系维护',NOW(),NOW(),0),
('system.staff-role','人员角色关系','系统','/organization?tab=staff-roles',1,NULL,0,'Key',42,1,'员工多角色授权',NOW(),NOW(),0),
('system.dept-role','部门角色关系','系统','/organization?tab=dept-roles',1,NULL,0,'SetUp',43,1,'部门默认角色继承',NOW(),NOW(),0),
('system.permission','权限管理','系统','/organization?tab=permissions',1,NULL,0,'Tickets',44,1,'页面动作权限明细',NOW(),NOW(),0),
('base.style-process','款式工序','基础资料','/basic?tab=style-processes',1,NULL,0,'List',171,1,'款式工序与单价',NOW(),NOW(),0),
('base.style-material','款式用料','基础资料','/basic?tab=style-materials',1,NULL,0,'Grid',172,1,'款式BOM用料',NOW(),NOW(),0),
('base.attachment','附件管理','基础资料','/basic?tab=attachments',1,NULL,0,'Files',173,1,'通用附件台账',NOW(),NOW(),0),
('base.code-rule','编码规则','基础资料','/basic?tab=code-rules',1,NULL,0,'Tickets',174,1,'业务编码规则',NOW(),NOW(),0),
('fin.receivable','应收管理','finance','/finance?tab=finance-receivables',1,NULL,0,'CreditCard',224,1,'应收账龄与收款进度',NOW(),NOW(),0),
('fin.payable','应付管理','finance','/finance?tab=finance-payables',1,NULL,0,'Document',225,1,'应付账龄与付款进度',NOW(),NOW(),0),
('fin.reimbursement','报账管理','finance','/finance?tab=finance-reimbursements',1,NULL,0,'Tickets',226,1,'报账申请、上级审核、财务终审和付款流水',NOW(),NOW(),0),
('biz.order','订单管理','order','/orders',1,NULL,1,'Document',190,1,'货物订单主流程',NOW(),NOW(),0),
('biz.purchase','采购管理','purchase','/purchases',1,NULL,1,'Goods',260,1,'采购订单与付款计划',NOW(),NOW(),0),
('biz.purchase-receipt','采购入库','purchase','/purchases?tab=purchase-receipts',1,NULL,0,'Box',261,1,'采购到货、入库和应付生成',NOW(),NOW(),0),
('prod.qc-record','质检记录','quality','/quality',1,NULL,1,'Tickets',187,1,'生产抽检、缺陷和返修处理',NOW(),NOW(),0),
('sh.delivery','成品发货','shipping','/shipping',1,NULL,1,'Connection',270,1,'成品出库、物流签收和应收生成',NOW(),NOW(),0),
('wage.entry','每日报工录入','wage','/wage?tab=wage-report-entry',1,NULL,0,'SetUp',229,1,'员工每日工序报工',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
page_name=VALUES(page_name),module_code=VALUES(module_code),route_path=VALUES(route_path),
page_type=VALUES(page_type),is_menu=VALUES(is_menu),icon=VALUES(icon),sort_no=VALUES(sort_no),
status=1,updated_at=NOW(),is_del=0;

-- 系统管理员和老板默认拥有全部页面和全部动作。
INSERT IGNORE INTO ct_gm.t_ct_permission
(subject_type,subject_id,page_id,action_code,oper_state,grant_source,remark,created_at,updated_at,is_del)
SELECT 1,r.role_id,p.page_id,a.action_code,1,3,'内置角色全量授权',NOW(),NOW(),0
FROM ct_gm.t_ct_role r
JOIN ct_gm.t_ct_page p ON p.status=1 AND p.is_del=0
JOIN (
  SELECT 'view' action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit' UNION ALL SELECT 'delete' UNION ALL SELECT 'approve'
) a
WHERE r.role_code IN ('ADMIN','BOSS') AND r.status=1 AND r.is_del=0;

-- 业务角色页面授权矩阵；write_scope=1 表示同时授予新增、修改、删除、审批。
INSERT IGNORE INTO ct_gm.t_ct_permission
(subject_type,subject_id,page_id,action_code,oper_state,grant_source,remark,created_at,updated_at,is_del)
SELECT 1,r.role_id,p.page_id,a.action_code,1,3,'角色权限矩阵初始化',NOW(),NOW(),0
FROM (
  SELECT 'BIZ' role_code,'biz.order' page_code,1 write_scope
  UNION ALL SELECT 'BIZ','prod.sample',1 UNION ALL SELECT 'BIZ','biz.purchase',1
  UNION ALL SELECT 'BIZ','sh.delivery',1
  UNION ALL SELECT 'BIZ','prod.plan',0 UNION ALL SELECT 'BIZ','misc.order',1
  UNION ALL SELECT 'BIZ','fin.plan',0 UNION ALL SELECT 'BIZ','fin.invoice',0

  UNION ALL SELECT 'MERCH','biz.order',1 UNION ALL SELECT 'MERCH','prod.sample',1
  UNION ALL SELECT 'MERCH','biz.purchase',1 UNION ALL SELECT 'MERCH','prod.plan',1
  UNION ALL SELECT 'MERCH','sh.delivery',1
  UNION ALL SELECT 'MERCH','prod.qc-record',1 UNION ALL SELECT 'MERCH','st.stock',0
  UNION ALL SELECT 'MERCH','base.style',0 UNION ALL SELECT 'MERCH','base.process',0
  UNION ALL SELECT 'MERCH','base.material',0 UNION ALL SELECT 'MERCH','base.style-process',0
  UNION ALL SELECT 'MERCH','base.style-material',0

  UNION ALL SELECT 'PATTERN','prod.sample',1 UNION ALL SELECT 'PATTERN','prod.plan',0
  UNION ALL SELECT 'PATTERN','base.style',1 UNION ALL SELECT 'PATTERN','base.process',1
  UNION ALL SELECT 'PATTERN','base.material',1 UNION ALL SELECT 'PATTERN','base.style-process',1
  UNION ALL SELECT 'PATTERN','base.style-material',1

  UNION ALL SELECT 'BUYER','biz.purchase',1 UNION ALL SELECT 'BUYER','biz.purchase-receipt',1
  UNION ALL SELECT 'BUYER','base.supplier',1 UNION ALL SELECT 'BUYER','base.material',1
  UNION ALL SELECT 'BUYER','base.bank',0 UNION ALL SELECT 'BUYER','st.stock',0

  UNION ALL SELECT 'WAREHOUSE','biz.purchase',0 UNION ALL SELECT 'WAREHOUSE','biz.purchase-receipt',1
  UNION ALL SELECT 'WAREHOUSE','sh.delivery',1
  UNION ALL SELECT 'WAREHOUSE','st.warehouse',1 UNION ALL SELECT 'WAREHOUSE','st.stock',1
  UNION ALL SELECT 'WAREHOUSE','st.flow',1 UNION ALL SELECT 'WAREHOUSE','prod.plan',0

  UNION ALL SELECT 'LEADER','prod.plan',1 UNION ALL SELECT 'LEADER','prod.cutting',1
  UNION ALL SELECT 'LEADER','prod.sewing',1 UNION ALL SELECT 'LEADER','prod.trimming',1
  UNION ALL SELECT 'LEADER','prod.ironing',1 UNION ALL SELECT 'LEADER','prod.packing',1
  UNION ALL SELECT 'LEADER','prod.task',1 UNION ALL SELECT 'LEADER','prod.qc-record',0
  UNION ALL SELECT 'LEADER','wage.entry',1 UNION ALL SELECT 'LEADER','wage.report',1
  UNION ALL SELECT 'LEADER','wage.bill',1 UNION ALL SELECT 'LEADER','st.stock',0

  UNION ALL SELECT 'WORKER','wage.entry',1 UNION ALL SELECT 'WORKER','wage.report',0
  UNION ALL SELECT 'WORKER','prod.task',0 UNION ALL SELECT 'WORKER','system.employee',0

  UNION ALL SELECT 'QC','prod.qc-record',1 UNION ALL SELECT 'QC','prod.plan',0
  UNION ALL SELECT 'QC','prod.cutting',0 UNION ALL SELECT 'QC','prod.sewing',0
  UNION ALL SELECT 'QC','prod.trimming',0 UNION ALL SELECT 'QC','prod.ironing',0
  UNION ALL SELECT 'QC','prod.packing',0 UNION ALL SELECT 'QC','prod.qc',1

  UNION ALL SELECT 'FIN','fin.settle',1 UNION ALL SELECT 'FIN','fin.flow',1
  UNION ALL SELECT 'FIN','fin.receivable',0 UNION ALL SELECT 'FIN','fin.payable',0
  UNION ALL SELECT 'FIN','fin.plan',1 UNION ALL SELECT 'FIN','fin.invoice',1
  UNION ALL SELECT 'FIN','wage.bill',1 UNION ALL SELECT 'FIN','wage.batch',1
  UNION ALL SELECT 'FIN','wage.payment',1 UNION ALL SELECT 'FIN','biz.order',0
  UNION ALL SELECT 'FIN','biz.purchase',0 UNION ALL SELECT 'FIN','base.bank',1
  UNION ALL SELECT 'FIN','sh.delivery',0

  UNION ALL SELECT 'LABOR','wage.entry',1 UNION ALL SELECT 'LABOR','wage.report',1
  UNION ALL SELECT 'LABOR','wage.bill',1 UNION ALL SELECT 'LABOR','wage.batch',1
  UNION ALL SELECT 'LABOR','wage.payment',1 UNION ALL SELECT 'LABOR','system.employee',0

  UNION ALL SELECT 'BANK_CASHIER','fin.flow',1 UNION ALL SELECT 'BANK_CASHIER','fin.plan',1
  UNION ALL SELECT 'BANK_CASHIER','fin.receivable',0 UNION ALL SELECT 'BANK_CASHIER','fin.payable',0
  UNION ALL SELECT 'BANK_CASHIER','fin.settle',0 UNION ALL SELECT 'BANK_CASHIER','fin.invoice',0
  UNION ALL SELECT 'CASH_CASHIER','fin.flow',1 UNION ALL SELECT 'CASH_CASHIER','fin.plan',1
  UNION ALL SELECT 'CASH_CASHIER','fin.receivable',0 UNION ALL SELECT 'CASH_CASHIER','fin.payable',0
  UNION ALL SELECT 'CASH_CASHIER','fin.settle',0 UNION ALL SELECT 'CASH_CASHIER','fin.invoice',0

  UNION ALL SELECT 'EQUIPMENT','dv.device',1 UNION ALL SELECT 'EQUIPMENT','dv.device-log',1
  UNION ALL SELECT 'EQUIPMENT','base.common',0
  UNION ALL SELECT 'SAFETY','dv.device',0 UNION ALL SELECT 'SAFETY','dv.device-log',0
  UNION ALL SELECT 'SAFETY','misc.order',1
) m
JOIN ct_gm.t_ct_role r ON r.role_code=m.role_code AND r.status=1 AND r.is_del=0
JOIN ct_gm.t_ct_page p ON p.page_code=m.page_code AND p.status=1 AND p.is_del=0
JOIN (
  SELECT 'view' action_code,0 write_action
  UNION ALL SELECT 'add',1 UNION ALL SELECT 'edit',1 UNION ALL SELECT 'delete',1 UNION ALL SELECT 'approve',1
) a ON a.write_action=0 OR m.write_scope=1;

-- 项目负责人 chenzhiyuan 同时授予系统管理员角色，确保管理入口可用。
INSERT IGNORE INTO ct_gm.t_ct_staff_role
(staff_id,role_id,grant_type,status,remark,created_at,updated_at,is_del)
SELECT s.staff_id,r.role_id,1,1,'项目负责人管理员授权',NOW(),NOW(),0
FROM ct_gm.t_ct_staff s JOIN ct_gm.t_ct_role r ON r.role_code='ADMIN'
WHERE s.login_name='chenzhiyuan';

SELECT r.role_code,COUNT(DISTINCT p.page_id) page_count,COUNT(*) action_count
FROM ct_gm.t_ct_permission perm
JOIN ct_gm.t_ct_role r ON r.role_id=perm.subject_id AND perm.subject_type=1
JOIN ct_gm.t_ct_page p ON p.page_id=perm.page_id
WHERE perm.oper_state=1 AND perm.is_del=0
GROUP BY r.role_id,r.role_code ORDER BY r.role_id;
