-- 走查收尾：恢复演示数据 + 清理测试单据
-- 1. 恢复计划6（走查中报满 150 件造成的进度变化）
UPDATE t_pl_plan_process SET qty_done = 0, status = 1 WHERE plan_process_id IN (4, 5, 6);
UPDATE t_pl_task SET qty_done = 0, status = 2 WHERE task_id = 19;
DELETE FROM t_pr_report WHERE report_no = 'RG20261130006';

-- 2. 删除走查新建的报工
DELETE FROM t_pr_report WHERE report_no IN ('RG20261130004', 'RG20261130005');

-- 3. 删除走查计划 8/9 及其任务、领料单
DELETE FROM t_pl_material_req WHERE prod_plan_id IN (8, 9);
DELETE FROM t_pl_task WHERE prod_plan_id IN (8, 9);
DELETE FROM t_pl_plan_process WHERE prod_plan_id IN (8, 9);
DELETE FROM t_pl_prod_plan WHERE prod_plan_id IN (8, 9);

-- 4. 删除走查出入库流水与补的库存行
DELETE FROM t_st_flow WHERE flow_no IN ('IO202611300001', 'IO202611300002');
DELETE FROM t_st_stock WHERE item_code = 'M001' AND warehouse_id = 2;

-- 5. 删除走查样衣与订单
DELETE FROM t_sm_sample_log WHERE sample_id IN (6, 7);
DELETE FROM t_sm_sample WHERE sample_id IN (6, 7);
DELETE FROM t_od_order_status_log WHERE order_id IN (12, 13);
DELETE FROM t_od_order_item WHERE order_id IN (12, 13);
DELETE FROM t_od_order WHERE order_id IN (12, 13);

-- 6. 校验
SELECT prod_plan_id, status FROM t_pl_prod_plan ORDER BY prod_plan_id;
SELECT plan_process_id, prod_plan_id, qty_done, status FROM t_pl_plan_process ORDER BY plan_process_id;
SELECT order_id, order_no, status FROM t_od_order;
SELECT COUNT(*) AS flow_cnt FROM t_st_flow;
SELECT item_code, qty_on_hand FROM t_st_stock;
