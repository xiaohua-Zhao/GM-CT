SELECT s.staff_id, s.staff_name, s.staff_code, d.dept_name FROM t_ct_staff s JOIN t_ct_dept d ON d.dept_id=s.dept_id WHERE s.staff_id IN (2,3,8);
