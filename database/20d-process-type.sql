SELECT process_id, process_code, process_name, process_type, std_minute, base_price FROM ct_gm.t_sys_process ORDER BY process_id;
SELECT style_process_id, style_id, process_id, process_name, seq_no, piece_price FROM ct_gm.t_sys_style_process WHERE style_id=1 ORDER BY seq_no;
SELECT style_id, style_code, style_name, quote_price, sample_fee, status FROM ct_gm.t_sys_style;
