-- ============================================================
-- 清理「计件工资演示数据」
-- 删除 12-piece-wage-demo-data.sql 造出来的全部记录
-- 只删本演示批次（订单 SO20261130001 / 单号 MR2026113000x）
-- ============================================================
SET NAMES utf8mb4;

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

SELECT '已清理演示订单 SO20261130001 及其计划/任务/小工序/领料/报工数据' AS result;
