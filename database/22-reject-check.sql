SELECT 'plan_cols' AS k, COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pl_prod_plan' ORDER BY ORDINAL_POSITION;
SELECT 'task_cols' AS k, COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_pl_task' ORDER BY ORDINAL_POSITION;
SELECT 'task_data' AS k, task_id, task_no, prod_plan_id, process_stage, status FROM t_pl_task ORDER BY task_id;
SELECT 'plan_data' AS k, prod_plan_id, prod_plan_no, prod_process, status FROM t_pl_prod_plan ORDER BY prod_plan_id;
SELECT 'pp_data' AS k, plan_process_id, prod_plan_id, process_stage, seq_no, process_name, status FROM t_pl_plan_process ORDER BY prod_plan_id, seq_no;
