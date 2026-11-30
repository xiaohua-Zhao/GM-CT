START TRANSACTION;
INSERT INTO ct_gm.t_sys_style_process
  (style_id, process_id, process_name, seq_no, std_minute, piece_price, difficulty_rate, is_outsource, eff_date, status, remark)
VALUES
  (1, 8, '侧缝合缝', 99, 0.00, 0.7000, 1.00, 0, '2026-11-30', 1, 'detail-write-test');
SELECT 'INSERT_OK' AS tag, style_process_id, style_id, process_id, process_name, seq_no, piece_price, eff_date, status, is_del FROM ct_gm.t_sys_style_process WHERE remark='detail-write-test';
SELECT 'BY_STYLE_ORDER' AS tag, style_process_id, process_id, process_name, seq_no, piece_price FROM ct_gm.t_sys_style_process WHERE style_id=1 AND is_del=0 ORDER BY seq_no, style_process_id;
ROLLBACK;
SELECT 'AFTER_ROLLBACK' AS tag, COUNT(*) AS cnt FROM ct_gm.t_sys_style_process WHERE remark='detail-write-test';
