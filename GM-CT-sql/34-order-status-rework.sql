-- ============================================================
-- 订单状态码统一重排
-- 10 初始 / 15 待复议 / 20 已审核 / 30 样衣生成中 / 40 样衣已完成
-- 50 待生产 / 60 生产中 / 70 生产完成
-- 兼容保留：80 已关闭 / 85 暂停 / 90 部分交付 / 95 已完成 / 96 延期
-- 可重复执行
-- ============================================================
SET NAMES utf8mb4;

UPDATE ct_gm.t_od_order
SET status = CASE status
  WHEN 1 THEN 10
  WHEN 2 THEN 20
  WHEN 3 THEN 60
  WHEN 4 THEN 90
  WHEN 5 THEN 95
  WHEN 6 THEN 96
  WHEN 7 THEN 85
  WHEN 8 THEN 80
  WHEN 9 THEN 15
  WHEN 11 THEN 50
  ELSE status
END,
updated_at=NOW()
WHERE status IN (1,2,3,4,5,6,7,8,9,11);

UPDATE ct_gm.t_od_order_status_log
SET from_status = CASE from_status
  WHEN 1 THEN 10
  WHEN 2 THEN 20
  WHEN 3 THEN 60
  WHEN 4 THEN 90
  WHEN 5 THEN 95
  WHEN 6 THEN 96
  WHEN 7 THEN 85
  WHEN 8 THEN 80
  WHEN 9 THEN 15
  WHEN 11 THEN 50
  ELSE from_status
END
WHERE from_status IN (1,2,3,4,5,6,7,8,9,11);

UPDATE ct_gm.t_od_order_status_log
SET to_status = CASE to_status
  WHEN 1 THEN 10
  WHEN 2 THEN 20
  WHEN 3 THEN 60
  WHEN 4 THEN 90
  WHEN 5 THEN 95
  WHEN 6 THEN 96
  WHEN 7 THEN 85
  WHEN 8 THEN 80
  WHEN 9 THEN 15
  WHEN 11 THEN 50
  ELSE to_status
END
WHERE to_status IN (1,2,3,4,5,6,7,8,9,11);

SELECT status, COUNT(*) AS total
FROM ct_gm.t_od_order
WHERE is_del=0
GROUP BY status
ORDER BY status;

SELECT from_status, to_status, COUNT(*) AS total
FROM ct_gm.t_od_order_status_log
GROUP BY from_status, to_status
ORDER BY from_status, to_status;
