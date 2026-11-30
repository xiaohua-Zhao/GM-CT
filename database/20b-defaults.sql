SELECT table_name, column_name, column_default, is_nullable
FROM information_schema.columns
WHERE table_schema='ct_gm' AND table_name IN ('t_sys_style_process','t_sys_style_material','t_sys_style')
  AND column_name IN ('is_del','status','eff_date','seq_no','created_at','updated_at','piece_price','difficulty_rate','is_outsource','part','unit','unit_consume','loss_rate','is_main')
ORDER BY table_name, ordinal_position;
SELECT 'SAMPLE_PROC' AS tag, style_process_id, style_id, process_id, process_name, seq_no, piece_price, difficulty_rate, is_outsource, eff_date, status, is_del, created_at
FROM ct_gm.t_sys_style_process ORDER BY style_process_id LIMIT 3;
