-- 演示数据对齐：把两条演示计划的大工序改成与工序行一致的缝制(2)
UPDATE t_pl_prod_plan SET prod_process = 2 WHERE prod_plan_no IN ('PP20261130001','PP20261130002') AND is_del = 0;
SELECT prod_plan_id, prod_plan_no, prod_qty, prod_process, status FROM t_pl_prod_plan WHERE is_del = 0 ORDER BY prod_plan_id;
