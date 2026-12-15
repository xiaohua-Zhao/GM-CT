-- ============================================================
-- 财务报账管理：员工报账、上级审核、财务主管终审、报销付款
-- 适用：ct_gm，MySQL 5.7+
-- 可重复执行；ALTER TABLE 使用 information_schema 判断列是否存在。
-- ============================================================
SET NAMES utf8mb4;

-- 1. 员工默认上级审核人配置。
SET @has_staff_supervisor = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_ct_staff' AND COLUMN_NAME='supervisor_id'
);
SET @staff_column_sql = IF(@has_staff_supervisor = 0,
  'ALTER TABLE ct_gm.t_ct_staff ADD COLUMN supervisor_id bigint(20) DEFAULT NULL COMMENT ''默认上级审核人 关联 t_ct_staff'' AFTER dept_id, ADD KEY idx_staff_supervisor (supervisor_id)',
  'SELECT 1');
PREPARE staff_stmt FROM @staff_column_sql;
EXECUTE staff_stmt;
DEALLOCATE PREPARE staff_stmt;

-- 2. 报账主表、关联单据表和审批历史表。
CREATE TABLE IF NOT EXISTS ct_gm.t_fin_reimburse (
  reimburse_id bigint(20) NOT NULL AUTO_INCREMENT COMMENT '报账单主键',
  dept_id bigint(20) DEFAULT NULL COMMENT '归属部门',
  reimburse_no varchar(30) NOT NULL COMMENT '报账单号',
  reimburse_type tinyint(4) NOT NULL DEFAULT 1 COMMENT '报销类型，取 DICT:REIMBURSE_TYPE',
  amount decimal(14,2) NOT NULL DEFAULT 0.00 COMMENT '报销金额',
  fill_date date NOT NULL COMMENT '填写日期',
  item varchar(200) NOT NULL COMMENT '报销事项',
  reason varchar(1000) NOT NULL COMMENT '报销事由',
  applicant_id bigint(20) NOT NULL COMMENT '报账人，关联 t_ct_staff',
  applicant_name varchar(40) NOT NULL COMMENT '报账人姓名快照',
  supervisor_id bigint(20) NOT NULL COMMENT '上级审核人',
  supervisor_name varchar(40) NOT NULL COMMENT '上级审核人姓名快照',
  status tinyint(4) NOT NULL DEFAULT 10 COMMENT '10初始 20待上级审核 25已驳回 30待财务审核 40审核通过 50已报销',
  reject_stage tinyint(4) DEFAULT NULL COMMENT '驳回阶段 1上级 2财务',
  reject_reason varchar(500) DEFAULT NULL COMMENT '驳回原因',
  reject_by bigint(20) DEFAULT NULL COMMENT '驳回人',
  reject_time datetime DEFAULT NULL COMMENT '驳回时间',
  submit_time datetime DEFAULT NULL COMMENT '递交时间',
  supervisor_audit_time datetime DEFAULT NULL COMMENT '上级审核时间',
  finance_reviewer_id bigint(20) DEFAULT NULL COMMENT '财务审核人',
  finance_reviewer_name varchar(40) DEFAULT NULL COMMENT '财务审核人姓名快照',
  finance_audit_time datetime DEFAULT NULL COMMENT '财务审核时间',
  reimbursed_by bigint(20) DEFAULT NULL COMMENT '报销确认人',
  reimbursed_at datetime DEFAULT NULL COMMENT '报销确认时间',
  pay_method tinyint(4) DEFAULT 5 COMMENT '付款方式',
  account_id bigint(20) DEFAULT NULL COMMENT '付款账户',
  payment_flow_id bigint(20) DEFAULT NULL COMMENT '生成的付款流水ID',
  attach_count int(11) NOT NULL DEFAULT 0 COMMENT '附件数量',
  remark varchar(500) DEFAULT NULL COMMENT '备注',
  created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by bigint(20) DEFAULT NULL,
  is_del tinyint(4) NOT NULL DEFAULT 0,
  PRIMARY KEY (reimburse_id),
  UNIQUE KEY uk_reimburse_no (reimburse_no),
  KEY idx_reimburse_applicant (applicant_id),
  KEY idx_reimburse_supervisor (supervisor_id),
  KEY idx_reimburse_status (status),
  KEY idx_reimburse_finance (finance_reviewer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账单表';

CREATE TABLE IF NOT EXISTS ct_gm.t_fin_reimburse_relation (
  relation_id bigint(20) NOT NULL AUTO_INCREMENT,
  reimburse_id bigint(20) NOT NULL,
  related_type tinyint(4) NOT NULL COMMENT '1订单 2采购单 3其他订单',
  related_id bigint(20) NOT NULL,
  related_no varchar(40) DEFAULT NULL,
  related_name varchar(100) DEFAULT NULL,
  created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_by bigint(20) DEFAULT NULL,
  is_del tinyint(4) NOT NULL DEFAULT 0,
  PRIMARY KEY (relation_id),
  KEY idx_reimburse_relation (reimburse_id),
  KEY idx_reimburse_related (related_type,related_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账关联单据表';

CREATE TABLE IF NOT EXISTS ct_gm.t_fin_reimburse_log (
  log_id bigint(20) NOT NULL AUTO_INCREMENT,
  reimburse_id bigint(20) NOT NULL,
  action_code varchar(30) NOT NULL,
  from_status tinyint(4) DEFAULT NULL,
  to_status tinyint(4) DEFAULT NULL,
  operator_id bigint(20) DEFAULT NULL,
  operator_name varchar(40) DEFAULT NULL,
  operator_role varchar(20) DEFAULT NULL,
  opinion varchar(500) DEFAULT NULL,
  acted_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (log_id),
  KEY idx_reimburse_log (reimburse_id,acted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报账审批历史表';

-- 3. 编码规则、字典和财务主管角色。
INSERT INTO ct_gm.t_sys_code_rule
  (rule_code,rule_name,biz_type,target_table,target_column,prefix,date_format,separator,sequence_length,sequence_start,sequence_step,reset_cycle,allow_manual,enabled,remark,created_at,updated_at,is_del)
VALUES
  ('CODE_FIN_REIMBURSE','报账单号','FIN_REIMBURSE','ct_gm.t_fin_reimburse','reimburse_no','RB','yyyyMMdd','',4,1,1,'DAY',0,1,'报账单号自动编码',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
  rule_name=VALUES(rule_name), target_table=VALUES(target_table), target_column=VALUES(target_column),
  prefix=VALUES(prefix), date_format=VALUES(date_format), separator=VALUES(separator),
  sequence_length=VALUES(sequence_length), reset_cycle=VALUES(reset_cycle), allow_manual=0,
  enabled=1, remark=VALUES(remark), updated_at=NOW(), is_del=0;

INSERT INTO ct_gm.t_sys_common
  (dict_type,dict_code,dict_name,sort_no,is_system,status,remark,created_at,updated_at,is_del)
VALUES
  ('REIMBURSE_TYPE','1','差旅费',10,1,1,'报销类型',NOW(),NOW(),0),
  ('REIMBURSE_TYPE','2','业务招待费',20,1,1,'报销类型',NOW(),NOW(),0),
  ('REIMBURSE_TYPE','3','办公费',30,1,1,'报销类型',NOW(),NOW(),0),
  ('REIMBURSE_TYPE','4','运输费',40,1,1,'报销类型',NOW(),NOW(),0),
  ('REIMBURSE_TYPE','5','采购垫付',50,1,1,'报销类型',NOW(),NOW(),0),
  ('REIMBURSE_TYPE','6','其他',60,1,1,'报销类型',NOW(),NOW(),0),
  ('ATTACH_BIZ_TYPE','reimburse','报账单',6,1,1,'附件业务类型',NOW(),NOW(),0),
  ('FLOW_SOURCE_TYPE','8','报账单',8,1,1,'资金流水来源',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
  dict_name=VALUES(dict_name), sort_no=VALUES(sort_no), status=1, remark=VALUES(remark), updated_at=NOW(), is_del=0;

INSERT INTO ct_gm.t_ct_role
  (role_code,role_name,role_type,data_scope,inherit_dept,status,sort_no,remark,created_at,updated_at,is_del)
VALUES
  ('FIN_MANAGER','财务主管',2,1,0,1,60,'报账财务终审和报销确认角色',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
  role_name=VALUES(role_name), role_type=VALUES(role_type), data_scope=VALUES(data_scope),
  inherit_dept=VALUES(inherit_dept), status=1, remark=VALUES(remark), updated_at=NOW(), is_del=0;

-- 4. 财务工作区新增报账管理页面。
INSERT INTO ct_gm.t_ct_page
  (page_code,page_name,module_code,route_path,page_type,parent_page_id,is_menu,icon,sort_no,status,remark,created_at,updated_at,is_del)
VALUES
  ('fin.reimbursement','报账管理','finance','/finance?tab=finance-reimbursements',1,NULL,0,'Tickets',226,1,'报账申请、上级审核、财务终审和付款流水',NOW(),NOW(),0)
ON DUPLICATE KEY UPDATE
  page_name=VALUES(page_name), module_code=VALUES(module_code), route_path=VALUES(route_path),
  page_type=VALUES(page_type), is_menu=VALUES(is_menu), icon=VALUES(icon), sort_no=VALUES(sort_no),
  status=1, remark=VALUES(remark), updated_at=NOW(), is_del=0;

-- 5. 所有启用角色默认可以使用报账页面；具体审批权限由服务按状态、指定审核人和 FIN_MANAGER 角色校验。
INSERT IGNORE INTO ct_gm.t_ct_permission
  (subject_type,subject_id,page_id,action_code,oper_state,grant_source,remark,created_at,updated_at,is_del)
SELECT 1, r.role_id, p.page_id, a.action_code, 1, 3, '报账页面默认授权', NOW(), NOW(), 0
FROM ct_gm.t_ct_role r
JOIN ct_gm.t_ct_page p ON p.page_code='fin.reimbursement' AND p.status=1 AND p.is_del=0
JOIN (
  SELECT 'view' action_code UNION ALL SELECT 'add' UNION ALL SELECT 'edit'
  UNION ALL SELECT 'delete' UNION ALL SELECT 'approve'
) a
WHERE r.status=1 AND r.is_del=0;
