SELECT 'dept_cols' AS k, COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_ct_dept' ORDER BY ORDINAL_POSITION;
SELECT 'staff_cols' AS k, COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_ct_staff' ORDER BY ORDINAL_POSITION;
SELECT 'order_cols' AS k, COLUMN_NAME, DATA_TYPE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='ct_gm' AND TABLE_NAME='t_od_order' ORDER BY ORDINAL_POSITION;
SELECT 'dept_data' AS k, dept_id, dept_name, dept_code FROM t_ct_dept;
SELECT 'staff_data' AS k, staff_id, staff_no, staff_name, dept_id, post_name, is_leader FROM t_ct_staff WHERE is_del=0;
