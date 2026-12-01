-- ============================================================
-- 订单审核与可做性评审合并后的历史数据兼容
-- 旧流程可能产生 status=2（已审核）但 review_result=0（未评审）的卡单，
-- 统一流程下将其退回初始状态，要求重新执行一次“审核/评审”。
-- ============================================================
UPDATE ct_gm.t_od_order
SET status = 1,
    audit_remark = CONCAT(COALESCE(audit_remark, ''), CASE WHEN audit_remark IS NULL OR audit_remark='' THEN '' ELSE '；' END, '系统升级：请重新执行审核/评审'),
    updated_at = NOW()
WHERE status = 2
  AND review_result = 0
  AND is_del = 0;

SELECT order_id, order_no, status, review_result, audit_remark
FROM ct_gm.t_od_order
WHERE status = 2 AND review_result = 0 AND is_del = 0;
