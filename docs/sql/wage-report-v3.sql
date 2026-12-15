-- ============================================================
-- 报工与工资单改造 v3 —— 数据库变更脚本
-- 目标库：ct_gm
-- 影响面：仅 t_wg_bill 一张表（+3 字段、换 1 个唯一索引、+2 个普通索引）
-- 其余为数据行（配置 1 条、部门路径修正、员工归组）
-- 执行前请先备份：mysqldump -uroot -p ct_gm t_wg_bill > t_wg_bill_bak.sql
-- ============================================================


-- ============================================================
-- 第一部分：DDL（必须执行）
-- ============================================================

-- 1.1 新增 3 个字段
ALTER TABLE t_wg_bill
  ADD COLUMN bill_type TINYINT(4) NOT NULL DEFAULT 1
      COMMENT '单据类型 1 月度结算 2 订单结算' AFTER period,
  ADD COLUMN order_id BIGINT(20) NULL
      COMMENT '关联订单，bill_type=2 时必填' AFTER bill_type,
  ADD COLUMN biz_key VARCHAR(64) NULL
      COMMENT '业务唯一键：月度 M|yyyy-MM|staffId；订单 O|orderId|staffId' AFTER order_id;

-- 1.2 回填存量数据（现有 5 张单均为月度单）
UPDATE t_wg_bill
   SET biz_key = CONCAT('M|', period, '|', staff_id)
 WHERE biz_key IS NULL OR biz_key = '';

-- 1.3 收紧为非空（回填后执行）
ALTER TABLE t_wg_bill
  MODIFY COLUMN biz_key VARCHAR(64) NOT NULL
      COMMENT '业务唯一键：月度 M|yyyy-MM|staffId；订单 O|orderId|staffId';

-- 1.4 换唯一约束
--     原 uk_period_staff(period, staff_id) 会锁死"一个月一人只能一张单"，
--     按订单生成时同一员工同月多单会直接报 Duplicate entry，必须换掉。
ALTER TABLE t_wg_bill
  DROP INDEX uk_period_staff,
  ADD UNIQUE KEY uk_bill_biz (biz_key),
  ADD KEY idx_bill_order (order_id),
  ADD KEY idx_period_staff (period, staff_id);


-- ============================================================
-- 第二部分：配置数据（必须执行，1 行）
-- ============================================================

-- 生产部定位配置：改 ext_value 即可切换生产部根部门，无需改代码
INSERT INTO t_sys_common
  (dict_type, dict_code, dict_name, ext_value, sort_no, is_system, status, is_del)
VALUES
  ('SYS_CONFIG', 'WAGE_PROD_DEPT', '计件工资-生产部部门编码', 'D1', 1, 1, 1, 0);

-- 校验：应返回 1 行
-- SELECT dict_code, ext_value FROM t_sys_common
--  WHERE dict_type='SYS_CONFIG' AND dict_code='WAGE_PROD_DEPT' AND is_del=0;


-- ============================================================
-- 第三部分：数据修正（可选，按真实人事执行）
-- ============================================================

-- 3.1 修正车缝一组路径与层级（当前是 '/'、level=1，会导致子树查询漏掉该组）
UPDATE t_ct_dept
   SET dept_path = '/D1/D1-02/D12', dept_level = 3
 WHERE dept_id = 11;

-- 3.2 补小组组长（示例：车缝组负责人 = 钱志强 8；按真实人事调整）
-- UPDATE t_ct_dept SET leader_staff_id = 8 WHERE dept_id = 8;

-- 3.3 员工归组（示例：需你提供真实名单，否则先不执行）
-- UPDATE t_ct_staff SET dept_id = 11 WHERE staff_name IN ('吴春燕');

-- 校验：看看每个小组现在有几个人
-- SELECT d.dept_id, d.dept_name, d.leader_staff_id, d.dept_path, COUNT(s.staff_id) AS 人数
--   FROM t_ct_dept d LEFT JOIN t_ct_staff s ON s.dept_id = d.dept_id AND s.is_del = 0
--  WHERE d.parent_id BETWEEN 1 AND 11 OR d.dept_id = 1
--  GROUP BY d.dept_id ORDER BY d.dept_id;


-- ============================================================
-- 说明：以下内容【不需要】改表结构
-- ============================================================
-- 1) 报工表 t_pr_report 字段完全够用：
--    dept_id / staff_id / plan_process_id / work_date / qty / qty_reject
--    / price / amount / status / auditor_id / audit_time / remark 均已存在
-- 2) 部门表 t_ct_dept 只用现有 leader_staff_id 判组长，不加字段
-- 3) 报工状态文案（待确认/已确认/已结算/已退回）来自 Java 枚举
--    BizEnums.PieceReportStatus，改代码即可，不动库
-- 4) 驳回原因复用 t_pr_report.remark
-- 5) 不新建系统配置表，复用 t_sys_common