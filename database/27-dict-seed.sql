-- 27-dict-seed.sql：业务选项字典种子（公共信息管理维护，前端下拉从此取值）。
-- 幂等：按 dict_type + dict_code 判重，可重复执行；已存在的行用 UPDATE 对齐名称。
-- 状态类不走字典，走后端枚举（common/enums/BizEnums.java）。

INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_TYPE', '1', '内销订单', 1, 1, 1, 'ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '内销订单', sort_no = 1
WHERE dict_type = 'ORDER_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '内销订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_TYPE', '2', '加工单', 2, 1, 1, 'ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '加工单', sort_no = 2
WHERE dict_type = 'ORDER_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '加工单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_TYPE', '3', '返单', 3, 1, 1, 'ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '返单', sort_no = 3
WHERE dict_type = 'ORDER_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '返单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_CLOSE_REASON', '1', '成本', 1, 1, 1, 'ORDER_CLOSE_REASON'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '成本', sort_no = 1
WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '成本';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_CLOSE_REASON', '2', '交期', 2, 1, 1, 'ORDER_CLOSE_REASON'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '交期', sort_no = 2
WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '交期';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_CLOSE_REASON', '3', '客户取消', 3, 1, 1, 'ORDER_CLOSE_REASON'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '客户取消', sort_no = 3
WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '客户取消';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ORDER_CLOSE_REASON', '4', '其他', 4, 1, 1, 'ORDER_CLOSE_REASON'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 4
WHERE dict_type = 'ORDER_CLOSE_REASON' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SAMPLE_TYPE', '1', '初样', 1, 1, 1, 'SAMPLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '初样', sort_no = 1
WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '初样';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SAMPLE_TYPE', '2', '改样', 2, 1, 1, 'SAMPLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '改样', sort_no = 2
WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '改样';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SAMPLE_TYPE', '3', '产前样', 3, 1, 1, 'SAMPLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '产前样', sort_no = 3
WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '产前样';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SAMPLE_TYPE', '4', '船样', 4, 1, 1, 'SAMPLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '船样', sort_no = 4
WHERE dict_type = 'SAMPLE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '船样';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PURCHASE_TYPE', '1', '面料', 1, 1, 1, 'PURCHASE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '面料', sort_no = 1
WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '面料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PURCHASE_TYPE', '2', '辅料', 2, 1, 1, 'PURCHASE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '辅料', sort_no = 2
WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '辅料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PURCHASE_TYPE', '3', '包装', 3, 1, 1, 'PURCHASE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '包装', sort_no = 3
WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '包装';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PURCHASE_TYPE', '4', '外协', 4, 1, 1, 'PURCHASE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '外协', sort_no = 4
WHERE dict_type = 'PURCHASE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '外协';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MATERIAL_CATEGORY', '1', '面料', 1, 1, 1, 'MATERIAL_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '面料', sort_no = 1
WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '面料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MATERIAL_CATEGORY', '2', '辅料', 2, 1, 1, 'MATERIAL_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '辅料', sort_no = 2
WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '辅料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MATERIAL_CATEGORY', '3', '包装', 3, 1, 1, 'MATERIAL_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '包装', sort_no = 3
WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '包装';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MATERIAL_CATEGORY', '4', '其他', 4, 1, 1, 'MATERIAL_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 4
WHERE dict_type = 'MATERIAL_CATEGORY' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'REQ_TYPE', '1', '主料', 1, 1, 1, 'REQ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'REQ_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '主料', sort_no = 1
WHERE dict_type = 'REQ_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '主料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'REQ_TYPE', '2', '辅料', 2, 1, 1, 'REQ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'REQ_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '辅料', sort_no = 2
WHERE dict_type = 'REQ_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '辅料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'REQ_TYPE', '3', '补料', 3, 1, 1, 'REQ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'REQ_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '补料', sort_no = 3
WHERE dict_type = 'REQ_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '补料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SETTLE_TYPE', '1', '客户结算', 1, 1, 1, 'SETTLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '客户结算', sort_no = 1
WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '客户结算';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SETTLE_TYPE', '2', '供应商结算', 2, 1, 1, 'SETTLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '供应商结算', sort_no = 2
WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '供应商结算';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SETTLE_TYPE', '3', '委外结算', 3, 1, 1, 'SETTLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '委外结算', sort_no = 3
WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '委外结算';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SETTLE_TYPE', '4', '员工工资结算', 4, 1, 1, 'SETTLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '员工工资结算', sort_no = 4
WHERE dict_type = 'SETTLE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '员工工资结算';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PARTNER_TYPE', '1', '客户单位', 1, 1, 1, 'PARTNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '客户单位', sort_no = 1
WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '客户单位';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PARTNER_TYPE', '2', '供应商', 2, 1, 1, 'PARTNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '供应商', sort_no = 2
WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '供应商';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PARTNER_TYPE', '3', '员工', 3, 1, 1, 'PARTNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '员工', sort_no = 3
WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '员工';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PARTNER_TYPE', '4', '其他', 4, 1, 1, 'PARTNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 4
WHERE dict_type = 'PARTNER_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '1', '定金/预付', 1, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '定金/预付', sort_no = 1
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '定金/预付';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '2', '进度款/到货款', 2, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '进度款/到货款', sort_no = 2
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '进度款/到货款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '3', '尾款', 3, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '尾款', sort_no = 3
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '尾款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '4', '补款', 4, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '补款', sort_no = 4
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '补款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '5', '质保金', 5, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '质保金', sort_no = 5
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '质保金';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_NODE', '6', '检查/服务费', 6, 1, 1, 'FIN_PLAN_NODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '检查/服务费', sort_no = 6
WHERE dict_type = 'FIN_PLAN_NODE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '检查/服务费';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '1', '销售订单', 1, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '销售订单', sort_no = 1
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '销售订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '2', '采购单', 2, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '采购单', sort_no = 2
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '采购单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '3', '其他订单', 3, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他订单', sort_no = 3
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '4', '委外单', 4, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '委外单', sort_no = 4
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '委外单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '5', '手工新增', 5, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '手工新增', sort_no = 5
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '手工新增';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_PLAN_SOURCE_TYPE', '6', '受托加工单', 6, 1, 1, 'FIN_PLAN_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '受托加工单', sort_no = 6
WHERE dict_type = 'FIN_PLAN_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '受托加工单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'INVOICE_TYPE', '1', '销项', 1, 1, 1, 'INVOICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'INVOICE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '销项', sort_no = 1
WHERE dict_type = 'INVOICE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '销项';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'INVOICE_TYPE', '2', '进项', 2, 1, 1, 'INVOICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'INVOICE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '进项', sort_no = 2
WHERE dict_type = 'INVOICE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '进项';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'INVOICE_KIND', '1', '专票', 1, 1, 1, 'INVOICE_KIND'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'INVOICE_KIND' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '专票', sort_no = 1
WHERE dict_type = 'INVOICE_KIND' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '专票';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'INVOICE_KIND', '2', '普票', 2, 1, 1, 'INVOICE_KIND'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'INVOICE_KIND' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '普票', sort_no = 2
WHERE dict_type = 'INVOICE_KIND' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '普票';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '1', '应收', 1, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '应收', sort_no = 1
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '应收';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '2', '应付', 2, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '应付', sort_no = 2
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '应付';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '3', '收款', 3, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '收款', sort_no = 3
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '收款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '4', '付款', 4, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '付款', sort_no = 4
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '付款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '5', '费用支出', 5, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '费用支出', sort_no = 5
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '费用支出';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FIN_FLOW_TYPE', '6', '其他收入', 6, 1, 1, 'FIN_FLOW_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他收入', sort_no = 6
WHERE dict_type = 'FIN_FLOW_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他收入';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '1', '销售订单', 1, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '销售订单', sort_no = 1
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '销售订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '2', '采购单', 2, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '采购单', sort_no = 2
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '采购单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '3', '其他订单', 3, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他订单', sort_no = 3
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '4', '委外单', 4, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '委外单', sort_no = 4
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '委外单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '5', '工资单', 5, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '工资单', sort_no = 5
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '工资单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '6', '手工新增', 6, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '手工新增', sort_no = 6
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '手工新增';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'FLOW_SOURCE_TYPE', '7', '受托加工单', 7, 1, 1, 'FLOW_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '7' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '受托加工单', sort_no = 7
WHERE dict_type = 'FLOW_SOURCE_TYPE' AND dict_code = '7' AND is_del = 0 AND is_system = 1 AND dict_name <> '受托加工单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_BIZ_TYPE', '1', '采购/领料', 1, 1, 1, 'STOCK_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '采购/领料', sort_no = 1
WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '采购/领料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_BIZ_TYPE', '2', '成品/销售', 2, 1, 1, 'STOCK_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '成品/销售', sort_no = 2
WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '成品/销售';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_BIZ_TYPE', '3', '退料/委外发料', 3, 1, 1, 'STOCK_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '退料/委外发料', sort_no = 3
WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '退料/委外发料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_BIZ_TYPE', '4', '其他', 4, 1, 1, 'STOCK_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 4
WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_BIZ_TYPE', '5', '盘盈/盘亏', 5, 1, 1, 'STOCK_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '盘盈/盘亏', sort_no = 5
WHERE dict_type = 'STOCK_BIZ_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '盘盈/盘亏';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '1', '采购单', 1, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '采购单', sort_no = 1
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '采购单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '2', '生产计划', 2, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '生产计划', sort_no = 2
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '生产计划';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '3', '委外单', 3, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '委外单', sort_no = 3
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '委外单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '4', '领料单', 4, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '领料单', sort_no = 4
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '领料单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '5', '发货单', 5, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '发货单', sort_no = 5
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '发货单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_SOURCE_TYPE', '6', '无来源', 6, 1, 1, 'STOCK_SOURCE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '无来源', sort_no = 6
WHERE dict_type = 'STOCK_SOURCE_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '无来源';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAREHOUSE_TYPE', '1', '原料', 1, 1, 1, 'WAREHOUSE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '原料', sort_no = 1
WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '原料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAREHOUSE_TYPE', '2', '辅料', 2, 1, 1, 'WAREHOUSE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '辅料', sort_no = 2
WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '辅料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAREHOUSE_TYPE', '3', '成品', 3, 1, 1, 'WAREHOUSE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '成品', sort_no = 3
WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '成品';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAREHOUSE_TYPE', '4', '半成品', 4, 1, 1, 'WAREHOUSE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '半成品', sort_no = 4
WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '半成品';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAREHOUSE_TYPE', '5', '不良品', 5, 1, 1, 'WAREHOUSE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '不良品', sort_no = 5
WHERE dict_type = 'WAREHOUSE_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '不良品';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '1', '缝纫机', 1, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '缝纫机', sort_no = 1
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '缝纫机';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '2', '裁剪设备', 2, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '裁剪设备', sort_no = 2
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '裁剪设备';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '3', '整烫设备', 3, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '整烫设备', sort_no = 3
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '整烫设备';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '4', '锁钉/包缝', 4, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '锁钉/包缝', sort_no = 4
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '锁钉/包缝';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '5', '特种机', 5, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '特种机', sort_no = 5
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '特种机';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '6', '检测设备', 6, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '检测设备', sort_no = 6
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '检测设备';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '7', '其他', 7, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '7' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 7
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '7' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_TYPE', '8', '消防设备', 8, 1, 1, 'DEVICE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '8' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '消防设备', sort_no = 8
WHERE dict_type = 'DEVICE_TYPE' AND dict_code = '8' AND is_del = 0 AND is_system = 1 AND dict_name <> '消防设备';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_LOG_TYPE', '1', '点检', 1, 1, 1, 'DEVICE_LOG_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '点检', sort_no = 1
WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '点检';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_LOG_TYPE', '2', '保养', 2, 1, 1, 'DEVICE_LOG_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '保养', sort_no = 2
WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '保养';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_LOG_TYPE', '3', '维修', 3, 1, 1, 'DEVICE_LOG_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '维修', sort_no = 3
WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '维修';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_LOG_TYPE', '4', '借调', 4, 1, 1, 'DEVICE_LOG_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '借调', sort_no = 4
WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '借调';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DEVICE_LOG_TYPE', '5', '报废', 5, 1, 1, 'DEVICE_LOG_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '报废', sort_no = 5
WHERE dict_type = 'DEVICE_LOG_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '报废';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STAFF_CATEGORY', '1', '计件工人', 1, 1, 1, 'STAFF_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '计件工人', sort_no = 1
WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '计件工人';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STAFF_CATEGORY', '2', '管理人员', 2, 1, 1, 'STAFF_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '管理人员', sort_no = 2
WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '管理人员';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STAFF_CATEGORY', '3', '后勤/其他', 3, 1, 1, 'STAFF_CATEGORY'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '后勤/其他', sort_no = 3
WHERE dict_type = 'STAFF_CATEGORY' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '后勤/其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PAY_METHOD', '1', '银行转账', 1, 1, 1, 'PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PAY_METHOD' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '银行转账', sort_no = 1
WHERE dict_type = 'PAY_METHOD' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '银行转账';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PAY_METHOD', '2', '现金', 2, 1, 1, 'PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PAY_METHOD' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '现金', sort_no = 2
WHERE dict_type = 'PAY_METHOD' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '现金';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PAY_METHOD', '3', '微信/支付宝', 3, 1, 1, 'PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PAY_METHOD' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '微信/支付宝', sort_no = 3
WHERE dict_type = 'PAY_METHOD' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '微信/支付宝';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PAY_METHOD', '4', '承兑', 4, 1, 1, 'PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PAY_METHOD' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '承兑', sort_no = 4
WHERE dict_type = 'PAY_METHOD' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '承兑';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PAY_METHOD', '5', '其他', 5, 1, 1, 'PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PAY_METHOD' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他', sort_no = 5
WHERE dict_type = 'PAY_METHOD' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAGE_PAY_METHOD', '1', '银行代发', 1, 1, 1, 'WAGE_PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAGE_PAY_METHOD' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '银行代发', sort_no = 1
WHERE dict_type = 'WAGE_PAY_METHOD' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '银行代发';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAGE_PAY_METHOD', '2', '现金发放', 2, 1, 1, 'WAGE_PAY_METHOD'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAGE_PAY_METHOD' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '现金发放', sort_no = 2
WHERE dict_type = 'WAGE_PAY_METHOD' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '现金发放';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAGE_TYPE', '1', '计件', 1, 1, 1, 'WAGE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAGE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '计件', sort_no = 1
WHERE dict_type = 'WAGE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '计件';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAGE_TYPE', '2', '月薪', 2, 1, 1, 'WAGE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAGE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '月薪', sort_no = 2
WHERE dict_type = 'WAGE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '月薪';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'WAGE_TYPE', '3', '计件+底薪', 3, 1, 1, 'WAGE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'WAGE_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '计件+底薪', sort_no = 3
WHERE dict_type = 'WAGE_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '计件+底薪';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PLAN_DIRECTION', '1', '收款', 1, 1, 1, 'PLAN_DIRECTION'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PLAN_DIRECTION' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '收款', sort_no = 1
WHERE dict_type = 'PLAN_DIRECTION' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '收款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'PLAN_DIRECTION', '2', '付款', 2, 1, 1, 'PLAN_DIRECTION'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'PLAN_DIRECTION' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '付款', sort_no = 2
WHERE dict_type = 'PLAN_DIRECTION' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '付款';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_DIRECTION', '1', '入库', 1, 1, 1, 'STOCK_DIRECTION'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_DIRECTION' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '入库', sort_no = 1
WHERE dict_type = 'STOCK_DIRECTION' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '入库';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'STOCK_DIRECTION', '2', '出库', 2, 1, 1, 'STOCK_DIRECTION'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'STOCK_DIRECTION' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '出库', sort_no = 2
WHERE dict_type = 'STOCK_DIRECTION' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '出库';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ITEM_TYPE', '1', '材料', 1, 1, 1, 'ITEM_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ITEM_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '材料', sort_no = 1
WHERE dict_type = 'ITEM_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '材料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ITEM_TYPE', '2', '成品', 2, 1, 1, 'ITEM_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ITEM_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '成品', sort_no = 2
WHERE dict_type = 'ITEM_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '成品';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'YES_NO', '1', '是', 1, 1, 1, 'YES_NO'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'YES_NO' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '是', sort_no = 1
WHERE dict_type = 'YES_NO' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '是';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'YES_NO', '0', '否', 2, 1, 1, 'YES_NO'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'YES_NO' AND dict_code = '0' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '否', sort_no = 2
WHERE dict_type = 'YES_NO' AND dict_code = '0' AND is_del = 0 AND is_system = 1 AND dict_name <> '否';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GENDER', '1', '男', 1, 1, 1, 'GENDER'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GENDER' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '男', sort_no = 1
WHERE dict_type = 'GENDER' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '男';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GENDER', '2', '女', 2, 1, 1, 'GENDER'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GENDER' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '女', sort_no = 2
WHERE dict_type = 'GENDER' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '女';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DATA_SCOPE', '1', '全部数据', 1, 1, 1, 'DATA_SCOPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DATA_SCOPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '全部数据', sort_no = 1
WHERE dict_type = 'DATA_SCOPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '全部数据';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DATA_SCOPE', '2', '本部门及下级', 2, 1, 1, 'DATA_SCOPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DATA_SCOPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '本部门及下级', sort_no = 2
WHERE dict_type = 'DATA_SCOPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '本部门及下级';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DATA_SCOPE', '3', '仅本人', 3, 1, 1, 'DATA_SCOPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DATA_SCOPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '仅本人', sort_no = 3
WHERE dict_type = 'DATA_SCOPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '仅本人';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'DATA_SCOPE', '4', '指定部门', 4, 1, 1, 'DATA_SCOPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'DATA_SCOPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '指定部门', sort_no = 4
WHERE dict_type = 'DATA_SCOPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '指定部门';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GRANT_TYPE', '1', '手工授予', 1, 1, 1, 'GRANT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GRANT_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '手工授予', sort_no = 1
WHERE dict_type = 'GRANT_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '手工授予';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GRANT_TYPE', '2', '随部门继承', 2, 1, 1, 'GRANT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GRANT_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '随部门继承', sort_no = 2
WHERE dict_type = 'GRANT_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '随部门继承';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SUBJECT_TYPE', '1', '角色', 1, 1, 1, 'SUBJECT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '角色', sort_no = 1
WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '角色';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SUBJECT_TYPE', '2', '部门', 2, 1, 1, 'SUBJECT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '部门', sort_no = 2
WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '部门';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'SUBJECT_TYPE', '3', '人员', 3, 1, 1, 'SUBJECT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '人员', sort_no = 3
WHERE dict_type = 'SUBJECT_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '人员';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'view', '查看', 1, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'view' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '查看', sort_no = 1
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'view' AND is_del = 0 AND is_system = 1 AND dict_name <> '查看';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'add', '新增', 2, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'add' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '新增', sort_no = 2
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'add' AND is_del = 0 AND is_system = 1 AND dict_name <> '新增';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'edit', '编辑', 3, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'edit' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '编辑', sort_no = 3
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'edit' AND is_del = 0 AND is_system = 1 AND dict_name <> '编辑';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'delete', '删除', 4, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'delete' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '删除', sort_no = 4
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'delete' AND is_del = 0 AND is_system = 1 AND dict_name <> '删除';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'approve', '审核', 5, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'approve' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '审核', sort_no = 5
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'approve' AND is_del = 0 AND is_system = 1 AND dict_name <> '审核';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'export', '导出', 6, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'export' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '导出', sort_no = 6
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'export' AND is_del = 0 AND is_system = 1 AND dict_name <> '导出';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACTION_CODE', 'print', '打印', 7, 1, 1, 'ACTION_CODE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACTION_CODE' AND dict_code = 'print' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '打印', sort_no = 7
WHERE dict_type = 'ACTION_CODE' AND dict_code = 'print' AND is_del = 0 AND is_system = 1 AND dict_name <> '打印';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OPER_STATE', '1', '授予', 1, 1, 1, 'OPER_STATE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OPER_STATE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '授予', sort_no = 1
WHERE dict_type = 'OPER_STATE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '授予';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OPER_STATE', '0', '收回', 2, 1, 1, 'OPER_STATE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OPER_STATE' AND dict_code = '0' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '收回', sort_no = 2
WHERE dict_type = 'OPER_STATE' AND dict_code = '0' AND is_del = 0 AND is_system = 1 AND dict_name <> '收回';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OPER_STATE', '2', '待审核', 3, 1, 1, 'OPER_STATE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OPER_STATE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '待审核', sort_no = 3
WHERE dict_type = 'OPER_STATE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '待审核';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GRANT_SOURCE', '1', '手工配置', 1, 1, 1, 'GRANT_SOURCE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '手工配置', sort_no = 1
WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '手工配置';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GRANT_SOURCE', '2', '部门继承', 2, 1, 1, 'GRANT_SOURCE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '部门继承', sort_no = 2
WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '部门继承';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'GRANT_SOURCE', '3', '默认开通', 3, 1, 1, 'GRANT_SOURCE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '默认开通', sort_no = 3
WHERE dict_type = 'GRANT_SOURCE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '默认开通';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ATTACH_BIZ_TYPE', 'unit', '单位', 1, 1, 1, 'ATTACH_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'unit' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '单位', sort_no = 1
WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'unit' AND is_del = 0 AND is_system = 1 AND dict_name <> '单位';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ATTACH_BIZ_TYPE', 'supplier', '供应商', 2, 1, 1, 'ATTACH_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'supplier' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '供应商', sort_no = 2
WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'supplier' AND is_del = 0 AND is_system = 1 AND dict_name <> '供应商';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ATTACH_BIZ_TYPE', 'style', '款式', 3, 1, 1, 'ATTACH_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'style' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '款式', sort_no = 3
WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'style' AND is_del = 0 AND is_system = 1 AND dict_name <> '款式';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ATTACH_BIZ_TYPE', 'material', '物料', 4, 1, 1, 'ATTACH_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'material' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '物料', sort_no = 4
WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'material' AND is_del = 0 AND is_system = 1 AND dict_name <> '物料';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ATTACH_BIZ_TYPE', 'contract', '合同', 5, 1, 1, 'ATTACH_BIZ_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'contract' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '合同', sort_no = 5
WHERE dict_type = 'ATTACH_BIZ_TYPE' AND dict_code = 'contract' AND is_del = 0 AND is_system = 1 AND dict_name <> '合同';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '1', '设备采购', 1, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '设备采购', sort_no = 1
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '设备采购';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '2', '固定资产', 2, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '固定资产', sort_no = 2
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '固定资产';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '3', '装修工程', 3, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '装修工程', sort_no = 3
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '装修工程';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '4', '消防检查', 4, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '消防检查', sort_no = 4
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '消防检查';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '5', '年检认证', 5, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '年检认证', sort_no = 5
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '年检认证';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_ORDER_TYPE', '6', '其他费用', 6, 1, 1, 'MISC_ORDER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '6' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '其他费用', sort_no = 6
WHERE dict_type = 'MISC_ORDER_TYPE' AND dict_code = '6' AND is_del = 0 AND is_system = 1 AND dict_name <> '其他费用';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_REF_TYPE', '0', '不关联', 1, 1, 1, 'MISC_REF_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '0' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '不关联', sort_no = 1
WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '0' AND is_del = 0 AND is_system = 1 AND dict_name <> '不关联';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_REF_TYPE', '1', '订单', 2, 1, 1, 'MISC_REF_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '订单', sort_no = 2
WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '订单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'MISC_REF_TYPE', '2', '采购单', 3, 1, 1, 'MISC_REF_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '采购单', sort_no = 3
WHERE dict_type = 'MISC_REF_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '采购单';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'QC_TYPE', '1', '首件', 1, 1, 1, 'QC_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'QC_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '首件', sort_no = 1
WHERE dict_type = 'QC_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '首件';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'QC_TYPE', '2', '巡检', 2, 1, 1, 'QC_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'QC_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '巡检', sort_no = 2
WHERE dict_type = 'QC_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '巡检';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'QC_TYPE', '3', '终检', 3, 1, 1, 'QC_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'QC_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '终检', sort_no = 3
WHERE dict_type = 'QC_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '终检';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'QC_TYPE', '4', '出货抽检', 4, 1, 1, 'QC_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'QC_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '出货抽检', sort_no = 4
WHERE dict_type = 'QC_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '出货抽检';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'QC_TYPE', '5', '客户验货', 5, 1, 1, 'QC_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'QC_TYPE' AND dict_code = '5' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '客户验货', sort_no = 5
WHERE dict_type = 'QC_TYPE' AND dict_code = '5' AND is_del = 0 AND is_system = 1 AND dict_name <> '客户验货';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ROLE_TYPE', '1', '系统内置', 1, 1, 1, 'ROLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ROLE_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '系统内置', sort_no = 1
WHERE dict_type = 'ROLE_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '系统内置';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ROLE_TYPE', '2', '业务角色', 2, 1, 1, 'ROLE_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ROLE_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '业务角色', sort_no = 2
WHERE dict_type = 'ROLE_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '业务角色';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OWNER_TYPE', '1', '单位', 1, 1, 1, 'OWNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OWNER_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '单位', sort_no = 1
WHERE dict_type = 'OWNER_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '单位';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OWNER_TYPE', '2', '供应商', 2, 1, 1, 'OWNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OWNER_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '供应商', sort_no = 2
WHERE dict_type = 'OWNER_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '供应商';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OWNER_TYPE', '3', '本厂主体', 3, 1, 1, 'OWNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OWNER_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '本厂主体', sort_no = 3
WHERE dict_type = 'OWNER_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '本厂主体';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'OWNER_TYPE', '4', '员工', 4, 1, 1, 'OWNER_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'OWNER_TYPE' AND dict_code = '4' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '员工', sort_no = 4
WHERE dict_type = 'OWNER_TYPE' AND dict_code = '4' AND is_del = 0 AND is_system = 1 AND dict_name <> '员工';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACCOUNT_TYPE', '1', '银行账户', 1, 1, 1, 'ACCOUNT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '银行账户', sort_no = 1
WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '银行账户';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACCOUNT_TYPE', '2', '现金账户', 2, 1, 1, 'ACCOUNT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '2' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '现金账户', sort_no = 2
WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '2' AND is_del = 0 AND is_system = 1 AND dict_name <> '现金账户';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ACCOUNT_TYPE', '3', '微信/支付宝', 3, 1, 1, 'ACCOUNT_TYPE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '3' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '微信/支付宝', sort_no = 3
WHERE dict_type = 'ACCOUNT_TYPE' AND dict_code = '3' AND is_del = 0 AND is_system = 1 AND dict_name <> '微信/支付宝';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'CODE_RESET_CYCLE', 'NONE', '不重置', 1, 1, 1, 'CODE_RESET_CYCLE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'NONE' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '不重置', sort_no = 1
WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'NONE' AND is_del = 0 AND is_system = 1 AND dict_name <> '不重置';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'CODE_RESET_CYCLE', 'YEAR', '按年', 2, 1, 1, 'CODE_RESET_CYCLE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'YEAR' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '按年', sort_no = 2
WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'YEAR' AND is_del = 0 AND is_system = 1 AND dict_name <> '按年';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'CODE_RESET_CYCLE', 'MONTH', '按月', 3, 1, 1, 'CODE_RESET_CYCLE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'MONTH' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '按月', sort_no = 3
WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'MONTH' AND is_del = 0 AND is_system = 1 AND dict_name <> '按月';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'CODE_RESET_CYCLE', 'DAY', '按日', 4, 1, 1, 'CODE_RESET_CYCLE'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'DAY' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '按日', sort_no = 4
WHERE dict_type = 'CODE_RESET_CYCLE' AND dict_code = 'DAY' AND is_del = 0 AND is_system = 1 AND dict_name <> '按日';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ALLOW_MANUAL', '1', '允许', 1, 1, 1, 'ALLOW_MANUAL'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ALLOW_MANUAL' AND dict_code = '1' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '允许', sort_no = 1
WHERE dict_type = 'ALLOW_MANUAL' AND dict_code = '1' AND is_del = 0 AND is_system = 1 AND dict_name <> '允许';
INSERT INTO t_sys_common (dict_type, dict_code, dict_name, sort_no, is_system, status, remark)
SELECT 'ALLOW_MANUAL', '0', '禁止', 2, 1, 1, 'ALLOW_MANUAL'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM t_sys_common WHERE dict_type = 'ALLOW_MANUAL' AND dict_code = '0' AND is_del = 0);
UPDATE t_sys_common SET dict_name = '禁止', sort_no = 2
WHERE dict_type = 'ALLOW_MANUAL' AND dict_code = '0' AND is_del = 0 AND is_system = 1 AND dict_name <> '禁止';

SELECT dict_type, COUNT(*) AS cnt FROM t_sys_common WHERE is_del = 0 GROUP BY dict_type ORDER BY dict_type;