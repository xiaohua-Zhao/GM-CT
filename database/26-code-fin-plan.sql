-- 26-code-fin-plan.sql：收付款计划单号纳入后台自动生成，并关闭全部规则的手工编码开关。
INSERT INTO t_sys_code_rule
  (rule_code, rule_name, biz_type, target_table, target_column, prefix, date_format, `separator`,
   sequence_length, sequence_start, sequence_step, reset_cycle, allow_manual, enabled, remark)
SELECT 'CODE_FIN_PLAN', '收付款计划单号', 'FIN_PLAN', 't_fin_plan', 'plan_no', 'FP', 'yyyyMMdd', '', 4, 1, 1, 'DAY', 0, 1, '收付款计划单号自动编码'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM t_sys_code_rule WHERE biz_type = 'FIN_PLAN');

-- 所有编码统一由后台生成，不再允许手工输入。
UPDATE t_sys_code_rule SET allow_manual = 0, updated_at = NOW();

SELECT biz_type, prefix, sequence_length, allow_manual, enabled FROM t_sys_code_rule ORDER BY rule_id;
