SELECT prod_plan_id, prod_plan_no, order_id, prod_qty, prod_process, status
FROM t_pl_prod_plan
WHERE is_del = 0
ORDER BY prod_plan_id;
