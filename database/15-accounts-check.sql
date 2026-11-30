SELECT staff_id, staff_code, staff_name, status FROM t_ct_staff LIMIT 20;
SELECT TABLE_NAME, COLUMN_NAME, IS_NULLABLE, DATA_TYPE FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA='ct_gm' AND COLUMN_NAME IN ('password','login_name','username')
ORDER BY TABLE_NAME, COLUMN_NAME;
