-- ============================================================
-- 计件工资演示数据（从订单开始，全链路）
-- 订单 SO20261130001（150 件，款号 A-01 秋冬夹克）
--   ├─ 生产计划 PP20261130001（100 件，先建）
--   └─ 生产计划 PP20261130002（ 50 件，后建）
-- 每个计划 5 道工序任务：裁剪 / 缝制 / 剪线 / 整烫 / 包装
-- 缝制任务下拆 3 个小工序：上领缝合 / 上袖缝合 / 侧缝合缝
-- 报工 2026-11-26 ~ 11-30，共 12 行，金额合计 318.00 元
--
-- 口径与代码实现严格一致：
--   · 多计划分配：按「先创建的计划」优先填满，溢出到下一个计划
--   · 小工序齐套：任务已完成数 = min(各小工序已完成数)
--   · 报工录入即生效：status = 2（已审批）
--   · 单价取款式工序价 × 难度系数，快照落报工行
--
-- 可重复执行（先按订单号清理本次数据再插入）
-- ============================================================
SET NAMES utf8mb4;

-- ---------- 0. 清理上次的同一批演示数据 ----------
DELETE FROM ct_gm.t_pr_report
 WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001');

DELETE FROM ct_gm.t_pl_task_sub
 WHERE prod_plan_id IN (
   SELECT prod_plan_id FROM ct_gm.t_pl_prod_plan
    WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001'));

DELETE FROM ct_gm.t_pl_task
 WHERE prod_plan_id IN (
   SELECT prod_plan_id FROM ct_gm.t_pl_prod_plan
    WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001'));

DELETE FROM ct_gm.t_pl_material_req
 WHERE prod_plan_id IN (
   SELECT prod_plan_id FROM ct_gm.t_pl_prod_plan
    WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001'))
    OR req_no IN ('MR20261130001', 'MR20261130002');

DELETE FROM ct_gm.t_pl_prod_plan
 WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001');

DELETE FROM ct_gm.t_od_order_item
 WHERE order_id IN (SELECT order_id FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001');

DELETE FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001';

-- ---------- 1. 工序字典：3 个缝制小工序 ----------
INSERT INTO ct_gm.t_sys_process (process_code, process_name, process_type, dept_id, std_minute, base_price, is_key, sort_no, status, remark)
SELECT 'P006', '上领缝合', 2, 1, 3.20, 0.9000, 0, 11, 1, '计件工资演示数据' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_process p WHERE p.process_code = 'P006' AND p.is_del = 0);

INSERT INTO ct_gm.t_sys_process (process_code, process_name, process_type, dept_id, std_minute, base_price, is_key, sort_no, status, remark)
SELECT 'P007', '上袖缝合', 2, 1, 2.80, 0.8000, 0, 12, 1, '计件工资演示数据' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_process p WHERE p.process_code = 'P007' AND p.is_del = 0);

INSERT INTO ct_gm.t_sys_process (process_code, process_name, process_type, dept_id, std_minute, base_price, is_key, sort_no, status, remark)
SELECT 'P008', '侧缝合缝', 2, 1, 2.50, 0.7000, 0, 13, 1, '计件工资演示数据' FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_process p WHERE p.process_code = 'P008' AND p.is_del = 0);

-- ---------- 2. 款式工序（款号 A-01，style_id = 1，生效日 2026-01-01）----------
INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 1, 4.00, 1.2000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P001' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 2, 3.20, 0.9000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P006' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 3, 2.80, 0.8000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P007' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 4, 2.50, 0.7000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P008' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 5, 2.00, 0.3000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P003' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 6, 3.00, 0.8000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P004' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

INSERT INTO ct_gm.t_sys_style_process (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status)
SELECT 1, p.process_id, p.process_name, 7, 1.80, 0.5000, 1.00, 0, '2026-01-01', 1
  FROM ct_gm.t_sys_process p
 WHERE p.process_code = 'P005' AND p.is_del = 0
   AND NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_style_process s
                    WHERE s.style_id = 1 AND s.process_id = p.process_id AND s.eff_date = '2026-01-01');

-- ---------- 3. 销售订单 ----------
INSERT INTO ct_gm.t_od_order
  (order_no, order_type, unit_id, order_date, start_date, delivery_date_plan, currency,
   qty_total, amount_total, tax_rate, amount_tax, cost_plan, is_producible, status,
   review_result, review_by, review_time, dept_id, remark, created_by)
VALUES
  ('SO20261130001', 1, 1, '2026-11-30', '2026-11-30', '2026-12-20', 'CNY',
   150.00, 3900.00, 0.1300, 448.67, 0.00, 1, 11,
   1, 1, NOW(), 2, '[TEST] 计件工资演示订单', 1);

SET @order_id = LAST_INSERT_ID();

INSERT INTO ct_gm.t_od_order_item
  (order_id, item_no, style_id, style_code, color, size, qty, unit_price, amount,
   tax_rate, delivery_date_plan, created_by)
VALUES
  (@order_id, '1', 1, 'A-01', '藏青', 'M', 150.00, 26.0000, 3900.00, 0.1300, '2026-12-20', 1);

-- ---------- 4. 生产计划（先建 100 件，后建 50 件）----------
INSERT INTO ct_gm.t_pl_prod_plan
  (prod_plan_no, order_id, prod_qty, prod_process, start_date, end_date, status,
   planner_id, release_by, release_time, dept_id, remark, created_by)
VALUES
  ('PP20261130001', @order_id, 100.00, 1, '2026-11-26', '2026-12-10', 3,
   1, 1, '2026-11-26 08:30:00', 1, '[TEST] 首批 100 件', 1);
SET @plan1 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_prod_plan
  (prod_plan_no, order_id, prod_qty, prod_process, start_date, end_date, status,
   planner_id, release_by, release_time, dept_id, remark, created_by)
VALUES
  ('PP20261130002', @order_id, 50.00, 1, '2026-11-28', '2026-12-15', 3,
   1, 1, '2026-11-28 08:30:00', 1, '[TEST] 追单 50 件', 1);
SET @plan2 = LAST_INSERT_ID();

-- ---------- 5. 工序任务（每个计划 5 道工序）----------
-- 计划1
INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan1, 'PT20261130011', 1, 1, 1, 8, 5, 1, '2026-11-26 08:40:00', 8, '2026-11-26 08:50:00',
  '2026-11-26 09:00:00', 100.00, 100.00, '2026-11-26', '2026-12-10', 1);
SET @t1_1 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan1, 'PT20261130012', 2, 2, 1, 8, 4, 1, '2026-11-26 08:40:00', 8, '2026-11-26 08:50:00',
  '2026-11-27 08:30:00', 100.00, 40.00, '2026-11-27', '2026-12-05', 1);
SET @t1_2 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan1, 'PT20261130013', 3, 3, 1, 8, 4, 1, '2026-11-26 08:40:00', 8, '2026-11-26 08:50:00',
  '2026-11-30 09:00:00', 100.00, 50.00, '2026-11-30', '2026-12-06', 1);
SET @t1_3 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan1, 'PT20261130014', 4, 4, 1, 8, 4, 1, '2026-11-26 08:40:00', 8, '2026-11-26 08:50:00',
  '2026-11-30 13:00:00', 100.00, 60.00, '2026-11-30', '2026-12-08', 1);
SET @t1_4 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan1, 'PT20261130015', 5, 5, 1, 8, 4, 1, '2026-11-26 08:40:00', 8, '2026-11-26 08:50:00',
  '2026-11-30 15:00:00', 100.00, 30.00, '2026-11-30', '2026-12-10', 1);
SET @t1_5 = LAST_INSERT_ID();

-- 计划2（裁剪已报 20 件，其余待生产）
INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, actual_start_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan2, 'PT20261130021', 1, 1, 1, 8, 4, 1, '2026-11-28 08:40:00', 8, '2026-11-28 08:50:00',
  '2026-11-27 14:00:00', 50.00, 20.00, '2026-11-27', '2026-12-15', 1);
SET @t2_1 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan2, 'PT20261130022', 2, 2, 1, 8, 2, 1, '2026-11-28 08:40:00', 8, '2026-11-28 08:50:00',
  50.00, 0.00, '2026-12-01', '2026-12-10', 1);
SET @t2_2 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan2, 'PT20261130023', 3, 3, 1, 8, 2, 1, '2026-11-28 08:40:00', 8, '2026-11-28 08:50:00',
  50.00, 0.00, '2026-12-10', '2026-12-13', 1);
SET @t2_3 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan2, 'PT20261130024', 4, 4, 1, 8, 2, 1, '2026-11-28 08:40:00', 8, '2026-11-28 08:50:00',
  50.00, 0.00, '2026-12-12', '2026-12-14', 1);
SET @t2_4 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task (prod_plan_id, task_no, seq_no, process_stage, dept_id, leader_id, status,
  issued_by, issued_at, claimed_by, claimed_at, qty_plan, qty_done,
  start_date_plan, end_date_plan, created_by)
VALUES (@plan2, 'PT20261130025', 5, 5, 1, 8, 2, 1, '2026-11-28 08:40:00', 8, '2026-11-28 08:50:00',
  50.00, 0.00, '2026-12-14', '2026-12-15', 1);
SET @t2_5 = LAST_INSERT_ID();

-- ---------- 6. 缝制小工序（每计划 3 个）----------
SET @sp1 = (SELECT MIN(style_process_id) FROM ct_gm.t_sys_style_process
             WHERE style_id = 1 AND eff_date = '2026-01-01'
               AND process_id = (SELECT process_id FROM ct_gm.t_sys_process WHERE process_code = 'P006'));
SET @sp2 = (SELECT MIN(style_process_id) FROM ct_gm.t_sys_style_process
             WHERE style_id = 1 AND eff_date = '2026-01-01'
               AND process_id = (SELECT process_id FROM ct_gm.t_sys_process WHERE process_code = 'P007'));
SET @sp3 = (SELECT MIN(style_process_id) FROM ct_gm.t_sys_style_process
             WHERE style_id = 1 AND eff_date = '2026-01-01'
               AND process_id = (SELECT process_id FROM ct_gm.t_sys_process WHERE process_code = 'P008'));

-- 计划1：各 40 件已完成
INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t1_2, @plan1, @sp1, 1, '上领缝合', 2, 100.00, 40.00, 0.9000, 2, '[TEST]', 1);
SET @s1_1 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t1_2, @plan1, @sp2, 2, '上袖缝合', 2, 100.00, 40.00, 0.8000, 2, '[TEST]', 1);
SET @s1_2 = LAST_INSERT_ID();

INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t1_2, @plan1, @sp3, 3, '侧缝合缝', 2, 100.00, 40.00, 0.7000, 2, '[TEST]', 1);
SET @s1_3 = LAST_INSERT_ID();

-- 计划2：尚未开工
INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t2_2, @plan2, @sp1, 1, '上领缝合', 2, 50.00, 0.00, 0.9000, 1, '[TEST]', 1);
INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t2_2, @plan2, @sp2, 2, '上袖缝合', 2, 50.00, 0.00, 0.8000, 1, '[TEST]', 1);
INSERT INTO ct_gm.t_pl_task_sub (task_id, prod_plan_id, style_process_id, sub_seq, sub_name, process_stage, qty_plan, qty_done, price, status, remark, created_by)
VALUES (@t2_2, @plan2, @sp3, 3, '侧缝合缝', 2, 50.00, 0.00, 0.7000, 1, '[TEST]', 1);

-- ---------- 7. 领料单（每计划一张，已领料）----------
INSERT INTO ct_gm.t_pl_material_req
  (dept_id, req_no, seq_no, prod_plan_id, order_id, req_type, req_date, applicant_id, warehouse_id, issue_date,
   status, material_id, part, color, unit, qty_req, qty_issued, price, amount, remark, created_by)
VALUES
  (1, 'MR20261130001', 1, @plan1, @order_id, 1, '2026-11-26', 8, 2, '2026-11-26',
   4, 1, '整件', '藏青', '米', 120.00, 120.00, 0.0000, 0.00, '[TEST] 面料', 1),
  (1, 'MR20261130001', 2, @plan1, @order_id, 2, '2026-11-26', 8, 2, '2026-11-26',
   4, 3, '整件', '藏青', '条', 100.00, 100.00, 0.0000, 0.00, '[TEST] 拉链', 1),
  (1, 'MR20261130002', 1, @plan2, @order_id, 1, '2026-11-28', 8, 2, '2026-11-28',
   4, 1, '整件', '藏青', '米', 60.00, 60.00, 0.0000, 0.00, '[TEST] 面料', 1);

-- ---------- 8. 报工流水（2026-11-26 ~ 11-30）----------
-- 11-26 裁剪：60 + 40 = 100（填满计划1）
INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261126001',1,@plan1,@t1_1,NULL,@order_id,1,8,5,'2026-11-26',60.00,0.00,1.2000,72.00,2,'[TEST] 裁剪',8),
       (1,'RG20261126001',2,@plan1,@t1_1,NULL,@order_id,1,8,6,'2026-11-26',40.00,0.00,1.2000,48.00,2,'[TEST] 裁剪',8);

-- 11-27 缝制·上领 25 + 15 = 40；裁剪溢出 20 件到计划2
INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261127001',1,@plan1,@t1_2,@s1_1,@order_id,2,8,5,'2026-11-27',25.00,0.00,0.9000,22.50,2,'[TEST] 上领缝合',8),
       (1,'RG20261127001',2,@plan1,@t1_2,@s1_1,@order_id,2,8,6,'2026-11-27',15.00,0.00,0.9000,13.50,2,'[TEST] 上领缝合',8),
       (1,'RG20261127002',1,@plan2,@t2_1,NULL,@order_id,1,8,5,'2026-11-27',20.00,0.00,1.2000,24.00,2,'[TEST] 裁剪溢出到计划2',8);

-- 11-28 缝制·上袖 24 + 16 = 40
INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261128001',1,@plan1,@t1_2,@s1_2,@order_id,2,8,5,'2026-11-28',24.00,0.00,0.8000,19.20,2,'[TEST] 上袖缝合',8),
       (1,'RG20261128001',2,@plan1,@t1_2,@s1_2,@order_id,2,8,7,'2026-11-28',16.00,0.00,0.8000,12.80,2,'[TEST] 上袖缝合',8);

-- 11-29 缝制·侧缝 18 + 22 = 40，此时 3 个小工序齐 40 件 → 缝制任务进度 40
INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261129001',1,@plan1,@t1_2,@s1_3,@order_id,2,8,5,'2026-11-29',18.00,0.00,0.7000,12.60,2,'[TEST] 侧缝合缝',8),
       (1,'RG20261129001',2,@plan1,@t1_2,@s1_3,@order_id,2,8,7,'2026-11-29',22.00,0.00,0.7000,15.40,2,'[TEST] 侧缝合缝',8);

-- 11-30 剪线 50 / 整烫 60 / 包装 30（都落计划1）
INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261130001',1,@plan1,@t1_3,NULL,@order_id,3,8,9,'2026-11-30',50.00,0.00,0.3000,15.00,2,'[TEST] 剪线',8);

INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261130002',1,@plan1,@t1_4,NULL,@order_id,4,8,5,'2026-11-30',60.00,0.00,0.8000,48.00,2,'[TEST] 整烫',8);

INSERT INTO ct_gm.t_pr_report (dept_id, report_no, seq_no, prod_plan_id, task_id, sub_id, order_id, process_stage,
  leader_id, staff_id, work_date, qty, qty_reject, price, amount, status, remark, created_by)
VALUES (1,'RG20261130003',1,@plan1,@t1_5,NULL,@order_id,5,8,6,'2026-11-30',30.00,0.00,0.5000,15.00,2,'[TEST] 包装',8);

-- ---------- 9. 计划进度回写（与报工结果一致）----------
-- 计划1：裁剪 100/100 完成；缝制 40（三小工序齐套）；剪线 50；整烫 60；包装 30
UPDATE ct_gm.t_pl_task SET qty_done = 100.00, status = 5, actual_finish_at = '2026-11-26 18:00:00' WHERE task_id = @t1_1;
UPDATE ct_gm.t_pl_task SET qty_done = 40.00, status = 4 WHERE task_id = @t1_2;
UPDATE ct_gm.t_pl_task SET qty_done = 50.00, status = 4 WHERE task_id = @t1_3;
UPDATE ct_gm.t_pl_task SET qty_done = 60.00, status = 4 WHERE task_id = @t1_4;
UPDATE ct_gm.t_pl_task SET qty_done = 30.00, status = 4 WHERE task_id = @t1_5;
-- 计划2：裁剪 20；其余待生产
UPDATE ct_gm.t_pl_task SET qty_done = 20.00, status = 4 WHERE task_id = @t2_1;

-- ---------- 10. 编码序列同步（避免页面新建单据与演示数据重号）----------
INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 12, '20261130', 2, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 12 AND period_key = '20261130');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 2, version = version + 1 WHERE rule_id = 12 AND period_key = '20261130';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 13, '20261130', 10, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 13 AND period_key = '20261130');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 10, version = version + 1 WHERE rule_id = 13 AND period_key = '20261130';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 26, '20261130', 2, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 26 AND period_key = '20261130');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 2, version = version + 1 WHERE rule_id = 26 AND period_key = '20261130';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 19, '20261126', 2, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 19 AND period_key = '20261126');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 2, version = version + 1 WHERE rule_id = 19 AND period_key = '20261126';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 19, '20261127', 2, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 19 AND period_key = '20261127');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 2, version = version + 1 WHERE rule_id = 19 AND period_key = '20261127';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 19, '20261128', 1, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 19 AND period_key = '20261128');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 1, version = version + 1 WHERE rule_id = 19 AND period_key = '20261128';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 19, '20261129', 1, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 19 AND period_key = '20261129');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 1, version = version + 1 WHERE rule_id = 19 AND period_key = '20261129';

INSERT INTO ct_gm.t_sys_code_sequence (rule_id, period_key, current_value, version, created_at, updated_at, is_del)
SELECT 19, '20261130', 3, 0, NOW(), NOW(), 0 FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM ct_gm.t_sys_code_sequence WHERE rule_id = 19 AND period_key = '20261130');
UPDATE ct_gm.t_sys_code_sequence SET current_value = 3, version = version + 1 WHERE rule_id = 19 AND period_key = '20261130';

-- ---------- 11. 结果核对 ----------
SELECT '=== 订单 ===' AS step;
SELECT order_id, order_no, qty_total, amount_total, status FROM ct_gm.t_od_order WHERE order_no = 'SO20261130001';

SELECT '=== 计划 ===' AS step;
SELECT p.prod_plan_id, p.prod_plan_no, p.prod_qty, p.status,
       IFNULL((SELECT SUM(t.qty_done) FROM ct_gm.t_pl_task t WHERE t.prod_plan_id = p.prod_plan_id),0) AS sum_task_done,
       IFNULL((SELECT SUM(t.qty_plan) FROM ct_gm.t_pl_task t WHERE t.prod_plan_id = p.prod_plan_id),0) AS sum_task_plan
  FROM ct_gm.t_pl_prod_plan p WHERE p.order_id = @order_id ORDER BY p.prod_plan_id;

SELECT '=== 工序任务与进度 ===' AS step;
SELECT t.task_id, t.prod_plan_id, t.task_no, t.process_stage, t.qty_plan, t.qty_done,
       ROUND(t.qty_done / NULLIF(t.qty_plan,0) * 100, 2) AS task_rate,
       (SELECT COUNT(*) FROM ct_gm.t_pl_task_sub s WHERE s.task_id = t.task_id) AS sub_cnt,
       t.status
  FROM ct_gm.t_pl_task t
 WHERE t.prod_plan_id IN (@plan1, @plan2)
 ORDER BY t.prod_plan_id, t.process_stage;

SELECT '=== 小工序 ===' AS step;
SELECT s.sub_id, s.prod_plan_id, s.sub_seq, s.sub_name, s.qty_plan, s.qty_done, s.price, s.status
  FROM ct_gm.t_pl_task_sub s WHERE s.prod_plan_id IN (@plan1, @plan2)
 ORDER BY s.prod_plan_id, s.sub_seq;

SELECT '=== 报工流水（按工人汇总）===' AS step;
SELECT r.staff_id, st.staff_name, COUNT(*) AS line_cnt,
       SUM(r.qty) AS qty_sum, SUM(r.amount) AS amount_sum
  FROM ct_gm.t_pr_report r
  LEFT JOIN ct_gm.t_ct_staff st ON st.staff_id = r.staff_id
 WHERE r.order_id = @order_id AND r.is_del = 0
 GROUP BY r.staff_id, st.staff_name
 ORDER BY amount_sum DESC;

SELECT '=== 报工合计 ===' AS step;
SELECT COUNT(*) AS line_cnt, SUM(qty) AS qty_sum, SUM(qty_reject) AS reject_sum, SUM(amount) AS amount_sum
  FROM ct_gm.t_pr_report WHERE order_id = @order_id AND is_del = 0;

SELECT '=== 领料单 ===' AS step;
SELECT m.req_no, m.seq_no, m.prod_plan_id, m.material_id, m.qty_req, m.qty_issued, m.status
  FROM ct_gm.t_pl_material_req m WHERE m.prod_plan_id IN (@plan1, @plan2) ORDER BY m.req_no, m.seq_no;
